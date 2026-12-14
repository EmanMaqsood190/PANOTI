# PANOTI development status

Last updated: 14 December 2026

## Implemented in source

### App foundation
- Native Android app using Java and programmatic Android views.
- Dark Neon Arcade visual system: midnight charcoal, electric lime, restrained purple/cyan accents, condensed display typography and solid-color surfaces.
- Home game hub and Play / Friends / Scores / Profile navigation.
- Profile display and sign-out.
- Email/password Firebase Authentication.
- Firestore user profile creation.
- Room creation, six-character invite codes, joining, live lobby membership, host start and leave/close flow.

### Playable game flows in this milestone
- **Imposter:** host-moderated round; the host is not a player. Three additional players are required. The host assigns private roles, opens discussion/voting and resolves votes. Each player can read only their own role; the host can inspect roles and votes to moderate the round.
- **Barf Pani:** live player list with host-controlled freeze/unfreeze state updates. The current milestone is a manual moderator control; QR tagging and automatic nearby interactions are not implemented yet.

## Firebase cost constraint

The current architecture intentionally uses Firebase Authentication and Cloud Firestore on the Spark plan. It does not require Cloud Functions, Cloud Storage, paid map services or a billing account. The host-moderator approach is a deliberate compromise for game authority: the host is trusted and is not a participant in Imposter or Barf Pani.

Firestore rules are in `firestore.rules`. Publish the current repository version in Firebase Console > Firestore Database > Rules. Never replace it with public test rules.

## Not implemented yet

- Hide & Seek GPS zones, campus calibration, location privacy and QR catch flow.
- Barf Pani QR scanning and automatic tag/unfreeze mechanics.
- Mafia roles, night/day phases and voting.
- Friends, friend requests and leaderboard scoring.
- Room chat, moderation, mute/report and host kick controls.
- Nearby Connections offline radio.
- Push notifications, onboarding polish and release signing.
- Automated Firestore Rules tests and device-level multiplayer testing.

## Build and test status

GitHub Actions assembles a debug APK using a temporary placeholder Firebase configuration. This verifies compilation only; it does not connect to the owner's Firebase project or prove runtime behavior. A GitHub Actions debug APK build completed successfully for source commit `ff00a98` and uploaded the `panoti-debug-apk` artifact. This verifies compilation, not runtime Firebase behavior. Real testing still requires the owner's local `app/google-services.json`, the current published Firestore rules and at least two or more Android devices/accounts as required by each game.

## UI references reviewed

- [MD3Showcase (Java/XML)](https://github.com/Willykez/MD3Showcase) — native Android component patterns.
- [Material 3 Expressive Catalog](https://github.com/meticha/material-3-expressive-catalog) — component hierarchy and expressive interaction patterns.
- [Android Compose Samples](https://github.com/android/compose-samples) — layout, navigation, motion and custom design-system references.

These repositories are design references, not copied app templates. PANOTI remains Java-based and uses its own solid-color Neon Arcade visual identity.
