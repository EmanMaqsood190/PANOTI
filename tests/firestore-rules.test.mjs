import { before, after, beforeEach, test } from "node:test";
import { readFileSync } from "node:fs";
import {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} from "@firebase/rules-unit-testing";
import {
  doc,
  getDoc,
  Timestamp,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch, deleteField
} from "firebase/firestore";

const projectId = "demo-panoti-rules";
let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId,
    firestore: {
      host: "127.0.0.1",
      port: 8080,
      rules: readFileSync(new URL("../firestore.rules", import.meta.url), "utf8")
    }
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await setDoc(doc(db, "rooms/room1"), {
      hostUid: "host",
      status: "IN_PROGRESS",
      gameType: "Barf Pani",
      gameState: { type: "BARF_PANI", phase: "READY" }
    });
    await setDoc(doc(db, "rooms/room1/members/host"), {
      uid: "host",
      displayName: "Host",
      role: "HOST"
    });
    await setDoc(doc(db, "rooms/room1/members/player"), {
      uid: "player",
      displayName: "Player",
      role: "PLAYER",
      isMuted: false
    });
    await setDoc(doc(db, "rooms/room1/members/muted"), {
      uid: "muted",
      displayName: "Muted",
      role: "PLAYER",
      isMuted: true
    });
    await setDoc(doc(db, "rooms/room1/private/player"), {
      game: "MAFIA",
      round: 1,
      role: "VILLAGER"
    });
    await setDoc(doc(db, "publicProfiles/player"), {
      displayName: "Player",
      username: "player",
      score: 10
    });
    await setDoc(doc(db, "publicProfiles/muted"), {
      displayName: "Muted",
      username: "muted",
      score: 10
    });
  });
});

test("a player can read only their own private role; the host can moderate", async () => {
  const playerDb = env.authenticatedContext("player").firestore();
  const otherDb = env.authenticatedContext("muted").firestore();
  const hostDb = env.authenticatedContext("host").firestore();

  await assertSucceeds(getDoc(doc(playerDb, "rooms/room1/private/player")));
  await assertFails(getDoc(doc(otherDb, "rooms/room1/private/player")));
  await assertSucceeds(getDoc(doc(hostDb, "rooms/room1/private/player")));
});

test("chat requires a paired server timestamp, message ID and message write", async () => {
  const db = env.authenticatedContext("player").firestore();
  const batch = writeBatch(db);
  batch.update(doc(db, "rooms/room1/members/player"), {
    lastMessageAt: serverTimestamp(),
    lastMessageId: "message-1"
  });
  batch.set(doc(db, "rooms/room1/messages/message-1"), {
    senderUid: "player",
    displayName: "Player",
    text: "Hello crew",
    createdAt: serverTimestamp()
  });
  await assertSucceeds(batch.commit());
});

test("a second chat message inside the two-second cooldown is rejected", async () => {
  const db = env.authenticatedContext("player").firestore();
  const first = writeBatch(db);
  first.update(doc(db, "rooms/room1/members/player"), {
    lastMessageAt: serverTimestamp(),
    lastMessageId: "first-message"
  });
  first.set(doc(db, "rooms/room1/messages/first-message"), {
    senderUid: "player",
    displayName: "Player",
    text: "First message",
    createdAt: serverTimestamp()
  });
  await assertSucceeds(first.commit());

  const second = writeBatch(db);
  second.update(doc(db, "rooms/room1/members/player"), {
    lastMessageAt: serverTimestamp(),
    lastMessageId: "second-message"
  });
  second.set(doc(db, "rooms/room1/messages/second-message"), {
    senderUid: "player",
    displayName: "Player",
    text: "Too soon",
    createdAt: serverTimestamp()
  });
  await assertFails(second.commit());
});

test("chat cannot be sent without its paired member rate-limit update", async () => {
  const db = env.authenticatedContext("player").firestore();
  await assertFails(setDoc(doc(db, "rooms/room1/messages/unpaired"), {
    senderUid: "player",
    displayName: "Player",
    text: "Unpaired message",
    createdAt: serverTimestamp()
  }));
});

