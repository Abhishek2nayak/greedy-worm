# Greedy Worm: Render, Skin and Effects Architecture (v2)

Status: **proposed, waiting for sign-off.** Nothing in this document is built yet. Skins are designed from scratch to
[SKIN_STANDARD.md](SKIN_STANDARD.md). The old skins are not migrated.

---

## 1. How the game works today

```
C++ WormSim (GDExtension, 60 Hz fixed step)        GDScript, every frame
  sim.step() ─ 0.29 ms ─────────────────►  play._render()
  snake_state(i)  → 27 floats (new array)    ├ for each visible worm: SnakePainter.prepare()  world→screen per sample
  snake_body(i)   → copy of the whole body   ├ SnakeSlot × 56 (3 Node2D each: glow / body / sparks)
  pellets_in()    → packed floats            │    body_layer.draw  → one of FIVE skin paths
                                             │    glow_layer.draw  → 20–70 blob stamps (additive)
                                             │    spark_layer.draw → 4–14 sparks
                                             ├ pellet_layer.draw  → one draw_texture_rect per pellet
                                             ├ floor layers, rim, zone (screen space, rebuilt each frame)
                                             └ HUD Control.draw   → whole HUD redrawn each frame
```

### The five skin paths (the core inconsistency)

| Path | File | Used by | Body | Head | Gulps | Face moods | Glow |
|---|---|---|---|---|---|---|---|
| Drawn discs | `snake_art.gd` | ~30 colour looks | stamped discs, 3 texture rects each | vector shapes + `worm_face.gd` | radius only | no | blobs |
| Drawn tube/bands | `snake_art.gd` | "snake" looks | polylines + circles per sample | vector skull | radius only | no | blobs |
| Stamped pieces | `skin_sprites.gd` | fire, doomsday, pixel skins | rigid sprites one by one (gaps on turns) | 1 sprite, hand-measured `neck_x`/`head_length` | radius only | no (head "hop") | blobs |
| Tube tile | `skin_sprites.gd::_tube` | fitted skins 42–52 | mesh, rebuilt as 16-col tiles | 1 sprite, hand-measured | radius only | no | blobs |
| Rigged strip | `tiffin_rig.gd` | Tiffin Titan (id 46 hard-coded) | one bending strip mesh ✅ | 17 layers × full 512² canvas | yes | yes | fixed palette |

Every skin behaves differently on turns, while eating and while boosting. Each new skin has meant new numbers or new
code. Only the last path matches the agreed direction: one bending strip and a face that reacts.

### Measured costs (desktop Ryzen 5 5500U, headless, GDScript CPU only)

| What | ms per frame |
|---|---|
| Native sim step | 0.29 |
| `_render()` prepare (1 visible worm) | 0.65 |
| **One 320-segment worm, body + glow + sparks** | **1.4 (rigged) – 2.0 (discs) – 2.7 (tube tile)** |
| Pellets | 0.35 |
| HUD overlay | 0.44 |

A mid-range Android phone runs GDScript about 3–5× slower than this desktop. A crowded screen with 15–25 visible worms
of mixed length therefore costs roughly **25–60 ms of CPU per frame on the phone**. That is the lag. The C++ sim is
not the problem. **The problem is GDScript building geometry for every worm, every frame, in screen space.**

### Every performance issue found

