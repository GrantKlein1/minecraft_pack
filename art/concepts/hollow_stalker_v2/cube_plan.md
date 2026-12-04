# Hollow Stalker v2 — cube plan (concept C, abyssal kraken-crawler)

Source concept: `art/concepts/hollow_stalker_v2/concept_c.png` on branch `hollow-stalker-v2-concepts`.
Build this exactly. Do not add a head, torso, arms, or legs. The silhouette is a low, wide obsidian dome, a jagged eye-crown on top, and 8 radial segmented tentacles that arch out and down to the ground.

## Coordinate system

- Units: **16 = 1 block**. Y is up. Ground is **y = 0**.
- The mob faces **north (−Z)**. Its right side is **+X**.
- Cube `origin` is the minimum corner in **absolute model space**, in the rest pose.
- Bone `pivot` is the joint, also in absolute model space.
- Every bone rest rotation is **`[0, 0, 0]`**. The tentacle arch is made by stepping each segment outward and downward, not by rotating bones in the rest pose. Animation rotations are applied later around these pivots.
- Do not use bone names containing `head`, `arm`, or `leg`. Those names drive the old humanoid animation presets.

## Hitbox

| | blocks | model units |
|---|---|---|
| width (X and Z) | **3.0** | 48 |
| height | **1.6** | 25.6 |

Visual extents of this cube set (tips included, not the collision box):

- Tentacle tips reach **±28** units on the cardinal axes → **3.5 blocks** tip-to-tip.
- Crown spikes top out at **y = 26** → **1.625 blocks**.
- The thin tips may extend slightly past the 3.0-block hitbox. Do not enlarge the hitbox to chase the tips.

## Bone hierarchy

42 bones. 1 body + 1 eye crown + 8 tentacles × 5 segments.

```
body
├── eye_crown
├── tentacle_f_seg1
│   └── tentacle_f_seg2
│       └── tentacle_f_seg3
│           └── tentacle_f_seg4
│               └── tentacle_f_seg5
├── tentacle_fr_seg1 → seg2 → seg3 → seg4 → seg5
├── tentacle_r_seg1  → seg2 → seg3 → seg4 → seg5
├── tentacle_br_seg1 → seg2 → seg3 → seg4 → seg5
├── tentacle_b_seg1  → seg2 → seg3 → seg4 → seg5
├── tentacle_bl_seg1 → seg2 → seg3 → seg4 → seg5
├── tentacle_l_seg1  → seg2 → seg3 → seg4 → seg5
└── tentacle_fl_seg1 → seg2 → seg3 → seg4 → seg5
```

Tentacle directions, clockwise from the front when viewed from above:

| id | direction | angle from front |
|---|---|---|
| `f` | front (−Z) | 0° |
| `fr` | front-right | 45° |
| `r` | right (+X) | 90° |
| `br` | back-right | 135° |
| `b` | back (+Z) | 180° |
| `bl` | back-left | 225° |
| `l` | left (−X) | 270° |
| `fl` | front-left | 315° |

## Cube count

| group | cubes |
|---|---|
| body (dome + 4 ridges + belly) | 9 |
| eye_crown spikes | 6 |
| eye_crown eyes (6 cyan, 4 violet) | 10 |
| tentacles (8 × 5) | 40 |
| **total** | **65** |

65 is inside the 60–90 cube budget.

Each tentacle tapers. Segment cubes are cubes, and the side length strictly decreases from base to tip:

| segment | size | side |
|---|---|---|
| seg1 base | 6×6×6 | 6 |
| seg2 | 5×5×5 | 5 |
| seg3 | 4×4×4 | 4 |
| seg4 | 3×3×3 | 3 |
| seg5 tip | 2×2×2 | 2 |

## Body cubes

Parent: none (root). Pivot: `[0, 10, 0]`.

The dome is a stack of stepped slabs, widest at the lower shell, narrower toward the cap. Four ridges stick out on the cardinal faces so the shell is layered, not a single box. The belly floats at y = 3 so the underside is visible above the tentacles, matching the low crawler in concept C.