test("muted players cannot update their chat timestamp or send messages", async () => {
  const db = env.authenticatedContext("muted").firestore();
  const batch = writeBatch(db);
  batch.update(doc(db, "rooms/room1/members/muted"), {
    lastMessageAt: serverTimestamp(),
    lastMessageId: "muted-message"
  });
  batch.set(doc(db, "rooms/room1/messages/muted-message"), {
    senderUid: "muted",
    displayName: "Muted",
    text: "Should be blocked",
    createdAt: serverTimestamp()
  });
  await assertFails(batch.commit());
});

test("only the host can assign Barf Pani teams in the atomic round-start batch", async () => {
  const hostDb = env.authenticatedContext("host").firestore();
  const batch = writeBatch(hostDb);
  batch.update(doc(hostDb, "rooms/room1/members/player"), { team: "A" });
  batch.update(doc(hostDb, "rooms/room1"), {
    gameState: { type: "BARF_PANI", phase: "RUNNING" }
  });
  await assertSucceeds(batch.commit());

  const playerDb = env.authenticatedContext("player").firestore();
  await assertFails(setDoc(doc(playerDb, "rooms/room1/members/player"), {
    uid: "player",
    displayName: "Player",
    role: "PLAYER",
    isMuted: false,
    team: "B"
  }));
});

test("Ludo shared game state can be changed by the host but not by players", async () => {
  const hostDb = env.authenticatedContext("host").firestore();
  await assertSucceeds(updateDoc(doc(hostDb, "rooms/room1"), {
    gameState: {
      type: "LUDO",
      phase: "PLAYING",
      players: ["player", "muted"],
      turnIndex: 0,
      diceValue: 6
    }
  }));

  const playerDb = env.authenticatedContext("player").firestore();
  await assertFails(updateDoc(doc(playerDb, "rooms/room1"), {
    gameState: {
      type: "LUDO",
      phase: "PLAYING",
      players: ["player", "muted"],
      turnIndex: 1,
      diceValue: 6
    }
  }));
});

test("only the host can append room moderation audit events", async () => {
  const hostDb = env.authenticatedContext("host").firestore();
  await assertSucceeds(setDoc(doc(hostDb, "rooms/room1/moderationEvents/host-event"), {
    actorUid: "host",
    action: "MUTE",
    targetUid: "player",
    targetName: "Player",
    createdAt: serverTimestamp()
  }));
  await assertSucceeds(getDoc(doc(hostDb, "rooms/room1/moderationEvents/host-event")));

  const playerDb = env.authenticatedContext("player").firestore();
  await assertFails(getDoc(doc(playerDb, "rooms/room1/moderationEvents/host-event")));
  await assertFails(setDoc(doc(playerDb, "rooms/room1/moderationEvents/fake-event"), {
    actorUid: "player",
    action: "MUTE",
    targetUid: "muted",
    targetName: "Muted",
    createdAt: serverTimestamp()
  }));
});

