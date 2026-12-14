# PANOTI — Android project

PANOTI is a campus multiplayer party-game companion. This repository began as a concept/design brief; the Android Studio project is now being added in incremental milestones.

## Current milestone
- Native Android app (Java + native Android views)
- Dark Neon Arcade design foundation and Home / Game Hub
- Firebase Authentication email/password sign-up and sign-in screen (Spark no-billing plan)
- Firestore player profile creation at `users/{uid}`
- Signed-in Home screen, Play/Friends/Scores/Profile navigation, public player cards and sign-out
- Username-based friend requests, acceptance and XP leaderboard
- Room-only live chat with host pre-game and in-game mute/removal controls, message reporting, host report review and host-only moderation audit history
- Owner-only player profiles and authenticated Firestore room/lobby rules
- Transactional room creation with six-character join codes
- Room-code joining and live Firestore player lobby
- Host-controlled room start and member leave/host close flow
- Imposter roles, discussion, voting and results (host moderator is not a player)
- Barf Pani QR tags, host scanning, freeze/unfreeze, balanced A/B teams, three-minute rounds, individual and team survivor scoring, and atomic automatic unfreeze
- Hide & Seek two-point GPS calibration, configurable zone radius, ten-minute timer, local out-of-zone warnings and seeker QR tagging
- Mafia private roles, night choices, doctor protection, detective checks, town voting, win conditions and rematches
- Ludo with a shared four-token race board, captures, safe spaces, home lanes, exact-roll finishes, rematches and once-per-round scoring
- Nearby Connections Offline Radio for peer-to-peer text, short voice notes and foreground live voice without internet
- Game cards for Imposter, Hide & Seek, Barf Pani, Mafia and Ludo

## Install and test on a phone

See [`docs/TESTING_GUIDE.md`](docs/TESTING_GUIDE.md) for the simple APK download/install steps, the Firebase configuration needed for real multiplayer, and a phone-by-phone test checklist. The APK is the file to install; the AAB is only for a later Google Play release.

## Open in Android Studio
1. Open the `PANOTI` folder.
2. Allow Gradle sync to complete (Android Studio may download Gradle and Android SDK components).
3. Select an emulator or Android device and press Run.

Requirements: Android Studio with JDK 17, Android SDK 35, minimum Android 7.0 (API 24), and internet access for the first Gradle sync.

## Development status

See [`docs/DEVELOPMENT_STATUS.md`](docs/DEVELOPMENT_STATUS.md) for what is implemented, what is still planned, the free Firebase architecture, and build/test limitations.

## Firebase setup

GitHub Actions builds a debug APK and an unsigned release AAB; download both from the latest successful Android build in [GitHub Actions](https://github.com/EmanMaqsood190/PANOTI/actions). The AAB must be signed with the owner's private keystore before store submission. Follow [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md) to create and connect your own Firebase project. The repository intentionally does not contain `google-services.json` or any account credentials. See [`docs/RELEASE_SIGNING.md`](docs/RELEASE_SIGNING.md) for secure local keystore setup; signing secrets are never stored in Git.

## Important implementation status
Firebase Authentication and the first Firestore profile workflow are implemented in source. The app deliberately does not use Firebase Cloud Functions or other paid backend services. Runtime Firebase access requires your own local `app/google-services.json`, Email/Password sign-in enabled in Firebase Console, published rules from `firestore.rules`, and a successful Android Studio Gradle sync. Room creation, room-code joining, and live lobby membership are implemented in source. Room-chat message reports and host review, plus in-game host mute/removal controls, are implemented; chat cooldown is enforced by Firestore rules at two seconds per member. Mafia win conditions and rematches are implemented. Barf Pani has balanced A/B teams, timed rounds, individual and team survivor scores, and atomic automatic unfreeze. Hide & Seek has two-point campus calibration, configurable radius, a round timer and local out-of-zone warnings. Offline Radio now supports text and short voice-note transfers. Live voice mode, background behavior, push notifications, Ludo, onboarding polish, release signing and store-ready privacy/legal pages remain planned. Six automated Firestore Rules emulator tests pass; expanded rules coverage and multi-device testing remain in progress. Imposter and the first Barf Pani freeze/unfreeze flow are implemented in source. The host is a trusted moderator, not a player, to keep this game on Firebase Spark without paid Cloud Functions. GitHub Actions has successfully assembled debug APKs for recent development milestones. CI uses a temporary placeholder Firebase configuration and verifies compilation only; runtime Firebase integration and real-device multiplayer testing are still pending.

## Privacy and terms

The app includes an in-app beta privacy and safety screen. Draft documents are in [`docs/PRIVACY_POLICY.md`](docs/PRIVACY_POLICY.md) and [`docs/TERMS_OF_USE.md`](docs/TERMS_OF_USE.md). These are not launch-ready legal advice: the operator must add verified contact details, confirm retention/deletion practices and obtain legal review before public distribution.

## Design direction
Midnight charcoal surfaces, electric-lime primary actions, purple/cyan game accents, expressive condensed headings, generous spacing, and accessible body text.

## Original concept
The original feature specification and mockups are preserved in `docs/` and in the project history.