| # | Issue | Where | Effect |
|---|---|---|---|
| P1 | Every worm's geometry is built in GDScript each frame (per-sample loops, per-disc draw calls) | `snake_art.gd`, `skin_sprites.gd`, `glow_fx.gd` | main CPU cost, grows with worms × length |
| P2 | Everything is in **screen space**: any camera move rebuilds the floor, pellets, rim and every worm | `viewport.gd` `sx()/sy()` everywhere | nothing can be cached |
| P3 | **No interpolation** between 60 Hz sim steps; the camera also moves only on sim ticks | `play.gd::_process` | judder when a frame gets 0 or 2 steps; looks bad on 90/120 Hz phones |
| P4 | `Engine.max_fps = 60` hard cap | `play.gd::_ready` | high-refresh phones can't run smoothly |
| P5 | Glow = 20–70 large additive blob quads per worm, plus sparks | `glow_fx.gd` | GPU fill-rate (overdraw) and CPU |
| P6 | Each `SnakeSlot` makes its **own** `CanvasItemMaterial` (56 unique materials) | `snake_slot.gd::_init` | breaks 2D batching |
| P7 | Tiffin face = up to 17 draws of full 512×512 mostly transparent canvases, each its own texture | `tiffin_rig.gd` | overdraw plus a texture switch per layer |
| P8 | Pellets drawn one `draw_texture_rect` at a time | `pellet_painter.gd` | CPU per pellet |
| P9 | HUD fully redrawn every frame; zone circle clipped with `Geometry2D.intersect_polygons` on a 256-gon each frame | `overlay.gd` | avoidable CPU |
| P10 | `snake_state()`/`snake_body()` allocate new arrays per worm per frame | `worm_sim.cpp` | allocations and copies |
| P11 | Studio recolour is done on the CPU (`Recolor.copy` → `hue_rotate` on an Image) | `recolor.gd` | load hitch, extra VRAM per combo |
| P12 | Skin art comes in random sizes (256² to 1536×1024 webp, non-power-of-two, different core rows) | `assets/res/` | wasted VRAM; webp alpha fringes |
| P13 | `assets/res/` = 30 MB copy of the old Kotlin drawables, most unused | assets | APK size |

### Architecture problems (beyond speed)

- **A1. Skin data lives in code, in two languages.** Per-skin magic numbers sit in `skin_sprites.gd`. Look data is
  duplicated in C++ (`SNOUTS[53]`, `READY[15]` in `sim.cpp`), so it can drift.
- **A2. Skin-specific branches**: `TiffinRig.is_rigged(look)` checks `id == 46`, and only rigged looks get danger faces.
- **A3. Gameplay knows about visuals**: the sim's snout length changes hit-testing per skin.
- **A4. Effects are scattered**: gulps in `worm_motion.gd`, wave and taper in `snake_art.gd`, glow in `glow_fx.gd`,
  head hop in `snake_painter.gd`. Each skin path applies only some of them.
- **A5. Lighting conflicts**: the drop shadow says "light from top-left", while skin art bakes light into the texture.
  That baked light turns with the worm, so a worm heading left is lit from the bottom.

### What stays (these decisions were right)

- C++ GDExtension sim at a 60 Hz fixed step, kept separate from drawing.
- `gl_compatibility` renderer. It is the right choice for a 2D mobile game (widest device support, has 2D batching).
- The **strip body** idea (`TiffinRig._strip`) and the **mood blending** idea (`WormMotion`). Both get generalised to
  every skin.
- Floors (`prep_floor.py`, lava/lagoon shaders), the UI screens, and the test hooks.

---

## 2. Verdict on the suggested approaches

| Suggestion | Verdict | Final decision |
|---|---|---|
| Godot shaders for FX | **Yes, as one family** | One shared shader include and a small fixed set of material presets. Never a shader per skin. |
| AnimationPlayer for eyes/mouth | **No in-game; yes in menus** | 150+ worms would each need a node tree. Faces are driven in code from mood weights, as `WormMotion` already does. AnimationPlayer/Tween stays for UI previews and shop cards. |
| ArrayMesh for the body | **Yes, but built in C++** | Building the mesh in GDScript is exactly cost P1. C++ outputs ready vertex arrays for all visible worms in one call. |
| 2.5D art with baked light | **Yes, with one rule** | Bake only **rotation-safe** shading: lit from the camera, highlight down the centre, darker at both edges. Directional light, shine and rim come from the shader using the strip's real world direction. |
| Smooth body / curves / interpolation | **Yes** | Interpolate between sim steps, smooth the curve and resample by screen pixels, all in C++. |
| Universal Skin Engine | **Yes** | One renderer. A skin is a data file plus textures to a fixed template. |
| Universal Effects Engine | **Yes** | Driven by sim events, with LOD tiers. Effects carry no skin-specific code. |
| Master shader (metal, lava, ice, neon, cosmic, jelly) | **Yes** | 7 presets over one include (adds "standard"). Skins choose a preset and set parameters. |
| Digestion, living eyes, mouth, shine, breathing, boost trail, smooth growth | **Yes, all generic** | See §5. Growth is already smooth in the sim (`length_f` / `tail_t`). |
| Unique effect per legendary skin | **Yes, as parameters** | A legendary picks a "signature" module from the shared library and tunes it. No new code per skin. |

