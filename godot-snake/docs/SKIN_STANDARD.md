# Skin Asset Standard (v2)

v2 (2026-12-07): segment bodies and side fringe (§3b), game-rendered cards (§6). Recipe and reasons:
`art/PROMPTS_roadmap_assets.md` Part S.

Every skin must meet this standard before it is built. `tools/skin_check.py` will test the measurable rules. When an
asset fails, it is **flagged and not implemented** until it is fixed or the exception is approved. No skin gets custom
code; anything a skin needs beyond this standard is a change to the standard itself, decided first.

Architecture context: [ARCHITECTURE.md](ARCHITECTURE.md).

## 1. Files per skin

```
art/skins/<skin_id>/
  skin.yaml                 required   title, rarity, price, palette, material, params, trail, signature
  source/body.png           one of     seamless strip, 4:1 to 8:1 (any size; rebuilt to 256 px tall)
  source/segment.png        these two  ONE body plate, stacked by the build tool (§3b); preferred for paid skins
  source/segment_b.png      optional   accent plate, same size as segment.png, used by `segment.pattern`
  source/head_master.png    required   square canvas, the full head with the idle face
  source/v_*.png            own face   edits of the master (see §5): v_no_face, v_no_pupils, v_eyes_closed,
                                       v_eyes_happy, v_eyes_angry, v_eyes_wide, v_eyes_x, v_mouth_open, v_no_<extra>
  source/mask.png           optional   same size as body (R emission, G shine/metal, B height, A translucency)
  card.png                  required   512 × 512 (shop / skins screen art); rendered by the game for v2 skins (§6)
```

Build: `python3 tools/skin_build.py <skin_id>` checks everything, auto-fixes what it safely can (seam cross-fade,
top/bottom light re-balance, missing transparency on variants, canvas rescale), cuts the face layers and writes
`godot-snake/skins/<skin_id>/` (body.png, face.png atlas, skin.json, BUILD_REPORT.txt) plus `skins/index.json`.
FLAG / MISSING lines in the report go back to the artist; nothing is hand-fixed in the engine.

```
```

No tail file. The tail taper is procedural.

## 2. Global rules (all files)

| Rule | Value |
|---|---|
| Format | PNG, 8-bit RGBA, sRGB, straight (not premultiplied) alpha. No webp or jpg sources. |
| Style | Smooth 2.5D cartoon render, thick soft outline, saturated colours, LBS-like. Not pixel art, not photoreal. |
| View | Straight top-down. **New skins face DOWN** (head at the bottom, like a portrait, which image models draw far better; decided 2026-11-27). `skin.yaml: facing: down`; the build tool turns the art to the engine's +X. Raja Bagh's art faces right (`facing: right`). |
| **Lighting** | **Lit from the camera only.** Highlight runs down the centre line, darker towards both edges, soft occlusion at the rim. **No directional light from one side, no baked cast shadow, no glow halo baked outside the silhouette.** The engine adds direction, shine, glow and shadow. |
| Edge | Outline colour = a darkened version of the base colour, never pure black, 3–5% of body width |
| Transparency | Fully transparent outside the silhouette; no stray pixels with alpha below 0.04 |

The lighting rule matters most. The body turns in every direction, so light baked from one side shows up on the wrong
side when the worm heads left.

## 3. Body strip: `body.png`, 4:1 to 8:1

- The band's height is the body width; transparent rows above and below are cropped by the build tool. Once
  cropped, the band fills its full height: the top row is the top outline and the bottom row the bottom outline.
- **Seamless horizontally**: the first column must continue the last (validator: mean edge difference ≤ 6/255).
- Length is 4–8 body-widths (decided 2026-11-27 with the first Raja Bagh body, which is 6.3:1). The engine reads the
  length from the image, so the pattern is never squashed. Any feature that must not look repeated should appear at
  most once per strip.
- Shading is **symmetric** top vs bottom (validator compares the luminance profile of a top row with its mirror row
  at the bottom; ≤ 10% difference). Asymmetric patterns are fine (e.g. a stripe on one side) as long as the **light**
  is symmetric.
- No head, tail or end caps in the strip.

## 3b. Segment body: `segment.png` (recipe v2, preferred for rare and above)

Image models draw one detailed plate far better than a long seamless strip, so paid skins deliver a single plate and
the build tool makes the strip.

