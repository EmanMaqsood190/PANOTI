# Firebase setup for PANOTI (owner checklist)

This repository currently has no Firebase project credentials and Firebase is not connected yet. You must create the Firebase project in your own Google account. Never send passwords, service-account private keys, or Google account credentials in chat.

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
   - `users/{uid}`: public profile fields (displayName, username, photoUrl, createdAt).
   - `friendRequests/{requestId}`: fromUid, toUid, status, createdAt.
   - `rooms/{roomId}`: hostUid, joinCode, gameType, status, memberUids, createdAt.
   - `rooms/{roomId}/members/{uid}`: uid, displayName, team, joinedAt.
   - `rooms/{roomId}/messages/{messageId}`: senderUid, text, createdAt.
   - `rooms/{roomId}/private/{uid}`: per-player secret game state. Never expose this to other players.
5. Do not store passwords in Firestore. Firebase Authentication handles credentials.

## 4. Android Firebase integration (now in the repository)

The Android project is now wired to the Firebase SDK:
- Google Services Gradle plugin is configured.
- Firebase Authentication and Cloud Firestore dependencies are included.
- The app requests internet access.
- The launcher opens a PANOTI sign-up/sign-in screen.
- Registration creates an authenticated Firebase account and writes `users/{uid}` to Firestore.
- Sign-in loads the user's profile; if a profile is missing, the app attempts to create it.
- Home **Create Room** and **Join** now open working Firestore room flows.
- Creating a room writes a six-character code, room metadata, and the host membership.
- Joining a room code adds the signed-in player to the room.
- The lobby listens to Firestore and updates the player list live.
- The host can start a room once at least two players have joined; players can leave, and the host can close the room.
- Tap the circular player avatar on the Home screen to sign out.

Your local `app/google-services.json` is required for Gradle sync and runtime configuration. It is intentionally ignored by Git and must remain on your computer.

In Android Studio:
1. Confirm the file is at `app/google-services.json` (inside the app module, not the project root).
2. Open **Build > Clean Project**, then **File > Sync Project with Gradle Files**.
3. If Android Studio reports that Email/Password is not enabled, go to Firebase Console > Authentication > Sign-in method and enable it.
4. Run the app on a device/emulator with internet access.

## 5. Publish the first Firestore security rules

The repository includes `firestore.rules`. In Firebase Console:
1. Open **Firestore Database > Rules**.
2. Replace the editor contents with the complete contents of the repository's `firestore.rules` file.
3. Click **Publish**.

These rules allow signed-in users to read lobby metadata and room membership, while only the host can create or update a room and each player can create their own membership document. Room codes are readable only to signed-in users. Private player documents are owner-only. Chat and friend-request collections remain denied by default until their features and specific rules are implemented. Do not loosen the rules to public access.

## 5. Verify the connection

1. Run the app on an emulator/device with Google Play services.
2. In Authentication > Users, confirm that a test account appears after sign-up is implemented.
3. In Firestore > Data, confirm that the profile document appears after profile creation is implemented.
4. Test with two separate accounts before relying on rooms or friend requests.

## 6. Security rules — do not use open test rules

The rules must be designed around authenticated users, room membership, and private per-player game state. Do not publish rules such as `allow read, write: if true`. Do not rely on hiding UI elements as security.

A safe first milestone is to allow each signed-in user to read/write only their own profile, then add room membership rules as the room workflow is implemented and tested. For rooms, validate the host and membership on the server-side rules; private role documents must be readable only by their owning UID. Rules should be tested in the Firebase Emulator Suite before a public release.

## 7. What I need from you

When you finish the Firebase Console steps, tell me only:
- Firebase project created: yes/no
- Android app registered with package `com.panoti.app`: yes/no
- `google-services.json` placed inside `app/`: yes/no
- Email/Password Authentication enabled: yes/no
- Firestore created: yes/no

You do not need to paste the JSON file contents or any private keys into chat. Once you confirm, we can test registration and profile creation, then implement the room and friend workflows.

## Official references

- https://firebase.google.com/docs/android/setup
- https://firebase.google.com/docs/auth/android/start
- https://firebase.google.com/docs/firestore/quickstart
- https://firebase.google.com/docs/firestore/security/get-started