---

## 3. Target architecture

```
                         ┌───────────────────── C++ (GDExtension) ─────────────────────┐
 sim.step() @60 Hz ────► │ WormSim (unchanged gameplay)                                │
                         │ WormMesher.build(view_rect, alpha, lod_rules)               │
                         │   • interpolate prev→current body by alpha                  │
                         │   • cull, pick LOD, smooth (Catmull-Rom), resample by px    │
                         │   • strip vertices: miter-limited normals, taper,           │
                         │     gulp swell, breathing                                   │
                         │   • per-vertex data in COLOR: along-body, swell, seed, alpha│
                         │   • shadow strip, glow strip, boost-trail ribbon            │
                         │   • head/face quad placements (atlas rects + transforms)    │
                         │   → ONE packed result per frame                             │
                         │ PelletBuffer → MultiMesh transform+colour buffer            │
                         └──────────────────────────────┬──────────────────────────────┘
                                                        │ PackedArrays (no per-worm calls)
 GDScript (thin) ───────────────────────────────────────▼──────────────────────────────
  WorldRenderer: world-space canvas, Camera2D-style canvas transform (moves every frame)
    floor layers (as today, but world space)
    pellets          → MultiMeshInstance2D per atlas           (1–3 draw calls)
    shadows          → 1 canvas item, all worms               (1 draw call)
    glow + sparkle   → 1 additive canvas item, all worms      (1 draw call)
    boost trails     → 1 additive canvas item                 (1 draw call)
    worms            → 1 canvas item per visible worm: body strip + face quads from one atlas
                       (~2 draw calls, batch when skins match)
  SkinLibrary: loads SkinDef .tres → textures + one shared ShaderMaterial per skin
  FaceDriver:  WormMotion moods → which face layers / weights / pupil offset (data only)
  EffectsBus:  sim feed events → effect instances (pooled), LOD-gated
  HUD: Control nodes, redrawn only when values change; minimap at 10 Hz
```

### Frame budget (decided 2026-11-27: budget Indian phones, locked 60 fps)

Target devices: the phones most Indian players own, e.g. Helio G35/G85, Unisoc T606/T612, Snapdragon 4 Gen 1/680,
3–4 GB RAM, 720p screens, Mali-G52 / PowerVR GE8320 class GPUs. The game must feel smooth there; high-end phones get
nothing extra beyond resolution. **60 fps, vsync on, no 90/120 Hz mode.**

| Item | Budget |
|---|---|
| Sim step (C++) | ≤ 1.0 ms |
| WormMesher (C++, 30 visible worms) | ≤ 1.5 ms |
| GDScript glue (submit arrays, HUD deltas) | ≤ 1.5 ms |
| Total CPU | ≤ 8 ms (half the 16.6 ms frame, headroom for thermals) |
| Draw calls in a round | ≤ 100 |
| Visible worms at full detail (LOD 0) | ≤ 5; the rest drop to LOD 1/2 |
| Skin VRAM, all skins loaded | ≤ 25 MB (ETC2/ASTC compressed) |
| Render resolution | world rendered at ~720p height on budget GPUs; HUD stays at native resolution |

### Key decisions in detail

1. **World space plus a canvas transform.** Vertices stay in world coordinates. The camera is a transform applied by
   the renderer, so moving the camera costs nothing. Floor and rim geometry are built once.
2. **Interpolation.** C++ keeps each worm's previous body samples. Render position = `lerp(prev, cur, acc / STEP)`.
   The camera follows the interpolated head every frame, not every tick. The 60 fps cap is removed and the game
   stays locked at 60 Hz with vsync (decided: no high-refresh mode). Interpolation still matters, because frames
   and sim steps drift apart, which today gives frames with 0 or 2 steps.