| cube | bone | origin | size | UV island | color region |
|---|---|---|---|---|---|
| belly | body | [-10, 3, -10] | [20, 3, 20] | belly | underside shadow |
| lower_shell | body | [-14, 6, -14] | [28, 6, 28] | lower_shell | obsidian shell + cyan cracks |
| mid_shell | body | [-12, 12, -12] | [24, 5, 24] | mid_shell | obsidian + violet cracks |
| upper_shell | body | [-9, 17, -9] | [18, 4, 18] | upper_shell | upper dome + cyan eye sockets painted around the eye cubes |
| top_cap | body | [-6, 21, -6] | [12, 2, 12] | top_cap | crown seat |
| front_ridge | body | [-7, 8, -17] | [14, 6, 4] | front_ridge | ridge plate |
| back_ridge | body | [-7, 8, 13] | [14, 6, 4] | back_ridge | ridge plate |
| right_ridge | body | [13, 8, -7] | [4, 6, 14] | right_ridge | ridge plate |
| left_ridge | body | [-17, 8, -7] | [4, 6, 14] | left_ridge | ridge plate |

## Eye-crown cubes

Parent: `body`. Pivot: `[0, 22, 0]`.

Six jagged spikes around the top, plus 10 small eye cubes sitting flush on the dome. Cyan eyes are on the upper dome. Violet eyes are on the mid dome. Extra eyes may be painted on the shell texture; do not add more eye cubes.

| cube | origin | size | UV island | color region |
|---|---|---|---|---|
| spike_f | [-2, 22, -8] | [4, 4, 3] | spike_a | crown spike |
| spike_b | [-2, 22, 5] | [4, 4, 3] | spike_a | crown spike |
| spike_fr | [3, 22, -7] | [3, 4, 3] | spike_b | crown spike |
| spike_fl | [-6, 22, -7] | [3, 4, 3] | spike_b | crown spike |
| spike_r | [5, 22, -2] | [3, 4, 4] | spike_c | crown spike |
| spike_l | [-8, 22, -2] | [3, 4, 4] | spike_c | crown spike |
| eye_cyan_f | [-1, 18, -10] | [2, 2, 1] | eye_cyan_2x2x1 | cyan eye |
| eye_cyan_fr | [4, 18, -10] | [2, 2, 1] | eye_cyan_2x2x1 | cyan eye |
| eye_cyan_fl | [-6, 18, -10] | [2, 2, 1] | eye_cyan_2x2x1 | cyan eye |
| eye_cyan_b | [-1, 19, 9] | [2, 2, 1] | eye_cyan_2x2x1 | cyan eye |
| eye_cyan_r | [9, 18, -1] | [1, 2, 2] | eye_cyan_1x2x2 | cyan eye |
| eye_cyan_l | [-10, 18, -1] | [1, 2, 2] | eye_cyan_1x2x2 | cyan eye |
| eye_violet_fr | [7, 13, -13] | [2, 2, 1] | eye_violet_2x2x1 | violet eye |
| eye_violet_fl | [-9, 13, -13] | [2, 2, 1] | eye_violet_2x2x1 | violet eye |
| eye_violet_r | [12, 13, 4] | [1, 2, 2] | eye_violet_1x2x2 | violet eye |
| eye_violet_l | [-13, 13, 4] | [1, 2, 2] | eye_violet_1x2x2 | violet eye |

Spike tops are y = 26. Eye cubes touch the shell face (they share a face with `upper_shell` or `mid_shell`); they are not floating detached pieces.

## Tentacle cubes

One cube per segment bone. All rest rotations `[0, 0, 0]`. Adjacent segments overlap by at least 1 unit, so the chain has no gap. The base segment overlaps the lower shell.

