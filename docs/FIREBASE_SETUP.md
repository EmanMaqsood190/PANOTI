# Firebase setup for PANOTI (owner checklist)

PANOTI uses Firebase Authentication and Cloud Firestore on the Firebase Spark (no-cost) plan. No billing account or Cloud Functions deployment is required for the current app architecture. You must create the Firebase project in your own Google account. Never send passwords, service-account private keys, or Google account credentials in chat.

## 1. Create the Firebase project

1. Open https://console.firebase.google.com/ and choose **Add project**.
2. Name it **PANOTI**. Analytics is optional for this first setup.
3. In Project Overview, choose **Add app > Android**.
4. Use this exact Android package/application ID: `com.panoti.app` (case-sensitive).
5. App nickname: `PANOTI Android`. SHA-1 can be added later if we enable Google Sign-In.
6. Register the app and download `google-services.json`.
7. Put that file at **`app/google-services.json`** in this project. Do not rename it.

## 2. Enable Authentication

1. Firebase Console > Build > Authentication > Get started.
2. Open **Sign-in method**.
3. Enable **Email/Password**.
4. Save. Do not enable anonymous sign-in for the production app.

## 3. Create Cloud Firestore

1. Firebase Console > Build > Firestore Database > Create database.
2. Choose a region close to the expected users. This choice is difficult to change later; pick deliberately.
3. Start in **production mode**, not test mode.
4. The initial app data model will use:
   - `users/{uid}`: the player's private profile (displayName, username, email, photoUrl, createdAt).
   - `rooms/{roomId}`: hostUid, gameType, status, maxPlayers, createdAt and gameState.
   - `roomCodes/{code}`: roomId, createdBy and createdAt.
   - `rooms/{roomId}/members/{uid}`: uid, displayName, role, joinedAt and game status such as isFrozen.
   - `rooms/{roomId}/private/{uid}`: per-player secret game state. Players can read only their own role; the trusted host moderator can assign and inspect roles.
   - `rooms/{roomId}/votes/{uid}`: one vote per player. The voter and host moderator can read it.
   - `rooms/{roomId}/nightActions/{uid}`: private Mafia night choice, readable by its owner and host moderator.
   - `rooms/{roomId}/messages/{messageId}`: room-only chat messages, readable by room members. A muted member cannot send messages.
   - Room membership fields include host-controlled `isMuted` (pre-game only) and game-specific status flags.
   - `publicProfiles/{uid}`: displayName, username and XP score only; never put email or private account data here.
   - `friendRequests/{requestId}`: fromUid, toUid, status and createdAt.
5. Do not store passwords in Firestore. Firebase Authentication handles credentials.

## 4. Android Firebase integration (now in the repository)

The Android project is now wired to the Firebase SDK:
- Google Services Gradle plugin is configured.
- Firebase Authentication and Cloud Firestore dependencies are included. Firebase Cloud Messaging is included for device-token registration and receiving notifications. The app intentionally does not include Firebase Cloud Functions, so the current design stays on the no-billing Spark plan.
- The app requests internet access.
- The launcher opens a PANOTI sign-up/sign-in screen.
- Registration creates an authenticated Firebase account and writes `users/{uid}` to Firestore.
- Sign-in loads the user's profile; if a profile is missing, the app attempts to create it.
- Home **Create Room** and **Join** now open working Firestore room flows.
- Creating a room writes a six-character code, room metadata, and the host membership.
- Joining a room code adds the signed-in player to the room.
- The lobby listens to Firestore and updates the player list live.
- The host can start a room once the selected game has enough players; players can leave, and the host can close the room.
- Imposter rooms require one host moderator plus at least three participating players (four people total).
- Imposter uses a host-moderator model so the game can run without Cloud Functions or a billing account. The host is a moderator, not a player; at least three other players are required. Players can read only their own private role. The moderator can assign and inspect roles and resolve votes.
- Barf Pani has a live player list, per-player QR tags and host QR scanning to freeze a tagged player. Balanced A/B teams are assigned at round start and individual/team survival scores are calculated at round end. It requires one host moderator plus at least two participating players.
- Hide & Seek uses a host-calibrated GPS zone centre and local device-side distance checks. Hiders' precise GPS coordinates are not uploaded. The seeker can scan hider QR tags. Any room member can close the round after the shared ten-minute Firestore timestamp deadline, even if the host disconnects.
- Mafia uses host-assigned private roles (Mafia, Doctor, Detective, Villager), night choices and town voting. It requires a host moderator plus at least five players.
- Room chat, username-based friend requests and the XP leaderboard use Firestore collections protected by the current rules.
- Players submit one vote each through Firestore; the moderator can read the vote collection to tally results. This is a trusted-host design, not a tamper-proof competitive system.
- Tap the circular player avatar on Home to open Profile, then use Sign Out.

Your local `app/google-services.json` is required for Gradle sync and runtime configuration. It is intentionally ignored by Git and must remain on your computer.

