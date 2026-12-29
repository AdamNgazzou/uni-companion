# Demo on another laptop

How to open and run the Android project on a laptop that isn't yours, and what to do in the ten-minute oral. Everything needed is on GitHub: <https://github.com/AdamNgazzou/uni-companion>.

The demo uses the two demo accounts. They run entirely from the phone's own database, so on the day you need **no server, no internet and no laptop of yours**. Internet is needed only once, the day before, for the downloads.

## What to bring

- Your Android phone with a charged battery.
- A USB cable that carries data (not a charge-only cable). Bring a USB-C to USB-A adapter if the laptop has only one kind of port.
- This page, on your phone or on paper.

## The day before: set up the laptop (about 45 minutes)

Do all of this on your friend's laptop, on a good internet connection.

### 1. Install Android Studio

1. Download Android Studio from <https://developer.android.com/studio> and install it with the default options.
2. Open it. On the setup wizard, choose **Standard** and accept the licences. It downloads the Android SDK (2–3 GB). Wait until it says **Finish**.

### 2. Get the project

Pick one of these two.

**With Git** (if `git --version` works in a terminal). In Windows, open **Command Prompt** and run:

```bat
cd %USERPROFILE%\Documents
git clone https://github.com/AdamNgazzou/uni-companion.git
```

The project is now in `Documents\uni-companion`.

**Without Git:** open <https://github.com/AdamNgazzou/uni-companion>, then **Code → Download ZIP**. Right-click the ZIP → **Extract All…** into `Documents`. The folder may be called `uni-companion-main`; that's fine.

### 3. Open the Android project

1. In Android Studio: **File → Open…** (or **Open** on the welcome screen).
2. Select the **`android`** folder **inside** the project (`Documents\uni-companion\android`), not the `uni-companion` folder itself. Click **OK**.
3. If asked, click **Trust Project**.
4. Wait for **Gradle sync** to finish: watch the progress bar at the bottom right. The first time it downloads Gradle and the libraries (5–10 minutes). It's done when the bar disappears and the **Build** panel shows no red errors.

If Android Studio asks which JDK to use: **File → Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** → choose the bundled one (**jbr-17** or newer), then click **Sync Project with Gradle Files** (the elephant icon at the top right).

### 4. Prepare your phone (once)