- Square canvas (1024 × 1024), art facing down like every new skin. The plate's solid body is about 62% of the width
  and 55% of the height, centred.
- **Top edge rounded** (the tail side): it lies over the plate behind it. **The bottom 45% is hidden** under the next
  plate, so it stays plain; gems, crests and other key details go in the upper half.
- **Fringe:** spikes, legs, fins or tufts may stick out left and right into the transparent margin, at most 60% of
  the body width past each edge (validator). They do not change collision; the engine draws the strip wider by the
  measured `fringe` and keeps the cylinder lighting on the body only.
- `segment_b.png` (optional): the same plate with one accent (gem, crest, glowing core); identical size, outline and
  lighting.
- `skin.yaml`: `segment: { pattern: AAAB, overlap: 0.45 }`. The tool stacks 10–20 plates per strip, about 6 body
  widths long, each plate drawn over the one behind it. The strip is seamless by construction.
- Same lighting rules as §2; the symmetry check runs on the built strip.
- Validator: plates cover ≥ 95% of the body rows (raise `overlap` if not), fringe ≤ 60%.

### 3c. Stamped body: `body: stamp` (premium, Little Big Snake style; added 2026-12-07)

With `body: stamp` in `skin.yaml` (needs §3b plates), the engine does not bend a strip: it draws every plate as its
own rigid quad along the worm, tail first, so plates overlap on the inside of a bend and fan open on the outside,
and never stretch. The build tool also writes `plates.png` (the plates side by side, 256 px per body width, mipmapped)
and `plates_mask.png`, and `skin.json` gets `stamp: {atlas, mask, cells, stride, len, across, pattern}`; spacing is the
plate pitch (`overlap`). The strip `body.png` is still built as a fallback. Skins without `body: stamp` keep the strip
exactly as before. Each plate breathes slightly in a wave down the body (more while boosting).

Code (plain colour) worms always use stamping: a chain of glossy balls (`WormSim.make_code_ball`), one every 0.32
body widths (`SkinLibrary.CODE_STAMP`), Worms Zone style.

### 3d. Scale body: `body: scale` (scale skins; added 2026-12-07)

Kit-style discs (`body_0.png`, `body_1.png` ... on a 512 canvas, body circle r 220, facing up) completely covered in
faceted overlapping scales whose rim pokes out past the circle by up to 25 px. The art job and the principles are in
`~/Desktop/snake-skin-kit/PROMPTS_SCALE.md`. It is built like `body: disc`, plus:

- **The tail keeps the body's width** (stamp `taper` 1.0) and ends with a round disc. There is no `tail.png`.
- **The head is the body's size** (stamp `head` 1.0, not 1.1). `head.png` sits on the same 220 px circle and its edge
  is a ring of plates as rough as the body's rim, never a smooth circle.
- `eyeballs.png` and the mood eyes already sit on the head's sockets, so they are not shifted forward. `pupil.png` is
  drawn at the middle of each eye white (found from `eyeballs.png`; kit-v3 discs do the same).
- **Mouth (from 2026-12-07, every new skin):** `head.png` has no mouth. `head_mouth.png` (closed) and
  `head_mouth_open.png` (open) are edits of `head.png` with only the mouth added; skin_build keeps what changed in the
  front of the head as the `mouth_closed` / `mouth_open` layers. Ready layers `mouth.png` / `mouth_open.png` also work.
  The engine fades the open mouth in on every bite, when scared and when knocked out.
- `skin.yaml`: `body: scale`, `disc: { stride: 0.32, pattern: [0, 0, 1, 1] }`. `taper` and `head` can be set in `disc:`
  but the defaults above are the standard.
- Engine: the stamp array may end with `-1, taper, head` after the pattern; without it, taper is 0.5 and head 1.1.

## 4. Head: `head_base.png` 512 × 512

- One **round disc**: centre (256, 256), radius **200 px**. The silhouette stays within radius 200–215.
- **No snout, no long muzzle.** Short decorations (ears, horns, crest) may go up to radius 240, never in front of
  the disc beyond x = 470.
- Body width on this canvas = 400 px, so the head appears 1.0–1.1 × the body width in game.
- The back half (x < 256) must blend into the body: the base colour at the left edge of the disc matches the body
  strip's middle colour.
