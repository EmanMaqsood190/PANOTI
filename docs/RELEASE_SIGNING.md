# PANOTI release signing

PANOTI reads release signing credentials from environment variables. The keystore and passwords must remain on the release owner's computer and must never be committed to GitHub.

## 1. Create a release keystore

On the release computer, run:

```powershell
keytool -genkeypair -v -keystore panoti-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias panoti
```

Keep the generated `panoti-release.jks` and its passwords in a secure backup. Losing the keystore can prevent future updates to the same Play Store application.

## 2. Set local environment variables

In PowerShell, set these values for the current terminal session:

```powershell
$env:PANOTI_KEYSTORE_PATH = "C:\secure\panoti-release.jks"
$env:PANOTI_KEYSTORE_PASSWORD = "YOUR_KEYSTORE_PASSWORD"
$env:PANOTI_KEY_ALIAS = "panoti"
$env:PANOTI_KEY_PASSWORD = "YOUR_KEY_PASSWORD"
```

Do not paste the passwords into chat, source files, Gradle files, or GitHub commits.

## 3. Build the release bundle

From the PANOTI repository root:

```powershell
.\gradlew.bat bundleRelease
```

The Android App Bundle is generated at:

```text
app/build/outputs/bundle/release/app-release.aab
```

The release build uses the signing configuration only when `PANOTI_KEYSTORE_PATH` is set. A release built without the environment variables is not a store-ready signed release.

## 4. Before publishing

- Confirm the Firebase Android app package is `com.panoti.app`.
- Add the production Firebase configuration locally as `app/google-services.json`.
- Publish the current `firestore.rules` file in Firebase Console.
- Test sign-in, room joining, moderation, and all game flows on multiple physical devices.
- Complete the privacy policy, data-safety declarations, store listing, age rating, and support contact details.
- Verify the signed AAB in Play Console's internal testing track before production.

This repository does not contain a keystore, signing passwords, Firebase credentials, or a claim that a Play Store release has been tested.
