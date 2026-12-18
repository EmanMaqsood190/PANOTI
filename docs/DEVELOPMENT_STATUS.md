# PANOTI development status

Last updated: 18 December 2026

## Implemented in source

### App foundation and visual direction
- Native Android app using Java and programmatic Android views.
- Dark Neon Arcade visual identity: midnight charcoal, electric lime, restrained purple/cyan accents, condensed display typography and solid-color surfaces.
- Campus Quad portal hub with themed worlds for all five existing games: Noir Detective (Imposter), After Dark (Mafia), Shadow Campus (Hide & Seek), Street Challenge (Barf Pani) and Neon Street Sprint (Ludo). Native portal press animations are used without adding an animation dependency.
- Play / Friends / Scores / Profile navigation, dedicated Offline Radio entry point, offline Game Master entry point, first-run welcome guide, splash screen and in-app beta privacy/safety information screen.
- Firebase email/password authentication, player profile creation, editable display name, sign-out and password-reset email flow.
- Room creation, six-character invite codes, joining, live lobby membership, host start and leave/close flow.
- Room-only live chat with a 500-character message limit.
- Host-only pre-game lobby mute and kick controls, in-game chat mute/removal controls, message reporting, host report review and a host-visible moderation audit history for mute, unmute, kick, report review, Barf Pani freeze/unfreeze and Hide & Seek seeker tags. Muted members cannot send room chat messages. Firestore rules enforce a two-second per-member cooldown and bind each rate-limit update to exactly one message ID.

### Social features
- Search public player cards by PANOTI username.
- Send, view and accept friend requests.
- Campus leaderboard with XP.
- Imposter and Mafia round participation/win XP is written by each signed-in player to their own public profile. This is a casual score system, not a cheat-proof ranking service.

### Game flows
- **Imposter:** host-moderated round; host is not a player. Three additional players are required. Host assigns private roles, opens discussion/voting and resolves votes. Players read only their own role; host can moderate.
- **Barf Pani:** live roster, individual QR tags, host QR scanning to freeze a tagged player, host freeze/unfreeze controls, a three-minute countdown anchored to a resolved Firestore server timestamp, individual survivor scoring (10 points for survivors, 0 for frozen players), and automatic unfreeze at round end.
- **Hide & Seek:** host calibrates opposite edges of the campus play area with two GPS points; the app calculates the centre and radius, with configurable radius presets. A ten-minute countdown anchored to a resolved Firestore server timestamp, local out-of-zone warnings and seeker QR tagging are implemented. Hiders' precise GPS coordinates are not uploaded.
- **Mafia:** host assigns private Mafia / Doctor / Detective / Villager roles, runs night choices, doctor protection, detective checks, day discussion, town voting and player elimination. Host-side win-condition checks end the match when Mafia is eliminated or reaches parity with the living town; rematches reset roles and elimination flags. Night actions and votes are checked against the living roster, stale targets are ignored, and tied Mafia night choices do not eliminate anyone.
- **Ludo:** a four-token race game for two to four players plus a host moderator. The shared Firestore game state tracks turns, dice, four tokens per player, captures, safe spaces, a visible five-cell home lane per colour, exact-roll finishes, wins and rematches. Each rematch gets a new round ID so each player can claim the match score once per round. A six is required to leave base; sixes and captures grant another roll. The host operates all dice and token controls, while every room member receives the shared board state. The winner earns 25 campus points and each other player earns 5, with a round-specific award document preventing duplicate claims while allowing rematches to earn again. This is host-moderated, not a server-authoritative competitive game. The host can launch the camera fitness challenge for the active player: five squats award one Turbo Roll (best of two dice) and five push-ups award one Shield that prevents one token capture. Power-ups are stored in shared gameState and consumed by the host-controlled game flow.
- **Offline Radio:** nearby-device advertising/discovery, confirmation-code pairing, peer-to-peer text messages, short AAC voice-note recording/playback and a live microphone audio mode over Google Nearby Connections.
- **Offline Game Master:** a fully local 30-question trivia quiz with scoring and deterministic, world-specific hint, roast, trivia and rule replies. It can explain Imposter, Mafia, Hide & Seek, Barf Pani, Ludo, Grid Battle and the fitness power-ups. Room chat and Nearby Radio `@AI` can use the local language model when installed; otherwise they use the built-in curated offline response library.
- **On-device generative AI:** integrated Google's LiteRT-LM runtime with the Apache-2.0 Qwen3-0.6B model. The app offers a one-time in-app download (about 586 MB) to private app storage, checks the downloaded model's SHA-256 before installation, and runs inference on-device using the CPU backend. No prompt is sent to an AI server, no API key is required, and the model remains available offline after download. The first download requires internet. A memory guard checks for at least 4 GB total RAM and 1.6 GB currently available before loading; phones below that threshold retain the deterministic offline host.
- **Grid Battle / 8-Bit Glitch Arena:** a standalone offline 3×3 Tic-Tac-Toe game. It supports pass-and-play for two people on one phone and a local CPU opponent using minimax move selection. It does not require sign-in, a room or internet. This is separate from the Firebase multiplayer room games.
- **Offline Radio:** nearby-device advertising/discovery, confirmation-code pairing, peer-to-peer text messages, short AAC voice-note recording/playback and a live microphone audio mode over Google Nearby Connections. Text and voice payloads are transferred device-to-device, not through Firestore. Messages containing `@AI` trigger the local Game Master response, which is also sent to connected peers. Live audio is sent as small PCM frames only to paired peers while the radio screen is open; it uses Android voice-communication audio processing when available.

