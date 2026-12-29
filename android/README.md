# Uni Companion — Android (Java)

The Java version of Uni Companion, with the same screens and design as the React Native app in `mobile/`:

- Learn: courses, preview and join, resources, the PDF reader, summaries, quizzes, practice labs and the course tutor.
- Discuss: threads, replies, votes, anonymous posts and moderation.
- You: progress, revision, reminders, activity, saved items, settings and the admin tools.

It is also the mini-project's Android Studio project. It uses Java, XML views, click listeners, explicit and implicit intents, `values-fr/`, density-qualified images, audio, video, a PDF, SQLite and two roles.

## Open it in Android Studio (another laptop)

The full step-by-step for the oral, with exact commands and fixes, is in [`docs/course/demo-on-another-laptop.md`](../docs/course/demo-on-another-laptop.md). In short:

1. Install Android Studio and let its first launch download the Android SDK.
2. Get the code: `git clone https://github.com/AdamNgazzou/uni-companion.git`, or Code → Download ZIP on GitHub.
3. File → Open → choose the **`android`** folder (not the repository root). Trust the project.
4. Wait for the first Gradle sync. It downloads Gradle 8.7 through the wrapper (`gradlew`) and the libraries, so it needs internet once (about 5–10 minutes).
5. Phone: Settings → About → tap Build number 7 times, then Developer options → USB debugging. Plug it in, accept the prompt, pick it in the device list, press **Run ▶**.
6. Sign in with a demo account below. No server or network is needed after the sync.

If Android Studio asks for a JDK, choose its bundled JDK (jbr-17 or newer).

## Two ways to sign in

- **The .NET server.** The app talks to the same API as the React Native app (`backend/`). Data you have read is kept per account, so it can be read again offline; nothing is written while offline. Set the server address on the sign-in screen or in You → Server.
- **The demo, with no server.** These two accounts run entirely from the local SQLite database (also printed on the sign-in screen):
  - Student: `amina.benali@horizon.tn` / `Student123`
  - Administrator: `sami.trabelsi@horizon.tn` / `Admin123`

  The demo covers courses, the PDF, audio and video, discussions and adding a course. The AI tools say they need the server.

### Reaching the server

Start the API from WSL as `backend/README.md` describes (`python3 backend/scripts/dev.py up`, then `serve`, and `worker` for the AI tools). It listens on `http://localhost:5080`. Then pick the address that matches the device:

- **Android emulator on this PC:** use the default `http://10.0.2.2:5080`.
- **Your phone on the same Wi-Fi:** forward the port once from an **administrator** Windows terminal, then set the server to `http://<your PC's Wi-Fi IP>:5080` (shown by `ipconfig`):

  ```bat
  netsh interface portproxy add v4tov4 listenaddress=0.0.0.0 listenport=5080 connectaddress=127.0.0.1 connectport=5080
  netsh advfirewall firewall add rule name="Uni Companion API" dir=in action=allow protocol=TCP localport=5080
  ```

  To undo it later: `netsh interface portproxy delete v4tov4 listenaddress=0.0.0.0 listenport=5080` and `netsh advfirewall firewall delete rule name="Uni Companion API"`.

Plain HTTP is allowed for this development server (`res/xml/network_security_config.xml`).

Phone push notifications are not in this version. The React Native app's push needs Expo build credentials, so activity and reminders appear in the in-app Activity inbox instead.

## Oral script (demo accounts, no network needed)

1. "I already have an account", then sign in as Amina. In the You tab there is no "Add a course" row.
2. Learn → Discover → Mobile Development. Join the course, then play the audio, play the video, and open the PDF manual. It opens in the app's reader; "Open in another app" is the implicit intent.
3. Discuss → open Machine Learning's thread and reply, or start a conversation. On Sami's reply, Post options offers no Delete to a student.
4. You → Language → Français (a menu from `res/menu/language.xml`). The labels change. Language → English puts them back.
5. Sign out. Sign in as Sami. You → "Add a course" is visible.
6. Add a course. Go back to Learn → Discover: it is in the list, because it was inserted into SQLite.
7. Discuss → the Machine Learning thread → Post options on Amina's question → "Delete as moderator". Only an administrator gets that option for someone else's message.

## Building

Every push that touches `android/` is built on GitHub (`.github/workflows/android.yml`): `assembleDebug` and the unit tests. Download the debug APK from the run's `uni-companion-debug-apk` artifact and install it on your phone.

On pull requests a second job opens every screen on an emulator (`app/src/androidTest/.../ScreensTest.java`) and attaches the screenshots as `screens`. The server-only screens are filled by a test fixture backend.

`C:` is nearly full, so CI is the default build. To build on this PC instead, Gradle has to run from a Windows folder (it fails on the WSL path with `Incorrect function`). Copy the sources there first, and never edit that copy:

```bash
scripts/sync-android-windows.sh
```

Then, from a Windows terminal:

```bat
C:\Users\LENOVO\dev-tools\build-unicompanion.bat
```

The debug APK is then at `app/build/outputs/apk/debug/app-debug.apk`. When Android Studio is installed, open `android/` and point it at the SDK in `C:\Users\LENOVO\AppData\Local\Android\Sdk`. An emulator named `uni_companion` (Android 34) is already on this PC:

```bat
C:\Users\LENOVO\AppData\Local\Android\Sdk\emulator\emulator.exe -avd uni_companion
```

## Where things are

- `java/.../data/`: `ApiClient` (tokens, refresh, Idempotency-Key), `Repository` (per-account offline copies), `DemoBackend` (the same API paths over SQLite).
- `java/.../ui/`: `Ui`, `Page`, `FieldView` and `CompanionButton`, the components of `mobile/src/ui.tsx`.
- One Activity per screen; `MainActivity` hosts the Learn / Discuss / You Fragments.
- `tools/`: regenerates the Lucide icons and the star mascot from `mobile/`.

The introduction video is a short free sample clip (`res/raw/intro.mp4`, from samplelib.com), used only to show a video resource. The welcome tone and the manual PDF were generated for this project. Nunito is under the SIL Open Font License (`NUNITO_OFL.txt`).

The hand-in document is `docs/course/uni-companion-miniprojet.pdf` (generator: `docs/course/build_miniprojet_pdf.py`).