3. **One strip body for every skin.** It is the `TiffinRig._strip` method moved to C++ and hardened:
   - Normals from a smoothed window, and the **miter is limited by curvature**, so tight U-turns don't fold the inner
     edge.
   - The **taper is procedural** (width eases to ~35% over the last ~2.5 body-widths), so no tail asset is needed and
     the tail can never gap.
   - The texture `u` is measured from the head in world units at the **unswollen** radius, so the pattern rides the
     body and doesn't swim during gulps.
   - Samples are spaced by **screen pixels** (≈ 6 px), not by segment stride, so quality is equal at every zoom.
4. **The vertex COLOR channel carries data, not tint.** `r` = position along the body (0 head → 1 tail), `g` = gulp
   swell, `b` = per-worm seed, `a` = fade. This works in the Compatibility renderer, with no custom vertex formats.
5. **One ShaderMaterial per skin, shared by every worm wearing it.** Every new material is pre-warmed on the loading
   screen, so Android never hitches the first time a skin appears.
6. **The sim knows only `skin_id: int`.** No visual data lives in C++: `SNOUTS`/`READY` go away, and the head hitbox
   is the body radius for every skin (round heads, see the standard). GDScript passes the list of bot-eligible skin
   ids into `sim.start()`.
7. **LOD tiers** are chosen per worm in C++ from on-screen radius and rank:

   | Tier | When | Body | Face | Glow / shine | Trail / particles |
   |---|---|---|---|---|---|
   | LOD 0 | player, plus the largest few on screen, radius ≥ 14 px | full shader preset | all moods, roaming pupils, blinks | yes | yes |
   | LOD 1 | radius 5–14 px | full shader preset | base, eyes open/closed only | glow strip only | no |
   | LOD 2 | radius < 5 px | standard preset, no gulps | head base only | no | no |

---

## 4. Universal Skin Engine

A skin is **one `SkinDef` resource plus textures that follow [SKIN_STANDARD.md](SKIN_STANDARD.md)**. No skin has code.

```gdscript
# res://skins/<skin_id>/skin.tres  (class SkinDef extends Resource)
id: int                 # stable save key, never reused
title, rarity, price, free: bool, bot_eligible: bool
body_tex: Texture2D     # 1024×256 seamless strip
mask_tex: Texture2D     # optional 1024×256: R emission, G shine/metal, B height, A translucency
face_atlas: Texture2D   # built by tools/skin_build.py from the 512² layer canvases
face_kit: StringName    # "shared_round" | "shared_cute" | "own" (legendary)
palette: primary, secondary, glow (3 colours: glow, particles, minimap dot, UI)
material: StringName    # standard | metal | lava | ice | neon | cosmic | jelly
material_params: Dictionary   # e.g. {shine_speed=0.6, emission=1.4}, checked against the preset's list
trail: StringName       # boost trail preset
signature: StringName   # legendary only: one module from the effects library
signature_params: Dictionary
```

- **Studio (mix and match)** works for free. Every skin uses the same template, so any head can sit on any body. Hue
  shift is a shader uniform, not a CPU image copy.
- **Bots wear real skins**, picked from `bot_eligible` skins; LOD keeps that cheap.
- **Adding a skin** = drop the art in `art/skins/<id>/`, run `tools/skin_build.py <id>` (it validates, trims, packs
  the atlas and writes the `.tres`), then commit. If validation fails, the skin is not built.

---

## 5. Universal Effects Engine

Effects take their inputs from data the sim already produces (state arrays plus the feed beats). None of them knows
which skin it is drawing on.

