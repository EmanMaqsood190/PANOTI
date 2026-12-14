# PANOTI release signing

PANOTI can read release signing credentials from a local `keystore.properties` file or environment variables. Both methods stay on the release owner's computer. Never commit a keystore or passwords to GitHub.

## 1. Create a release keystore

On the release computer, run:

```powershell
keytool -genkeypair -v -keystore panoti-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias panoti
```

Keep the generated `panoti-release.jks` and its passwords in a secure backup. Losing the keystore can prevent future updates to the same Play Store application.

## 2. Configure local signing

Create `keystore.properties` in the repository root (next to `settings.gradle`):

```properties
storeFile=C:/secure/panoti-release.jks
storePassword=YOUR_KEYSTORE_PASSWORD
keyAlias=panoti
keyPassword=YOUR_KEY_PASSWORD
```

Use forward slashes in the Windows path. This file is ignored by Git. Alternatively, set `PANOTI_KEYSTORE_PATH`, `PANOTI_KEYSTORE_PASSWORD`, `PANOTI_KEY_ALIAS`, and `PANOTI_KEY_PASSWORD` in the build environment. Environment variables take precedence.

Do not paste passwords into chat, source files, Gradle files, or GitHub commits.

## 3. Build the release bundle

From the PANOTI repository root:

```powershell
.\\gradlew.bat bundleRelease
```

The Android App Bundle is generated at `app/build/outputs/bundle/release/app-release.aab`.

Gradle signs the release only when all four signing values are present. Without them, the build is unsigned and is not ready for Play Store submission.

## 4. Before publishing

- Confirm the Firebase Android app package is `com.panoti.app`.
- Add the production Firebase configuration locally as `app/google-services.json`.
- Publish the current `firestore.rules` file in Firebase Console.
- Test sign-in, room joining, moderation, and every game flow on multiple physical devices.
- Complete the privacy policy, data-safety declarations, store listing, age rating, and support contact details.
- Verify the signed AAB in Play Console's internal testing track before production.

This repository does not contain a keystore, signing passwords, Firebase credentials, or a claim that a Play Store release has been tested.
