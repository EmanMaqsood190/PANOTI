<p align="center">
  <img src="docs/banner.svg" alt="Panoti banner" width="100%">
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-Java-19D68A?style=for-the-badge&labelColor=111111">
  <img alt="Firebase" src="https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFC933?style=for-the-badge&labelColor=111111">
  <img alt="Offline" src="https://img.shields.io/badge/Offline%20Radio-Nearby%20Connections-22D3EE?style=for-the-badge&labelColor=111111">
  <img alt="Status" src="https://img.shields.io/badge/Status-Concept%20%26%20Design-FF5A64?style=for-the-badge&labelColor=111111">
</p>

<h3 align="center">One app for every game you play between classes: hide and seek, Barf Pani, Mafia, Imposter and more, with a built-in referee, team chat and messaging that works with no internet.</h3>

> **Panoti** (pronounced *pa-NO-tee*) is South Asian slang for the jinx: the unlucky one who always gets caught. In every game, somebody is the Panoti. **Don't be the Panoti.**

> **Status:** concept and design document for a Mobile App Development project. The screens below are **design mockups**, not screenshots of a finished app.

---

## 1. The problem

Every campus has the same ritual. It is a free hour, someone says *"let's play hide and seek"*, and then:

- a WhatsApp group of 14 people argues about **who is the seeker**
- nobody agrees where the **boundary** is, so someone hides in another building
- caught players say *"you didn't tag me!"*, and there is **no referee**
- the Mafia game needs a narrator, and **nobody wants to be the narrator**
- inside the library or the basement there is **no signal**, so nobody can talk to their team

These games are a big part of student life. The tools to run them fairly do not exist.

## 2. The idea

**Panoti is the referee, the narrator and the walkie-talkie for campus games.**

| The pain | What Panoti does |
|---|---|
| "Who is it?" arguments | The app picks the seeker or the roles **at random and fairly** |
| Unclear boundaries | The host sets a **play zone** on a map of your campus and the app watches it |
| "You never tagged me!" | Tagging is done by **scanning the other player's QR code** with the camera |
| No narrator for Mafia | **The app is the narrator**, and every role stays private on each phone |
| No signal | **Offline Radio** sends messages phone to phone with no internet |
| Trash talk with no limits | Team channels, taunt packs, mute and report |

### The Panoti title
Every round ends with a title nobody wants, so everybody plays harder:

- **Panoti of the Round:** the first hider caught, or the player the group wrongly voted out as Imposter
- **Panoti of the Day / Week:** shown on the friends leaderboard with a pixel crown of shame
- **Redemption:** win the next round and the title passes on to someone else

## 3. The games

<table>
  <tr>
    <td align="center"><img src="docs/screen-home.svg" width="230"><br><b>Game hub</b><br>pick a game, join by room code</td>
    <td align="center"><img src="docs/screen-hideseek.svg" width="230"><br><b>Hide &amp; Seek</b><br>campus map, play zone, QR tagging</td>
    <td align="center"><img src="docs/screen-barfpani.svg" width="230"><br><b>Barf Pani</b><br>freeze tag with an automatic referee</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screen-imposter.svg" width="230"><br><b>Imposter</b><br>everyone has the word except one</td>
    <td align="center"><img src="docs/screen-mafia.svg" width="230"><br><b>Mafia</b><br>the app narrates the night</td>
    <td align="center"><img src="docs/screen-offline.svg" width="230"><br><b>Offline Radio</b><br>chat with nearby friends, no internet</td>
  </tr>
</table>

### Hide & Seek
1. The host picks a campus map and draws or picks a **play zone**.
2. The app **randomly picks the seekers**, and hiders get a countdown to hide.
3. While hiding, the phone checks that you stay **inside the zone** (a warning first, then out).
4. To catch someone, the seeker **scans that player's QR code**. No more "you didn't touch me!".
5. Seekers have a **private team channel**, and hiders have theirs. Both can send **taunts** to the other side.

### Barf Pani (freeze tag)
A classic South Asian playground game (house rules vary): a tagged runner turns to **ice (barf)** and stays frozen until a teammate touches them and turns them back to **water (pani)**.
The app tracks **who is frozen**, counts the score, and lets teammates **unfreeze** with a QR tap.

### Imposter
Everyone gets a secret word on their phone, except one player who gets nothing. Everybody gives a one-word hint, then the group votes. The imposter has to bluff. Perfect for a table in the cafeteria.

### Mafia
The app deals the roles (Mafia, Doctor, Detective, Villagers) **privately**, runs the night and day phases with timers, and counts the votes. Nobody has to sit out as the narrator.

