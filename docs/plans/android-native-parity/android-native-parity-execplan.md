# Native Java Android app that matches the React Native app

Status (2026-12-29): complete. Units 0–7 merged; a phone walk against the running API is left to the person.

## Purpose / Big Picture

The person tested the React Native app (`mobile/`) and calls it the best version: design, flows and features. The Java course app (`android/`) is a small offline demo with six activities and a plain look. They want the Android Studio project to look and behave like the React Native app.

Done means: a person installs the debug APK built from `android/`, signs in, and sees the same Learn / Discuss / You app as in Expo Go. That includes the same colours, Nunito type, star art, Lucide icons, cards, buttons, and the course, reader, study, practice, tutor, discussion and account flows. When the .NET API is reachable it shows real data. When it isn't, the app opens on its local SQLite copy (cached data, otherwise the seeded demo) and says it is offline.

The course requirements still hold, because `android/` is the graded mini-project. Those are Java, XML views, click events, explicit and implicit intents, `values/` + `values-fr/`, density-qualified images, audio, video, a PDF manual, SQLite, and student + administrator roles (`docs/plans/android-course-demo/android-course-demo-execplan.md`, « Surprises & Discoveries »: Lab 1 requires Java, labs teach XML views and intents, Room and Compose are not taught).

This replaces the decision in `docs/plans/android-rn-parity/android-rn-parity-execplan.md` (« generated build of `mobile/`, not a rewrite »). That route produces React Native code, which does not meet the Java requirement. The person chose the rewrite on 2026-12-29.

## Non-goals

- No change to `mobile/` or `backend/` behaviour. If a backend gap blocks a screen, it is recorded here and the screen falls back to offline; it is not fixed in this workstream.
- No Kotlin, Compose, Room, React Native, Flutter or WebView-rendered screens.
- No remote push (FCM / Expo push). Activity uses polling and local notifications only.
- No pixel-identical guarantee. The target is the same design system and flows, checked side by side against Expo Go.
- No second design. `DESIGN.md`, `mobile/src/theme.ts` and `mobile/src/ui.tsx` are the authority.

## Owner decisions (2026-12-29)

- Java + XML views, matching the React Native design and features.
- Data: the .NET backend when reachable, with a SQLite fallback.
- Current checkout `/home/lenovo/projects/mobile-project`, not a worktree.
- Branch + PR on `AdamNgazzou/uni-companion`, merge on green.

## Context

Governing files: `DESIGN.md`, `PRODUCT.md`, `mobile/AGENTS.md` (read-only reference here), `backend/ARCHITECTURE.md`, `android/README.md`. There is no root `AGENTS.md` and no testing guide, so this plan carries its own proof per unit.