| Effect | Trigger | How | Cost |
|---|---|---|---|
| Digestion | `eaten` delta (exists) | gulp list per worm (from `WormMotion`, moved to C++) widens the strip; COLOR.g lets the shader brighten the bulge. Jelly/ice presets show a glowing food blob inside it. | vertex data only |
| Eating | ATE beat for that worm | mouth-open layer, head pop (squash and stretch), pellet suction flight (exists) | face weights |
| Living eyes | always | pupils roam towards the steering aim, then the nearest food or threat; random blinks, sometimes double (exists, now generic) | 1 quad |
| Expressions | mood: idle / eat / boost / danger / dead (exists) | eased weights blend face layers; danger check runs for every worm on LOD 0 | face weights |
| Breathing | always | vertex shader, ±1.5% width sine wave travelling tailward | free |
| Dynamic shine | always (presets) | shader highlight band sweeping along `u` over time; direction from the strip's world angle vs the fixed light | free |
| Boost | sprint_glow | additive ribbon from the last trail points (palette colours) plus a shader speed streak; LOD 0 only | 1 shared draw |
| Smooth growth | mass | sim already eases length (`length_f`); radius gets a 150 ms visual ease | free |
| Death | FELL beat | ghost swell and fade (exists) plus a shader dissolve, from the same preset | per ghost |
| Legendary signature | always / on events | one library module, e.g. `orbiting_motes`, `ember_drip`, `frost_breath`, `star_parallax`, `lightning_arc`, `petal_trail` | LOD 0 only |

Effects are pooled (no allocation during a round) and capped by count per frame.

---

## 6. Master shader system

`res://game/fx/worm_common.gdshaderinc` holds the shared code: COLOR decoding, taper alpha, breathing, gulp swell,
world-angle lighting, shine sweep, dissolve, hue shift. Each preset is a short shader file that includes it:

| Preset | Look | Technique (all mobile-safe) |
|---|---|---|
| standard | glossy cartoon | world-angle rim + specular band |
| metal | chrome / gold / steel | 1D matcap gradient indexed by the body's world angle + fast shine sweep, masked by `mask.G` |
| lava | molten cracks | emission in `mask.R` × scrolling noise + flicker; heat shimmer on the glow strip |
| ice | frozen glass | fresnel edge from strip `v`, translucency `mask.A`, sparkle hash points |
| neon | glowing tubes | strong emission + additive outer glow strip, pulsing |
| cosmic | starfield inside the body | screen-space parallax star layers shown through `mask.R` |
| jelly | wobbly gummy | vertex wobble on gulps, translucency, visible digestion |

Rules: no texture fetches in loops, at most 3 texture samples per pixel, no `discard` on the body, and no
screen-reading (`SCREEN_TEXTURE`) on worms.

---

## 7. Implementation plan (after sign-off)

| Phase | Deliverable | Done when |
|---|---|---|
| 0. Baseline | On-device profiling overlay (fps, CPU ms, draw calls, visible worms); record the current phone numbers | numbers written down |
| 1. Render core | `WormMesher` in C++ (interpolation, smoothing, strip, taper, gulps, LOD, shadow/glow strips); world-space canvas; removal of `SnakeSlot`'s 3-node layout; placeholder test skin | 30 visible worms within budget on the phone; U-turn + gulp render test passes |
| 2. Skin engine | `SkinDef`, `SkinLibrary`, `tools/skin_check.py` + `tools/skin_build.py`, shared face kit, generic `FaceDriver` (from `TiffinRig`) | a skin built only from art + `.tres` works in the round, menus and Studio |
| 3. Shaders | `worm_common` + 7 presets, pre-warm step | each preset on a test strip, no first-use hitch |
| 4. Effects | EffectsBus, boost trail, digestion visuals, death dissolve, signature module library | all §5 effects on the test skin |
| 5. Rest of world | pellets on MultiMesh, HUD redraws only on change, zone circle cached | budget met with a full screen of pellets |
| 6. Remove legacy | delete `snake_art.gd`, `skin_sprites.gd`, `tiffin_rig.gd`, `worm_face.gd`, `recolor.gd`, the old Look catalog, `SNOUTS`/`READY`, unused `assets/res/` | APK smaller; `check_scripts.gd` passes |
| 7. Skins | 10 new skins to the standard (4 free, 3 epic, 3 legendary) | each passes the validator and the U-turn + gulp test |

Phases 1–3 come first; skin art can be produced while they are built, as long as it follows the standard.

