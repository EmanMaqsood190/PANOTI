# PANOTI — CampusVerse phone-testing guide

This guide covers the current Campus Quad hub, existing multiplayer games, offline Grid Battle, camera fitness power-ups, Offline Game Master and Nearby Offline Radio. Start with test accounts and controlled conditions.

## APK or AAB?

- **APK = installable Android app.** Download the file ending in `.apk` and install it directly on an Android phone. This is the file to use for testing with friends.
- **AAB = Google Play upload package.** It is not the file to tap-install. It is for a later Play Store release.

## 1. Download the test APK

1. Open the [successful CampusVerse candidate build #302](https://github.com/EmanMaqsood190/PANOTI/actions/runs/49828139688), or a newer green Android build in [GitHub Actions](https://github.com/EmanMaqsood190/PANOTI/actions).
2. Open the green **Android build** run.
3. Scroll to **Artifacts** and download `panoti-debug-apk`.
4. Extract the downloaded ZIP. Inside it is `app-debug.apk`.
5. Transfer `app-debug.apk` to your Android phone and tap it to install. Android may ask you to allow installation from that source.

The workflow also uploads `panoti-release-unsigned-aab`. Ignore that file for phone testing. Artifacts expire according to the retention date shown in the workflow.

## 2. Important Firebase limitation

The GitHub test build creates a temporary placeholder Firebase configuration so Gradle can compile. It is **not connected to your PANOTI Firebase project**, so sign-up, sign-in, rooms, friends and cloud multiplayer will not work against your real data in that APK. Do not use this APK as a real multiplayer test build.

Before a real Firebase test build:
1. Create your Firebase project and register Android package `com.panoti.app`.
2. Enable Email/Password Authentication.
3. Create Cloud Firestore.
4. Download your project's `google-services.json`.
5. Put it in the local project at `app/google-services.json`. Do not commit this file or share its contents publicly.
6. Publish the repository's complete `firestore.rules` in Firebase Console > Firestore Database > Rules.
7. Build a debug APK locally from the project root:
   - Windows: `gradlew.bat assembleDebug`
   - macOS/Linux: `./gradlew assembleDebug`
8. The real-config APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

The Firebase setup checklist is in [FIREBASE_SETUP.md](FIREBASE_SETUP.md).

## 3. Multiplayer test plan

Use at least two Android phones and separate Firebase accounts. For each game, use one host account and join with player accounts.

- **Account:** sign up, sign out, sign in, request a password-reset email from the sign-in screen, then confirm the profile loads and edit the display name to verify it updates on the public player card.
- **Rooms:** create a room, copy the six-character code, join from another phone, confirm the lobby updates, start the game.
- **Imposter:** confirm each player sees only their own role, host can moderate, players vote, result appears.
- **Barf Pani:** start a round, confirm A/B teams are assigned, scan a player's QR tag, freeze/free players, wait for the three-minute timer, confirm any active member's phone can finish the round if the host disconnects, verify individual/team scores and that each player's frozen flag clears.
- **Hide & Seek:** grant location permission, calibrate the play area on the host, start a round, confirm the zone and timer appear, test a seeker QR tag on another device, then let the ten-minute timer expire with the host phone offline and confirm a room member can close the round.
- **Mafia:** confirm private roles, night actions, doctor protection, detective result, town vote, elimination and rematch.
- **Ludo:** create a room with two to four players plus the host. The host should roll, move tokens, leave base on six, capture an opponent on a non-safe space, use safe spaces, move through the coloured home lane, finish with an exact roll, win with all four tokens home and start a rematch. Confirm each player receives one score award per round and can receive another after a rematch. All devices should show the same turn, dice and token positions.
- **Fitness power-ups:** in a Ludo room, the host opens Earn Power-Up for the active player. Grant camera permission, test five squats for Turbo Roll, then test five push-ups for Shield. Confirm the power-up is visible in the shared game state and is consumed once. Try poor lighting, partial body framing, denied camera permission and leaving the challenge before completion. Rep counting is a beta feature; verify form and false positives on physical devices before relying on it.
- **Grid Battle:** open 8-Bit Glitch Arena from Campus Quad with Wi-Fi and mobile data disabled. Test two-player pass-and-play, all eight winning lines, draw detection, new-round reset and solo CPU mode. Confirm the CPU blocks immediate wins and takes a winning move when available.
- **Offline Game Master (no model):** open the Game Master from Campus Quad with Wi-Fi and mobile data disabled. Answer all 30 trivia questions, check score and correct-answer feedback, then test hint, roast, trivia and rule prompts. Confirm the built-in response library remains usable without sign-in, model download or network access.
- **On-device generative AI:** while online, open the Game Master and tap **DOWNLOAD OFFLINE AI MODEL**. Confirm the size warning, keep the app open, watch download progress, and confirm installation succeeds only after the SHA-256 check. Ask open-ended questions about each game world. Force-close and reopen the app, turn on airplane mode, then ask follow-up questions to confirm the model loads from app-private storage and generates answers without network access. Test on a phone with at least 4 GB RAM and 1.6 GB available memory; also test a lower-memory phone to confirm the built-in fallback is offered instead of crashing. Verify `@AI` in Nearby Radio sends the generated reply to the connected peer and `@AI` in Firebase room chat shows a local device reply when the model is installed.
- **Offline Radio:** on two nearby phones, grant nearby-device and microphone permissions, pair with the confirmation code, send text, send `@AI explain Ludo` and confirm the Game Master reply appears on both phones, then send a short voice note and start live voice on both phones. Check two-way audio, echo, disconnect/reconnect and stop the microphone. Live audio must stop and release audio resources when the radio screen is left.
- **Moderation history:** as host, mute, unmute and remove a player, review a report, and check that the host-only history lists the actions. Confirm the winner receives 25 campus points and each other player receives 5, with no duplicate award after reopening the same round, and a fresh award after a rematch. Keep all players in the game until the host confirms the score receipts have synced.
- **Chat/moderation:** send messages, confirm the two-second cooldown, report a message, review it as host, mute a player and confirm they cannot send. Check that host moderation history records lobby/chat mute/unmute, kick, report review, Barf Pani freeze/unfreeze and Hide & Seek seeker tags.
- **Offline Radio:** on two nearby phones, grant nearby-device and microphone permissions, pair with the confirmation code, send text, send `@AI explain Ludo` and confirm both devices receive the local host's reply, then send a short voice note and start live voice on both devices and check two-way audio, echo, disconnect/reconnect and stopping the microphone.

## 4. Current limitations

- Grid Battle and the built-in Game Master are standalone local features. The optional Qwen3-0.6B model requires a one-time internet download of about 586 MB; after installation, inference runs fully on-device and offline. Offline Radio messaging requires two nearby Android devices and Google Play services. The existing five room-based multiplayer games still require Firebase and internet.
- The GitHub APK is a compile/test artifact until it is built with your real Firebase configuration.
- Imposter, Mafia and Ludo use a trusted host moderator because the project avoids paid Firebase Cloud Functions. Hide & Seek and Barf Pani can be finalized by any active room member after their shared timer expires, but no background server scheduler runs if every device is offline.
- Hide & Seek location checks run on each device; GPS accuracy and real-world campus conditions need physical testing.
- Offline Radio voice notes and foreground live voice are implemented. Live voice requires the radio screen to remain open; background radio is not implemented. Audio quality and device compatibility still need physical testing.
- Ludo is implemented in a host-moderated first milestone with fitness Turbo Roll and Shield power-ups; it still requires real-device gameplay testing. Camera pose counting is opt-in and must be validated on physical devices. Automatic room-event push notifications are not included: FCM client registration and receipt are implemented, but a trusted sender is still needed for automatic room events.
- In-app account deletion/data cleanup is not implemented yet and is a public-release blocker. Privacy/terms drafts need verified operator contact details and legal review.
- A Play Store release requires a private release keystore and signed AAB. Follow [RELEASE_SIGNING.md](RELEASE_SIGNING.md).

Do not use real personal or sensitive information in early testing. Use test accounts and a controlled play area.