Risk class: **auth + persistence** (access/refresh tokens on device, an offline cache that must not leak another account's data), plus a UI rewrite with a wide surface.

What exists now:

- `mobile/src/app/` has 26 routes: tabs `index` (Learn), `discuss`, `profile` (You), and stack screens `auth`, `course`, `material`, `reader`, `study`, `job`, `practice`, `attempt`, `tutor`, `revision`, `progress`, `history`, `saved-items`, `thread`, `compose`, `my-discussions`, `reports`, `blocked`, `activity`, `activity-settings`, `reminders`, `phone-notifications`, `settings`. Feature logic lives in `mobile/src/features/*`, and the API client is in `mobile/src/api/client.ts` (access token in memory, refresh token in secure storage, single-flight refresh on 401).
- Design tokens are in `mobile/src/theme.ts` and the shared components in `mobile/src/ui.tsx`. Assets (Nunito, star art) are in `mobile/assets/`.
- The backend is ASP.NET Core under `/api/v1` on `http://localhost:5080` (`backend/scripts/dev.py`). Groups: `accounts` (login, register, refresh, logout, me, change-password), `courses` (list, preview, join, search, recognition), `materials` (content, version pages), `community/posts` (posts, replies, vote, resolution, subscription, report, block), `learning` (progress, revision, reminder), `activity`, `study-jobs`, `quizzes`, `practice`, `tutor/conversations`, `bookmarks`.
- `android/` is Java, `minSdk 21`, `compileSdk 34`, Java 8 source level, and depends only on `appcompat`. It has 6 activities, `CompanionDb` (SQLite), `AccessPolicy`, `PasswordHasher` and 2 JVM tests. Gradle has to run from the Windows copy `C:\Users\LENOVO\dev-tools\uni-companion-android` (it fails on WSL paths with `Incorrect function`).
- CI: `.github/workflows/backend.yml` only. Nothing builds `android/`.
- The disk file for WSL lives on `C:`, so WSL can only grow by what `C:` has free.

### Solution shape

Use the smallest stack the course can explain:

- Activities for each stack screen, plus one `MainActivity` that hosts the three tabs as Fragments with `BottomNavigationView`.
- XML layouts and Material Components (`com.google.android.material`) restyled to the tokens. Nunito goes in `res/font/` and the Lucide icons used are converted to vector drawables.
- Network calls use `HttpURLConnection` + `org.json` on an `ExecutorService`, with results posted to the main thread. No Retrofit, OkHttp or RxJava, which keeps disk use and the oral explanation small.
- Tokens: the refresh token is stored in `EncryptedSharedPreferences` (`androidx.security:security-crypto`), and the access token is kept in memory. Single-flight refresh, as in `mobile/src/api/client.ts`.
- One `Repository` per area. Each reads from the API, writes into SQLite (`CompanionDb`, extended), and reads from SQLite when the request fails for network reasons. Cached rows are keyed by account id and cleared on logout. Seeded demo rows are used only when no account has ever signed in.
- PDF pages: use the backend's rendered page endpoint when online, and `android.graphics.pdf.PdfRenderer` on cached or bundled files offline.
- Kept from the course app: roles via `AccessPolicy`, `values-fr/`, density images, the audio, video and PDF manual, and the implicit intent for the PDF.

Deliberately not added: dependency injection, a navigation library, an image-loading library, WorkManager (unless Unit 6 proves polling needs it), and a generic sync engine. The offline mode is read-mostly. Writes made while offline are refused with a clear message instead of being queued. The exception is the community and practice drafts the React Native app already keeps locally.

### How we'll see it working

The only production here is the person's phone. Working means the side-by-side walk in each unit matches Expo Go. Failing shows up as a crash (logcat), a screen stuck loading, or the offline banner appearing while the API is up. Read these with `adb logcat` on the emulator or phone.

### Testing-strategy checkpoint

This is adapted from the testing-strategy skill. Its FastAPI, Mongo and webhook layers don't apply to this repo.

- Touched surfaces: `android/` only (UI, `ApiClient`, token store, `CompanionDb` cache, roles). It consumes the existing `/api/v1` contract and doesn't change it.
- Risk class: **auth / credentials on device** (security-critical) and **persistence** (offline cache per account).
- Required validation:
  - The floor for every unit: `gradlew.bat assembleDebug test` on the Windows copy.
  - Auth proofs: JVM tests on `ApiClient` with a fake transport. Valid token passes. A 401 triggers one refresh shared by concurrent calls, then a retry. A refresh failure clears the session. A missing refresh token means sign-in is required. The refresh token is never written to SQLite, logs or plain `SharedPreferences`.
  - Persistence proofs: JVM tests on the cache layer with a fake transport and an in-memory store. Reads fall back to the cache only on `OfflineException`, never on 4xx. Account A's cache is invisible after signing in as B. Logout wipes the account's rows. The upgrade from the current schema keeps the demo seed. Instrumented SQLite tests are not run (disk). The `onUpgrade` path is proven by installing over the current APK on the emulator.
  - Role proofs: extend `AccessPolicyTest` for moderation, recognition, add-course and reports review.
  - UI: a manual side-by-side walk against Expo Go per unit, online and offline, recorded in Progress. No screenshot-diff harness; it would be new machinery that doesn't pay off for a one-person project.
- Deferred validation: physical-phone walk (needs open decision 1), performance on low-end devices, font-scale and TalkBack pass (spot check in Unit 7 only).
- Release smoke: none, there is no deployment. The Unit 7 end-to-end walk of both roles on the installed APK is the final gate.

## Interfaces and data shapes

- `ApiClient` (Java): `request(method, path, JSONObject body)`. It returns `JSONObject` / `JSONArray` and throws `ApiException(status, code)` for HTTP errors and `OfflineException` for network failures.
- Server address: set in Settings (and on the sign-in screen behind "Server"). The default is `http://10.0.2.2:5080` on the emulator. For a phone, it must be a reachable origin (LAN IP with port forwarding from Windows to WSL, or a tunnel). This is open decision 1.
- SQLite: the current tables (`users`, `courses`, `enrollments`, `posts`, `materials`) plus cache tables, each with `account_id` and `fetched_at`: `course_cache`, `post_cache`, `reply_cache`, `activity_cache`, `progress_cache`, `tutor_cache`, `bookmark_cache`, `draft`. Upgrade path: `onUpgrade` bumps the version and creates the new tables, and existing demo data is kept.

## Plan of work

Each unit ends with `assembleDebug` + `test` green in the Android CI run on the PR head and a side-by-side check against Expo Go for its screens, recorded in Progress.

**Unit 0 — Toolchain and CI.** Keep AGP 8.5.2 / Gradle 8.7 / `compileSdk 34`, move to Java 17 source level and `minSdk 23` (security-crypto needs 23). Add `.github/workflows/android.yml` (`gradle assembleDebug test`, APK uploaded as an artifact). Commit the existing course app and its docs. Add Material, security-crypto and `res/font/` Nunito. Add `scripts/sync-android-windows.sh` (a one-way rsync from `android/` to the Windows build copy) so builds stay reproducible.
Proof: the Android CI run on the PR head is green, the course app still builds, and its 6 unit tests pass.

**Unit 1 — Design system and shell.** Translate the tokens from `theme.ts` into `colors.xml`, `dimens.xml`, `themes.xml` and text appearances (body 16/24 … feature 32/36). Build the components from `ui.tsx` as styles plus a few custom views: primary button with a darker bottom edge and press compression, card, chip, list row, icon button (48dp), empty and error states, and an offline banner. Add the star art and the Lucide vectors. Build `MainActivity` with the Learn / Discuss / You tabs.
Proof: a component gallery screen (debug only) next to the Expo Go equivalents, and French strings render.

**Unit 2 — Auth and data layer.** `ApiClient`, token store, refresh, `Session`, the Repository base, the cache tables, the offline banner, and the server address setting. Port the sign-in / register / forgot-password flows from `features/auth-screen.tsx`, keeping the offline demo login for the oral.
Proof: JVM tests for refresh single-flight, a 401 → refresh → retry, a refresh failure → signed out, offline → cache read, and logout clearing the account's cache. Manual check: sign in online, kill the API, reopen, and the cached data shows with the banner.

**Unit 3 — Learn.** Learn tab (courses, resume item, progress), course preview / join, course detail with sections and tools, material list, reader (rendered pages + `PdfRenderer` fallback), saved items, and admin recognition and the add-course flow for administrators.
Proof: a side-by-side walk of Learn → course → reader against Expo Go, plus an offline walk.

**Unit 4 — Discuss.** Feed (sort, vote, anonymous author display), thread with replies, compose (anonymous toggle, draft), my discussions, follow / mute, helpful / resolution, report, block / blocked list, and the admin reports review.
Proof: post anonymously online and check that the author name is hidden in the feed. A student sees no moderation controls. `AccessPolicy` tests are extended.

**Unit 5 — Study, practice and tutor.** Start a study job, job progress (polling), summary / quiz, quiz attempt and result, practice tasks (hint, solution, completion, feedback), the revision queue, progress, history, and the tutor conversations with turns.
Proof: one full quiz and one practice task against the running API and worker. The tutor reply shows its source attribution. Offline, these screens show cached results and refuse new jobs with a message.

**Unit 6 — You and Activity.** Profile, settings (language, server, password change, logout, logout-all), the activity inbox with read / read-all, activity preferences, reminders (local notification at the scheduled time), and a phone-notifications screen that explains that only in-app and local notifications exist.
Proof: a reply from a second account appears in the inbox within the polling interval, and the reminder fires on the emulator.

**Unit 7 — Course hand-in and closeout.** Update `android/README.md`, the oral script, and `docs/course/build_miniprojet_pdf.py` / the PDF (class diagram and entity-association diagram for the new structure). Run the full side-by-side walk. Delete the superseded activities.
Proof: the PDF is rendered and read, the APK is installed, and both role walks pass.

Order: 0 → 1 → 2 → 3 → 4 → 5 → 6 → 7. One PR per unit on `feat/android-native-parity-<n>`, branched from `main` and merged on green.

## Idempotence and recovery

- Builds and the Windows sync can be rerun safely. The sync is one-way, so never edit the Windows copy.
- `CompanionDb.onUpgrade` creates tables only. Clearing app data reseeds the demo.
- A unit that fails halfway stays on its branch. Main only receives green units.

## Open decisions

All three were answered on 2026-12-29: the person accepted recommendations 1 and 3 and approved CI (2).

1. **How the phone reaches the API.** The Expo app uses the Metro host, and a native APK has no such host. Recommendation: a Server field with the emulator default, plus a documented `netsh interface portproxy` rule from the Windows LAN IP to WSL `:5080`. This needs the person to run one admin command. A tunnel is the alternative.
2. **CI for `android/`.** Merge on green means nothing when no check builds the app. Recommendation: add `.github/workflows/android.yml` that runs `./gradlew assembleDebug test` on `ubuntu-latest`. It also takes the compile off the full `C:` drive. This is new machinery, so it waits for the person's yes. Until then, "green" means the local Windows build + tests.
3. **Fragments.** The course labs show Activities only. Recommendation: Fragments for the three tabs, explained in the oral as the standard way to host bottom navigation. The alternative is three Activities with no transition between them.

## Progress

- [x] Unit 0 — merged in PR #2 (2026-12-29). CI green: `assembleDebug`, 6 unit tests, APK artifact.
- [x] Unit 1 — PR #3 (2026-12-29): design system, Learn / Discuss / You shell on SQLite, restyled sign-in, course and admin screens. CI green. Emulator screenshots (`screens` artifact) checked against `design/visuals-v3` and the RN components.
- [x] Batch A (Units 2, 3, 4) — PR #4 (2026-12-29): server sign-in, register, confirm, reset, server address; ApiClient with refresh, session epochs and Idempotency-Key; per-account response cache; DemoBackend over SQLite (v3: threads, replies, redaction); Learn, course preview/join, resources by chapter, material, PDF reader; Discuss feed, thread, votes, follow, bookmarks, post options, composer with drafts. CI: build, 26 unit tests, 17 emulator screenshots.
- [x] Batch C (Units 5, 6) — PR #5 (2026-12-29): study setup, job progress and results (summary, answer, quiz with drafts and retry of missed questions, practice with hints, solutions, attempts and AI feedback), attempt results, history, practice setup, tutor home and conversation, progress, revision queue, reminders, activity inbox and preferences, my discussions, saved items, hidden participants, admin reports, phone notifications, account settings; Learn bell and resume card; course and material study rows. CI: build, unit tests, 27 emulator screenshots (server screens via a test fixture backend).
- [x] Unit 7 — PR #6 (2026-12-29): README (server address, emulator and phone port proxy, oral script, build), hand-in PDF updated (topic, actors, eight use cases, class diagram, entity model with replies and response cache), rebuilt and read.

Resume here: nothing in progress. Follow-ups are in Outcomes.

## Surprises & Discoveries

- 2026-12-29: The person freed about 10 GB inside WSL, but `C:` still shows 2.1 GB until the WSL disk file is compacted (`wsl --shutdown`, then `Optimize-VHD`).
- 2026-12-29: `android/` had no `gradlew` script, only the wrapper properties. CI uses `gradle/actions/setup-gradle` with Gradle 8.7.

- 2026-12-29: `/` in WSL reports 810 GB free, but it is backed by a disk file on `C:`, which has 3.4 GB free. The real limit is `C:`.
- 2026-12-29: `mobile/src/api/runtime.ts` derives the API origin from `Constants.expoConfig.hostUri`. A native app needs an explicit origin (open decision 1).

## Decision log

- 2026-12-29: Phone push is not in the Java app. The RN app's push uses Expo's service with EAS credentials that were never set up; the Java Phone notifications screen says so and points to the in-app inbox. Reminders arrive in Activity.
- 2026-12-29: Server-generated screens (study, tutor, practice) are built in code with `ui/Page.java` from the same layouts and styles; they keep their state across rotation via `configChanges` instead of recreation.

- 2026-12-29: Discuss (Unit 4) moved into batch A, so no intermediate build has a half-working tab.
- 2026-12-29: One `Backend` interface for both the server (`ApiClient`) and the oral demo (`DemoBackend`), so each screen has one code path; the demo answers 501 `demo_unavailable` for AI features.

- 2026-12-29: The person asked for bigger steps with checks only at the end. Units 2–6 are delivered as three PRs (2+3, 4, 5+6), each validated once by CI and the emulator screenshots.
- 2026-12-29: The CI `screens` job (emulator, API 30) captures every screen on pull requests. It replaces the manual side-by-side walk for design checks; a phone walk stays in Unit 7.

- 2026-12-29: Builds and tests run on GitHub Actions (`android.yml`). The person approved it because `C:` is full. Local Windows builds remain optional.
- 2026-12-29: Server address field + Windows port proxy for the phone; Fragments for the three tabs (the person accepted the recommendations).

- 2026-12-29: Native Java rewrite, not an `expo prebuild` APK, because the course requires Java. This supersedes `android-rn-parity`.
- 2026-12-29: `HttpURLConnection` + `org.json` instead of Retrofit/OkHttp, for a smaller footprint and a simpler oral explanation.
- 2026-12-29: Offline is read-mostly, with no write queue. It meets "SQLite fallback" without a sync engine.

## Outcomes and retrospective

Shipped (PRs #2–#6, merged on green): the Java app in `android/` now has the React Native app's design system and its screens:

- Learn, course, material, reader.
- Discuss, thread, composer.
- Study setup, jobs, quiz, results, history, practice, tutor.
- Progress, revision, reminders, activity, my discussions, saved items, hidden people, reports, settings.

It talks to the .NET API with token refresh, session epochs and idempotent writes, and keeps per-account offline copies. A SQLite demo backend runs the oral with no server. The course requirements still hold. The hand-in PDF describes the new structure.

Proof: every PR's Android CI passed (`assembleDebug`, 26 JVM tests), plus the emulator screenshots (27 screens, read against the RN screens and `design/visuals-v3`). Each batch had one Codex review round; its findings were fixed or rejected with a reason in the PR.

Not done, and why:

- No remote push: Expo credentials were never set up, and the in-app inbox covers it.
- No pixel-level comparison: the screenshots were read by eye.
- No live end-to-end run against the API and AI worker: CI has no server.

Follow-ups for the person:

1. Walk the app on the phone against the running API (README, "Reaching the server").
2. Install the new APK over the old course APK once, to check the SQLite v1→v3 upgrade.
3. Compact the WSL disk file to give space back to `C:`.
