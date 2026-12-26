# Risk-based testing for Jivana MVP

During development before MVP release, use `devDebug` for JVM, instrumentation,
Room migration and full regression testing. Select checks and checkpoints by risk.
Keep the PROD variant, its configuration and all existing tests. Story acceptance
criteria and explicit owner instructions still take precedence. Prior audit and
verification reports document the runs for their recorded commits and configurations.

## Current tooling and coverage

- [AGENTS.md](../../AGENTS.md) requires relevant checks and a focused PR to develop.
- [Root Gradle configuration](../../build.gradle.kts): `qualityCheck` runs ktlint,
  detekt and Android lint. It does not run unit tests, builds or device tests.
- [App Gradle configuration](../../app/build.gradle.kts): minSdk 26, targetSdk 36,
  compileSdk 37.0; DEV/PROD flavors and debug/release build types. Unit tests use
  JUnit Platform; instrumentation uses AndroidJUnitRunner and Compose UI tests.
  Room schemas are packaged as test assets.
- [Android CI](../../.github/workflows/android-ci.yml) runs ktlint, detekt, DEV debug
  lint, DEV JVM tests and the DEV debug APK build on JDK 17. The required
  `Quality, tests, and build` job runs on PRs and pushes to `develop` and `master`.
  The push run verifies the integrated revision after merge. The SDK Platform 37.0
  installation supports compilation. Run emulator checks separately.
- Shared tests live in `app/src/test` and `app/src/androidTest`; flavor-only
  instrumentation lives in `app/src/androidTestDev` and `app/src/androidTestProd`.
- Existing reports such as [habit creation](create-habit.md),
  [Jive verification](jive-playground.md),
  [Design System verification](../product/design-system-final-verification.md) and
  [the API 35 exception](../product/system-navigation-api35.md) identify useful
  regression cases. They are evidence for their recorded commits/configurations,
  not results for a new PR.

## Select tests from the change, not the whole backlog

Before implementation, record a short risk assessment in the work plan or PR:
what changed, what consumes it, the impact of a failure, and how the failure will be
observed. Consider data integrity, shared reach, platform coupling and existing defects.
Use the highest applicable risk; a small diff touching shared persistence or lifecycle
can still be high risk. The matrix is guidance, not a way to waive an acceptance test.

| Change and main risk | During development on API 35 unless noted | Additional verification when relevant |
| --- | --- | --- |
| Documentation only | Check content, local links, commands and diff scope | Run executable checks when the change affects them or acceptance criteria require them |
| Isolated pure Kotlin logic | Related unit classes and immediate callers; boundary, error and duplicate-operation cases | Affected user journey if user-visible behavior changes; domain-only changes do not automatically require four Android versions |
| Local UI or resource change | Focused Compose tests and real changed screen in PL/EN | 320 dp + 200% for target screens, significant layout changes or a concrete accessibility risk; temporary screens follow the baseline below |
| Shared UI / Design System | Affected component tests plus representative consumers | Actual renders, touch/focus/contrast checks; platform versions only when platform behavior is implicated |
| Domain, Room, migration or write flow | Related domain/ViewModel tests, transactions/migrations and real write/retry/restart paths in DEV | Select platform checks for SQLite or Room upgrades and use the full DEV checkpoint for major changes |
| Navigation shell, lifecycle or process state | Routes, Back/Up/retap, draft, source return, rotation and real process restoration as separate cases | Targeted platform versions; Predictive Back where supported; canceled gestures, invalid-context fallback and offline/restart behavior |
| SDK/build/dependency, permission, notification, system-bar or platform-render change | Focused tests for the affected integration, including errors and denied permissions | Select affected platform versions, including known exceptions, and check PROD or release packaging when the change puts them at risk |

### When to check PROD during development

Run targeted PROD verification when a change affects its configuration or creates a
specific risk of different behavior between variants. Examples include PROD source sets,
application ID or manifest, Firebase configuration, Gradle flavor wiring, release packaging
or navigation paths that differ between flavors. Record the risk and choose the smallest
check that covers it. This can be a PROD build, lint for the affected variant, a focused
test or a smoke check of the actual artifact. Run a release build early when the risk
specifically affects release packaging or an acceptance criterion requires it.
Report shared checks omitted in PROD as NOT RUN with the reason.

