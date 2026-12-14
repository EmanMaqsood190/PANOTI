# PANOTI development status

Last updated: 14 December 2026

## Implemented in source

### App foundation and visual direction
- Native Android app using Java and programmatic Android views.
- Dark Neon Arcade visual identity: midnight charcoal, electric lime, restrained purple/cyan accents, condensed display typography and solid-color surfaces.
- Home game hub, Play / Friends / Scores / Profile navigation and dedicated Offline Radio entry point.
- Firebase email/password authentication, player profile creation and sign-out.
- Room creation, six-character invite codes, joining, live lobby membership, host start and leave/close flow.
- Room-only live chat with a 500-character message limit.
- Host-only pre-game lobby mute and kick controls; muted members cannot send room chat messages.

### Social features
- Search public player cards by PANOTI username.
- Send, view and accept friend requests.
- Campus leaderboard with XP.
- Imposter and Mafia round participation/win XP is written by each signed-in player to their own public profile. This is a casual score system, not a cheat-proof ranking service.

### Game flows
- **Imposter:** host-moderated round; host is not a player. Three additional players are required. Host assigns private roles, opens discussion/voting and resolves votes. Players read only their own role; host can moderate.
- **Barf Pani:** live roster, individual QR tags, host QR scanning to freeze a tagged player, and host freeze/unfreeze controls.
- **Hide & Seek:** host calibrates a campus-zone centre using the device's location, starts a round with a randomly selected seeker, players check their own distance to the zone locally, and the seeker can scan a hider's QR tag. Hiders' precise GPS coordinates are not uploaded.
- **Mafia:** host assigns private Mafia / Doctor / Detective / Villager roles, runs night choices, doctor protection, detective checks, day discussion, town voting and player elimination.
- **Offline Radio:** nearby-device advertising/discovery, confirmation-code pairing and text messages over Google Nearby Connections. Radio messages are peer-to-peer and are not sent through Firestore.

## No-billing architecture

The app uses Firebase Authentication and Cloud Firestore on the Spark plan. It does not deploy Firebase Cloud Functions, Cloud Storage, paid map APIs or a billing account. Nearby Connections and Google Code Scanner are Google Play services libraries; they do not require Firebase billing. Device-to-device discovery requires Google Play services and nearby-device permissions.

The host-moderator model is a deliberate Spark-plan compromise. The host is trusted and does not participate as a player in Imposter, Mafia or Barf Pani. This is suitable for casual campus play, not a tamper-proof competitive game server.

## Remaining work

- Full moderation: report flow, in-game mute controls, anti-spam/rate limits and an in-game host moderation panel. Pre-game host kick/mute is implemented.
- A richer Mafia endgame / win-condition flow and more robust role action validation.
- Barf Pani round timer, automatic unfreeze / team scoring and game-end logic.
- Hide & Seek two-point campus calibration, configurable zone size, out-of-zone warnings and round timer. Current milestone uses one calibrated centre with a 120 m radius.
- Offline Radio audio/voice mode, background behavior and device compatibility testing. Current milestone is nearby text radio.
- Ludo, push notifications, onboarding polish, release signing and store-ready privacy/legal pages.
- Automated Firestore Rules tests and multi-device testing.

## Firebase rules and setup

- Rules source: `firestore.rules`.
- Owner setup: `docs/FIREBASE_SETUP.md`.
- The latest rules include public player cards, friend requests, room chat, Mafia night actions, QR tagging and private roles. Publish the current repository file in Firebase Console > Firestore Database > Rules. Never replace it with public test rules.
- `app/google-services.json` is local configuration and remains ignored by Git.

## Build and test status

GitHub Actions successfully assembled a debug APK for source commit `b012899` (workflow run 141) and uploaded the `panoti-debug-apk` artifact. Each new source commit triggers a fresh build. CI uses a temporary placeholder Firebase configuration: a successful build verifies compilation only, not connection to the owner's Firebase project or runtime multiplayer behavior. Check the latest workflow run before treating later source changes as build-verified.

Real testing still requires the owner's local `app/google-services.json`, current published Firestore rules, Google Play services on supported devices, location/nearby permissions, and multiple Android devices/accounts. No end-to-end device test is claimed yet.

## UI references reviewed

- [MD3Showcase (Java/XML)](https://github.com/Willykez/MD3Showcase) — native Android component patterns.
- [Material 3 Expressive Catalog](https://github.com/meticha/material-3-expressive-catalog) — component hierarchy and expressive interaction patterns.
- [Android Compose Samples](https://github.com/android/compose-samples) — layout, navigation, motion and custom design-system references.

These repositories are design references, not copied app templates. PANOTI remains Java-based and uses its own solid-color Neon Arcade visual identity.
