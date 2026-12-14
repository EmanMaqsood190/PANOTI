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

## 4. Connect the Android project

The project uses Groovy Gradle files. In the project-level `build.gradle`, add the Google Services plugin to the existing plugins block:

```gradle
plugins {
    id 'com.android.application' version '8.7.3' apply false
    id 'com.google.gms.google-services' version '4.6.0' apply false
}
```

In `app/build.gradle`, change the plugins block to:

```gradle
plugins {
    id 'com.android.application'
    id 'com.google.gms.google-services'
}
```

Then add these dependencies inside the existing `dependencies` block:

```gradle
implementation platform('com.google.firebase:firebase-bom:35.3.0')
implementation 'com.google.firebase:firebase-auth'
implementation 'com.google.firebase:firebase-firestore'
```

Finally, click **Sync Now** in Android Studio. The Google Services plugin reads `app/google-services.json` and generates the Firebase resources. Do not add Analytics unless you decide you need it.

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

You do not need to paste the JSON file contents or any private keys into chat. Once you confirm, I can wire the Firebase SDK and implement sign-up/login, profile creation, and Firestore repositories in the next code milestone.

## Official references

- https://firebase.google.com/docs/android/setup
- https://firebase.google.com/docs/auth/android/start
- https://firebase.google.com/docs/firestore/quickstart
- https://firebase.google.com/docs/firestore/security/get-started
