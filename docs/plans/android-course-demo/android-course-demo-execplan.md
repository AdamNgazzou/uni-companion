# Android course demo for Uni Companion

## Purpose / Big Picture

Uni Companion already exists as a React Native app (`mobile/`) and a .NET backend (`backend/`). The mobile-development mini-project is graded in a 10-minute oral. The brief asks for a React Native application with two user types, styled views and events, navigation, qualified resources (language, density, strings, images, audio, video, an external PDF), and a database. The same topic also has to exist as an Android Studio project, because the course labs are Android-native.

This unit adds that Android version, in Java, using the techniques the labs and chapters actually teach: activities, XML views, click listeners, explicit and implicit intents, resource qualifiers, and SQLite. It also adds the PDF the teacher asked for: topic, actors, use-case specifications, a class diagram, and an entity-association diagram.

A teacher can see it worked by opening `android/` and signing in as a student and as an administrator. The student can open a course, enroll, play the audio, play the video, open the PDF manual, and post. The administrator can add a course and delete a post. The student cannot. French strings appear after the language menu. `docs/course/uni-companion-miniprojet.pdf` is the document to hand in.

## Progress

- Android Studio the IDE is not installed. The Windows JDK 21, Android SDK platforms 30/34/36, build-tools, and an Android 34 system image are installed.
- `android/` is the Java course app. `docs/course/uni-companion-miniprojet.pdf` is the hand-in (5 pages, rendered and read).
- Gradle on the WSL path failed with `java.io.IOException: Incorrect function`. The same sources copied to `C:\Users\LENOVO\dev-tools\uni-companion-android` built there.
- Receipt: `assembleDebug` and `test` succeeded. Debug unit tests: AccessPolicyTest 3, PasswordHasherTest 3, 0 failures. APK: `C:\Users\LENOVO\dev-tools\uni-companion-android\app\build\outputs\apk\debug\app-debug.apk`.
- No AVD existed. Created `uni_companion` from `system-images;android-34;google_apis;x86_64` and booted it headless. Installed the APK and walked the oral script: Amina has no Administrator button, joins Mobile Development, audio and video play (a video frame rendered), the PDF manual opens, her post has no Delete, Français switches the labels, logout returns to sign-in, Sami sees Administrateur, adding Networks shows it on the home list, and deleting a Machine Learning post leaves one post.
- Material buttons were the platform default (gray, all caps). They now use `PrimaryButton`, and Delete uses the orange accent with normal case. Rebuild of `assembleDebug` and `test` succeeded in 31s. Reinstall showed "Manuel du cours (PDF)", "Audio d'accueil", and "Vidéo d'introduction".
- App data on that AVD was cleared after the walk, so the next launch reseeds. Not committed. Teamboost was not called.
- Active unit is complete. Technically complete, operationally validated on the emulator, quality bar met for the oral. Android Studio is still not installed. Next is the person starting `uni_companion` or opening the Windows folder.

## Surprises & Discoveries

- Lab 1 tells students to choose Java, not Kotlin. Labs 2 and 3 teach XML views, `OnClickListener` / `android:onClick`, and explicit plus implicit intents. Chapters cover resource qualifiers, menus, and SQLite. Room and Jetpack Compose are not in the course PDFs. The Android app follows that path so it can be explained in the oral.
- The Android SDK on this machine is the Windows SDK (`C:\Users\LENOVO\AppData\Local\Android\Sdk`). A Linux Gradle process cannot run its `.exe` build-tools. Compilation has to go through Windows `java.exe` and `gradle.bat`.
- `mobile/android/` is gitignored. That path is Expo's generated native project. The course project lives at the repository root in `android/`.
- The React Native app already has Expo Router / React Navigation, an Admin role, remote PostgreSQL, and PDF reading. It does not have language qualifiers, an audio resource, or a video resource. Those gaps stay in the React Native app for this unit.

## Decision Log

- Current checkout, not a worktree. The tree was clean on `main`, and the Android project has to sit beside `mobile/` in the folder that will be opened for the exam.
- Java, XML, intents, and SQLite. Not a line-by-line port of the AI tutor, quizzes, or worker. The oral grades the course checklist, and the demo must run with the phone offline.
- Local files only. No Teamboost task, no commit, no push, no gist, unless that is asked for later.
- Passwords are stored as SHA-256 hashes. Demo accounts are printed on the login screen because the oral is ten minutes.
- Claude second opinion was not run. The course PDFs already choose the stack, and the exam date does not leave room for a second implementation path.
- Dynamic material buttons use the same `PrimaryButton` style as Join and Send. A plain `new Button()` was all caps and gray, which the emulator walk showed. Delete keeps a compact orange button so it stays on the post row.

## Context and Orientation

Repository: `/home/lenovo/projects/mobile-project` on `main`, even with `origin/main`.

Course sources, read only: `/mnt/c/Users/LENOVO/Downloads/mobiledev/` (labs 1–3, chapters 1–2, 4–5, 5–6, React Native lab 2, project list). Teacher on those sheets: Malek Ben Salem.