| bone | parent | pivot | origin | size |
|---|---|---|---|---|
| `tentacle_f_seg1` | `body` | [0, 8, -13] | [-3, 5, -18] | [6, 6, 6] |
| `tentacle_f_seg2` | `tentacle_f_seg1` | [0, 6.5, -17] | [-2.5, 3, -22] | [5, 5, 5] |
| `tentacle_f_seg3` | `tentacle_f_seg2` | [0, 4.5, -21] | [-2, 1, -25] | [4, 4, 4] |
| `tentacle_f_seg4` | `tentacle_f_seg3` | [0, 2.5, -24] | [-1.5, 0, -27] | [3, 3, 3] |
| `tentacle_f_seg5` | `tentacle_f_seg4` | [0, 1.5, -26] | [-1, 0, -28] | [2, 2, 2] |
| `tentacle_fr_seg1` | `body` | [9, 8, -9] | [7.5, 5, -13.5] | [6, 6, 6] |
| `tentacle_fr_seg2` | `tentacle_fr_seg1` | [12, 6.5, -12] | [11.5, 3, -16.5] | [5, 5, 5] |
| `tentacle_fr_seg3` | `tentacle_fr_seg2` | [15, 4.5, -15] | [14.5, 1, -18.5] | [4, 4, 4] |
| `tentacle_fr_seg4` | `tentacle_fr_seg3` | [17, 2.5, -17] | [16.5, 0, -19.5] | [3, 3, 3] |
| `tentacle_fr_seg5` | `tentacle_fr_seg4` | [18.5, 1.5, -18.5] | [18, 0, -20] | [2, 2, 2] |
| `tentacle_r_seg1` | `body` | [13, 8, 0] | [12, 5, -3] | [6, 6, 6] |
| `tentacle_r_seg2` | `tentacle_r_seg1` | [17, 6.5, 0] | [17, 3, -2.5] | [5, 5, 5] |
| `tentacle_r_seg3` | `tentacle_r_seg2` | [21, 4.5, 0] | [21, 1, -2] | [4, 4, 4] |
| `tentacle_r_seg4` | `tentacle_r_seg3` | [24, 2.5, 0] | [24, 0, -1.5] | [3, 3, 3] |
| `tentacle_r_seg5` | `tentacle_r_seg4` | [26, 1.5, 0] | [26, 0, -1] | [2, 2, 2] |
| `tentacle_br_seg1` | `body` | [9, 8, 9] | [7.5, 5, 7.5] | [6, 6, 6] |
| `tentacle_br_seg2` | `tentacle_br_seg1` | [12, 6.5, 12] | [11.5, 3, 11.5] | [5, 5, 5] |
| `tentacle_br_seg3` | `tentacle_br_seg2` | [15, 4.5, 15] | [14.5, 1, 14.5] | [4, 4, 4] |
| `tentacle_br_seg4` | `tentacle_br_seg3` | [17, 2.5, 17] | [16.5, 0, 16.5] | [3, 3, 3] |
| `tentacle_br_seg5` | `tentacle_br_seg4` | [18.5, 1.5, 18.5] | [18, 0, 18] | [2, 2, 2] |
| `tentacle_b_seg1` | `body` | [0, 8, 13] | [-3, 5, 12] | [6, 6, 6] |
| `tentacle_b_seg2` | `tentacle_b_seg1` | [0, 6.5, 17] | [-2.5, 3, 17] | [5, 5, 5] |
| `tentacle_b_seg3` | `tentacle_b_seg2` | [0, 4.5, 21] | [-2, 1, 21] | [4, 4, 4] |
| `tentacle_b_seg4` | `tentacle_b_seg3` | [0, 2.5, 24] | [-1.5, 0, 24] | [3, 3, 3] |
| `tentacle_b_seg5` | `tentacle_b_seg4` | [0, 1.5, 26] | [-1, 0, 26] | [2, 2, 2] |
| `tentacle_bl_seg1` | `body` | [-9, 8, 9] | [-13.5, 5, 7.5] | [6, 6, 6] |
| `tentacle_bl_seg2` | `tentacle_bl_seg1` | [-12, 6.5, 12] | [-16.5, 3, 11.5] | [5, 5, 5] |
| `tentacle_bl_seg3` | `tentacle_bl_seg2` | [-15, 4.5, 15] | [-18.5, 1, 14.5] | [4, 4, 4] |
| `tentacle_bl_seg4` | `tentacle_bl_seg3` | [-17, 2.5, 17] | [-19.5, 0, 16.5] | [3, 3, 3] |
| `tentacle_bl_seg5` | `tentacle_bl_seg4` | [-18.5, 1.5, 18.5] | [-20, 0, 18] | [2, 2, 2] |
| `tentacle_l_seg1` | `body` | [-13, 8, 0] | [-18, 5, -3] | [6, 6, 6] |
| `tentacle_l_seg2` | `tentacle_l_seg1` | [-17, 6.5, 0] | [-22, 3, -2.5] | [5, 5, 5] |
| `tentacle_l_seg3` | `tentacle_l_seg2` | [-21, 4.5, 0] | [-25, 1, -2] | [4, 4, 4] |
| `tentacle_l_seg4` | `tentacle_l_seg3` | [-24, 2.5, 0] | [-27, 0, -1.5] | [3, 3, 3] |
| `tentacle_l_seg5` | `tentacle_l_seg4` | [-26, 1.5, 0] | [-28, 0, -1] | [2, 2, 2] |
| `tentacle_fl_seg1` | `body` | [-9, 8, -9] | [-13.5, 5, -13.5] | [6, 6, 6] |
| `tentacle_fl_seg2` | `tentacle_fl_seg1` | [-12, 6.5, -12] | [-16.5, 3, -16.5] | [5, 5, 5] |
| `tentacle_fl_seg3` | `tentacle_fl_seg2` | [-15, 4.5, -15] | [-18.5, 1, -18.5] | [4, 4, 4] |
| `tentacle_fl_seg4` | `tentacle_fl_seg3` | [-17, 2.5, -17] | [-19.5, 0, -19.5] | [3, 3, 3] |
| `tentacle_fl_seg5` | `tentacle_fl_seg4` | [-18.5, 1.5, -18.5] | [-20, 0, -20] | [2, 2, 2] |

