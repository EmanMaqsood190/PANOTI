# PANOTI — Android project

PANOTI is a campus multiplayer party-game companion. This repository began as a concept/design brief; the Android Studio project is now being added in incremental milestones.

## Current milestone
- Native Android app (Java + XML-built views)
- Dark Neon Arcade design foundation and Home / Game Hub
- Firebase Authentication email/password sign-up and sign-in screen
- Firestore player profile creation at `users/{uid}`
- Signed-in Home screen with profile initial and sign-out action
- Owner-only player profiles and authenticated Firestore room/lobby rules
- Transactional room creation with six-character join codes
- Room-code joining and live Firestore player lobby
- Host-controlled room start and member leave/host close flow
- Imposter game screen with private server-assigned roles, discussion, voting and results (requires deployed Cloud Functions)
- Game cards for Imposter, Hide & Seek, Barf Pani and Mafia

## Open in Android Studio
1. Open the `PANOTI` folder.
2. Allow Gradle sync to complete (Android Studio may download Gradle and Android SDK components).
3. Select an emulator or Android device and press Run.

Requirements: Android Studio with JDK 17, Android SDK 35, and internet access for the first Gradle sync.

## Firebase setup

Follow [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md) to create and connect your own Firebase project. The repository intentionally does not contain `google-services.json` or any account credentials.

## Important implementation status
Firebase Authentication and the first Firestore profile workflow are implemented in source. They require your own local `app/google-services.json`, Email/Password sign-in enabled in Firebase Console, published rules from `firestore.rules`, and a successful Android Studio Gradle sync. Room creation, room-code joining, and live lobby membership are implemented in source. Full game engines, friend requests, production chat moderation/rules, location/geofencing, QR tagging, Mafia narration, and Nearby Connections are still planned; game cards remain placeholders. The project has not yet been verified with a successful local Android build or device test. The project has not yet been verified with a successful local Android build or device test.

## Design direction
Midnight charcoal surfaces, electric-lime primary actions, purple/cyan game accents, expressive condensed headings, generous spacing, and accessible body text.

## Original concept
The original feature specification and mockups are preserved in `docs/` and in the project history.
