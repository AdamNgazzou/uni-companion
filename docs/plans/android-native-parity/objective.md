Deliver a native Java Android app in android/ that looks and behaves like the React Native app in mobile/: Learn / Discuss / You, the same design system (tokens, Nunito, star art, Lucide icons, components) and the course, reader, study, practice, tutor, discussion, activity and account flows, using the .NET API when reachable and a per-account SQLite cache (else the seeded demo) when offline.

Authorized target of change:
- android/, its Windows build-copy sync script, android/README.md, docs/course/ hand-in, and this plan. Optional: .github/workflows/android.yml only if the person approves open decision 2.

Source-of-truth context:
- docs/plans/android-native-parity/android-native-parity-execplan.md
- Design authority: DESIGN.md, mobile/src/theme.ts, mobile/src/ui.tsx, mobile/src/app/
- Course constraints: docs/plans/android-course-demo/android-course-demo-execplan.md

Workspace:
- Current checkout /home/lenovo/projects/mobile-project. One branch per unit, feat/android-native-parity-<n>, from main. Leave unrelated untracked files alone. The first unit's PR may include the existing untracked android/ and the docs/course and docs/plans/android-* folders, which belong to this work.

Required workflow skills:
- $build-loop for unit-by-unit delivery through PR, review and merge on green
- $execution-planning to keep the ExecPlan's Progress and Resume here true
- $testing-strategy for the auth/persistence checkpoint in each PR body
- $pr-create and $pr-review for packaging and mandatory review
- $impeccable for the side-by-side design check of each unit

Where the work stops:
- Through merge on green for each unit. Pause for: free disk on C: below 8 GB, the open decisions in the plan, admin commands on Windows (port proxy), destructive cleanup of files, and anything touching mobile/ or backend/.

Scope:
- Units 0-7 of the plan: toolchain, design system and shell, auth and data layer, Learn, Discuss, study/practice/tutor, You/Activity, hand-in and closeout.

Out of scope:
- Changes to mobile/ or backend/, Kotlin, Compose, Room, WebView screens, remote push, offline write queue, production signing, Play Store.

Done when:
- Every unit is merged with its proof recorded in the plan.
- An installed debug APK passes the side-by-side walk against Expo Go online and offline, for a student and an administrator.
- Course requirements still hold (Java, XML, intents, values-fr, density images, audio, video, PDF, SQLite, two roles), and the hand-in PDF is updated and was read after render.

Validation:
- gradlew.bat assembleDebug test on the Windows copy (and CI if approved)
- ApiClient refresh/401/sign-out tests, per-account cache isolation and logout wipe tests, AccessPolicy role tests
- Manual walks recorded in Progress

Avoid:
- Don't wrap mobile/ in a WebView or ship an expo prebuild APK as the Java app.
- Don't start Gradle on the WSL path; don't let builds fill C:.

Do not mark complete until the ExecPlan's units and receipts match this evidence.
