# PANOTI — Android project

PANOTI is a campus multiplayer party-game companion built as a native Android app in Java and Android views.

## Current app

- **Package:** `com.panoti.app`
- **Version:** 0.7.0 (versionCode 7)
- **Design:** Dark Neon Arcade — midnight charcoal, electric lime, purple and cyan accents.
- **Android:** minimum API 24, compile/target SDK 35, Java 17.
- **Backend:** Firebase Authentication + Cloud Firestore on the Spark plan; no Cloud Functions or billing-dependent backend.
- **Radio:** Google Nearby Connections for local device-to-device messaging and foreground live voice.

## Implemented features

- Email/password registration, sign-in, password reset and player profiles.
- Room creation, six-character invite codes, joining, live lobby and room chat.
- Friends, friend requests and campus XP leaderboard.
- Imposter, Barf Pani, Hide & Seek, Mafia and Ludo game flows, presented through the Campus Quad portal hub and themed worlds.
- CameraX + ML Kit squat/push-up rep detection with Ludo Turbo Roll and Shield power-ups (host-moderated; physical-device validation pending).
- Offline Game Master with 30 local trivia questions, scoring, hints, rule explanations and playful fallback replies; room chat also supports device-local `@AI` replies. No network or model download is required for these responses.
- Host moderation, message reporting and moderation history.
- Offline Radio text, short voice notes and foreground live voice.
- First-run guide and in-app beta privacy/safety information.

Ludo is implemented as a shared, host-moderated game for two to four players plus a host moderator. It includes token movement, captures, safe spaces, home lanes, exact-roll finishes, scoring, rematches and fitness power-ups. The host currently completes the fitness challenge for the active player. It still needs real multi-device gameplay validation.

## Open and run in Android Studio

1. Download the repository ZIP from GitHub or clone this repository.
2. Extract it and open the **PANOTI** project folder in Android Studio.
3. Put your own Firebase configuration at **`app/google-services.json`**. Do not put it in the project root and do not commit it to Git.
4. In Firebase Console, enable Email/Password Authentication, create Cloud Firestore, and publish the complete rules from `firestore.rules`.
5. Sync Gradle, then run the app on a device or emulator with Google Play services.

Requirements: Android Studio with JDK 17 and Android SDK 35. The first Gradle sync needs internet access.

## Firebase configuration and testing

Read:
- [Firebase setup](docs/FIREBASE_SETUP.md)
- [Phone testing guide](docs/TESTING_GUIDE.md)
- [Development status and known limitations](docs/DEVELOPMENT_STATUS.md)
- [Release signing](docs/RELEASE_SIGNING.md)

Your `google-services.json` is intentionally excluded from Git. The GitHub Actions build uses a placeholder Firebase file for compilation, so its APK is not connected to your Firebase project. To test real sign-in and multiplayer, build locally after placing your own JSON file in `app/`.

For phone installation, use the **debug APK**. An **AAB** is a Google Play upload package, not a file to install directly. GitHub Actions uploads a debug APK and an unsigned release AAB; the AAB needs your private release keystore before Play Store submission.

## Known limitations before public release

- Real multi-device testing is still required for all games, especially Ludo, GPS behavior and Offline Radio audio.
- Ludo and several games use a trusted host-moderator model. This is suitable for casual campus play, not a tamper-proof competitive server.
- Automatic room-event push notifications need a trusted sender/backend. The current client can register and receive FCM messages, but it does not securely send room-event notifications.
- Live Offline Radio voice requires the radio screen to remain open; background radio is not implemented.
- In-app account deletion and complete associated data cleanup are not implemented.
- Privacy/terms drafts need verified operator contact details and legal review.
- Target SDK 36 migration and compatibility testing are still required before Play Store submission.
- A signed release AAB requires the owner's private keystore. Never commit keystore files or passwords.

See `docs/DEVELOPMENT_STATUS.md` for the detailed implementation and test status. Do not treat a successful CI compile as proof of Firebase runtime or physical-device behavior.