test("Ludo winner can claim one 25-point award and cannot claim it twice", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), "rooms/room1"), {
      hostUid: "host",
      status: "IN_PROGRESS",
      gameType: "Ludo",
      gameState: {
        type: "LUDO",
        phase: "FINISHED",
        players: ["player", "muted"],
        winnerUid: "player",
        roundId: "1"
      }
    });
  });

  const playerDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(getDoc(doc(playerDb, "rooms/room1/gameAwards/1_player")));
  const award = writeBatch(playerDb);
  award.update(doc(playerDb, "publicProfiles/player"), { score: 35 });
  award.set(doc(playerDb, "rooms/room1/gameAwards/1_player"), {
    uid: "player",
    roundId: "1",
    points: 25,
    createdAt: serverTimestamp()
  });
  await assertSucceeds(award.commit());

  const duplicate = writeBatch(playerDb);
  duplicate.update(doc(playerDb, "publicProfiles/player"), { score: 60 });
  duplicate.set(doc(playerDb, "rooms/room1/gameAwards/1_player"), {
    uid: "player",
    roundId: "1",
    points: 25,
    createdAt: serverTimestamp()
  });
  await assertFails(duplicate.commit());

  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "LUDO",
        phase: "FINISHED",
        players: ["player", "muted"],
        winnerUid: "player",
        roundId: "2"
      }
    });
  });
  const rematchAward = writeBatch(playerDb);
  rematchAward.update(doc(playerDb, "publicProfiles/player"), { score: 60 });
  rematchAward.set(doc(playerDb, "rooms/room1/gameAwards/2_player"), {
    uid: "player",
    roundId: "2",
    points: 25,
    createdAt: serverTimestamp()
  });
  await assertSucceeds(rematchAward.commit());

  const losingPlayerDb = env.authenticatedContext("muted").firestore();
  const losingAward = writeBatch(losingPlayerDb);
  losingAward.update(doc(losingPlayerDb, "publicProfiles/muted"), { score: 15 });
  losingAward.set(doc(losingPlayerDb, "rooms/room1/gameAwards/2_muted"), {
    uid: "muted",
    roundId: "2",
    points: 5,
    createdAt: serverTimestamp()
  });
  await assertSucceeds(losingAward.commit());

  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "LUDO",
        phase: "FINISHED",
        players: ["player", "muted"],
        winnerUid: "player",
        roundId: "3"
      }
    });
  });
  const inflatedAward = writeBatch(losingPlayerDb);
  inflatedAward.update(doc(losingPlayerDb, "publicProfiles/muted"), { score: 40 });
  inflatedAward.set(doc(losingPlayerDb, "rooms/room1/gameAwards/3_muted"), {
    uid: "muted",
    roundId: "3",
    points: 25,
    createdAt: serverTimestamp()
  });
  await assertFails(inflatedAward.commit());
});


test("friend requests can be created by the sender and accepted only by the recipient", async () => {
  const senderDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(setDoc(doc(senderDb, "friendRequests/player_to_muted"), {
    fromUid: "player",
    toUid: "muted",
    status: "PENDING",
    createdAt: serverTimestamp()
  }));
  await assertFails(setDoc(doc(senderDb, "friendRequests/self-request"), {
    fromUid: "player",
    toUid: "player",
    status: "PENDING",
    createdAt: serverTimestamp()
  }));

  const recipientDb = env.authenticatedContext("muted").firestore();
  await assertSucceeds(updateDoc(doc(recipientDb, "friendRequests/player_to_muted"), {
    status: "ACCEPTED"
  }));
  await assertFails(updateDoc(doc(senderDb, "friendRequests/player_to_muted"), {
    status: "REJECTED"
  }));
});

test("room join codes and membership are created only for the correct signed-in identity", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), { status: "WAITING" });
  });
  const hostDb = env.authenticatedContext("host").firestore();
  await assertSucceeds(setDoc(doc(hostDb, "roomCodes/ABC123"), {
    roomId: "room1",
    createdBy: "host",
    createdAt: serverTimestamp()
  }));

  const playerDb = env.authenticatedContext("player").firestore();
  await assertFails(setDoc(doc(playerDb, "roomCodes/FAKE12"), {
    roomId: "room1",
    createdBy: "player",
    createdAt: serverTimestamp()
  }));

  const newPlayerDb = env.authenticatedContext("new-player").firestore();
  await assertSucceeds(setDoc(doc(newPlayerDb, "rooms/room1/members/new-player"), {
    uid: "new-player",
    displayName: "New Player",
    role: "PLAYER",
    joinedAt: serverTimestamp()
  }));
  await assertFails(setDoc(doc(newPlayerDb, "rooms/room1/members/another-user"), {
    uid: "another-user",
    displayName: "Another User",
    role: "PLAYER",
    joinedAt: serverTimestamp()
  }));
});


