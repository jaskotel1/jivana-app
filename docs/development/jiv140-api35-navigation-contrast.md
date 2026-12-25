# JIV-140 — intermittent system navigation contrast on API 35

[JIV-140](https://linear.app/jivana/issue/JIV-140) blocks [JIV-111](https://linear.app/jivana/issue/JIV-111). Base `develop` revision `96c6e6f`. The app's contrast contract and API 35 dark-mode exception are documented in [JIV-102](../product/system-navigation-api35.md).

## Reproduction and diagnosis

The risk is a false regression failure or a real accessibility regression in an independently rendered system surface. Use actual screenshots from `MainActivity`, retain the 3:1 assertions, and vary the launch order and initial emulator settings before running the unfiltered suite.

The first ten baseline tests in their normal suite order reproduced both failures. The same device also produced one failure in a two-test isolation run. A separate keyboard prelude passed 3/3, and a Design System prelude passed 5/5. This rules out a fixed test-order dependency on either prelude alone. The tests could pass in a different run of the same sequence.

The ordered runner class list was `ComposeUiTest`, `CompatibilityJourneyTest`, `DesignSystemTest`, `HomeCozyControlsTest`, `SystemBarPixelMeasurementTest`, `SystemBarsLiveChangesTest`, and `SystemBarsTest`. Each controlled run started from the declared gesture/button and light/dark setting. The isolation control used only the last two classes.

The failing live transition was **dark / three buttons → dark / gestures**. The app process was alive, the Activity had focus, configuration and navigation insets matched gestures, and the window requested dark navigation indicators on the cream surface. The static failure then captured the gesture handle while returning to light mode. The captured SystemUI state showed a light navigation bar appearance request, active region sampling with median luma near 0.97, and tint still moving toward its dark target. The launcher reported that Taskbar was absent. This is separate from the documented API 35 dark-mode three-button Launcher override.

The diagnostic build only observed frames after the original live measurement and applied the original assertion to that first measurement. With the same focused Activity and unchanged app background, the platform's handle tint changed on its own:

| Time relative to the first measurement | Handle over cream `#FFF8EF` | Contrast |
| --- | --- | ---: |
| First measurement | `#B5B3B0` | **1.98:1** |
| +0.40 s | `#969390` | **2.90:1** |
| +1.05 s | `#6A6764` | **5.33:1** |
| +1.90 s and +3.52 s | `#666360` | **5.66:1** |

This is a real low-contrast **transition frame** produced by SystemUI. The tests treated it as the settled render because their fixed 700 ms wait started after app configuration and Compose had advanced, which do not synchronize the system process. The live test also forced light mode in cleanup and left the selected overlay behind, particularly when it exited early in gestures. That let it pass a different configuration and an in-flight transition to the next test. The ordering sensitivity is consistent with the system's transition timing and the leaked configuration. The evidence does not establish a persistent contrast defect in the app.

[AOSP gesture navigation sampling and tint](https://android.googlesource.com/platform/frameworks/base/%2B/a8c8667e74cb0e27e32bf7bef76e1a3680327716/packages/SystemUI/src/com/android/systemui/navigationbar/NavigationBar.java)

## Change

Both pixel tests wait for the real navigation region to stay unchanged for 750 ms, within a five-second deadline, after the Activity regains focus and the intended configuration is present. The same capture can settle on a dark, light, high-contrast or low-contrast value. The existing assertions evaluate that capture once, and a nonsettling bar fails explicitly. The live test restores the original night setting and navigation overlay even when an assertion fails. Application code, colors, navigation behavior and the 3:1 threshold are unchanged.

Restoring dark mode with three buttons exposed an older test expectation. The strip just above the dark system inset is the bottom edge of the app navigation, which uses `surfaceContainerLowest` (`#FFFDF9`). The earlier assertion expected `surfaceContainer` (`#F6E9E7`). The updated assertion checks the same eight pixels in height and the same required fraction (>90%) against the actual design token. The protected region still has to render as `#30243A` and meet 3:1.

## Verification

DEV emulator `Jivana_API35_411dp`, API 35 tablet image `AE3A.240806.046.T1/13135149`, 1080 × 2400 at 420 dpi, 100% font. Verified **Normal DEV data** and **Device time** before instrumentation. The three early post-fix ordered runs each passed 10/10 from light / gestures, light / three buttons and dark / gestures. Isolation from light / gestures passed 2/2. Isolation from dark / three buttons initially passed the contrast measurement (14.59:1) and failed the outdated above-inset color assertion corrected above.

The final test APK passed 2/2 in isolation from light / gestures and 2/2 from dark / three buttons. A fourth ordered run, from dark / three buttons, passed 10/10 on the final APK. The original theme and navigation mode were confirmed after each run.

The final unfiltered DEV API 35 run passed **197/197** (zero failures or skips, 190 s) and reproduced the same five settled measurements below. It ran from light / gestures and restored that configuration. This suite is for the branch based on `develop`. The JIV-111-specific suite belongs to the separate integration checkpoint after this fix is accepted and merged.

All three ordered runs measured the same settled colors and contrast:

| System mode | Navigation | Background | Indicator | Contrast |
| --- | --- | --- | --- | ---: |
| Light | Three buttons | `#FFF8EF` | `#666666` | 5.45:1 |
| Dark | Three buttons | `#30243A` | `#FFFFFF` | 14.59:1 |
| Dark | Gestures | `#FFF8EF` | `#666360` | 5.66:1 |
| Light | Gestures | `#FFF8EF` | `#666360` | 5.66:1 |
| Light, after switching back | Three buttons | `#FFF8EF` | `#666666` | 5.45:1 |

Build verification passed for ktlint, detekt, DEV lint, DEV APK, AndroidTest APK and 480/480 DEV JVM tests. Production and other Android versions are outside this run because the patch changes Android test code only. The remaining coverage risk is a different system renderer or animation setting. The existing cross-version system-bar matrix remains a pre-release check.