### Shadow Tag *(optional)*
You are caught when someone steps on your shadow. The app handles teams and scoring.

### Ludo *(future)*
A full board game with dice and four players. It is a big feature, so it is planned after the core games.

## 4. Offline Radio (the "wow" feature)

Campus corners with no signal are exactly where hide and seek happens.

<p align="center"><img src="docs/screen-offline.svg" width="260"></p>

**Offline Radio** lets nearby phones message each other with **no Wi-Fi and no mobile data**, using Google's **Nearby Connections API** (Bluetooth and Wi-Fi Direct).

- Chat with teammates in the same building, basement or ground
- A **radar** shows who is nearby and roughly how far
- It switches to online chat automatically when the internet is back
- **Stretch goal, relay mode:** each phone passes messages on to others, so a message can hop across a group of players like a chain

**Realistic range:** about 10 to 50 meters between phones, depending on walls and the devices. It is not campus-wide on its own. Relay mode is how a larger area could be covered.

## 5. How a round works

```mermaid
stateDiagram-v2
    [*] --> Lobby: host creates room
    Lobby --> Roles: friends join by code or QR
    Roles --> Hiding: app picks seekers at random
    Hiding --> Seeking: countdown ends
    Seeking --> Caught: seeker scans hider's QR
    Caught --> Seeking: more hiders left
    Caught --> Scoreboard: all caught or time up
    Scoreboard --> Lobby: play again
```

## 6. Architecture

```mermaid
flowchart LR
    P[Android app<br/>Java + XML] -->|internet| F[(Firebase<br/>Auth + Firestore)]
    P --> G[GPS<br/>play zone check]
    P --> C[Camera + ML Kit<br/>QR tagging]
    P <-->|no internet needed| N[Nearby phones<br/>Offline Radio]
    F --> R[Rooms, roles, chat,<br/>scores, friends]
```

| Part | Technology |
|---|---|
| App | Android, Java, XML layouts, pixel-block design (Silkscreen font) |
| Accounts, friends, rooms, chat | Firebase Authentication and Cloud Firestore |
| Campus map | A picture of the campus map, calibrated with two GPS points (no paid maps key needed) |
| Play-zone detection | Android location services with a geofence check on the phone |
| QR tagging | CameraX and ML Kit Barcode Scanning |
| Offline Radio | Google Nearby Connections |
| Private roles (Mafia, Imposter) | Per-player Firestore documents protected by security rules |

## 7. Smart design decisions

- **Hiders' locations stay hidden.** The app checks the zone on each phone and only reports "inside" or "outside", so seekers never get a free map of the hiders.
- **Location only while a game is running**, and only shared with the room.
- **Taunt packs:** quick funny messages ("nice try", "I'm behind you...") keep the rage-bait fun and easier to moderate.
- **Mute and report** on every chat, and the host can remove a player.
- **No gender or personal data** is needed to play.
- **Fair randomness:** roles are picked once by the host in a single database write, so nobody can re-roll.

## 8. Roadmap

- [x] Idea, concept and design mockups
- [ ] **Phase 1:** accounts, friends, game rooms with a join code, chat
- [ ] **Phase 2:** Imposter (fastest game to build and the most fun to demo)
- [ ] **Phase 3:** Hide & Seek and Barf Pani (map, zone, QR tagging, team chat)
- [ ] **Phase 4:** Mafia
- [ ] **Phase 5:** Offline Radio
- [ ] **Stretch:** relay mode, Shadow Tag, Ludo, global leaderboards

## 9. Honest limits

- GPS is accurate to about 5 to 15 meters outdoors and is poor indoors, so play zones work best on open ground.
- Offline messaging works phone to phone at tens of meters, not across the whole campus.
- Testing hide and seek and Offline Radio needs **real phones**, not just an emulator.
- With only a few weeks, the plan is **a few games done well**, not six half-finished ones.

## 10. The 3-minute demo

1. Five classmates scan one QR code and join a room.
2. The app picks the seeker **at random** and starts the hiding countdown.
3. Everyone runs. One hider leaves the zone and gets a warning.
4. The seeker finds someone and **scans their QR**: *caught*, and the scoreboard updates.
5. Phones switch to **airplane mode** and the team keeps chatting through **Offline Radio**.
6. The group finishes with a quick round of **Imposter** at the table.

## 11. Background

This builds on the author's earlier Android prototype, **5More** (a reels time-limit app), reusing its login, friends, chat and pixel-block interface, which already work.

---

<p align="center"><b>Built by Eman</b> · Mobile App Development course project</p>