test("a room member can finish an expired Hide and Seek round without the host", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "HIDE_SEEK",
        phase: "IN_PROGRESS",
        startedAt: Timestamp.fromMillis(Date.now() - 11 * 60 * 1000),
        durationSeconds: 600
      }
    });
  });

  const playerDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(updateDoc(doc(playerDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.finishedAt": serverTimestamp()
  }));

  const outsiderDb = env.authenticatedContext("outsider").firestore();
  await assertFails(updateDoc(doc(outsiderDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.finishedAt": serverTimestamp()
  }));
});

test("a room member cannot finish Hide and Seek before its 10-minute deadline", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "HIDE_SEEK",
        phase: "IN_PROGRESS",
        startedAt: Timestamp.fromMillis(Date.now() - 5 * 60 * 1000),
        durationSeconds: 600
      }
    });
  });

  const hostDb = env.authenticatedContext("host").firestore();
  await assertFails(updateDoc(doc(hostDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.finishedAt": serverTimestamp()
  }));

  const playerDb = env.authenticatedContext("player").firestore();
  await assertFails(updateDoc(doc(playerDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.finishedAt": serverTimestamp()
  }));
});

test("any Barf Pani room member can finish the round after three minutes", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "BARF_PANI",
        phase: "RUNNING",
        durationSeconds: 180,
        startedAt: new Date(Date.now() - 181000)
      }
    });
  });

  const outsiderDb = env.authenticatedContext("outsider").firestore();
  await assertFails(updateDoc(doc(outsiderDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.survivorCount": 1,
    "gameState.frozenCount": 1,
    "gameState.scores": { player: 10, muted: 0 },
    "gameState.teamScores": { A: 10, B: 0 },
    "gameState.finishedAt": serverTimestamp()
  }));

  const playerDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(updateDoc(doc(playerDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.survivorCount": 1,
    "gameState.frozenCount": 1,
    "gameState.scores": { player: 10, muted: 0 },
    "gameState.teamScores": { A: 10, B: 0 },
    "gameState.finishedAt": serverTimestamp()
  }));
});

test("Barf Pani members cannot finish the round before the three-minute deadline", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "BARF_PANI",
        phase: "RUNNING",
        durationSeconds: 180,
        startedAt: new Date(Date.now() - 60000)
      }
    });
  });

  const hostDb = env.authenticatedContext("host").firestore();
  await assertFails(updateDoc(doc(hostDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.survivorCount": 1,
    "gameState.frozenCount": 1,
    "gameState.scores": { player: 10, muted: 0 },
    "gameState.teamScores": { A: 10, B: 0 },
    "gameState.finishedAt": serverTimestamp()
  }));

  const playerDb = env.authenticatedContext("player").firestore();
  await assertFails(updateDoc(doc(playerDb, "rooms/room1"), {
    "gameState.phase": "FINISHED",
    "gameState.survivorCount": 1,
    "gameState.frozenCount": 1,
    "gameState.scores": { player: 10, muted: 0 },
    "gameState.teamScores": { A: 10, B: 0 },
    "gameState.finishedAt": serverTimestamp()
  }));
});

test("players can unfreeze themselves after Barf Pani finishes, but not other players", async () => {
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await updateDoc(doc(db, "rooms/room1"), {
      gameState: {
        type: "BARF_PANI",
        phase: "FINISHED",
        durationSeconds: 180,
        startedAt: new Date(Date.now() - 181000)
      }
    });
    await updateDoc(doc(db, "rooms/room1/members/player"), { isFrozen: true });
    await updateDoc(doc(db, "rooms/room1/members/muted"), { isFrozen: true });
  });

  const playerDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(updateDoc(doc(playerDb, "rooms/room1/members/player"), {
    isFrozen: false,
    freedAt: serverTimestamp()
  }));
  await assertFails(updateDoc(doc(playerDb, "rooms/room1/members/muted"), {
    isFrozen: false,
    freedAt: serverTimestamp()
  }));
});