Product already in the repo:

- `mobile/` — Expo SDK 58 React Native app. Navigation is Expo Router on top of React Navigation.
- `backend/` — ASP.NET Core API, PostgreSQL, study worker. Not started for this demo.

New work:

- `android/` — the Android Studio project.
- `docs/course/uni-companion-miniprojet.pdf` — the hand-in document.

Fictional school name already used by the React Native app: Horizon University.

Demo accounts, seeded in SQLite on first launch:

- Student: `amina.benali@horizon.tn` / `Student123`
- Administrator: `sami.trabelsi@horizon.tn` / `Admin123`

### Non-negotiable constraints

- Do not call Teamboost or write tasks or documents there.
- Do not edit `mobile/` or `backend/` in this unit.
- Do not create `mobile/android/`.
- Do not require the .NET API, Mailpit, or a network connection for the Android demo.
- Keep the React Native visual identity's blue `#075BFF` and orange `#FF982E` so the two apps are obviously the same product.

### Scope / out of scope

In scope: two roles, views, styles, events, explicit intents between activities, one implicit intent to open the PDF, `values/` and `values-fr/`, density-qualified logo bitmaps, one audio file, one video file, one PDF manual, SQLite tables for users, courses, enrollments, posts, and materials, unit tests for the role rules, the specification PDF.

Out of scope: Kotlin, Compose, Room, Firebase, the AI study engine, community moderation beyond deleting a post, phone push, production signing, Teamboost, GitHub publication.

## Plan of Work

1. Add the Gradle project and Java sources under `android/`.
2. Add qualified resources, generated logo sizes, a generated wav, a short mp4, and a one-page manual PDF in assets.
3. Add JVM unit tests for `AccessPolicy` and `PasswordHasher`.
4. Compile with the Windows JDK and the installed SDK: `assembleDebug` and `test`.
5. Write `docs/course/uni-companion-miniprojet.pdf` and inspect rendered pages.
6. Leave run steps in `android/README.md`.

### Mission anchor

Scope is the course checklist above. Quality bar: a student build the author can explain from the labs, with both roles visibly different. Stop when the APK is built or the compile blocker is recorded, and the PDF contains the five required sections. Local only. No deploy.

### Runtime

Android Studio is optional for writing and compiling. It is the comfortable way to press Run during the oral.

From a Windows terminal, after Android Studio or the SDK is available:

```bat
cd \\wsl.localhost\Ubuntu\home\lenovo\projects\mobile-project\android
gradlew.bat assembleDebug test
```

SDK path written for this PC in `android/local.properties` (not for source control): `C:\Users\LENOVO\AppData\Local\Android\Sdk`.

JDK: `C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot`.

The debug APK, once built, is `android/app/build/outputs/apk/debug/app-debug.apk`.

Oral order: login as Amina, open Mobile Development, enroll, play audio, play video, open the manual, send a post, switch the menu to Français, log out, login as Sami, add a course, delete a post. Confirm Amina has no Administrator button.

## Validation and Acceptance

### Testing-strategy checkpoint

- Touched surfaces: new local Android application, SQLite schema, role checks, course PDF. The .NET backend, React Native app, and Teamboost integrations service are not touched.
- Risk class: role isolation. A student must not moderate posts or add courses. Wrong-password login must fail. This is local demo data, not a production credential store.
- Required validation: `assembleDebug` so the project is a real Android build; JVM unit tests for `AccessPolicy` and `PasswordHasher`; read of the specification PDF pages after render.
- Emulator validation, done once: the oral script on AVD `uni_companion`. A Samsung phone is still unused. Instrumented UI tests were not added.
- Release smoke required: no. This is not a shipped backend release. The oral walkthrough above is the acceptance script.

The TeamBoost Integrations commands `make format` and `make check` do not apply to this unit.

### Autonomy and hard gates

Local file creation in this checkout is authorized. Pause for Teamboost writes, commits, push, gist or other publication, installing Android Studio, and any destructive git command.

### Stop rule

Stop and record a blocker if the Windows SDK cannot compile the project. Do not switch languages or frameworks to get a green build. Do not mark the oral as done until a person has run the walkthrough on a device or emulator.

## Interfaces and Dependencies

- Android Gradle Plugin 8.5.2, Gradle 8.7, `compileSdk` 34, `minSdk` 21 (the lab's API level), Java 8 language level, AndroidX AppCompat.
- No network permission. The PDF manual is opened with `ACTION_VIEW` through `FileProvider`.
- Domain types: `User`, `Course`, `Post`, `Material`. Persistence: `CompanionDb`. Rules with no Android dependency: `AccessPolicy`, `PasswordHasher`.

## Artifacts and Notes

- Course brief, as given: two user types, views with styles and events, navigation, qualified resources, a database, and a PDF with topic, actors, use cases, class diagram, and entity-association model.
- Evaluation dates on the brief: 8 December 2026 and 11 December 2026.
