import { onCall, HttpsError } from "firebase-functions/v2/https";
import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { randomInt } from "node:crypto";

initializeApp();
const db = getFirestore();

const WORDS: Array<[string, string]> = [
  ["PIZZA", "BURGER"], ["BEACH", "POOL"], ["AIRPORT", "TRAIN STATION"],
  ["COFFEE", "TEA"], ["MOVIE", "TV SHOW"], ["FOOTBALL", "BASKETBALL"],
  ["LIBRARY", "BOOKSTORE"], ["PILLOW", "BLANKET"], ["RAIN", "SNOW"],
  ["PENCIL", "PEN"], ["MOUNTAIN", "HILL"], ["DOCTOR", "NURSE"]
];

function uidFrom(request: { auth?: { uid: string } | null }): string {
  if (!request.auth?.uid) throw new HttpsError("unauthenticated", "Sign in first.");
  return request.auth.uid;
}

async function roomAndMembers(roomId: unknown, uid: string) {
  if (typeof roomId !== "string" || !roomId.trim()) {
    throw new HttpsError("invalid-argument", "A room ID is required.");
  }
  const roomRef = db.collection("rooms").doc(roomId);
  const [roomSnap, memberSnap] = await Promise.all([
    roomRef.get(), roomRef.collection("members").get()
  ]);
  if (!roomSnap.exists) throw new HttpsError("not-found", "Room not found.");
  if (roomSnap.get("hostUid") !== uid) throw new HttpsError("permission-denied", "Only the host can control this game.");
  if (memberSnap.size < 3) throw new HttpsError("failed-precondition", "Imposter needs at least three players.");
  return { roomRef, room: roomSnap.data()!, members: memberSnap.docs };
}

export const startImposterRound = onCall(async (request) => {
  const uid = uidFrom(request);
  const { roomRef, room, members } = await roomAndMembers(request.data?.roomId, uid);
  if (room.gameType !== "Imposter") throw new HttpsError("failed-precondition", "This room is not an Imposter room.");
  if (room.status !== "IN_PROGRESS") throw new HttpsError("failed-precondition", "The host must start the room first.");
  const phase = room.gameState?.phase;
  if (phase && phase !== "RESULT" && phase !== "WAITING") {
    throw new HttpsError("failed-precondition", "The current round is still active.");
  }

  const imposterIndex = randomInt(members.length);
  const [crewWord] = WORDS[randomInt(WORDS.length)];
  const round = Number(room.gameState?.round || 0) + 1;
  const batch = db.batch();
  const oldVotes = await roomRef.collection("votes").get();
  oldVotes.docs.forEach((vote) => batch.delete(vote.ref));
  const now = FieldValue.serverTimestamp();

  members.forEach((member, index) => {
    const privateRef = roomRef.collection("private").doc(member.id);
    batch.set(privateRef, {
      game: "IMPOSTER",
      round,
      role: index === imposterIndex ? "IMPOSTER" : "CREW",
      secretWord: index === imposterIndex ? null : crewWord,
      assignedAt: now
    });
  });

  batch.update(roomRef, {
    status: "IN_PROGRESS",
    gameState: {
      type: "IMPOSTER",
      phase: "DISCUSSION",
      round,
      playerCount: members.length,
      votesSubmitted: 0,
      startedAt: now
    }
  });
  await batch.commit();
  return { round, phase: "DISCUSSION", playerCount: members.length };
});

export const openImposterVoting = onCall(async (request) => {
  const uid = uidFrom(request);
  const roomId = request.data?.roomId;
  if (typeof roomId !== "string" || !roomId) throw new HttpsError("invalid-argument", "A room ID is required.");
  const roomRef = db.collection("rooms").doc(roomId);
  await db.runTransaction(async (tx) => {
    const room = await tx.get(roomRef);
    if (!room.exists) throw new HttpsError("not-found", "Room not found.");
    if (room.get("hostUid") !== uid) throw new HttpsError("permission-denied", "Only the host can open voting.");
    if (room.get("gameState.phase") !== "DISCUSSION") throw new HttpsError("failed-precondition", "Discussion is not active.");
    tx.update(roomRef, { "gameState.phase": "VOTING", "gameState.votesSubmitted": 0, "gameState.votingStartedAt": FieldValue.serverTimestamp() });
  });
  return { phase: "VOTING" };
});