- Eyes and mouth are **not** painted on `head_base` when the skin uses a shared face kit.

## 5. Face

**Default: shared face kit.** Every common, rare and epic skin uses one of the shared kits, so all faces animate the
same way and look like one family. Kits are made once by us:

| Kit | Character |
|---|---|
| `shared_round` | big round eyes, friendly |
| `shared_cute` | sparkly eyes, small mouth |
| `shared_fierce` | narrow eyes, fangs |

**Own face (any tier, decided 2026-11-27)**: the full-head-variant pipeline makes own faces cheap, so every skin
may have one. Shared kits stay available for quick commons. The skin supplies its own layers in the same 512 canvas and position as `head_base`:

| Layer | Required | Notes |
|---|---|---|
| `eyes_open` | yes | whites + outline, **no pupils** |
| `pupils` | yes | pupils only, centred in the eyes (the engine moves them up to 9 px) |
| `eyes_closed` | yes | blink |
| `mouth_closed` | yes | |
| `mouth_open` | yes | eating / gasping |
| `eyes_happy` | yes | eating mood |
| `eyes_angry` + `brows_angry` | yes | boosting mood |
| `eyes_wide` | yes | danger mood |
| `eyes_x` | yes | death |
| `extra_*` | optional, ≤ 3 | e.g. lid, steam; animated only by the engine's generic parts (hop, rattle, drift) |

`tools/skin_build.py` trims every layer and packs them into a single 1024² atlas, so artists always work on the full
512 canvas.

**Accepted delivery for own faces (AI art):** instead of separate transparent layers, deliver **full-head variants**.
Each one is an *edit of the same master head image* (same pose, size and position), with only the eyes, mouth or
extra changed. The build tool registers every variant to the master and extracts each layer as the difference.
`head_base` = the master with the eyes and mouth removed. `pupils` = the master minus the "eyes without pupils"
variant. An `extra_*` layer = the master minus a variant where that part has been removed.

## 6. Card: `card.png` 512 × 512

The whole worm in an S-curve, centred, on a transparent background. It must use the same art as in game (same colours
and face). For v2 skins the card is rendered by the game from the built skin, with its effect on, so it always
matches; an AI-drawn card is accepted only for v1 strip skins.

## 7. `skin.yaml`

```yaml
id: 101                      # assigned by us, never reused
title: "Sone ka Ajgar"
rarity: legendary            # common | rare | epic | legendary
price: 4000                  # or free: true
bot_eligible: true
palette: { primary: "#F0B020", secondary: "#E02020", glow: "#FFE680" }
material: metal              # standard | metal | lava | ice | neon | cosmic | jelly
material_params: { shine_speed: 0.8, metal: 1.0 }
face_kit: own                # shared_round | shared_cute | shared_fierce | own
facing: down                 # direction the head points in the source art: down (default for new skins) | right
extras: [crown]              # own-face extra_* layers (≤ 3); generic motions only: hop on eat, fly off on death
trail: sparks_gold
signature: orbiting_motes    # legendary only, from the effects library
signature_params: { count: 5, colour: "#FFE680" }
```

Unknown keys, unknown presets or parameters outside a preset's allowed list are validation errors.

### 7b. Effects: `fx:` (premium skins)

Lighting effects drawn by `game/fx_painter.gd` from the shared atlas (`tools/prep_fx.py`, art in `art/fx/source/`).
A skin only picks modules and colours: no per-skin code.

```yaml
fx:
  modules: [arc_bolts, ember_trail, boost_burst, glow_trail]   # any of the modules below
  color: "#FF2548"         # main light colour
  core: "#FFD0D8"          # hot centre of bolts and sprites (default white)
  sprite: ember            # ember_trail / orbit_motes sprite: ember | spark | star | ash | bubble | ice_shard | wisp
```

| Module | What it draws |
|---|---|
| `arc_bolts` | Jagged lightning along the body, re-drawn ~16 times a second |
| `flame_aura` | Flame tongues licking up from both sides of the body |
| `ember_trail` | Sprites shed from the body that drift off and fade |
| `orbit_motes` | Sprites circling the head |
| `boost_burst` | A flash ring at the head when a boost starts |
| `glow_trail` | A soft light ribbon over the back half of the body |
| `body_aura` | A halo of light round the whole worm, head to tail, with a slow pulse (added 2026-12-08; every premium skin) |

