# FitPlan – Progress log

Living document so a new session can continue the work. Update after every pushed sub-step.

## Plan (milestones)
1. [x] Minimal app that builds in CI, signed release APK, "latest" GitHub Release, self-updater.
2. [x] Data model + exercise library (150+ exercises, Hebrew names/cues).
3. [x] Onboarding questionnaire (9 steps).
4. [x] Program generator (rule-based, evidence-based) + unit tests.
5. [x] Home / program view / exercise swap / regenerate.
6. [x] Workout mode (logging, rest timer service + notification, PRs, summary).
7. [x] Progress (history, charts, weekly volume, body weight, streaks, weekly report, backup export/import).
8. [x] Exercise animations (stick figure) + muscle map.
9. [x] Remote config (remote/config.json), guide screen, polish, README.

## Tech notes
- Kotlin 2.1.21, AGP 8.10.1, Gradle 8.14.3 (no wrapper; CI uses gradle/actions/setup-gradle), compileSdk 35, minSdk 26.
- Package `com.fitplan.app`. Manual DI in `FitPlanApp`.
- Signing: `app/signing/app.jks`, alias `fitplan`, passwords in `app/build.gradle.kts`.
- versionCode = GITHUB_RUN_NUMBER. Release tag `latest`, release name "FitPlan build N" (updater parses N).
- UI is forced RTL in `FitPlanTheme`. Font: Rubik (OFL) in res/font.
- Local build: Android SDK at /root/android-sdk (local.properties is git-ignored). `gradle assembleRelease`, `gradle testReleaseUnitTest`.

## Log
- Step 1: project skeleton, theme, icon, animated splash, UpdateManager + dialogs, CI workflow.
- Step 2: domain model (`model/`), exercise library (`library/`, 196 exercises, Hebrew cues, ladders for bodyweight progressions), LibraryTest.
- Step 3: `engine/` – Rules (remote-tunable), TimeModel, ProgramGenerator (templates per day type, exercise selection with ladders/limitations/variety, greedy set allocation with concave utility, time budget, frequency phase, prescription). GeneratorTest checks 750 profile combinations.
- Step 4: Room DB (`data/db`), Repository (profile/program JSON in DataStore, sessions/sets, PRs, backup export/import), RemoteConfig (remote/config.json), Progression (double progression, deload, ladder level-up, dumbbell cap), Reports (weekly report, streaks, charts series). ProgressionTest.
- Step 5: onboarding UI (`ui/onboarding`), input components, AppViewModel, rest timer foreground service (`timer/`), code-drawn exercise animations (`anim/`: IK figure, 52 motion archetypes, DrawOps shared with AnimationRenderTest which writes build/anim-preview.svg) and muscle map. NOT yet wired into MainActivity (next: AppRoot navigation + screens).

### Step 6 — Main screens (not yet wired)
- Added Today, Program (swap sheet, weekly volume, reasoning), Workout (set editor, rest banner, PR celebration, swap/skip/level-up, warm-up), session summary with confetti, Progress (overview/weekly report/volume bars, per-exercise charts, body weight, history), custom Canvas charts.

### Step 7 — App wired together
- Settings (units, backup export/import via SAF, updates, privacy, disclaimer, reset), Guide (9 topics), AppRoot with NavHost + code-drawn bottom bar, MainActivity uses AppRoot (splash kept until data loads; update prompts suppressed during a workout).

### Step 8 — Visual verification & fixes
- Robolectric + Roborazzi screenshot test (app/src/test/.../screenshots/ScreensTest.kt), excluded from CI; run locally:
  `gradle testDebugUnitTest -Pscreenshots --tests '*ScreensTest*'` → PNGs in app/build/shots/.
- Fixed bidi: numeric expressions (6–10, 45×8, 4+, +2.5%) wrapped in LTR isolates via ui/components/BidiText.kt `Text` wrapper (all screens use it).
- Finish button in workout top bar; questionnaire infers equipment choices when editing old profiles.

### Step 9 — Milestones complete
- remote/config.json (empty, valid) + remote/README.md + RemoteConfigTest; Hebrew README with install guide; bird-dog animation.
- CI green; release `latest` = FitPlan build 10.
- Ideas for later: more motion archetypes for exercises that share a generic motion, per-exercise notes, home-screen widget.
