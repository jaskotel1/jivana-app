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

Historical real-device/emulator baseline examples (not new JIV-139 evidence):
[PR #74 screenshot gallery](jiv85-pr74/acceptance.md#zrzuty-z-emulatora-api-35).
The original devDebug APK built from `fdce038` was preserved separately before changes.
A fresh, identical-scenario baseline and after screenshots are still required.

- Static diff and XML parse of eight new vector resources: PASS.
- Initial DEV build in sandbox: BLOCKED (Gradle reports project directory not writable).
- Host build attempt: FAIL (missing semantics role import); import corrected.
- ADB in sandbox: BLOCKED (cannot connect to daemon).
- Corrected ktlint violations: PASS in a clean temporary copy of the changed sources; all reports empty.
- Detekt: PASS (0 findings). DEV debug lint: PASS (0 errors, 43 warnings, 1 hint).
- Kotlin main, JVM-test and Android-test compilation: PASS in the temporary copy.
- DEV APK packaging and Android-test APK packaging initially BLOCKED in the sandbox (validateSigning); subsequently both PASS in the host build on 24 December 2026.
- JVM tests initially BLOCKED in the sandbox (Java Attach permission error); host `:app:testDevDebugUnitTest` subsequently PASS: 480 tests in 37 XML suites, 0 failures, errors or skipped. Both APKs and test reports were independently checked in the workspace.
- Targeted instrumentation: NOT RUN (ADB unavailable in the agent process). Prepared a host script for API 35 preflight and 13 focused tests, without clearing application data.
- Full real-render acceptance matrix: NOT RUN until API 35 is reachable from host.

For release/PR acceptance, use API 35 devDebug at standard width and 100% font to
capture EMPTY, DAILY ready, DAILY committed, WEEKLY_TARGET (including Skip), PAUSED,
HIDDEN, COMPLETED and multi-habit/capacity views both before and after. Keep LAB fixtures
isolated and use the same test data/date for each side. The [DEV Test Lab guide](dev-test-lab.md)
and [Stage 2 acceptance scenarios](jiv85-pr74/acceptance.md) describe the fixtures.

Verify PL/EN at 320 dp/200%, real contrast and pressed/focus/disabled states, scroll and
the existing test tags. Before standard instrumentation, check Normal DEV data and Device
time; preserve all data. Run ktlint, detekt, DEV lint and JVM tests, DEV APK, and targeted
HomeHabitPanelTest, HomeCozyControlsTest, JiveHomeScreenTest, JiveRoomHomeTest and DesignSystemTest.
Full DEV regression on API 35 before merge; PROD and other APIs deferred by risk policy
(no shared configuration or platform change). Owner must explicitly accept final render.
