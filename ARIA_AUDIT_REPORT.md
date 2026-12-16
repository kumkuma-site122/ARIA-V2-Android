# ARIA V2 Android Repository Audit

**Audit date:** 2026-12-16
**Repository:** `kumkuma-site122/ARIA-V2-Android`
**Current revision audited:** `9d89556` (`main`)
**Last complete Android-project snapshot reviewed:** `6f25203`
**Scope:** Current checked-out tree, the last complete project snapshot before the recent deletions, and available GitHub Actions results. No application code was changed or restored as part of this audit.

## A. Executive Summary

At the audited revision, ARIA V2 is **not a buildable Android project**: the tracked tree contains only `README.md`. The Android module, Kotlin source, manifest, Gradle settings and build scripts, wrapper configuration, and GitHub Actions workflow were removed in ten successive commits. A local `./gradlew assembleDebug` attempt fails because `gradlew` does not exist. The last observed CI run also failed before reaching Gradle: `chmod +x gradlew` returned “No such file or directory”; the build and APK-upload steps were skipped.

The last complete snapshot contained a small Compose screen and a foreground, tap-to-start Android `SpeechRecognizer` integration. It did **not** contain an AI model/runtime, command interpreter or executor, text-to-speech, persistent memory, tests, or an offline-recognition guarantee. Its speech request sets `id-ID`, but the recognition service and network/offline behavior are selected by Android/the installed service. The source does not establish that recognition works offline.

Static inspection of the old Gradle versions found no obvious version mismatch: AGP 8.7.3 with Gradle 8.9 and JDK 17, Kotlin/Compose compiler plugin 2.0.21, and compile/target SDK 35 are consistent on paper. This is **not** a successful build verification: the wrapper was incomplete, CI never invoked Gradle, and the current checkout has no project build files. The audit environment has Java 27, but no installed Gradle command or configured Android SDK.

**Bottom line:** First restore a reviewed, complete Android project baseline and make the wrapper/CI build pass. Only then should ARIA resume feature development. The report does not recommend replacing the app with cloud AI or introducing unrestricted device control.

## B. Repository Structure

### Current revision

The current tracked tree contains only:

| Path | Condition |
|---|---|
| `README.md` | One-line project heading; no setup, build, architecture, or privacy documentation. |

No `app/`, `src/`, `gradle/`, `.github/`, Gradle settings/build files, wrapper scripts, manifest, Kotlin source, resources, or tests are present. `git diff` against `6f25203` shows removal of the prior app and build infrastructure.

### Last complete project snapshot (`6f25203`)

| Path | Purpose and condition |
|---|---|
| `app/src/main/java/com/aria/assistant/MainActivity.kt` | Single Activity containing Compose UI, microphone permission flow, and speech recognition lifecycle. |
| `app/src/main/AndroidManifest.xml` | Declares microphone permission, speech-recognition package visibility query, launcher Activity, and `allowBackup=true`. |
| `app/build.gradle.kts` | Android app configuration, SDK levels, Java/Kotlin 17, Compose, and dependencies. |
| `build.gradle.kts` | Pins AGP 8.7.3 and Kotlin/Compose plugins 2.0.21. |
| `settings.gradle.kts` | Configures plugin/dependency repositories and includes `:app`. |
| `gradle.properties` | AndroidX and Gradle JVM/parallel/cache options. |
| `gradle-wrapper.properties` | Points to Gradle 8.9, but the wrapper scripts and wrapper JAR are absent from this snapshot. |
| `.github/workflows/build.yml` | Debug APK build and artifact upload workflow; its wrapper step is broken because `gradlew` is missing. |
| `app/proguard-rules.pro` | Empty of app-specific rules; release minification is disabled. |
| `.gitignore` | Ignores common Gradle/IDE/build outputs. |
| `README.md` | Project heading only. |

There were no resource files or test source files in that snapshot. The `testInstrumentationRunner` setting existed, but there were no test dependencies or tests.

## C. Critical Problems

