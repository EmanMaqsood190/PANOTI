# PANOTI — Android project

PANOTI is a campus multiplayer party-game companion. This repository began as a concept/design brief; the Android Studio project is now being added in incremental milestones.

## Current milestone
- Native Android app scaffold (Java + Android resources)
- Dark Neon Arcade design tokens
- First interactive Home / Game Hub screen
- Game cards for Imposter, Hide & Seek, Barf Pani and Mafia
- Bottom navigation visual foundation

## Open in Android Studio
1. Open the `PANOTI` folder.
2. Allow Gradle sync to complete (Android Studio may download Gradle and Android SDK components).
3. Select an emulator or Android device and press Run.

Requirements: Android Studio with JDK 17, Android SDK 35, and internet access for the first Gradle sync.

## Firebase setup

Follow [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md) to create and connect your own Firebase project. The repository intentionally does not contain `google-services.json` or any account credentials.

## Important implementation status
The current home screen is a UI foundation. Authentication, Firebase, real multiplayer rooms, location/geofencing, QR tagging, Mafia narration, and Nearby Connections are not yet wired. Buttons currently provide honest placeholder feedback rather than pretending those services work.

## Design direction
Midnight charcoal surfaces, electric-lime primary actions, purple/cyan game accents, expressive condensed headings, generous spacing, and accessible body text.

## Original concept
The original feature specification and mockups are preserved in `docs/` and in the project history.