---

## 8. Progress log

### 2026-11-27: Phase 0 + Phase 1 (first pass)

Built:
- **Perf HUD** (`game/perf_hud.gd`): pause menu → PERF STATS. **Bench mode**: `GREEDY_BENCH=1`, or
  `adb shell "run-as com.greedyworm.snakebattle.debug sh -c 'touch files/bench.txt'"` on the phone (remove the file
  afterwards). It starts a round with a shielded, grown, self-steering player, pulls ~30 bots round it every 5 s,
  runs the old painter for 20 s and then v2 for 20 s uncapped, and logs `PERF` lines (`adb logcat -s godot:V`).
- **Native renderer** (`native/src/worm_render.cpp`): snapshots for interpolation, gulps, ghosts and head hop in C++;
  one `render()` call builds every visible worm's strip (Catmull-Rom subdivision by screen px, curvature-safe edges,
  procedural blunt tail with round cap, gulp swell) and submits it to the RenderingServer. One canvas item per worm
  (pooled), one shared shadow item, one shared additive glow item. LOD by on-screen radius.
- **World-space drawing** (`game/worm_layer.gd`), with the camera following the *interpolated* head every frame.
- **Native pellets** (`render_pellets`): GDScript pellet drawing turned out to be the biggest CPU cost (3.7–6.3 ms
  on desktop), so it was pulled forward from Phase 5: one batch per texture, in world space.
- Placeholder skins (`game/placeholder_skins.gd`) built from each Look's colours until the skin engine lands.
- `worm_body.gdshader`: the COLOR-as-data convention is in place (along, swell, seed, fade).
- The old painter is still reachable (pause → NEW RENDERER off) for A/B checks until Phase 6.
- Test: `OUT=/tmp/x godot --path godot-snake -s res://../tools/tests/v2_shapes.gd` renders straight / U-turn / coil.

Build note: every scons platform writes the same `native/src/*.os` files. Never run two builds at once, and delete
`src/*.os` between platforms (`find src -name '*.os' -delete`), or the link mixes architectures.

Phone results (Motorola Edge 40 Neo, Dimensity 7030: **faster than our budget target**), bench scene = ~30 bots
pulled round a giant shielded player, plus a flood of death drops (harsher than normal play):

| Worms on screen | Old painter | v2 (first pass) |
|---|---|---|
| 5–8 | 37–40 fps | 59–61 fps |
| 12–14 | 29–32 fps | 39–58 fps |
| 18–26 | 21–25 fps | 45–54 fps |

v2 per-frame costs on the phone at ~20 worms: sim 1.7 ms, worm meshes 2.0 ms, pellets 2.4–7.2 ms (grows with the
drop flood), HUD 1.1 ms, RenderingServer CPU 2.4 ms. That adds up to about 11 ms of a 20 ms frame. The rest is not
measured yet: the GPU timer returns 0 on this GLES3 driver, and the phone renders the world at the full 2400×1080.

Still open to reach 60 fps in big fights on budget phones:
1. Render the world at ~720p in a SubViewport (HUD stays native). This also tells us whether the GPU is the limit.
2. Pellets on MultiMesh with the bob/grow animated in the shader, so per-frame CPU work no longer scales with
   pellet count.
3. Mesher trims: fewer exp() in the gulp loop, reuse geometry for LOD 2 worms, skip shadows on LOD 2.

### 2026-11-27 (later): 60 fps work + Phase 2 (skin engine) first pass

60 fps work:
- **World renders at ≤720 px tall** into a SubViewport (`play.gd::_fit_world`, `WORLD_HEIGHT`), scaled to the
  screen; the HUD stays at native resolution. The world still draws in screen units, so nothing else changed.
  RenderingServer CPU on the phone fell from ~2.4 ms to ~0.8 ms.
- The mesher picks detail and LOD from real world pixels (`set_pixel_scale`). Pellet batches use a (kind, art) table
  and cull sub-pixel items.
- Phone, crowded bench with the 720p world: 20–30 worms now mostly 57–60 fps (old renderer 24–32 fps); the heaviest
  food-flood moments still dip to ~49.