## No-billing architecture

The app uses Firebase Authentication and Cloud Firestore on the Spark plan. It does not deploy Firebase Cloud Functions, Cloud Storage, paid map APIs or a billing account. Nearby Connections and Google Code Scanner are Google Play services libraries; they do not require Firebase billing. Device-to-device discovery requires Google Play services and nearby-device permissions.

The host-moderator model is a deliberate Spark-plan compromise. The host is trusted and does not participate as a player in Imposter, Mafia, Barf Pani or Ludo. This is suitable for casual campus play, not a tamper-proof competitive game server.

## Remaining work
- The existing five room-based multiplayer games and Firebase room lifecycle still require internet. Offline Radio provides local device-to-device messaging, while Grid Battle provides local offline gameplay. A single Nearby-connected game-room protocol that synchronizes the existing multiplayer games is not implemented; this remains optional if local same-device games satisfy the demo scope.
- Validate the Qwen3-0.6B download, checksum, initialization, memory use, answer quality and repeat conversations on actual Android phones. The app uses a conservative CPU backend for broad device compatibility; model speed and memory pressure vary by device.
- Validate camera pose counts, Turbo Roll/Shield consumption, Nearby discovery, audio and every game on at least two physical Android devices.

- A concurrent-send Firestore test now verifies that only one simultaneous room-chat message can pass the two-second cooldown. Broader moderation-abuse and adversarial multi-client testing remain.
- Adversarial multi-client race testing and server-authoritative Mafia resolution remain; host-side validation currently ignores eliminated players and stale targets.
- Barf Pani assigns balanced A/B teams and stores individual survival points and team totals in shared room state. Any active room member can now finalize the round after the server-timestamp-based three-minute deadline; each player clears their own frozen flag after completion. Firestore Rules prevent early finalization, including by the host, and block freeze actions after the deadline.
- Hide & Seek can be closed by any room member after the Firestore server-timestamp-based ten-minute deadline. Barf Pani can be finalized by any active member after its three-minute deadline, and each player unfreezes their own status. These client-triggered finishes still require at least one active device; there is no background server scheduler on the Spark plan. Real-device GPS accuracy testing remains.
- Live Offline Radio audio quality, echo behavior, packet-loss recovery and device compatibility testing. Live voice currently requires the radio screen to remain open; background operation is not implemented.
- Ludo's host-moderated game is implemented and wired into the home hub, room game picker, room capacity/start checks and lobby routing. The board shows coloured home lanes and base token counts, host actions are guarded against rapid duplicate taps, and score awards are unique per match/rematch. Real multiplayer device validation and gameplay balancing remain. Firebase Cloud Messaging client plumbing is now present: the app requests Android 13+ notification permission, registers the device token on the signed-in user's own profile document, and can display incoming FCM messages. Automatic room-event delivery is not yet implemented because the Spark-only client architecture has no trusted message sender; a trusted backend or manual Firebase Console sending is still required. Foreground live voice has now been added to Offline Radio; background radio remains unimplemented. The first-run onboarding guide and in-app privacy/safety screen are present. An in-app account-deletion and associated data-cleanup flow is not implemented yet and must be addressed before public store release. The current targetSdk is 35; upgrade to API 36 with a compatible Android Gradle Plugin and complete compatibility testing before Play Store submission. Beta privacy and terms drafts still require verified operator contact details and legal review before store release. Gradle now supports owner-local keystore.properties or environment-based signing; the file is Git-ignored and no signing credentials are included. A signed release bundle still requires the owner's own keystore.
- Expand automated Firestore Rules tests to cover remaining game/social flows, and complete multi-device testing. Nineteen Firestore Rules emulator tests pass, covering private roles, sequential and concurrent chat cooldowns, moderation audit permissions (including seeker-only tags), Ludo scoring/rematches, friend requests, room joins, host-independent Hide & Seek expiry, host-independent Barf Pani completion/self-unfreeze, and owner-only profile editing.