In Android Studio:
1. Confirm the file is at `app/google-services.json` (inside the app module, not the project root).
2. Open **Build > Clean Project**, then **File > Sync Project with Gradle Files**.
3. If Android Studio reports that Email/Password is not enabled, go to Firebase Console > Authentication > Sign-in method and enable it.
4. Run the app on a device/emulator with internet access.

## 5. Free-plan gameplay architecture

PANOTI deliberately avoids Firebase Cloud Functions so the app does not require the Blaze plan or a billing account. The Imposter host acts as a moderator and is excluded from the round; at least three other players are required. The moderator assigns private roles and tallies votes. Security Rules allow each player to read only their own role while the moderator can read role documents and votes. This is suitable for a trusted campus host, but it is not a tamper-proof competitive backend.

Barf Pani uses the host-moderator model for QR-based freeze and manual unfreeze actions. Hide & Seek stores only the campus zone centre in the room; each hider's exact GPS position is checked locally. QR tags identify a player and room, not their location. Mafia uses private role documents and host-moderated night resolution.

Offline Radio uses Google Nearby Connections for direct device-to-device text, short voice notes and foreground live voice. Live voice streams small PCM audio frames to paired peers while the radio screen remains open; it is not a background calling service and still requires real-device testing for echo, latency and compatibility. Radio content is separate from Firebase and does not use Firestore or Cloud Functions. The Nearby SDK and Google Code Scanner use Google Play services and device permissions, not a Firebase billing plan.

## 6. Publish the Firestore security rules

The repository includes `firestore.rules`. In Firebase Console:
1. Open **Firestore Database > Rules**.
2. Replace the editor contents with the complete contents of the repository's `firestore.rules` file.
3. Click **Publish**.

These rules allow signed-in users to read a room by its ID and read its member list, while only the host can start or close a room. A player can join by creating their own membership document while the room is waiting. Room-code documents can be fetched by signed-in users but cannot be listed. Private Imposter and Mafia roles are readable by the role owner and host moderator; only the host can assign roles. Votes can be created once by their owner and are readable by the host moderator. Mafia night actions are readable by the player who made them and the host. Barf Pani freeze state is host-controlled; Hide & Seek caught status can be updated by the hider or the active seeker. Room messages are readable by room members and each sender can create their own message; Firestore rules enforce a two-second per-member cooldown through a paired server timestamp and message ID; a host can mute a member while the room is waiting. The host can remove a member from the lobby. Public player cards contain only a display name, username and score. Friend requests are readable by their sender and recipient; only the recipient can accept. Do not loosen the rules to public access.

## 7. Verify the connection

1. Run the app on an emulator/device with Google Play services.
2. In Authentication > Users, confirm that a test account appears after sign-up is implemented.
3. In Firestore > Data, confirm that the profile document appears after profile creation is implemented.
4. Test with two separate accounts before relying on rooms or friend requests.

## 8. Security rules — do not use open test rules

The rules must be designed around authenticated users, room membership, and private per-player game state. Do not publish rules such as `allow read, write: if true`. Do not rely on hiding UI elements as security.

The current rules enforce owner-only private profile access, signed-in public player cards, recipient-approved friend requests, room host controls, player-owned membership, owner-and-moderator access to private game roles, one-time player vote creation, private Mafia night actions, member-only room chat and game-specific tag/freeze updates. The host-moderator design requires trust in the host and is not tamper-proof. Rules should be tested in the Firebase Emulator Suite before a public release.

## 9. What I need from you

When you finish the Firebase Console steps, tell me only:
- Firebase project created: yes/no
- Android app registered with package `com.panoti.app`: yes/no
- `google-services.json` placed inside `app/`: yes/no
- Email/Password Authentication enabled: yes/no
- Firestore created: yes/no

You do not need to paste the JSON file contents or any private keys into chat. Once you confirm, we can test registration, profile creation, room creation, joining and live game updates. Friend features and the remaining game modes are separate development milestones.


## 10. Push notifications (client setup)

The Android client registers its FCM token in the signed-in user's `users/{uid}.fcmToken` field and displays incoming FCM messages. Android 13+ users must grant notification permission. The app does not send notifications itself.

For a manual smoke test, use Firebase Console > Messaging to compose a test notification and target a registered app/device token if the console workflow offers that targeting option. A message with a notification payload may be displayed by Android while the app is backgrounded; data-only messages are handled by PANOTI's notification service. Keep the message generic and do not include private room details in notification text.

Automatic room-event pushes (invites, turns, chat alerts) are not wired: securely sending to another user's token requires a trusted sender. Do not put a Firebase service-account key or FCM server credential in the Android app or GitHub. On the Spark plan, use manual console sends for basic verification; automated event notifications need a trusted backend. Test notification delivery on a physical device with Google Play services and notification permission enabled.

## Official references

- https://firebase.google.com/docs/android/setup
- https://firebase.google.com/docs/auth/android/start
- https://firebase.google.com/docs/firestore/quickstart
- https://firebase.google.com/docs/firestore/security/get-started
