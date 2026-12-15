# JIV-85 Stage 1 — layered room, pending visual approval

Owner-provided artwork: `home-brief.png`, `room-base.png`, `equipment-source.png`.
Original PNG files stay in documentation, outside APK resources. The current owner
request authorizes this limited scene integration for visual review; it does not
complete the broader Home scope or the pending JIV-103/JIV-117 acceptance.

## Assets and placement

The base is a lossless WebP at its original 1087 × 1446 aspect ratio. Eight separate
RGBA WebP exports preserve the supplied artwork: lamp, bookshelf/books, two shelf
plants, floor plant, sofa/pillows, pouf and rug. `exports.json` records source crops,
trim bounds, dimensions, alpha extrema and SHA-256 values.

Equipment was extracted mechanically from the original alpha channel. Connected
object masks exclude neighboring objects and disconnected low-opacity color noise;
edge pixels retain source alpha. The larger shelf plant uses its full leaf outline,
rather than a rectangular crop that cuts adjacent leaves. No generated substitutes,
repainting, hue changes or perspective transforms were used. Cream-background and
emulator inspection found no visible neighboring fragments or objectionable halos
at the requested standard configuration. Final artwork acceptance remains open.

`JiveRoomScene` uses the background's common coordinate space. Each stable slot has
a normalized position/width, anchor, layer and default asset. Height derives from
the asset aspect ratio; asset overrides do not require changing Home layout.
Shelf plants are anchored to the bookshelf top; floor objects use bottom anchors.
The provisional coordinates were adjusted to this background's floor perspective.
Layers are base 0, lamp 10, rug 20, floor plant 30, furniture 40, shelf plants 50,
pouf 60. The unchanged Jive renderer owns shadow/character/effects at 70–90;
future foreground UI is reserved above them. No duplicate shadow or slot markers.

## Focused verification — 2026-12-15

- API 35 / Jivana_API35, devDebug, 411 dp, 1080 × 2400 pixels, fontScale 1.0.
- `assembleDevDebug` and Android test compilation: PASS.
- Six distinct instrumentation tests: PASS (four existing Home/Jive tests, two new
  room tests). Cover aspect ratio, centered square renderer, room layers, hidden
  state, condition transitions and lifecycle pause/resume. Home evidence also
  verifies that the existing create-habit action is reachable by scrolling.
- Two real renders: [base component](verification/base-room.png) and
  [MainActivity Home](verification/home-equipped.png). Configuration is recorded
  alongside them. Capture-only reruns collected files before package cleanup.
- Full regression, other Android versions, PROD/release builds and 320 dp/200%
  were intentionally not run: this stage explicitly requests only a focused
  API 35 visual review. Broader acceptance checks remain required before merging
  the completed feature. Main remaining risk: layout at unverified configurations.

Navigation, system-bar exception, domain rules, persistence, original Jive artwork
and animation code are unchanged. Existing Home controls remain below the room in
the same scroll container; target habit cards/actions/messages are deferred.
