# PANOTI on-device AI

## What it is

PANOTI's Game Master has two offline modes:

1. **Built-in offline host:** a small curated response library and a 30-question quiz. This is immediately available and does not need a model download.
2. **Generative on-device host:** Qwen3-0.6B executed locally by Google's LiteRT-LM Android runtime. Once the model is downloaded, prompts are processed on the phone; no AI API key or cloud inference endpoint is used.

The language model is an open pretrained model with a CampusVerse Game Master system instruction. It has not been fine-tuned on PANOTI data and it does not automatically know live room state, scores, player identities or camera activity. A player must describe relevant context in the prompt.

## Model and licensing

- Model: `litert-community/Qwen3-0.6B`
- Artifact: `Qwen3-0.6B.litertlm`
- Approximate download: 586 MB (614 MB decimal)
- Model license: Apache 2.0
- Runtime: `com.google.ai.edge.litertlm:litertlm-android:0.18.1`
- Runtime license: Apache 2.0
- Model source: https://huggingface.co/litert-community/Qwen3-0.6B
- Runtime documentation: https://developers.google.com/edge/litert-lm/android

The model is deliberately not stored in the APK or AAB. It is downloaded on user request into the app's private internal files directory. The app checks the SHA-256 digest before accepting the file. The model is never committed to this Git repository.

## First-time setup

1. Open Campus Quad > Offline Game Master while online.
2. Choose **DOWNLOAD OFFLINE AI MODEL** and confirm the approximately 586 MB download.
3. Keep the app open until the download and integrity check finish.
4. Ask the Game Master a question. The app loads the model on a background thread the first time it is used.
5. After that, switch on airplane mode and continue the conversation. Model inference does not require internet.

The built-in offline host remains available if the user skips the model, the download fails, or the device does not have enough memory.

## Device considerations

The initial implementation uses the CPU backend for broad Android compatibility. Model loading and generation are performed on a dedicated background executor. The app only attempts to load the model when the device reports at least 4 GB total RAM and 1.6 GB currently available RAM. This is a conservative guard, not a guarantee: actual memory use and generation speed vary by phone, OS version and other running apps. Close other apps and retry if the device reports insufficient free memory.

## Privacy

- Model inference is local.
- The prompt and generated response are not sent to a PANOTI AI server.
- The only network operation is the user's explicit first-time model download from Hugging Face.
- Nearby Radio can send an AI reply to paired peers when the user invokes `@AI`; that reply is transmitted over the existing Nearby device-to-device connection.
- Firebase room chat's AI response is a local device bubble; it is not written to Firestore as a bot account message.

## Validation still required

Test on real Android phones after downloading the model:
- Confirm the SHA-256-verified download completes and survives app restarts.
- Load and generate in airplane mode.
- Test multiple turns and each CampusVerse world prompt.
- Test `@AI` in Nearby Radio with two phones.
- Test low-memory rejection and fallback.
- Measure first-load time, response latency, heat and battery use.