Phase 2:
- `tools/skin_build.py <name>`: validates against SKIN_STANDARD.md, auto-fixes (seam, top/bottom light re-balance,
  variant transparency, canvas rescale), cuts face layers from full-head variants by difference (edge-safe, hole-
  closed masks), packs a face atlas, and writes `godot-snake/skins/<name>/` (body.png, face.png, skin.json,
  BUILD_REPORT.txt) plus `skins/index.json`.
- Runtime: `game/skin_def.gd` + `game/skin_library.gd` (loads index + skin.json), `WormLayer` gives the player
  `Game.skin_v2` and ~35% of bots a library skin (the rest placeholders until there are more skins).
- Native faces (`draw_face`, `update_face`): the moods idle/blink/roaming pupils, eat (happy eyes + chomp), boost
  (angry eyes), danger (wide eyes + tremble) and dead (X eyes; the extra layer, e.g. the crown, flies off) work for any
  skin with a face atlas. LOD 1 shows only the idle face; LOD 2 only the head base. The per-skin strip length comes
  from the art (`strip_widths`).
- Menus: `WormPreview.skin` draws new-engine skins natively (`render_preview`); the Home avatar draws the equipped
  skin's head from its atlas. The Glow and Backgrounds pages show it.
- Not yet: the Skins screen catalog (Explore / My Skins / buy / equip) still lists the old Looks; Studio is parked.

### 2026-11-27 (later): Skins screen on the new engine, facing-down art, 4 new skin briefs

- Each built skin gets a Look entry (`Look.skin_looks_by_id`, ids ≥ 101, `skin_name` set), so the existing Skins
  screen, detail panel, buy (coins) and equip work unchanged. `Look.shop()` now lists only new-engine skins; the old
  catalog is retired from the shop (bots still use it until there are enough new skins). `Game.skin_v2` is derived
  from the equipped Look; old saves fall back to a free skin, else the first built one. The sim maps ids ≥ 101 to the
  starter look (no visual data in C++).
- Card art: `card.png` (any aspect) is shown on cards and in the detail panel.
- New skins are drawn **facing down** (portrait pose, which image models draw better); `skin.yaml: facing: down`,
  and the build tool turns the art (verified: identical layer positions). Own faces are allowed for every tier.
- Briefs and draft skin.yaml: `art/skins/{llama,cat,bulldog,robo}/` (ids 102–105).

### 2026-11-27 (later): Phase 3 shaders

- `game/fx/worm_common.gdshaderinc` (COLOR decoding, cylinder lighting from screen-space UV derivatives so the light
  stays fixed in the world, shine sweep, ghost dissolve, hue shift) + `worm_fragment.gdshaderinc` + seven presets
  `worm_{standard,metal,lava,ice,neon,cosmic,jelly}.gdshader`, each a short `preset()` function.
- COLOR.b now carries kind + seed (body `seed*0.5`, head layers `0.5+seed*0.5`): head art is finished art and only
  fades/dissolves. Breathing (±1.8% travelling width) moved into the native mesher.