## DEV session preflight

Before standard `devDebug` instrumentation, including the full regression, confirm that
the selected test emulator uses **normal DEV data** and **device time**. Record the
confirmed mode and device API in the run evidence.

- Open **DEV Test Lab** and check the data and clock labels on the installed build.
  If LAB is active, use **Exit LAB**, close the app as prompted, and relaunch it.
  Verify **Normal DEV data** and **Device time** after the relaunch. The **Use device
  time** action changes only the clock and leaves the LAB database selected.
- Run LAB instrumentation with an isolated LAB fixture or a dedicated LAB test
  environment. Keep it separate from the ordinary DEV regression session.
- Preserve existing DEV and LAB data. If a test requires a clean data set, use a
  dedicated test instance or fixture. If the run starts in the wrong mode, retain
  its result and record the environment and diagnosis. Keep existing test assertions.

## Verification stages

### During implementation

- Use API 35 and `devDebug` with standard screen width and 100% text by default.
  Compile and run directly relevant tests after a
  coherent batch of changes. Add meaningful regression tests for discovered bugs.
- After a small correction, rerun the failing test and affected neighbors. Do not
  reflexively repeat all JVM tests, four builds, full instrumentation or four APIs.
- Broaden the scope when failures reveal shared impact, the change grows, or a required
  criterion is still unproven. Investigate failures rather than repeatedly rerunning until
  a green result appears. Preserve failed attempts and the diagnosed cause in the report.
- Do not install/start secondary emulators for a routine string, isolated unit-logic or
  local UI fix unless the change or acceptance criteria supplies a platform reason.

### Before opening a PR

For documentation-only changes, validate content, links, examples and diff scope,
including git diff --check. Run executable checks only when executable behavior,
build configuration or specific acceptance criteria are affected. Existing CI remains
the configured PR gate. Apply [Context & Token Efficiency](context-token-efficiency.md)
to log output, batching and status checks.

For executable changes, run once on the final coherent change, then rerun only what
a later correction affects:

1. ktlint, detekt and DEV debug lint. Use aggregate `qualityCheck` at the release gate.
2. DEV debug JVM tests.
3. DEV debug APK build. Add targeted PROD or release checks when justified above.
4. Risk-selected DEV instrumentation, including Room migrations when affected.
5. Required visual/accessibility evidence according to the MVP baseline below.
   Include PL/EN at 320 dp / 200% for target screens, significant layout changes
   or a concrete accessibility risk, and any configurations required by the story.
6. Confirm current-head CI and report its actual state. Do not equate green CI with
   successful device testing.

Keep test selection flags local to the command; do not change source sets, exclusions,
assertions or CI to hide tests. A filtered run is a focused run, never a full regression.
If a filter selects zero tests, it provides no passing evidence.

### Before merging a major feature or at an integration checkpoint

Run full DEV debug instrumentation on API 35 once after the feature is
integrated and stable. Examples are the navigation shell, a shared persistence/cycle
change, or completion of the end-to-end first-habit/daily-action/history journey.
Document the checkpoint in the PR; do not imply that a checkpoint has happened merely
because its plan exists. A major feature can have a reviewable PR before this gate,
but it is not ready to merge while the gate is open.

A small post-regression fix needs its focused regression and an assessment of wider
impact. Repeat the full suite if the fix affects shared behavior, invalidates the
checkpoint evidence, or story criteria require a final full run. Results reused from an
unchanged area must identify the tested commit and why the evidence still applies;
do not relabel an older run as a run of the current head.

Routine low/medium-risk changes do not automatically require a full device regression.
Owner review and acceptance remain required; agents must not merge or mark an issue
Done without the applicable authorization.

### Before MVP and every subsequent production release

Run aggregate `qualityCheck`, full DEV and PROD JVM and instrumentation regression,
including Room migrations, and build both release variants for the release candidate.
Complete the compatibility
matrix across API 26, 35, 36 and 37 and any newly supported or affected platforms.
Include relevant acceptance journeys, upgrade/restart/offline, PL/EN, small screens and
large text, accessibility, actual system bars and relevant permissions/notifications.
Verify the production release artifact. Mark omitted tests NOT RUN with the reason
and report any blocker that keeps the release gate open.