## Firebase rules and setup

- Rules source: `firestore.rules`.
- Owner setup: `docs/FIREBASE_SETUP.md`.
- The latest rules include public player cards, friend requests, room chat, Mafia night actions, QR tagging and private roles. Publish the current repository file in Firebase Console > Firestore Database > Rules. Never replace it with public test rules.
- `app/google-services.json` is local configuration and remains ignored by Git.

## Build and test status

PANOTI is now `1.0.0` / versionCode `10`, including Campus Quad worlds, offline Grid Battle, Nearby Radio messaging, world-aware Game Master replies and optional on-device Qwen3-0.6B generative AI through LiteRT-LM. The model is downloaded separately on first use and is not bundled in the APK or AAB. The 0.6.0 Android source successfully assembled both the debug APK and unsigned release AAB at workflow #249. The latest 0.7.0 Android build successfully assembled the debug APK and unsigned AAB at workflow #283: [open the successful build](https://github.com/EmanMaqsood190/PANOTI/actions/runs/49320528256). The CampusVerse candidate's workflow #310 passed debug compilation, lint and unsigned AAB generation for commit `319c3b6`. Grid Battle, the model manager, LiteRT-LM integration and AI chat wiring require a successful current CI run and physical-device testing before release. Android Lint also completes without errors; the remaining 86 warnings are 85 hard-coded UI text/localization notices and the current targetSdk 35 notice. The APK is installable; the AAB is unsigned. The AAB remains unsigned because no owner keystore is stored in GitHub. Nineteen Firestore Rules emulator tests pass, including host-independent Hide & Seek and Barf Pani completion, deadline enforcement, player-only frozen-status cleanup, concurrent chat cooldown enforcement, and owner-only profile editing. CI uses a temporary placeholder Firebase configuration: a successful build verifies compilation only, not connection to the owner's Firebase project or runtime multiplayer behavior.

Real testing still requires the owner's local `app/google-services.json`, current published Firestore rules, Google Play services on supported devices, location/nearby permissions, and multiple Android devices/accounts. No end-to-end device test is claimed yet.

## UI references reviewed

- [MD3Showcase (Java/XML)](https://github.com/Willykez/MD3Showcase) — native Android component patterns.
- [Material 3 Expressive Catalog](https://github.com/meticha/material-3-expressive-catalog) — component hierarchy and expressive interaction patterns.
- [Android Compose Samples](https://github.com/android/compose-samples) — layout, navigation, motion and custom design-system references.

These repositories are design references, not copied app templates. PANOTI remains Java-based and uses its own solid-color Neon Arcade visual identity.
