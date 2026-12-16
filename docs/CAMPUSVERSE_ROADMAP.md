# PANOTI CampusVerse Evolution Roadmap

## Product direction
Evolve the existing Java/XML PANOTI application into a portal-based campus game hub. Preserve Firebase authentication, room lifecycle, moderation, social features, Offline Radio, and the five existing multiplayer games. Do not rewrite the app in Compose as a prerequisite.

## Existing game worlds
| Existing game | World identity |
|---|---|
| Imposter | Noir Detective |
| Mafia | After Dark |
| Hide & Seek | Shadow Campus |
| Barf Pani | Street Challenge |
| Ludo | Neon Street Sprint |

World names are presentation only and must not alter game rules, scoring, room data, or moderation.

## Delivery batches
1. **Hub and visual identity:** Campus Quad home, portals for all five existing games, named world palettes, splash screen and native portal transitions. Status: implemented; visual QA remains.
2. **Offline nearby layer:** audit existing Nearby Connections code first; existing Offline Radio supports local text, voice notes and foreground live voice. A fully Firebase-independent local room/game mode and two-device validation remain outstanding.
3. **Fitness power-ups:** CameraX + ML Kit squat and push-up rep counting is connected to Ludo. Squats grant one Turbo Roll; push-ups grant one capture Shield. Frames and landmarks stay on-device. Host currently completes the challenge for the active player; two-device validation and UX refinement remain.
4. **Offline Game Master:** implemented a 20-question offline quiz, scoring, and deterministic hint/roast/rule responses. This is a reliable offline fallback, not a generative LLM. LiteRT-LM remains optional future work.
5. **Quality and release:** permissions, reconnects, lifecycle, accessibility, low-end devices, multiplayer consistency, Firebase rules and CI.

## Reference repositories and cautions
- [Xrondev/HKU7506-NearByChat](https://github.com/Xrondev/HKU7506-NearByChat): Nearby Connections reference. Its README notes Google Play services are required and recommends physical devices when emulator links fail. Audit PANOTI's current Nearby code before adding another manager.
- [googlesamples/mlkit](https://github.com/googlesamples/mlkit/tree/master/android/vision-quickstart): official ML Kit vision sample with pose detection and CameraX live preview. Treat as an API reference, not a drop-in Java module; sample infrastructure includes Java and Kotlin.
- [prasad-chavan1/AI-Fitness-Trainer-Android](https://github.com/prasad-chavan1/AI-Fitness-Trainer-Android): candidate exercise-counter reference; review its license and dependencies before reuse.
- [vivek2603/Tic-Tac-Toe-Android](https://github.com/vivek2603/Tic-Tac-Toe-Android): candidate future grid-game reference; do not advertise Tic-Tac-Toe as implemented until integrated and tested.
- [google-ai-edge/mediapipe-samples](https://github.com/google-ai-edge/mediapipe-samples): official on-device ML samples. MediaPipe LLM Inference is deprecated; evaluate LiteRT-LM rather than adding the old API.
- [AndroidAssetStudio](https://github.com/romannurik/AndroidAssetStudio), [Lottie](https://github.com/airbnb/lottie-android), [AndroidViewAnimations](https://github.com/daimajia/AndroidViewAnimations), [BlurView](https://github.com/Dimezis/BlurView): optional visual references. Prefer native animations and existing vector assets until a dependency is justified.

## Constraints
- No full Kotlin/Compose rewrite and no replacement of existing game logic.
- Firebase Auth and Firestore still require network access; Nearby-only local play must be a separately designed mode.
- Do not claim build success equals physical-device validation.