test("simultaneous chat sends cannot bypass the per-member cooldown", async () => {
  const db = env.authenticatedContext("player").firestore();
  const makeBatch = (messageId) => {
    const batch = writeBatch(db);
    batch.update(doc(db, "rooms/room1/members/player"), {
      lastMessageAt: serverTimestamp(),
      lastMessageId: messageId
    });
    batch.set(doc(db, "rooms/room1/messages/" + messageId), {
      senderUid: "player",
      displayName: "Player",
      text: "Concurrent message " + messageId,
      createdAt: serverTimestamp()
    });
    return batch.commit();
  };

  const results = await Promise.allSettled([
    makeBatch("parallel-one"),
    makeBatch("parallel-two")
  ]);
  const successes = results.filter(result => result.status === "fulfilled").length;
  if (successes !== 1) {
    throw new Error("Expected exactly one concurrent message to pass the cooldown, got " + successes);
  }
});

test("only the active Hide and Seek seeker can record a tag audit event", async () => {
  await env.withSecurityRulesDisabled(async context => {
    await updateDoc(doc(context.firestore(), "rooms/room1"), {
      gameState: {
        type: "HIDE_SEEK",
        phase: "IN_PROGRESS",
        seekerUid: "player"
      }
    });
  });

  const seekerDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(setDoc(doc(seekerDb, "rooms/room1/moderationEvents/tag-event"), {
    actorUid: "player",
    action: "TAG",
    targetUid: "muted",
    targetName: "Muted",
    createdAt: serverTimestamp()
  }));
  await assertFails(setDoc(doc(seekerDb, "rooms/room1/moderationEvents/fake-mute"), {
    actorUid: "player",
    action: "MUTE",
    targetUid: "muted",
    targetName: "Muted",
    createdAt: serverTimestamp()
  }));

  const nonSeekerDb = env.authenticatedContext("muted").firestore();
  await assertFails(setDoc(doc(nonSeekerDb, "rooms/room1/moderationEvents/fake-tag"), {
    actorUid: "muted",
    action: "TAG",
    targetUid: "player",
    targetName: "Player",
    createdAt: serverTimestamp()
  }));
});

test("players can edit only their own public display name", async () => {
  const playerDb = env.authenticatedContext("player").firestore();
  await assertSucceeds(updateDoc(doc(playerDb, "publicProfiles/player"), {
    displayName: "Updated Player"
  }));
  await assertFails(updateDoc(doc(playerDb, "publicProfiles/muted"), {
    displayName: "Impersonated Player"
  }));
});

test("a freshly joined member (no isMuted field) can send chat", async () => {
  await env.withSecurityRulesDisabled(async (ctx) => {
    await updateDoc(doc(ctx.firestore(), "rooms/room1/members/player"), { isMuted: deleteField() });
  });
  const db = env.authenticatedContext("player").firestore();
  const batch = writeBatch(db);
  batch.update(doc(db, "rooms/room1/members/player"), { lastMessageAt: serverTimestamp(), lastMessageId: "fresh-1" });
  batch.set(doc(db, "rooms/room1/messages/fresh-1"), { senderUid: "player", displayName: "Player", text: "Hi", createdAt: serverTimestamp() });
  await assertSucceeds(batch.commit());
});

for (const who of ["host", "player"]) {
  test(`new waiting lobby (no gameState): ${who} can send and read chat`, async () => {
    await env.withSecurityRulesDisabled(async (ctx) => {
      const admin = ctx.firestore();
      await setDoc(doc(admin, "rooms/lobby"), { hostUid: "host", status: "WAITING", gameType: "Ludo" });
      for (const uid of ["host", "player"]) {
        await setDoc(doc(admin, `rooms/lobby/members/${uid}`), { uid, displayName: uid, role: uid === "host" ? "HOST" : "PLAYER" });
      }
    });
    const db = env.authenticatedContext(who).firestore();
    const batch = writeBatch(db);
    batch.update(doc(db, `rooms/lobby/members/${who}`), { lastMessageAt: serverTimestamp(), lastMessageId: "m1" });
    batch.set(doc(db, "rooms/lobby/messages/m1"), { senderUid: who, displayName: who, text: "Hi", createdAt: serverTimestamp() });
    await assertSucceeds(batch.commit());
    await assertSucceeds(getDoc(doc(db, "rooms/lobby/messages/m1")));
  });
}