UV for tentacles is shared by segment tier, not by direction:

| segment tier | UV island |
|---|---|
| seg1 (all 8) | tent_seg1 |
| seg2 (all 8) | tent_seg2 |
| seg3 (all 8) | tent_seg3 |
| seg4 (all 8) | tent_seg4 |
| seg5 (all 8) | tent_seg5 |

Color region for every tentacle cube: tentacle obsidian, with a cyan band at the joint (the inner end, toward the body) and a violet fleck near the outer end. Tips (seg5) get a brighter cyan tip pixel cluster, still inside the tent_seg5 island.

## Texture

- Texture size: **256×256**.
- Format: box UV, Bedrock/Blockbench layout.
- `uv` in the geo file is the top-left of that cube's net.

Box-UV net for a cube of size `[sx, sy, sz]` (sx = width X, sy = height Y, sz = depth Z):

| face | offset from uv | face size |
|---|---|---|
| up | (sz, 0) | (sx, sz) |
| down | (sz + sx, 0) | (sx, sz) |
| east (+X) | (0, sz) | (sz, sy) |
| north (−Z, front) | (sz, sz) | (sx, sy) |
| west (−X) | (sz + sx, sz) | (sz, sy) |
| south (+Z, back) | (2×sz + sx, sz) | (sx, sy) |

Net size = `(2×(sx + sz), sz + sy)`.

### UV islands (no overlaps)

| island | uv (u, v) | net size | used by |
|---|---|---|---|
| lower_shell | (0, 0) | 112×34 | lower_shell |
| mid_shell | (113, 0) | 96×29 | mid_shell |
| belly | (0, 35) | 80×23 | belly |
| upper_shell | (81, 35) | 72×22 | upper_shell |
| top_cap | (154, 35) | 48×14 | top_cap |
| front_ridge | (203, 35) | 36×10 | front_ridge |
| back_ridge | (0, 59) | 36×10 | back_ridge |
| right_ridge | (37, 59) | 36×20 | right_ridge |
| left_ridge | (74, 59) | 36×20 | left_ridge |
| spike_a | (111, 59) | 14×7 | spike_f, spike_b |
| spike_b | (126, 59) | 12×7 | spike_fr, spike_fl |
| spike_c | (139, 59) | 14×8 | spike_r, spike_l |
| eye_cyan_2x2x1 | (154, 59) | 6×3 | eye_cyan_f, eye_cyan_fr, eye_cyan_fl, eye_cyan_b |
| eye_cyan_1x2x2 | (161, 59) | 6×4 | eye_cyan_r, eye_cyan_l |
| eye_violet_2x2x1 | (168, 59) | 6×3 | eye_violet_fr, eye_violet_fl |
| eye_violet_1x2x2 | (175, 59) | 6×4 | eye_violet_r, eye_violet_l |
| tent_seg1 | (182, 59) | 24×12 | all 8 seg1 |
| tent_seg2 | (207, 59) | 20×10 | all 8 seg2 |
| tent_seg3 | (228, 59) | 16×8 | all 8 seg3 |
| tent_seg4 | (0, 80) | 12×6 | all 8 seg4 |
| tent_seg5 | (13, 80) | 8×4 | all 8 seg5 |

Leave the rest of the 256×256 atlas transparent.

Optional glowmask, same UV layout: only cyan and violet eye pixels and crack pixels are opaque. Do not put the glow on the obsidian body.

## Palette (16 colors)

No pure black (`#000000`). Luminance is Rec. 709 on 0–255: `0.2126 R + 0.7152 G + 0.0722 B`. Every color below is **≥ 60**, so opaque pixels below luminance 60 are **0%**, under the 5% cap.