- One ShaderMaterial per skin (`SkinLibrary.make_material`, params checked against the preset's uniforms); the native
  renderer sets it per canvas item when it assigns a worm. Placeholders use the standard material.
- Masks from colour rules (`skin.yaml: mask`, seed-and-grow) in `tools/skin_build.py`; Raja Bagh uses `metal` on its
  gold chain and medallions only.
- Pre-warm: every material draws a near-invisible speck for the first frames of a round.
- Test: `OUT=/tmp/g.png godot --path godot-snake --resolution 1920x700 -s res://../tools/tests/preset_gallery.gd`.

### 2026-11-27 (later): Cat, Bulldog and Robo built; two build-tool fixes for every skin

- Cat (103, free), Bulldog (104, rare) and Robo (105, legendary, neon on its cyan parts, antenna extra) built from
  the user's art. Cat is the free skin, so new players start in it.
- Head disc: `disc_of` now fits a circle to the outline from 360 rays and drops the ones that hit an ear, antenna,
  crest or whisker. The old bounding-box estimate let Robo's antenna and ear pods shrink its head by 13% and push it
  backwards. Existing skins moved under 1%. The roundness check is now "share of the outline on one circle" (≥ 60%).
- `mouth_open` is now cut by what the edit changed against the master (plus the mouth box), not by everything in the
  face that differs from the no-face base. Before, the master's eyes came along inside the open-mouth layer and
  showed through the happy eyes while eating and the X eyes when dead (Llama had it too).

### 2026-11-27 (later): calmer eating faces

- One chomp per bite, timed from the bite (`CHOMP_TIME` 0.24 s: moves 80%, rests 20%). Before, the mouth ran on a
  free 0.29 s sine for 0.38 s and the squash on a 0.14 s one, so one pellet gave 2 mouth openings and 3 pumps.
- Debounce: a bite during a chomp queues exactly one more, so a food flood is a steady rhythm, not a restart per step.
- `calm` (0 at girth 1 → 1 at girth 3): chomps up to 1.8× slower, squash −65%, mood pop −75%, eat mood held longer.
- Mood hysteresis: a mood stays at least 0.2–0.55 s (danger still shows at once), so a flickering danger check no
  longer flickers the face.

### 2026-11-27 (later): release prep — Worm Clash rebrand, code skins, old painter removed

- **Old painter gone.** v1 (`SnakePainter`, `SkinSprites`, `TiffinRig`, `SnakeArt`, `GlowFx`, `WormMotion`), the
  Skin Studio and the Glow FX tab are deleted, with the old skin art (~14 MB). Menus draw every worm natively.
- **Glow:** no always-on aura (Toxic washed the skin green). The boost glow is a slim band (1.45× radius, 0.32×boost).
- **Bots** all wear skins: `BOT_CODE_SHARE` 50% code skins in random palette colours, the rest PNG skins.
- **Code skins** (`native/src/code_skin.cpp`, `skins/code_skins.json`): plain single-colour worms, recolourable.
  `make_code_strip` (body), `make_code_head` (head disc, passed as `head_tex`; the face's base layer draws it) and one
  shared `make_code_face` atlas at half resolution (rects carry a 67th float, the atlas scale). ~0.2 MB per colour.
  Material: standard with lighting/spec/sweep off so the body matches the head. Sunny (111) and Splash (112) are the
  free starters; Cat (50) and Panda (100) are `starter: true` paid skins.
- **Food:** `FOOD_TARGET` 32200 → 22000; a fallen worm drops one pellet per two segments (same total worth).
- **Banner:** `Game.set_banner` (screen wish) + `Game.track_modal` (popups register in `_init`); only Home wants it.
- **King crown** is `assets/res/icon_crown` everywhere (`Art.crown`).
- **Brand:** Worm Clash: Snake Battle — app label, project name, logo, launcher/adaptive icons, boot splash image off,
  splash loader is `ui/worm_loader.gd` (the player's worm crawling 0→100%). Package id and `greedy_profile` save key
  stay. Version 11 / 2.0.0.

### 2026-11-27 (later): download size 114 MB → ~42 MB (version 12 / 2.0.1)

- The Android side is only the Godot host now: `GodotGameActivity`, ads, Play Billing, `store/`, a slim `ui/Profile`
  (same SharedPreferences keys) and `Screens.kt`. The old Kotlin game (activities, sim, painters, layouts, 190 skin and
  floor images, sounds) is deleted; git history has it.
- Textures import as lossy WebP 0.85 (`[importer_defaults]`), except floor `fx.png`, skin `mask.png` and skin
  `body.png` strips (they tile; `tools/skin_build.py` writes a lossless `.import` for new bodies). 54.9 → ~12 MB.
- Unused Godot assets (old floors, old logo/backdrop copies, a few icons) are left on disk but excluded in
  `export_presets.cfg`.
- R8 keep rules for Godot (JNI) in `app/proguard-rules.pro`. `ndk.debugSymbolLevel = SYMBOL_TABLE` is set, but the
  shipped .so files are already stripped, so Play's "no debug symbols" note stays (advisory).
