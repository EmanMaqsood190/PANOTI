# PANOTI

**A campus party-game app for Android.** Create a room, share a six-character code and play with your crew. Nearby chat and an on-device AI host work without internet.

`Version 1.0.2` · `Android 7.0+` · `Java + Kotlin` · `Firebase` · **Beta**

## Features

| Area | What you get |
|---|---|
| Online games | Imposter, Mafia, Hide & Seek, Barf Pani and Ludo, using invite-code rooms |
| Offline games | Grid Battle (two players or vs CPU) and a 30-question quiz |
| Social | Accounts, friends, leaderboard, room chat, host moderation and reports |
| Offline Radio | Text, voice notes and live voice between nearby phones |
| Game Master | Chat host with an optional AI model that runs on the phone |
| Fitness power-ups | Camera rep counting for Ludo Turbo Roll and Shield |

## Players needed

The host moderates and does not play in Imposter, Mafia, Barf Pani or Ludo.

| Game | Phones (including host) |
|---|---|
| Hide & Seek | 2 or more |
| Barf Pani | 3 or more |
| Ludo | 3 to 5 |
| Imposter | 4 or more |
| Mafia | 6 or more |

## Install the test app

1. Open [Actions → Android build](../../actions/workflows/android-build.yml) and pick the latest successful **push** run of the branch you want.
2. Download `panoti-debug-apk`, unzip it and install the APK. You need to be signed in to GitHub.
3. If Android refuses the update, uninstall the old app first. This also deletes the downloaded AI model.

## How to use

**Online rooms:** one player signs in and creates a room. Others sign in with their own accounts and join with the code.

**Offline Radio:** turn on Bluetooth, Wi-Fi and Location. Tap **Connect Nearby** on both phones, tap the other phone's name and confirm that the codes match. Type `@ai` to ask the Game Master.

**AI model:** Offline tab → Game Master → Download. It is a one-time 614 MB download of Qwen3-0.6B. After that it works without internet.

## What the AI can and cannot do

- Can: explain game rules, give hints, chat and answer simple questions.
- Cannot: see your game, scores or location, or run a match.
- It is a very small model. It can give wrong answers, so check anything important.
- It needs at least 4 GB RAM. Replies can take several seconds.
- It remembers the conversation only while the Game Master screen is open.

## Set up your own copy

1. Clone the repository and open it in Android Studio (JDK 17, Android SDK 35).
2. Create a Firebase project with an Android app named `com.panoti.app`.
3. Put `google-services.json` in `app/`. Never commit it.
4. Enable Email/Password sign-in and create a Firestore database.
5. **Publish `firestore.rules` in Firebase Console.** Do this again after every change to that file. A new APK does not update the rules.
6. Run the app on a device with Google Play services.

For GitHub builds, add the base64 text of `google-services.json` as the Actions secret `GOOGLE_SERVICES_JSON_BASE64`. The build fails without it.

## Troubleshooting

| Problem | Check |
|---|---|
| "Missing or insufficient permissions" | Publish the latest `firestore.rules` |
| Nearby error 8032 | Install version 1.0.2 or newer |
| Nearby phone not listed | Bluetooth, Wi-Fi and Location are on, and both phones tapped Connect Nearby |
| Model download fails | Stable internet and at least 800 MB free storage |

## Known limits

- The games and radio still need full testing on several phones.
- The host is trusted. This is for casual play, not cheat-proof competition.
- Live voice works only while the radio screen is open.
- There are no automatic room notifications and no in-app account deletion.
- Privacy and terms pages are drafts.

## More documentation

[Firebase setup](docs/FIREBASE_SETUP.md) · [Testing guide](docs/TESTING_GUIDE.md) · [On-device AI](docs/ON_DEVICE_AI.md) · [Development status](docs/DEVELOPMENT_STATUS.md) · [Privacy](docs/PRIVACY_POLICY.md) · [Terms](docs/TERMS_OF_USE.md) · [Release signing](docs/RELEASE_SIGNING.md)