Release accessibility checks include the [final MVP accessibility audit](#final-mvp-accessibility-audit)
for MVP and any required real service checks for subsequent releases. Do not invent dates
or background schedules for checkpoints. Record them when agreed or required by these
feature or release gates.

## Visual and accessibility verification during MVP development

The development baseline is API 35, the emulator's standard screen width and 100%
text. Verify temporary screens and placeholders for reachability, working navigation
and Back behavior, visible state, and basic accessibility semantics. Check meaningful
labels, roles and selected/disabled states, focus where applicable, and primary actions.
Use honest placeholder content. These checks are required even while final screen
content is still delegated to another story.

Run 320 dp and 200% text checks when implementing target screens, making significant
layout changes, or investigating a concrete accessibility risk such as clipped labels,
unreachable actions or focus problems. Cover the affected content and PL/EN where
relevant. Record the risk and selected configurations. A temporary screen may also
trigger these checks when its layout introduces such a risk.

Group related corrections and rerun the affected checks. Do not repeat the full
visual matrix after every minor edit. Expand verification when a failure or shared
layout change invalidates earlier evidence.

Before MVP release, perform comprehensive extreme-configuration verification across
the integrated target screens, including small widths, large text, PL/EN, navigation,
focus, accessibility services and required actual-render/contrast checks. Use the
release gate above for subsequent production releases as well.

Preserve existing accessibility behavior, all automated tests and the required checks
for semantics, contrast, text scaling and readability. Detailed TalkBack integration
checks are optional during MVP development. They are deferred to the final audit even
where an existing story lists them as acceptance evidence. An omitted TalkBack check
does not block feature acceptance or a PR merge. Report it as NOT RUN and note the final
audit. All other accepted story requirements remain in force and changes to those
requirements need explicit owner approval.

### Final MVP accessibility audit

Run a separate accessibility audit once MVP functionality is complete and before MVP
release. On the integrated release candidate, use the actual TalkBack service to verify
key journeys, navigation and focus order, control announcements and state changes,
and spoken output, including audible playback. Cover the relevant PL/EN and supported
text and window configurations. Record the device, TalkBack version, tested scenarios,
results and unresolved issues against the release gate. Automated semantics checks
remain part of development verification and do not replace this audit.

## Android version selection and the API 35 exception

API 35 is the baseline. Multi-version testing is required when the change involves
platform compatibility, SDKs/libraries, notifications, permissions, system navigation,
lifecycle, platform-dependent rendering or a known platform exception. Select the
smallest set of versions and scenarios that covers the affected behavior, documenting
why each is included or omitted. This is targeted compatibility verification, not
an automatic full-suite run on every API after every edit.

- API 26 covers the minimum supported boundary and legacy behavior when implicated.
- API 36 covers target-platform behavior; API 37 covers newer-platform behavior when
  affected. An API 37 result cannot stand in for a required API 26 or API 35 test.
- SDK/Navigation/Activity/Compose upgrades and cross-version system-bar changes usually
  warrant targeted checks on all four versions. A narrowly API-specific change still
  needs control cases showing that unaffected configurations retain their behavior.
- For a change touching system bars/insets or the existing API 35 workaround, verify
  actual rendered Light/Dark system settings and gestures/three-button navigation
  on API 35/36/37; API 26 has the two available night settings with button navigation.
  Cover live setting changes where the change can affect them. Measure rendered contrast;
  flags alone are insufficient.
- Jivana keeps one fixed light Playful Cozy theme. The approved dark navigation inset
  is limited to API 35 + system dark + three buttons. System night tests do not introduce
  an app dark theme or theme switch.
- For lifecycle/navigation changes, cover relevant legacy and current-platform behavior,
  including real process restoration separately from Activity recreation. This does not
  imply full Room/scoring/animation suites on every emulator for a navigation fix.

For example, JIV-130 still requires its already agreed navigation/lifecycle and platform
checks. This policy does not cancel those requirements; it groups their targeted checks
and reserves full DEV instrumentation for the stable major-feature merge gate.

## Commands and reproducible evidence

Use the committed wrapper. On Windows use `.\gradlew.bat` instead of `./gradlew`.
Select the intended test emulator; example PowerShell:

```powershell
$env:ANDROID_SERIAL = "emulator-5554" # Verify this is the intended API 35 AVD first.
adb -s $env:ANDROID_SERIAL shell getprop ro.build.version.sdk
```

Focused examples using existing classes:

```shell
./gradlew :app:testDevDebugUnitTest --tests "com.uniccomj.jivana.presentation.habitcreate.CreateHabitViewModelTest"
./gradlew :app:connectedDevDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.uniccomj.jivana.presentation.habitcreate.CreateHabitNavigationTest"
```

Targeted PROD check when navigation changes could expose a DEV-only destination:

```shell
./gradlew :app:connectedProdDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.uniccomj.jivana.presentation.navigation.ProdNavigationTest"
```

Pre-PR baseline (device checks selected separately):

```shell
./gradlew :app:ktlintCheck :app:detekt :app:lintDevDebug :app:testDevDebugUnitTest :app:assembleDevDebug
```

Full major-feature checkpoint on the selected API 35 emulator:

```shell
./gradlew :app:connectedDevDebugAndroidTest
```

Release candidate regression and release builds (run device checks with the intended
emulator and complete the compatibility matrix above):

```shell
./gradlew qualityCheck :app:testDevDebugUnitTest :app:testProdDebugUnitTest
./gradlew :app:assembleDevRelease :app:assembleProdRelease
./gradlew :app:connectedDevDebugAndroidTest :app:connectedProdDebugAndroidTest
```

Do not apply a class/method filter to a full run. After an interrupted or failed run,
verify its exit status and test report; a successful APK installation is not a test PASS.
Use clean, isolated emulator test data and preserve device settings after visual tests.
Activity recreation, background process death and force-stop/cold-start are different
scenarios and must be named accurately in evidence.

## Required report in every implementation and PR

| Field | Required content |
| --- | --- |
| Risk and scope | Changed behavior, affected consumers and rationale for the selected tests |
| Executed | Commands/classes, tested commit, flavor/build, actual API/device, locale/font/window as relevant, executed count and result |
| Omitted | NOT RUN for each omitted suite or material scenario, with the specific reason and any open acceptance/release gate |
| Regression risk | Remaining failure modes and confidence limits; do not call a platform case verified from flags or semantics alone |
| Before release | Additional compatibility, end-to-end, visual/accessibility or production-artifact checks still recommended/required |

Use PASS only for an executed, successful check. Record FAIL, BLOCKED and NOT RUN
explicitly. Never silently omit a failed attempt, transfer results between Android
versions, or claim a full suite from a filtered command. Historical counts and screenshots
remain linked to their original run. If a required criterion cannot be checked, keep it
open and explain the blocker rather than treating risk-based selection as a waiver.

## Targeted PROD CI

[Android PROD checks](../../.github/workflows/android-prod.yml) runs separately from
the required Android CI job on PRs to `develop` or `master`. It builds and lints
`prodDebug` for changes to PROD source sets, PROD instrumentation source sets, shared
or debug manifests, release sources, Gradle flavor/build settings, the version
catalog, app shrinker rules or the PROD workflow itself.

- Changes to PROD debug sources or PROD instrumentation sources also build the
  `prodDebug` test APK, including `ProdNavigationTest`. Run the focused device test
  when the change affects that behavior. Building the test APK checks compilation
  and packaging.
- Changes to release sources, shared or PROD manifests, PROD Firebase configuration,
  Gradle build settings, the version catalog or shrinker rules also build `prodRelease`.
  The workflow checks both extra build steps when its own configuration changes.
- Keep shared JVM and device regression on DEV during development. Run focused PROD
  tests when variant risk warrants them and cover both variants at the release gate.

For a targeted check on demand, use **Actions → Android PROD checks → Run workflow**,
select the branch under review, and choose one task:

| Input | Gradle task |
| --- | --- |
| `debug-build` | `:app:assembleProdDebug` |
| `debug-lint` | `:app:lintProdDebug` |
| `debug-jvm` | `:app:testProdDebugUnitTest` |
| `release-build` | `:app:assembleProdRelease` |

GitHub enables manual dispatch once the workflow is on the default branch. Until
then, run the matching Gradle task locally. Use local focused commands for individual
JVM classes, device tests and artifact smoke checks. Record the risk, tested commit,
result and any omitted checks in the PR. Complete the full release gate separately.
[GitHub manual workflow requirements](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow).