| role | hex | luminance |
|---|---|---|
| void_shadow (darkest allowed) | `#4A4068` | 69.0 |
| obsidian_dark | `#534872` | 77.4 |
| obsidian | `#5E5280` | 87.9 |
| obsidian_mid | `#6C5E90` | 100.6 |
| obsidian_light | `#7C6EA3` | 116.8 |
| purple_highlight | `#8E80B6` | 134.9 |
| crack_violet_dark | `#6A3FA0` | 79.1 |
| crack_violet | `#8B5CF6` | 113.1 |
| violet_eye | `#B48CFF` | 156.8 |
| violet_eye_core | `#E0D0FF` | 214.8 |
| cyan_crack | `#1AA8B8` | 139.0 |
| cyan_glow | `#10D4C6` | 169.3 |
| cyan_eye | `#3DFFE8` | 212.1 |
| cyan_eye_core | `#C8FFF8` | 242.8 |
| slate_rim | `#6E6A88` | 109.0 |
| dust_violet | `#75648F` | 106.7 |

Paint rules:

- Body shells: `obsidian_dark`, `obsidian`, `obsidian_mid`, with `purple_highlight` on top-left faces (light from upper left).
- Belly: `void_shadow` and `obsidian_dark` only.
- Cracks on lower shell: `cyan_crack` / `cyan_glow`. Cracks on mid shell: `crack_violet_dark` / `crack_violet`.
- Crown spikes: `obsidian_mid` body, `purple_highlight` edges.
- Cyan eye cubes: `cyan_eye` with a 1-pixel `cyan_eye_core` center on the outward face.
- Violet eye cubes: `violet_eye` with a 1-pixel `violet_eye_core` center on the outward face.
- Tentacles: `obsidian` with `obsidian_dark` seams between segments, cyan joint band, violet fleck.

## Animations

Times are seconds. Rotations are degrees, relative to the parent, Blockbench sign. Position is in model units. Loop where noted. Do not keyframe `head`, `arm`, or `leg` bones; they do not exist.

Tentacle order for ripples, clockwise: `f, fr, r, br, b, bl, l, fl`.

### Idle sway — `animation.hollow_stalker.idle`, length 3.0, loop

| time | bone | change |
|---|---|---|
| 0.0 | body | position [0, 0, 0], rotation [0, 0, 0] |
| 1.5 | body | position [0, 0.6, 0], rotation [0, 0, 2] |
| 3.0 | body | position [0, 0, 0], rotation [0, 0, 0] |
| 0.0 | eye_crown | rotation [0, -4, 0] |
| 1.5 | eye_crown | rotation [0, 4, 0] |
| 3.0 | eye_crown | rotation [0, -4, 0] |

Tentacles, phase-shifted by 0.375 s per tentacle around the ring (3.0 / 8):

| segment | rotation at its own phase 0 | rotation at phase 1.5 | rotation at phase 3.0 |
|---|---|---|---|
| seg1 | [0, 0, 0] | [3, 0, 2] | [0, 0, 0] |
| seg2 | [0, 0, 0] | [5, 0, 3] | [0, 0, 0] |
| seg3 | [2, 0, 0] | [8, 0, 4] | [2, 0, 0] |
| seg4 | [3, 0, 0] | [10, 0, 5] | [3, 0, 0] |
| seg5 | [4, 0, 0] | [12, 0, 6] | [4, 0, 0] |

Opposite tentacles are half a cycle apart so the sway reads as a slow ripple, not a walk.

### Walk ripple — `animation.hollow_stalker.walk`, length 1.2, loop

A wave travels clockwise around the 8 tentacles. Tentacle `k` (0 = f) is offset by `k × 0.15` s.

For each tentacle, at its local time:

| local time | seg1 | seg2 | seg3 | seg4 | seg5 |
|---|---|---|---|---|---|
| 0.00 plant | [0, 0, 0] | [4, 0, 0] | [8, 0, 0] | [6, 0, 0] | [2, 0, 0] |
| 0.30 lift | [-8, 0, 0] | [-12, 0, 0] | [-10, 0, 0] | [-6, 0, 0] | [-4, 0, 0] |
| 0.60 reach | [6, 0, 0] | [10, 0, 0] | [12, 0, 0] | [8, 0, 0] | [4, 0, 0] |
| 0.90 plant | [0, 0, 0] | [4, 0, 0] | [8, 0, 0] | [6, 0, 0] | [2, 0, 0] |
| 1.20 plant | [0, 0, 0] | [4, 0, 0] | [8, 0, 0] | [6, 0, 0] | [2, 0, 0] |

