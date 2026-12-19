# JIV-85 Stage 1 - integration accepted

The accepted Stage 1 room is the free starter room in the current
[product scope](../../JIVANA_MVP_EXPANSION_SPEC.md). Future room ownership,
decor and vacation visuals have their own approval gates and Linear issues.

## Final integration acceptance - 2026-12-17

The owner accepted the integration of the Stage 1 room with develop `2207d1c`
and authorized merging [PR #55](https://github.com/jaskotel1/jivana-app/pull/55)
after the verification gates pass. JIV-85 Stage 2 remains open.

The application tree tested at `fe9753b` retains the accepted composition,
the original Jive renderer and animation timings, all ten slots, and the domain
and Room v9 behavior from develop. All ten equipment files match their manifest
hashes. The [integrated Home capture](verification/home-integrated.png) matches
the [approved reference](verification/home-equipped.png) pixel for pixel below
the status bar at API 35, 411 dp and 100% font scale.

- Full, unfiltered instrumented suites on API 35 at 411 dp and 100% font scale:
  DEV 151/151 and PROD 147/147 passed. Both builds exercised navigation, the
  Room 8 to 9 migration, cycle policies, dated corrections and Jive behavior.
- The first DEV run failed the live system navigation color assertion and the
  Skip dialog recreation journey. The latter stopped before archiving its habit,
  leaving later empty-Home checks without their precondition. The test now waits
  for Skip to be enabled and for the dialog to open before recreation, while
  retaining the restoration assertion. Full DEV passed after that change and
  a clean start in gesture mode. The same changed journey passed on PROD (1/1).
- The earlier local quality gate, both debug builds and 442 JVM tests per flavor
  cover the same application tree. The final patch changes instrumentation and
  this record. The full release matrix remains a release gate.

JIV-117 has the approved room assets, a single color variant and a verified
source-to-export manifest. Its remaining evidence covers the complete hidden
and return compositions and legibility on small and wide layouts with system
night mode on and off. See the [HOME_SPEC asset handoff](../../HOME_SPEC.md#9-asset-handoff-i-jiv-117).

## Owner acceptance - 2026-12-16

The owner visually accepted the layered room at commit `ffcc5e2`.
Stage 1 is complete. Preserve its composition, all 10 replaceable slots,
equipment proportions, Jive position and scene height as the approved baseline.
No additional tests or visual changes were made to record this decision.
PR #55 was a Draft at the time of this visual approval.
The active-habit card is a separate next stage, pending detailed requirements
and a new owner instruction.

Owner-provided sources: `home-brief.png`, `room-base.png`, `equipment-source.png`.
Original PNGs stay outside APK resources. This limited room review does not complete
Home functionality or the broader JIV-103/JIV-117 acceptance.

## Composition and assets

Ten independent slots/assets: lamp, bookshelf/books, larger and smaller shelf
plants, hanging plant, left floor plant, plant behind the sofa, sofa/pillows, pouf
and rug. Window remains in the background. All equipment is lossless RGBA WebP.
`exports.json` records source crops, trim bounds, dimensions, alpha and hashes.
The hanging plant comes from the supplied equipment sheet. The left floor plant
has its own WebP/slot, using the supplied floor plant artwork at a smaller scale.
No generated/repainted assets or future shop decorations were added.

One 1087 x 1446 design frame holds every layer. A shorter viewport crops only the
foreground floor, without stretching artwork or changing its aspect ratio.
Slot widths: bookshelf 24.5%, sofa 47%, rug 82%, pouf 18%, lamp 24.5%, shelf plants
17%/10.5%, rear plant 30.55%, hanging plant 19%, left floor plant 18%.

Shelf plants reference the bookshelf surface rather than an independent Y value.
Their anchors use visible alpha boundaries: larger pot 260/263, smaller 199/203;
corresponding support heights are 5/408 and 6/408 of the bookshelf. This retains
contact when bookshelf width changes. Floor objects retain depth-specific floor
anchors. The left plant is in front of the bookshelf and behind the pouf; the
rear plant remains behind the sofa. Original Jive shadow/character/effects remain
in the unchanged renderer, with the full square animation canvas retained.

Home's existing menu overlays the illustration, with the same Settings action
and Back behavior. System insets and the accepted bottom navigation are unchanged.
The DEV-only Playground action scrolls with the existing Home controls, instead
of reserving a fixed panel below them. No new habit cards/actions were implemented.

## Focused verification — API 35, devDebug, 411 dp, font 100%

- Basic application/Android-test compilation and Kotlin formatting: PASS.
- Seven distinct focused instrumentation tests: PASS (four existing Jive/Home
  tests, room composition/reachability, shelf contact across two bookshelf sizes,
  and Settings return from each main tab). After final coordinate changes, the
  affected geometry/contact/Home tests were retested successfully; unchanged
  condition/lifecycle/menu results from the same iteration were reused.
- Final render: scene height 59.6% of available Home height; visible Jive body fill
  34.5% and silhouette including outline 35.8% of the 1080 px scene width.
- Actual emulator inspection confirms all ten objects, pot/tabletop contact,
  visible front rug edge, centered feet/shadow, hanging attachment and clear menu.
  No objectionable color halos or unintended Jive/furniture overlap at this size.
- [Current real Home screenshot](verification/home-equipped.png).
  `configuration.txt` records the measured configuration/ratios. The earlier
  `base-room.png` is retained as first-pass source evidence, not the current crop.

Compared with the Home board, composition now includes both missing plants and
places the hamburger on the scene. The supplied background and original Jive are
retained exactly; target habit cards/messages from the board remain deferred.
Full regression, other emulators, PROD/release builds and 320 dp/200% were not run,
as explicitly scoped. Other layouts remain a regression risk and require later
risk-based checks before feature acceptance. PR stays Draft; no merge.

## Final furniture positioning — 2026-12-15

Sofa and rear plant increased proportionally by 17.5%, retaining their bottom
anchors and layer order. Pouf width remains 18%; its center moved from x=0.16 to
0.233 (30 dp at 411 dp), onto the rug edge and clear of the left pot. The left
plant, other slots, Jive and viewport remain unchanged.
Fresh verification: devDebug application/test compilation PASS; the focused
`JiveRoomHomeTest` PASS on API 35 / 411 dp / font 100%. The single current Home
capture was inspected for floor contact, exposed leaves, pouf/pot separation and
mascot clearance. Earlier test results above are retained evidence, not rerun.
No full regression or other emulator was run for these three slot adjustments.