1. On the phone: **Settings → About phone → tap Build number 7 times** until it says you are a developer.
2. **Settings → System → Developer options** (on some phones it's directly under Settings): turn on **USB debugging**.
3. Plug the phone into the laptop. On the phone, tap **Allow** on "Allow USB debugging?", and tick "Always allow from this computer".
4. In Android Studio, the device list at the top (next to the green ▶) now shows your phone's name. If it doesn't, unplug and replug, and set the phone's USB mode to **File transfer**.

### 5. Rehearse once

1. Press the green **Run ▶** button (or **Shift+F10**). The first build takes 1–3 minutes; the app then opens on your phone.
2. Walk through the oral script below once.
3. Close Android Studio. Next time, the project opens and runs in under a minute, with no internet.

Before running, it's best to remove the copy of the app that's already on your phone (long-press its icon → Uninstall). Android Studio installs a debug build that is signed differently, so Android would otherwise refuse to replace it. Android Studio offers to uninstall it for you if you forget.

## On the day

1. Open Android Studio. The project is in the recent list; click it.
2. Plug in your phone, check its name shows in the device list.
3. Press **Run ▶**.
4. Show the code when the teacher asks; see "What to show in the code" below.

### Oral script (about ten minutes)

1. Tap **I already have an account** and sign in as the student: `amina.benali@horizon.tn` / `Student123`. In the **You** tab there is no "Add a course" row.
2. **Learn → Discover → Mobile Development.** Tap **Join this course**. Play the **Welcome audio**, play the **Introduction video**, open the **Course manual (PDF)**. In the reader, tap **Open in another app**: that's the implicit intent.
3. **Discuss** → open the Machine Learning thread and **Add your reply**, or **Start a conversation**. On Sami's reply, **Post options** offers no Delete to a student.
4. **You → Language → Français.** Every label changes. **Language → English** puts them back.
5. **You → Sign out on this device.** Sign in as the administrator: `sami.trabelsi@horizon.tn` / `Admin123`. The **You** tab now has **Add a course**.
6. **Add a course**: type a title and a description, tap **Add course**. Go back to **Learn → Discover**: the new course is in the list, because it was inserted into SQLite.
7. **Discuss** → the Machine Learning thread → **Post options** on Amina's question → **Delete as moderator** → confirm. It shows "Deleted contribution". Only an administrator gets that option for someone else's message.

The AI tools (summary, quiz, tutor) need the .NET server, so they're not part of the offline demo. If you sign in with the demo accounts, those rows are simply not shown.

### What to show in the code

All under `android/app/src/main/`, in the **Project** panel on the left (switch its view to **Android** if needed):

| Course topic | Where to open it |
| --- | --- |
| Activities and lifecycle | `java/.../LoginActivity.java`, `CourseActivity.java` (`onCreate`, `onPause`) |
| XML views and styles | `res/layout/activity_login.xml`, `res/values/themes.xml` |
| Click events | `LoginActivity.java` (`setOnClickListener`) |
| Explicit intents | `LearnFragment.java` → `new Intent(..., CourseActivity.class).putExtra(Session.COURSE_ID, …)` |
| Implicit intent | `ReaderActivity.java` → `openElsewhere()` (`Intent.ACTION_VIEW` with FileProvider) |
| Menu | `res/menu/language.xml`, used in `YouFragment.java` (`PopupMenu`) |
| Tabs (Fragments) | `MainActivity.java`, `res/menu/tabs.xml` |
| Language resources | `res/values/strings.xml` and `res/values-fr/strings.xml` |
| Density-qualified images | `res/drawable-mdpi` … `res/drawable-xxxhdpi` (`mascot.png`, `logo.png`) |
| Audio and video | `res/raw/welcome.wav`, `res/raw/intro.mp4`, played in `CourseActivity.java` |
| SQLite database | `CompanionDb.java` (`onCreate`, `onUpgrade`, queries) |
| Two roles | `AccessPolicy.java`, used in `YouFragment.java`, `PostControls.java`, `AdminActivity.java` |
| Unit tests | `app/src/test/.../AccessPolicyTest.java`, right-click → **Run** |

The written hand-in is `docs/course/uni-companion-miniprojet.pdf`.

## If something goes wrong

| Problem | Fix |
| --- | --- |
| Sync fails with a network error | Check the internet connection, then click **Sync Project with Gradle Files** (elephant icon). |
| "Gradle JDK" or "Java version" error | **File → Settings → Build Tools → Gradle → Gradle JDK** → the bundled **jbr-17**; sync again. |
| "SDK location not found" | **File → Project Structure → SDK Location** → use the default Android SDK path Android Studio offers; or open **Tools → SDK Manager** once and click **OK**. |
| Phone not in the device list | Replug the cable, accept the USB debugging prompt on the phone, set USB mode to **File transfer**, or try another cable or port. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The app from GitHub is still on the phone. Uninstall it (long-press icon → Uninstall), then Run again. |
| "Install Android SDK Platform 34" prompt | Click the link in the message; it installs it. |
| No phone at all | **Tools → Device Manager → Create Virtual Device** → Pixel → a system image with API 34 → Finish, then Run on it (another 1.5 GB download; do it the day before). |
| You opened the wrong folder (no ▶ Run app) | **File → Close Project**, then open the **`android`** folder itself. |

## After the oral

- Delete the project folder from your friend's laptop if they want the space back (`Documents\uni-companion`). Android Studio's downloads live in `%LOCALAPPDATA%\Android\Sdk` and `%USERPROFILE%\.gradle`.
- On your phone you can turn USB debugging off again.