1. **[P0, VERIFIED] Current branch has no Android app or build definition.**
   **Files:** `app/**`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle-wrapper.properties`, `README.md`.
   **Problem / impact:** At `9d89556`, only `README.md` is tracked. Gradle cannot configure a project, so no APK can be built and there is no app to install or run. The deletion is confirmed by comparing current `main` to `6f25203`.
   **Recommendation:** Restore a reviewed complete project baseline from known-good history or backup before feature work. Confirm the restored tree with `git ls-files` and a successful clean build. This audit intentionally does not restore or rewrite the app.

2. **[P0, VERIFIED] The Gradle wrapper is missing, and CI demonstrably fails before the build.**
   **Files:** `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, `.github/workflows/build.yml`.
   **Problem / impact:** In the last complete snapshot, only a root-level `gradle-wrapper.properties` existed; no wrapper scripts or `gradle/wrapper/` files existed. The workflow runs `chmod +x gradlew`, which failed in run [49727956461](https://github.com/kumkuma-site122/ARIA-V2-Android/actions/runs/49727956461). Gradle build and APK upload were skipped. The workflow itself has since been deleted from current `main`.
   **Recommendation:** Regenerate and commit the complete Gradle wrapper for the declared Gradle version, ensure the script is executable, and retain CI that runs the wrapper. Pin third-party Actions to reviewed immutable SHAs as a supply-chain hardening step.

3. **[P0, VERIFIED] Buildability is not established by either the current environment or CI.**
   **Files:** `./gradlew`, `settings.gradle.kts`, `build.gradle.kts`; historical workflow `.github/workflows/build.yml`.
   **Problem / impact:** The attempted current command `./gradlew assembleDebug` exited 127 because the script is absent. The audit environment has Java 27, no `gradle` command, and no configured Android SDK. Historical CI failed before invoking Gradle. Therefore there is no evidence that the prior Kotlin/Gradle configuration compiles.
   **Recommendation:** After restoring the project and wrapper, use JDK 17 and a configured Android SDK in CI; run `./gradlew clean testDebugUnitTest assembleDebug`. Do not describe the old configuration as passing until that command actually succeeds.

## D. Technical Debt

1. **[P1, VERIFIED in prior snapshot] Activity owns UI, permission, and speech-recognition concerns.**
   **File:** `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Problem / impact:** One Activity contains lifecycle-sensitive Android APIs and the screen. There is no ViewModel/session abstraction or separation between UI state and speech control. This makes repeated sessions, lifecycle transitions, and focused testing harder.
   **Recommendation:** Once the app is restored, introduce a small speech-session/controller abstraction and lifecycle-aware UI state. Keep platform recognition APIs behind an interface; do not build a larger framework before the first behavior needs it.

2. **[P1, VERIFIED in prior snapshot] Recognition has no user cancellation or clear single-session state.**
   **File:** `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Problem / impact:** The UI only offers “Mulai Berbicara”; there is no stop/cancel control or listening-state guard. Repeated taps destroy and replace the existing recognizer, while recognizer errors/results do not consistently transition a session to a terminal state. This can create confusing UI and race-prone callbacks.
   **Recommendation:** Model explicit `Idle`, `Listening`, `Processing`, `Succeeded`, and `Failed` states; disable duplicate starts while active; provide cancellation; ignore callbacks from stale sessions.

3. **[P1, VERIFIED in prior snapshot] Recognition exceptions are surfaced without diagnostics or guaranteed cleanup.**
   **File:** `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Problem / impact:** `startSpeechRecognition()` catches any `Exception` and places its message in UI status, but does not log the cause or destroy/null a recognizer that may have been created before `startListening()` failed. This limits diagnosis and can leave a session resource allocated until later cleanup.
   **Recommendation:** Handle expected platform failures explicitly, log sanitized diagnostic details, transition to a failed state, and release the session on failure. Avoid exposing raw exception messages to users.

4. **[P1, VERIFIED in prior snapshot] No automated behavior tests exist.**
   **Files:** `app/src/test/**`, `app/src/androidTest/**`, `app/build.gradle.kts`.
   **Problem / impact:** There are no unit or instrumentation tests, despite declaring an instrumentation runner. Permission outcomes, recognition errors, lifecycle cleanup, and command safety would regress unnoticed.
   **Recommendation:** Start with JVM tests for command classification/policy and speech-session state transitions; add instrumentation coverage for the permission flow and user-visible start/cancel states. Avoid requiring a real microphone in ordinary unit tests.

5. **[P2, VERIFIED in prior snapshot] The product is currently a speech-text demonstration, not an assistant pipeline.**
   **Files:** `app/src/main/java/com/aria/assistant/MainActivity.kt`; no AI, command, memory, or TTS modules existed.
   **Problem / impact:** Recognized text is displayed but not interpreted, executed, or spoken back. There is no result model that distinguishes success, failure, and uncertainty.
   **Recommendation:** Add capabilities incrementally behind the proposed boundaries in Section G. Do not equate transcript recognition with command understanding or successful execution.

6. **[P2, VERIFIED in prior snapshot] User-facing strings and configuration are embedded in source.**
   **Files:** `app/src/main/java/com/aria/assistant/MainActivity.kt`, `app/src/main/AndroidManifest.xml`.
   **Problem / impact:** Indonesian status strings are hardcoded, limiting localization and making consistent UI/error behavior more difficult. There are no resource files.
   **Recommendation:** Move UI strings and app label into Android resources when restoring the UI; retain explicit language behavior for Indonesian rather than assuming device locale.

7. **[P2, LIKELY; verify on Android 15 device] Target SDK 35 screen does not apply window insets.**
   **Files:** `app/build.gradle.kts`, `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Problem / impact:** The app targets SDK 35, while the Compose screen uses full-size content without safe-drawing/window-inset padding. On Android 15, edge-to-edge enforcement for target-35 apps can place UI under system bars.
   **Recommendation:** Verify on Android 15 and use the appropriate Compose inset APIs so interactive content remains clear of system bars while backgrounds draw edge-to-edge.
   **Status:** Configuration and absence of inset handling are verified; exact appearance should be confirmed on-device.

8. **[P3, VERIFIED in prior snapshot] Some dependencies/settings are unused or lack documented rationale.**
   **Files:** `app/build.gradle.kts`, `gradle.properties`.
   **Problem / impact:** `lifecycle-runtime-ktx` was declared without visible use. Gradle parallelism/cache and a 2 GiB Gradle heap are configured without a documented CI/local rationale. This is not a demonstrated runtime defect.
   **Recommendation:** Reassess dependencies and Gradle settings after restoring the project; remove only dependencies confirmed unused and measure builds on the intended development/CI hosts.

9. **[P3, VERIFIED in prior snapshot] Kotlin compiler options use the legacy Gradle DSL.**
   **File:** `app/build.gradle.kts`.
   **Problem / impact:** `kotlinOptions { jvmTarget = "17" }` uses the older Kotlin Gradle plugin options DSL, which is deprecated in modern Kotlin plugin versions. This is not established as a build failure.
   **Recommendation:** When restoring/updating the build, migrate to the typed `compilerOptions` DSL and keep the JVM target aligned with Java 17.

## E. Security and Privacy

1. **[P1, VERIFIED in prior snapshot] Microphone capture can outlive the visible screen.**
   **File:** `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Problem / impact:** The recognizer is destroyed in `onDestroy()` but not stopped or cancelled in `onPause()`/`onStop()`. If the Activity loses visibility while recognition is active, capture may continue until the service returns or the Activity is destroyed. No persistent background service exists, but this lifecycle gap is a privacy and user-control risk.
   **Recommendation:** Define the foreground-only behavior and cancel/stop recognition when the Activity becomes non-interactive; release recognizer resources deterministically. If background listening is ever required, make it an explicit, user-visible feature with Android’s required service/notification behavior and a separate privacy review.

2. **[P1, VERIFIED in prior snapshot] Recognition privacy/network behavior is delegated and not guaranteed offline.**
   **File:** `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Problem / impact:** The app invokes Android’s installed `SpeechRecognizer` service. Setting `EXTRA_LANGUAGE`/`EXTRA_LANGUAGE_PREFERENCE` to `id-ID` requests Indonesian; it does not prove that the service has an Indonesian model, processes locally, or works without connectivity. The source has no network permission, but an installed recognition service may perform its own network communication.
   **Recommendation:** Tell users which recognizer/service is in use, handle unavailable language/offline service explicitly, and test airplane-mode behavior on supported devices. Treat transcript processing as potentially external unless the selected recognizer is verified on-device.

3. **[P2, VERIFIED in prior snapshot; future exposure is HYPOTHESIS] Backup policy is permissive.**
   **File:** `app/src/main/AndroidManifest.xml`.
   **Problem / impact:** `android:allowBackup="true"` enables Android backup behavior. The prior version stored no transcript or memory, so no existing sensitive data exposure is established. Future conversations, credentials, or model settings could be included if stored without a deliberate backup policy.
   **Recommendation:** Before introducing memory or credentials, define backup/data extraction rules, avoid backing up secrets or sensitive transcripts by default, and provide user-controlled retention/deletion.

4. **[VERIFIED] No app API keys, internet permission, persistent user-data store, or device-control execution path were found in the prior snapshot.**
   **Files:** `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/aria/assistant/MainActivity.kt`; current tree contains no application source.
   **Impact / recommendation:** No hardcoded credential or unrestricted command execution issue was identified in the inspected source. This does not certify the behavior of Android’s recognition provider or external services. Keep credentials out of the APK; prefer user-authorized OAuth flows or a carefully scoped backend for services that require a secret.

5. **[VERIFIED] The exported Activity is the launcher entry point.**
   **File:** `app/src/main/AndroidManifest.xml`.
   **Impact / recommendation:** `android:exported="true"` is expected for an Activity with the launcher intent filter on modern Android. No additional exported components or deep-link handlers were present. Preserve the explicit export setting and avoid adding exported command entry points without input validation and authorization.

## F. Performance

### Existing implementation

The prior implementation had no local AI model, database, or background workload. Its Compose UI and speech delegation were small, but recognition CPU/network/memory consumption depended on the installed Android service and could not be characterized from source alone. The code used a single result string and status string, so application-managed memory pressure was not a demonstrated issue. The primary observed resource concern is microphone/session cleanup across lifecycle changes, not model inference.

### Target device: Helio G85, 4 GB RAM, 64 GB storage

The main constraint is **RAM and CPU throughput**, not nominal storage. A quantized 1B-class model may have roughly 0.6–0.9 GB of weight data, with additional runtime, tokenizer, and KV-cache memory; a 2B model can consume well over 1 GB for weights and materially more at runtime. Exact totals depend on format, context length, runtime, and model. A 3B+ model is not a safe starting assumption on a 4 GB device because Android and other apps need substantial memory too. Helio G85 CPU-only token speed and thermal behavior must be benchmarked on the actual handset; do not assume NPU acceleration.

Recommended initial experiment is a **1B–2B instruction model, 4-bit quantized, short context, CPU-first**, loaded only when needed. Measure peak resident memory, cold-load time, tokens/second, battery, thermal throttling, and low-memory behavior on-device before selecting a production model. Keep model storage in app-private storage, offer deletion, and do not download a multi-gigabyte model automatically without consent.

### Runtime options

| Option | Android/Kotlin fit | Resource/performance considerations | Audit recommendation |
|---|---|---|---|
| **llama.cpp (GGUF)** | Android NDK/JNI integration is available; Kotlin usually calls a native bridge or wrapper. | Broad quantized GGUF support; CPU/NEON is viable, but JNI, native builds, ABI packaging, and lifecycle integration add maintenance complexity. Do not assume MediaTek NPU support. | Best first candidate for a controlled CPU/quantization experiment. Start small and keep the runtime behind an interface. Official Android example: [llama.android](https://github.com/ggml-org/llama.cpp/tree/master/examples/llama.android). |
| **ONNX Runtime / GenAI** | Android APIs and Java/Kotlin integration are available. | Good general ONNX deployment ecosystem; compatible model/export operators and generation support must be checked for the exact model. CPU execution may be slow on this class of device; execution providers can add size/compatibility costs. | Viable if a supported compact model/export path is established; prototype against exact artifacts and RAM budget before choosing it. |
| **MediaPipe LLM Inference** | Android task APIs offer a higher-level integration when the model/runtime combination is supported. | Model and device compatibility are constrained by supported formats/features; resource needs remain model-dependent. Runtime availability and maintenance should be verified before committing to the API. | Consider only after confirming current maintenance status, supported model format, Android API requirements, and performance on the G85. |

These are architecture options, not integrated dependencies or benchmark claims. The current repository contains none of them.

### Speech input/output

- **Speech input:** `SpeechRecognizer` is a system service abstraction, not a local model. Indonesian (`id-ID`) was requested in the old code but availability and offline behavior are service/device-specific. Verify actual offline recognition and Indonesian quality on the target device.
- **Offline speech alternatives:** Vosk or sherpa-onnx can provide embedded/offline speech recognition, at the cost of shipping language models and additional CPU/RAM/storage. Evaluate streaming latency and Indonesian model quality on the actual handset before adoption.
- **Text-to-speech:** No `TextToSpeech` implementation exists. Android TTS is a reasonable starting integration; Indonesian voice availability depends on the selected TTS engine and installed voice data. Check language availability, initialize/shutdown with lifecycle, and provide readable text fallback rather than claiming guaranteed Indonesian voice output.

## G. Recommended Architecture

Keep the first implementation small and make policy decisions explicit. A practical flow is:

1. **Input/session layer:** Compose UI plus a lifecycle-aware conversation/session state holder. Own start, cancel, permission, partial transcript, and terminal recognition states.
2. **Input adapters:** Android `SpeechRecognizer` first, behind an interface; add a separately selected offline recognizer only after device testing. Normalize text and locale without treating a transcript as a validated command.
3. **Intent recognition:** Deterministic parsing for simple, unambiguous supported commands. A small local model may propose an intent and structured arguments, but should not directly invoke Android APIs. Unknown or low-confidence input goes to clarification.
4. **Command classification and policy:** Classify into **simple**, **ambiguous**, or **consequential**; check an explicit capability registry and current permission state. Consequential actions require a user confirmation bound to the exact pending action and arguments. Deny unsupported actions by default.
5. **Execution adapters:** One narrowly scoped executor per capability. Keep external services separate from local actions. Never expose a general shell, arbitrary intent launcher, accessibility control, or unrestricted device-control API to model output.
6. **Typed result reporting:** Return a result such as `Succeeded`, `Failed`, `NeedsClarification`, `ConfirmationRequired`, or `Uncertain`, with a user-safe explanation and relevant evidence. A timeout or missing acknowledgement is not success.
7. **Response generation:** Generate a concise spoken response from the typed result; use Android TTS after checking Indonesian language availability, and display text if TTS is unavailable.
8. **Memory and online adapters:** Add opt-in, local-first memory with retention/deletion controls only when required. Put search/maps behind separate network adapters; request only needed permissions and disclose when data leaves the device. Do not put service secrets in the APK.

For a small first version, these can be Kotlin interfaces and a few classes in the app module; separate Gradle modules only when code ownership or build boundaries justify them.

## H. Prioritized Development Roadmap

### P0 — Restore a buildable baseline

1. **[VERIFIED] Restore Android project files removed from `main`.**
   **Paths:** `app/**`, `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `README.md`.
   **Why:** Current revision has no Android application or Gradle project.
   **Solution:** Restore an approved complete source snapshot; review the deletion history rather than blindly reintroducing files.
   **Status:** Verified blocker.

2. **[VERIFIED] Restore the complete Gradle wrapper and correct CI.**
   **Paths:** `gradlew`, `gradlew.bat`, `gradle/wrapper/**`, `.github/workflows/build.yml`.
   **Why:** The workflow demonstrably fails before build because `gradlew` is absent, and the workflow is now absent from `main`.
   **Solution:** Commit a valid wrapper and executable bit; use JDK 17; run a clean debug build and tests; upload the artifact only after successful build.
   **Status:** Verified blocker; historical CI run 49727956461 failed at the chmod step.

3. **[VERIFIED] Establish a known build result before diagnosing compile compatibility.**
   **Paths:** Restored Gradle project and CI workflow.
   **Why:** Neither the local command nor historical CI reached Gradle compilation.
   **Solution:** Run the wrapper in a supported JDK/Android SDK environment and record the actual result. Treat dependency compatibility as unverified until then.
   **Status:** Verified that no successful build evidence is available.

### P1 — Stabilize voice, privacy, and test foundations

1. **[VERIFIED] Make microphone ownership lifecycle-safe and cancellable.**
   **Path:** `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Why:** Recognition is not cancelled on pause/stop and the UI has no explicit cancel path.
   **Solution:** Add a single-session state machine; stop/cancel on loss of foreground; guard stale callbacks; cover permission denial, service errors, and recreation.
   **Status:** Verified in prior snapshot.

2. **[VERIFIED] Add a minimal test suite and reliable CI checks.**
   **Paths:** `app/src/test/**`, `app/src/androidTest/**`, `.github/workflows/build.yml`.
   **Why:** No tests existed and CI did not reach the build.
   **Solution:** Test command/policy logic and session transitions as JVM tests; add focused UI/permission instrumentation tests; run `testDebugUnitTest` plus `assembleDebug` in CI.
   **Status:** Verified in prior snapshot.

3. **[VERIFIED] Document voice-service limits and privacy behavior.**
   **Paths:** `app/src/main/java/com/aria/assistant/MainActivity.kt`, `app/src/main/AndroidManifest.xml`, `README.md`.
   **Why:** An `id-ID` request is not proof of offline or Indonesian service availability.
   **Solution:** Test supported devices and airplane-mode operation; disclose service behavior; provide robust unavailable/offline states.
   **Status:** Verified gap; exact service behavior is device-dependent.

### P2 — Build the core assistant pipeline

1. **[VERIFIED absence in prior snapshot] Add typed intent classification, permissions, confirmation, and execution boundaries.**
   **Paths:** New command/policy/executor code under the restored app source tree.
   **Why:** Recognized text currently is only displayed; no command is classified or executed.
   **Solution:** Implement the modular flow in Section G. Begin with a small allowlist of harmless commands; clarification for ambiguity; explicit confirmation for consequential actions; reject unsupported actions.
   **Status:** No such modules existed in prior snapshot.

2. **[VERIFIED absence in prior snapshot] Add Indonesian speech output and truthful result reporting.**
   **Paths:** New TTS/response layer; `app/src/main/java/com/aria/assistant/MainActivity.kt`.
   **Why:** No TTS exists and execution outcomes are not modeled.
   **Solution:** Add lifecycle-safe Android TTS, check Indonesian voice availability, and speak/display distinct success, failure, and uncertain outcomes.
   **Status:** No TTS or execution results existed.

3. **[VERIFIED absence in prior snapshot] Prototype local AI on target hardware before adoption.**
   **Paths:** New local-inference adapter/model-management code, only after baseline is stable.
   **Why:** The project has no inference engine, and 4 GB RAM limits viable model sizes.
   **Solution:** Benchmark a 1B–2B 4-bit CPU-first candidate with short context using llama.cpp or another justified runtime. Measure memory, speed, thermals, and battery; do not make cloud AI the replacement for local inference.
   **Status:** No local model/runtime existed; performance is a hypothesis pending device benchmarks.

### P3 — Optimize and extend carefully

1. **[HYPOTHESIS] Evaluate offline speech recognition if system-service behavior is insufficient.**
   **Paths:** New speech adapter/model asset configuration.
   **Why:** Offline support and Indonesian quality are not guaranteed by the existing API usage.
   **Solution:** Compare platform on-device recognition against Vosk/sherpa-onnx on actual hardware for accuracy, latency, memory, package size, and model licensing.
   **Status:** Requires device testing; no offline engine existed.

2. **[HYPOTHESIS] Add opt-in contextual memory and online-service integrations.**
   **Paths:** New storage/network adapters and manifest/network configuration.
   **Why:** Neither feature existed in the prior snapshot; both increase privacy and maintenance scope.
   **Solution:** Add only with clear data-flow disclosure, least-privilege permissions, retention/deletion controls, secure local storage, and no embedded API credentials.
   **Status:** Future capability, not a current defect.

3. **[HYPOTHESIS] Tune model/runtime and app memory after measurements.**
   **Paths:** Model config, inference adapter, CI/device benchmark setup.
   **Why:** Performance cannot be inferred reliably from model parameter count alone on the Helio G85.
   **Solution:** Profile peak RAM, cold-start, generation speed, battery, thermal throttling, and low-memory behavior before increasing context or model size.
   **Status:** Requires target-device measurements.

## Build and CI Evidence

- Current command attempted: `./gradlew assembleDebug` — **failed**, exit 127, because `./gradlew` is absent.
- Current checkout: no `settings.gradle.kts` or root `build.gradle.kts`; `gradle` and `adb` are not on `PATH`, and `ANDROID_HOME`/`ANDROID_SDK_ROOT` are unset.
- Latest historical workflow run: [49727956461](https://github.com/kumkuma-site122/ARIA-V2-Android/actions/runs/49727956461) — **failed** at `chmod +x gradlew`; Gradle build and upload were skipped.
- Historical source/configuration review: static inspection only. No historical APK build was run, so compilation of the previous Kotlin/Gradle setup remains **unverified**.
- No unit tests, instrumentation tests, or test results were found.
- No dedicated secret-scanning, CodeQL, or parallel-validation tool was available in this audit environment. Static inspection found no API keys or credentials in the inspected prior snapshot.