Body: position y `0 → 0.4 → 0` over the 1.2 s. eye_crown follows body, no extra rotation.

### Ground slam — `animation.hollow_stalker.slam`, length 0.8, once

Front trio slams: `tentacle_f`, `tentacle_fr`, `tentacle_fl`. Other tentacles brace (small outward push).

| time | body | front trio seg1–seg5 | other tentacles seg1 |
|---|---|---|---|
| 0.00 | position [0, 0, 0] | rest | rest |
| 0.25 windup | position [0, 3, 0], rotation [-6, 0, 0] | seg1 [-18, 0, 0], later segments lag by +6° each toward raised | [4, 0, 0] |
| 0.45 slam | position [0, -1, 0], rotation [8, 0, 0] | seg1 [22, 0, 0], seg5 [16, 0, 0] down into the ground | [6, 0, 0] |
| 0.80 recover | position [0, 0, 0] | rest | rest |

Impact moment is **0.45 s**. Spawn the slam VFX then.

### Tendril whip — `animation.hollow_stalker.whip`, length 0.6, once

Only `tentacle_f`. Other tentacles stay in idle.

| time | seg1 yaw | seg2 yaw | seg3 yaw | seg4 yaw | seg5 yaw |
|---|---|---|---|---|---|
| 0.00 | 0 | 0 | 0 | 0 | 0 |
| 0.15 wind back | -12 | -8 | -4 | 0 | 0 |
| 0.32 crack forward | 28 | 36 | 42 | 34 | 22 |
| 0.60 return | 0 | 0 | 0 | 0 | 0 |

Yaw is rotation around Y, so the front tentacle sweeps sideways across the front. The tip lags the base by one keyframe step.

### Blink ambush — `animation.hollow_stalker.blink`, length 0.7, once

Matches the existing blink behavior: the stalker vanishes and reappears to strike. The teleport itself is code; this is only the pose.

| time | body | eye_crown | all tentacles |
|---|---|---|---|
| 0.00 | position [0, 0, 0], scale [1, 1, 1] | rest | rest, slightly spread |
| 0.20 tuck | position [0, -1, 0], scale [0.92, 0.85, 0.92] | rotation [6, 0, 0] | curl inward: seg2 [10, 0, 0], seg4 [16, 0, 0] |
| 0.35 vanish | scale [0, 0, 0] | scale [0, 0, 0] | scale [0, 0, 0] |
| 0.40 reappear | scale [1, 1, 1], position [0, 1, 0] | rest | still tucked |
| 0.55 snap open | position [0, 0, 0] | rotation [-4, 0, 0] | seg1 [-10, 0, 0] outward, seg5 [-18, 0, 0] |
| 0.70 rest | rest | rest | rest |

If scale-to-zero is undesirable in GeckoLib, hide with the existing invisibility/blink code and keep the tuck/snap poses only.

## Attack VFX (low particle counts, 0.2 multiplier)

Particle counts below are **base** counts passed through a 0.2 multiplier: `spawned = max(1, round(base × 0.2))`. Use Java `Math.round`. Do not spawn extra ambient particles.

| attack | when | effect | base count | after ×0.2 |
|---|---|---|---|---|
| ground slam | 0.45 s | one void-crack ring on the ground in front, cyan/violet, no lingering cloud | 10 | 2 |
| ground slam | 0.45 s | one small dust puff at the impact point | 5 | 1 |
| tendril whip | 0.32 s | one short cyan streak along the front tentacle tip | 5 | 1 |
| blink ambush | vanish 0.35 s | one violet puff at the departure point | 5 | 1 |
| blink ambush | reappear 0.40 s | one violet puff at the arrival point | 5 | 1 |
| idle | — | no particles | 0 | 0 |

Do not add particle bursts on the eye crown during idle. Keep attacks readable: the animation carries the motion, particles only mark the hit.

## Build checklist

- 65 cubes: 9 body + 6 spikes + 10 eyes + 40 tentacle segments.
- 8 tentacles, 5 segments each, side length 6 → 5 → 4 → 3 → 2.
- No bone named head, arm, or leg.
- Rest rotations all zero.
- Texture 256×256, 16 palette colors, no pure black, all palette luminance ≥ 60.
- Hitbox 3.0 wide × 1.6 tall.
