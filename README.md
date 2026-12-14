# PANOTI — Android project

PANOTI is a campus multiplayer party-game companion. This repository began as a concept/design brief; the Android Studio project is now being added in incremental milestones.

## Current milestone
- Native Android app (Java + native Android views)
- Dark Neon Arcade design foundation and Home / Game Hub
- Firebase Authentication email/password sign-up and sign-in screen (Spark no-billing plan)
- Firestore player profile creation at `users/{uid}`
- Signed-in Home screen, working Play/Friends/Scores/Profile navigation, profile details and sign-out action
- Owner-only player profiles and authenticated Firestore room/lobby rules
- Transactional room creation with six-character join codes
- Room-code joining and live Firestore player lobby
- Host-controlled room start and member leave/host close flow
- Imposter game screen with moderator-assigned private roles, discussion, voting and results (Firebase Spark-compatible; host is a non-playing moderator)
- Barf Pani live match screen with host-controlled freeze/unfreeze states and player status updates
- Game cards for Imposter, Hide & Seek, Barf Pani and Mafia

## Open in Android Studio
1. Open the `PANOTI` folder.
2. Allow Gradle sync to complete (Android Studio may download Gradle and Android SDK components).
3. Select an emulator or Android device and press Run.

Requirements: Android Studio with JDK 17, Android SDK 35, minimum Android 7.0 (API 24), and internet access for the first Gradle sync.

## Development status

See [`docs/DEVELOPMENT_STATUS.md`](docs/DEVELOPMENT_STATUS.md) for what is implemented, what is still planned, the free Firebase architecture, and build/test limitations.

## Firebase setup

Follow [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md) to create and connect your own Firebase project. The repository intentionally does not contain `google-services.json` or any account credentials.

## Important implementation status
Firebase Authentication and the first Firestore profile workflow are implemented in source. The app deliberately does not use Firebase Cloud Functions or other paid backend services. Runtime Firebase access requires your own local `app/google-services.json`, Email/Password sign-in enabled in Firebase Console, published rules from `firestore.rules`, and a successful Android Studio Gradle sync. Room creation, room-code joining, and live lobby membership are implemented in source. Full moderation, advanced Mafia endgame logic, Hide & Seek two-point campus calibration and timers, richer Barf Pani scoring, Offline Radio voice mode, push notifications, release signing and multi-device testing remain in progress. Imposter and the first Barf Pani freeze/unfreeze flow are implemented in source. The host is a trusted moderator, not a player, to keep this game on Firebase Spark without paid Cloud Functions. GitHub Actions has successfully assembled debug APKs for recent development milestones. CI uses a temporary placeholder Firebase configuration and verifies compilation only; runtime Firebase integration and real-device multiplayer testing are still pending.

## Design direction
Midnight charcoal surfaces, electric-lime primary actions, purple/cyan game accents, expressive condensed headings, generous spacing, and accessible body text.

## Original concept
The original feature specification and mockups are preserved in `docs/` and in the project history.