Rule: effects show while boosting. Once the worm's score passes `FxPainter.ALWAYS_ON_SCORE` (200,000) they idle at
40% all the time and go to full while boosting. Full effects only on the player and the 4 nearest effect worms;
bots wear an effect skin about 1 time in 15.

### 7c. Edge tint and glow wave (stamped bodies; added 2026-12-07)

- `shadow: "#rrggbb"` or `shadow: { color: "#rrggbb", strength: 0.85 }` in skin.yaml. Pixels that are dark
  (r+g+b < 0.45) **and** semi-transparent take this colour, unlit, alpha × strength (Little Big Snake style). So draw
  plate and disc outlines as a **soft, see-through dark edge**: an opaque black line is not tinted. `strength: 0` turns
  it off. Stamped skins without `shadow` get the primary colour darkened 72%; strip skins get none.
- Stamped bodies get a glow wave by plate number (a band every 24 plates, kept off the first ~10, stronger on boost)
  instead of the sliding shine sweep, which only works on strips. Code worms have it off.
- Plate spacing uses the body width without gulp swell and breath, so plates stay put while food passes.
- Judge every disc and plate at **34 px body width** (`~/Desktop/snake-skin-kit/tools/check_disc.py`).

## 8. Rarity tiers

| Tier | Material | Face | Trail | Signature |
|---|---|---|---|---|
| Common (free) | standard | shared | default | none |
| Rare | standard or one simple preset | shared | coloured | none |
| Epic | any preset | shared | preset trail | none |
| Legendary | any preset + mask | own allowed | preset trail | one signature module |

## 9. Checklist the validator runs (and I check before implementing)

1. Files present, exact sizes, PNG RGBA.
2. Body strip: full-height silhouette, seamless edges, symmetric shading.
3. Head: disc at (256,256) r≈200, nothing beyond the limits, no snout.
4. Face layers (if own): all required layers, same canvas, pupils separate.
5. No baked directional light or outer glow (luminance balance and alpha-outside checks).
6. `skin.yaml` valid against the preset and effect lists.
7. In-engine test render: straight run, U-turn, gulp, boost, every mood. Looked at before shipping.

## 10. AI art prompts

Image generators rarely output exact sizes or true seamless strips. Treat their output as **source**: the build tool
resizes, crops and makes the strip seamless (offset + blend), and the validator decides. Every prompt must state:
top-down view, head facing DOWN (portrait pose), lit from the camera / centre highlight, no shadow, no glow outside, transparent
background, round head with no snout, eyes and mouth left off the head (when a shared face kit is used).


## 11. Materials and masks (Phase 3)

`material` picks one preset; `material_params` may only use that preset's parameters (the loader warns otherwise).

| Preset | Parameters (besides the shared ones) | Uses mask channel |
|---|---|---|
| standard | none | G for where the shine sweep runs |
| metal | `metal`, `metal_tint` | **G**: where it is metal (whole body without a mask) |
| lava | `emission_color`, `emission_strength` | **R**: glowing parts (dark parts without a mask) |
| ice | `ice_color`, `frost` | **A**: see-through rims |
| neon | `neon_color`, `emission_strength` | **R**: glowing parts (bright parts without a mask) |
| cosmic | `deep_color`, `star_density` | **R**: where the stars show (whole body without a mask) |
| jelly | `jelly_color`, `clarity` | none |

Shared parameters on every preset: `light_strength`, `spec_strength`, `shine_strength`, `shine_speed`, `hue_shift`.
Colours are written `"#RRGGBB"`.

The mask is built from colour rules, not painted by hand (a painted `source/mask.png` may come later):

```yaml
mask:
  shine: { hue: [47, 68], sat: 0.3, val: 0.6, grow: 3, grow_hue: [30, 70], grow_val: 0.55 }
```

`hue` is in degrees (a range may wrap past 360), `sat`/`val` are minimums 0..1. With `grow`, the first rule only
*seeds* on unmistakable pixels and then grows that many pixels into neighbours matching the looser `grow_*` rule:
use it when the effect's colour overlaps the rest of the skin (Raja Bagh's gold vs its fur highlights). Optional
`open: 1` removes specks from the seeds, but it also erases details thinner than 3 px. Channels: `emission` (R),
`shine` (G), `height` (B), `clear` (A).
