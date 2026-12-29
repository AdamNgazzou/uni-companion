# Identical Android install of Uni Companion

## Purpose / Big Picture

The person used the React Native Uni Companion app and wants the Android version a person opens to show the same features and the same design. Success is an Android install whose screens are the React Native screens: Learn, Discuss, and You, then the course, reader, study, practice, tutor, and account flows already in `mobile/src/app/`.

The Java course project in `android/` stays the graded mini-project. It is a small offline demo. Rebuilding those activities into a lookalike would not be the app the person just used, and it would replace the project needed for the oral.

## Progress

- Decision recorded: the identical Android app is a generated build of `mobile/`, not a rewrite of `android/`.
- `npx expo prebuild --platform android --no-install` finished. `mobile/android` exists and is generated. One note: install `expo-system-ui` if `userInterfaceStyle` should be native. Not required for the screens.
- NDK `27.1.12297006` installed under `C:\Users\LENOVO\AppData\Local\Android\Sdk\ndk\27.1.12297006`. The first sdkmanager call failed on a doubled quote; `install-ndk.bat` succeeded.
- APK compile is blocked. `C:` is the only drive and has about 2.7 GB free. Copying `mobile/node_modules` and compiling the React Native Android app needs several GB more. The compile was not started, so the disk was not filled.
- Active unit is blocked on free disk space. Expo Go remains the identical UI.
- The phone is not attached. API, worker, mail, and the Expo tunnel are already running for Expo Go.
- Not committed. Teamboost was not called.

## Surprises & Discoveries

- The installed SDK has platforms, build-tools, and CMake, and no `ndk/` directory. React Native in this repo pins NDK `27.1.12297006`.
- Gradle on a WSL path fails with `Incorrect function`. A native Android build has to run from a Windows path, as the course app did.
- `mobile/node_modules` is about 822 MB. The generated Android project resolves modules from that tree, so the Windows build copy has to include it.

## Decision Log

- Do not reimplement the React Native UI in the Java course app. The accepted outcome is what the person sees. The existing `mobile/` screens are that outcome. A second UI would be new machinery that cannot stay identical.
- Leave `android/` (package `tn.horizon.unicompanion`) untouched. The React Native package stays `com.adamngazzou.unicompanion`.
- Generate `mobile/android` with `npx expo prebuild`. Do not create or edit those files by hand (`mobile/AGENTS.md`).
- Local files only. No Teamboost, no commit, no push, no Android Studio install.

## Context and Orientation

Repository: `/home/lenovo/projects/mobile-project` on `main`.

What the person sees today:

- Expo Go, tunnel `exp://8lbfbci-anonymous-8081.exp.direct`, while the API on port 5080, the worker, and Mailpit on port 8025 are running.
- Tabs in `mobile/src/app/(tabs)/_layout.tsx`: Learn, Discuss, You. The other screens live under `mobile/src/app/`.
- Course demo: `android/`, Java, SQLite, no backend. Plan: `docs/plans/android-course-demo/android-course-demo-execplan.md`.

Native generation belongs in `mobile/`. The Windows SDK is `C:\Users\LENOVO\AppData\Local\Android\Sdk`. JDK 21 is `C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot`.

### Non-negotiable constraints

- Do not edit `android/` in this unit.
- Do not hand-write `mobile/android` or `mobile/ios`.
- Do not call Teamboost or commit unless the person asks.
- A phone build still needs this computer's API. The app does not contain the backend.

## Plan of Work

1. Install NDK `27.1.12297006` with the existing sdkmanager.
2. From `mobile/`, run `npx expo prebuild --platform android --no-install`.
3. Copy `mobile/` to a Windows path and run the generated `gradlew.bat assembleDebug`.
4. When a phone is attached, `adb install` that APK. Until then, Expo Go remains the way to open the same UI.

### Current tranche

Prebuild and the NDK are done. The APK compile waits for several free gigabytes on `C:`. Do not start it while free space is about 2.7 GB.

## Validation and Acceptance

### Testing-strategy checkpoint

- Touched surfaces: Expo Android generation and the local SDK. The .NET API, the React Native screens, and the Java course app are not being rewritten.
- Risk class: packaging. A bad native project fails to assemble. It does not change accounts or course data.
- Required validation: `assembleDebug` of the generated project on the Windows JDK and SDK. The resulting app is the existing Uni Companion UI (Learn, Discuss, You), checked on a phone or the tunnel already running in Expo Go.
- Deferred validation: sideload on the Galaxy. No device was attached when this unit started.
- Release smoke required: no. This is a local install of the existing app, not a production release.

The TeamBoost Integrations commands `make format` and `make check` do not apply.

### Autonomy and hard gates

Local SDK packages and generated files are authorized. Pause for Teamboost, commits, push, gists, installing Android Studio, and any edit to `android/`.

### Stop rule

Stop if prebuild or the NDK install fails, and record the blocker here. Do not switch to a hand-written Java copy of the screens to get past that blocker.
