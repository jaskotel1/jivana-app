# JIV-139 — Home visual polish

## Scope and comparison

Base: `fdce038` (merge PR #74). The accepted [component board](https://chatgpt.com/library?file_id=libfile_5622451a0ad0819188b75d69fd268d42&account_id=personal) and
[Home direction](https://chatgpt.com/library?file_id=libfile_f954bf925510819182d7aa50d113d37e&account_id=personal)
were inspected visually. The functional contract remains [HOME_SPEC](../product/HOME_SPEC.md).

| Area | Stage 2 render / code | JIV-139 implementation |
| --- | --- | --- |
| Create habit | Flat purple CTA | Pill-shaped purple gradient, plus, soft shadow, pressed shading |
| Complete daily/weekly | Flat circle, thin check | 54 dp raised circle, thicker check, pale lavender ready, green committed, muted disabled, unchanged saving indicator |
| Pause / Skip / Correction | Flat lavender / peach with monochrome icons | Lavender / cream gradient, colored layered vector action icons, muted disabled variants, no shadow when disabled |
| Resume | Flat purple CTA | Lavender raised control with purple illustrated play, full-width and same action |
| Habit / cycle / capacity cards | Flat light surface | Opt-in delicate border and shallow elevation |
| Cycle / weekly progress | Flat tracks and fills | Subtle green and lavender gradient, retained 8 dp height, neutral Skip hatch and existing ranges |

Visual departures from the boards are deliberate where required by the accepted contract:
the available completion button remains light and outlined before recording, not identical
to the committed green control. The green range is darker than the drawing for contrast.
The label, counts, button permissions, card arrangement, room, Jive and navigation follow
the actual UI, not the sample in the art. Category illustration remains JIV-119.

No domain, database, navigation, build configuration or library changes. The cosmetic
variants are opt-in; regular Design System cards/buttons keep their default appearance.

## Verification

The before/after comparison uses the original `fdce038` DEV APK and the `1bc45fd`
DEV APK on the same isolated API 35 visual emulator. The [Stage 2 acceptance scenarios](jiv85-pr74/acceptance.md)
and [DEV Test Lab guide](dev-test-lab.md) describe the fixtures.

- Static diff and XML parse of eight new vector resources: PASS.
- Initial DEV build in sandbox: BLOCKED (Gradle reports project directory not writable).
- Host build attempt: FAIL (missing semantics role import); import corrected.
- ADB in sandbox: BLOCKED (cannot connect to daemon).
- Corrected ktlint violations: PASS in a clean temporary copy of the changed sources; all reports empty.
- Detekt: PASS (0 findings). DEV debug lint: PASS (0 errors, 43 warnings, 1 hint).
- Kotlin main, JVM-test and Android-test compilation: PASS in the temporary copy.
- DEV APK packaging and Android-test APK packaging initially BLOCKED in the sandbox (validateSigning); subsequently both PASS in the host build on 24 December 2026.
- JVM tests initially BLOCKED in the sandbox (Java Attach permission error); host `:app:testDevDebugUnitTest` subsequently PASS: 480 tests in 37 XML suites, 0 failures, errors or skipped. Both APKs and test reports were independently checked in the workspace.
- Targeted instrumentation on 24 December 2026: PASS, 13/13 on API 35 `devDebug`,
  1080 × 2400 pixels, 420 dpi (411 dp), 100% font, Normal DEV data and Device time.
  The first run failed on the Polish `Wznów` label at 320 dp/200%. The CTA now lets
  its label align with the leading edge of its own text box while the icon/label
  group stays centered. The same clipping, accessibility and interaction assertions
  passed in PL and EN on the rerun.
- Final executable commit `1bc45fd`: PASS for ktlint, detekt, DEV debug lint, both DEV
  APK builds, and all 480 JVM tests.
- In the actual EMPTY render, the white CTA label against five samples across the
  purple button background measured 5.36–8.34:1. Gradient endpoint and completion
  marker contrast are covered separately by `HomeVisualContrastTest`.
- Required real-render before/after comparison: PASS; completed after host API 35 access was restored, with nine matched standard-width pairs and targeted real PL/EN 320 dp/200% checks described below.

At 411 dp and 100% text, nine matched pairs cover EMPTY, DAILY ready and committed,
WEEKLY_TARGET with Skip, PAUSED, HIDDEN, COMPLETED, the second habit, and the capacity
card. Fixtures use the same activity, dates and input actions on both builds. Jive's
animation frames and message variants may differ between captures.

| Representative state | Before | After |
| --- | --- | --- |
| EMPTY and primary CTA | [Screenshot](jiv139-home-visual-polish/before-empty.png) | [Screenshot](jiv139-home-visual-polish/after-empty.png) |
| PAUSED and Resume CTA | [Screenshot](jiv139-home-visual-polish/before-paused.png) | [Screenshot](jiv139-home-visual-polish/after-paused.png) |

At 320 dp and 200% text, the actual paused screen keeps the Resume control visible
with the full label in [English](jiv139-home-visual-polish/en-US-320dp-200-paused.png)
and [Polish](jiv139-home-visual-polish/pl-PL-320dp-200-paused.png). The bottom navigation
still wraps longer tab labels at this width, as documented in the Stage 2 acceptance.

## Final acceptance and merge — 24 December 2026

- Owner acceptance of the Home appearance: PASS, [recorded in Linear JIV-139](https://linear.app/jivana/issue/JIV-139/home-visual-polish-and-playful-cozy-components#comment-4f51c6f0).
- [PR #75](https://github.com/jaskotel1/jivana-app/pull/75) final head `99318997eb6da518551e235f8225ea3742ff7429`: [Android CI](https://github.com/jaskotel1/jivana-app/actions/runs/51589735654) and both DEV APK builds PASS.
- Full unfiltered DEV instrumentation on API 35: 197/197 PASS, 0 failures and 0 skipped, including 13 Room migration tests and 8 isolated LAB tests. Preflight confirmed Normal DEV data, Device time, 411 dp (1080 × 2400 pixels, 420 dpi) and 100% font. No changes to code or artwork were required after the visual acceptance.
- PR #75 merged into `develop` as `96c6e6ff6b724b6addaad7cdca3aafa228ff46b1`. [Post-merge Android CI](https://github.com/jaskotel1/jivana-app/actions/runs/51592722202) PASS. JIV-139 is Done.
- The [JIV-117 final audit](https://linear.app/jivana/issue/JIV-117/create-and-approve-the-main-jive-home-environment#comment-86505715) also verified the new Home controls on the merged build at wide API 35 window size (2400 × 1080 pixels, 420 dpi), system night mode off and on: PASS. Earlier evidence remains valid for unchanged room, mascot, animations, HIDDEN/RETURN and bubble fallback.

PROD and other APIs were not run because the change affects Home presentation
and leaves variant and platform configuration unchanged. These are historical
verification results for their recorded commits; this documentation-only
correction does not rerun or replace them.
