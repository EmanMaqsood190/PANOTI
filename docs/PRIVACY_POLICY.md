# PANOTI Privacy Notice (Beta Draft)

**Last updated: 14 December 2026**

This notice describes the current PANOTI Android beta. It is a plain-language development draft, not a final jurisdiction-specific legal document. The app operator must add a verified contact address, identify the legal operator, confirm retention periods and obtain legal review before public distribution.

## Information used by the app

- **Account:** Firebase Authentication handles email/password sign-in. Cloud Firestore stores the player's account profile, including display name, username, email in the private `users` record, and a public player card containing display name, username and score.
- **Rooms and games:** Firestore stores room codes, room membership, game state, scores, role/action data, room chat messages and moderation reports needed to run multiplayer sessions.
- **Location:** Hide & Seek requests device location to check the local play zone. The current implementation keeps hiders' precise GPS coordinates on-device and does not upload those coordinates. Denying location permission prevents location-based play.
- **Offline Radio:** Nearby Connections is used to discover/pair nearby devices and transfer text and short voice-note files directly between paired devices. These radio transfers are not written to the app's Firestore database.
- **Device permissions:** Depending on Android version and feature use, PANOTI may request internet, location, microphone, Bluetooth/nearby-device and nearby Wi-Fi permissions.

## How information is used

Information is used to authenticate players, create profiles, find friends, operate rooms and games, show scores, deliver room chat, enforce moderation and connect nearby radio peers. Do not use PANOTI chat or radio to transmit passwords, payment information or sensitive personal information.

## Visibility

Public player cards are readable by signed-in users and intentionally omit email. Room members can see room membership and room chat. Room hosts can review reports and moderate players. Game-specific private roles are restricted by Firestore rules to the assigned player and the room host.

## Service providers

PANOTI currently relies on Firebase Authentication and Cloud Firestore for account and multiplayer data, and Google Play services / Nearby Connections for nearby-device functionality. Their own terms and privacy notices also apply.

## Retention, access and deletion

The current beta does not yet provide an in-app account deletion or complete data-export feature. Before public launch, the operator must publish a monitored contact channel, define retention periods and implement a process for access, correction and deletion requests. Signing out does not delete server-side account data.

## Children's privacy and safety

PANOTI is designed for campus social play and is not intended for children under 13. Follow local age requirements and campus policies. Do not share another person's private information without permission.

## Security

Firestore Security Rules restrict access to private account data, game roles and room actions. No online service can guarantee absolute security. Report suspected vulnerabilities to the app operator through the verified contact channel that must be published before public release.

## Changes and contact

This beta notice may change as features are added. The final public notice must identify the data controller/operator, provide a valid contact address and state the effective date. Until those details are supplied and reviewed, this document should not be treated as a launch-ready legal policy.
