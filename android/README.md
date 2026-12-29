# Uni Companion — Android course version

Java project for the mobile-development mini-project. Android Studio itself is not installed on this PC. The JDK and the Android SDK are. Lab 1 still asks you to install Android Studio; when you do, point it at the SDK that is already at `C:\Users\LENOVO\AppData\Local\Android\Sdk`.

Open this Windows copy, which already compiled:

`C:\Users\LENOVO\dev-tools\uni-companion-android`

The sources in the repository (`android/`) are the same content. Gradle fails if it is started directly on the WSL path (`Incorrect function`), so use the Windows folder for Run.

Demo accounts, also printed on the sign-in screen:

- Student: `amina.benali@horizon.tn` / `Student123`
- Administrator: `sami.trabelsi@horizon.tn` / `Admin123`

What the oral can show, in order:

1. "I already have an account", then sign in as Amina. In the You tab there is no "Add a course" row.
2. Learn → Discover → Mobile Development. Join the course, then play the audio, play the video, and open the PDF manual.
3. Send a discussion message. There is no Delete button.
4. You → Language → Français (a menu from `res/menu/language.xml`). The labels change. Language → English puts them back.
5. Sign out. Sign in as Sami. You → "Add a course" is visible.
6. Add a course. Go back to Learn → Discover: it is in the list, because it was inserted into SQLite.
7. Open Machine Learning and delete a message. Only an administrator gets that button.

The React Native app stays in `mobile/`. This Android app uses its own SQLite database so the demo does not need the .NET server.

The introduction video is a short free sample clip (`res/raw/intro.mp4`, from samplelib.com) used only to show a video resource. The logo, the welcome tone, and the manual PDF were generated for this project.

Every push that touches `android/` is built on GitHub (`.github/workflows/android.yml`): `assembleDebug` and the unit tests. The debug APK is attached to the run as `uni-companion-debug-apk`. On pull requests a second job opens each screen on an emulator (`app/src/androidTest/.../ScreensTest.java`) and attaches the screenshots as `screens`. `C:` is nearly full, so CI is the default build.

To build locally, copy the sources to the Windows folder first (never edit that copy):

```bash
scripts/sync-android-windows.sh
```

Then build from a Windows terminal:

```bat
C:\Users\LENOVO\dev-tools\build-unicompanion.bat
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

An emulator named `uni_companion` (Android 34) is already on this PC. From a Windows terminal:

```bat
C:\Users\LENOVO\AppData\Local\Android\Sdk\emulator\emulator.exe -avd uni_companion
```

The oral script was run on that emulator. App data was cleared afterward, so the next launch seeds the two accounts and the two courses again.

The hand-in document is `docs/course/uni-companion-miniprojet.pdf`.