export const submitImposterVote = onCall(async (request) => {
  const uid = uidFrom(request);
  const { roomId, targetUid } = request.data || {};
  if (typeof roomId !== "string" || typeof targetUid !== "string" || !targetUid) {
    throw new HttpsError("invalid-argument", "Room and target player are required.");
  }
  if (targetUid === uid) throw new HttpsError("invalid-argument", "You cannot vote for yourself.");
  const roomRef = db.collection("rooms").doc(roomId);
  const voteRef = roomRef.collection("votes").doc(uid);
  await db.runTransaction(async (tx) => {
    const room = await tx.get(roomRef);
    if (!room.exists || room.get("gameState.phase") !== "VOTING") {
      throw new HttpsError("failed-precondition", "Voting is not open.");
    }
    const members = await tx.get(roomRef.collection("members"));
    if (!members.docs.some((member) => member.id === uid) ||
        !members.docs.some((member) => member.id === targetUid)) {
      throw new HttpsError("permission-denied", "Both players must belong to this room.");
    }
    const existing = await tx.get(voteRef);
    if (existing.exists) throw new HttpsError("already-exists", "You have already voted.");
    tx.create(voteRef, { voterUid: uid, targetUid, createdAt: FieldValue.serverTimestamp() });
    tx.update(roomRef, { "gameState.votesSubmitted": FieldValue.increment(1) });
  });
  return { submitted: true };
});

export const resolveImposterVote = onCall(async (request) => {
  const uid = uidFrom(request);
  const roomId = request.data?.roomId;
  if (typeof roomId !== "string" || !roomId) throw new HttpsError("invalid-argument", "A room ID is required.");
  const roomRef = db.collection("rooms").doc(roomId);
  const result = await db.runTransaction(async (tx) => {
    const room = await tx.get(roomRef);
    if (!room.exists) throw new HttpsError("not-found", "Room not found.");
    if (room.get("hostUid") !== uid) throw new HttpsError("permission-denied", "Only the host can resolve voting.");
    if (room.get("gameState.phase") !== "VOTING") throw new HttpsError("failed-precondition", "Voting is not active.");
    const [members, votes] = await Promise.all([
      tx.get(roomRef.collection("members")), tx.get(roomRef.collection("votes"))
    ]);
    if (votes.size !== members.size) throw new HttpsError("failed-precondition", "Wait until every player has voted.");
    const counts = new Map<string, number>();
    votes.docs.forEach((vote) => {
      const target = vote.get("targetUid") as string;
      counts.set(target, (counts.get(target) || 0) + 1);
    });
    const maxVotes = Math.max(...counts.values());
    const winners = [...counts.entries()].filter((entry) => entry[1] === maxVotes);
    const eliminatedUid = winners.length === 1 ? winners[0][0] : null;
    const privateDocs = await Promise.all(members.docs.map((member) => tx.get(roomRef.collection("private").doc(member.id))));
    const imposter = privateDocs.find((doc) => doc.exists && doc.get("role") === "IMPOSTER");
    const caught = !!eliminatedUid && eliminatedUid === imposter?.id;
    tx.update(roomRef, {
      "gameState.phase": "RESULT",
      "gameState.eliminatedUid": eliminatedUid,
      "gameState.imposterUid": imposter?.id || null,
      "gameState.winner": caught ? "CREW" : "IMPOSTER",
      "gameState.resolvedAt": FieldValue.serverTimestamp()
    });
    return { eliminatedUid, winner: caught ? "CREW" : "IMPOSTER", tied: winners.length > 1 };
  });
  return result;
});
