# Handoff: Worm Clash: Snake Battle (formerly Greedy Worm) — latest 2026-11-27e



## Latest session (2026-12-08): Kraken Skull + Prism Mirror skins, moving mouths (uncommitted) — START HERE

Skins are made one at a time from `~/Desktop/snake-skin-kit/SKINS_v3.md`. **The user generates every image from my
prompts; never draw skin art in code** (memory user-generates-art). Check the files and report problems **before**
building.
- **Kraken Skull (id 120):** in game and on the phone.
  - Body = the user's own v3 (tentacle braid in the middle, ribs out to both sides; kit file
    `sprites/kraken_skull/body_0-v3.png`). Ribs are exactly 100 px apart, so stride 0.227.
  - The skull is drawn face-on, so the head and eye files in `art/skins/kraken_skull/source/` are the kit files turned
    180° (fangs lead). The body still faces up.
  - Open points: the body reads thin at phone size (the braid is about a quarter of the body width); `eyes_x` is dim.
- **Prism Mirror (id 121):** in game and on the phone (art in `greedy-worm/sprites/prism_mirror/`).
  - Built from v1 art: 8 small tiles across with thin gaps, which blur into stripes at phone size.
  - The user said that is the most important problem. SKINS_v3 now asks for version C: 86 px tiles, rows 100 px
    apart, 14 px dark `#5E6A86` gaps, about 5 across. Test picture: `snake-skin-kit/sprites/prism_mirror_tile_test.png`.
  - The user will regenerate `body_0`, `head`, `head_mouth` and `head_mouth_open` later.
- **Moving mouth for kit/scale heads (`skin_build.py` build_kit_head, SKIN_STANDARD §3d):**
  - `head.png` has no mouth. `head_mouth.png` (closed) and `head_mouth_open.png` (open) are edits of `head.png`.
  - The tool keeps what changed in the front of the head as the `mouth_closed` / `mouth_open` layers. Ready layers
    `mouth.png` / `mouth_open.png` also work.
  - The engine already fades the open mouth in while eating, scared or knocked out.
  - Every new skin needs both mouth files. Old skins (Kraken, Pink Python, Ember) have none yet.
- **Rules for future prompts:** draw heads seen from above with the nose at the top; any texture must stay readable at
  34 px (gaps ≥ 13 px on the 512 canvas; check_disc first).
- **Done later on 2026-12-08 (user: "one by one, don't break the game"):**
  1. Aura: new fx module `body_aura` in `fx_painter.gd` (`_aura`, `_aura_cap`).
     - A halo round the whole worm with round caps at the head and tail, drawn under the worm.
     - Same rule as the other effects: full while boosting, 40% past 200k.
     - Added to the 7 premium skins without a glow (kraken, prism, ember, pink python, royal cobra, nebula, circuit eel).
     - Void Breaker and Thunder Ronin keep their glow_trail.
  2. Scores now 1,234,567 / 320K / 1.5M / 2.1B (`game/score.gd`; the function names are unchanged).
     - Test: `tools/tests/score_format.gd`.
  3. English names: Raja Bagh is now Tiger King, Agni Phoenix is now Blaze Phoenix.
     - Changed in skin.yaml and the built skin.json only; ids and folders are unchanged.
     - These were the only Hindi titles in the Skins screen. The old catalog with Hindi names is used only by bots.
  4. Analytics (Firebase), roadmap phase 0. Code is ready; it does nothing until `app/google-services.json` exists.
     - `game/analytics.gd`: `Analytics.event(name, params)`. Debug prints need `GREEDY_ANALYTICS=1`.
     - Events:
       - `round_start` {mode, floor, skin, power_play}
       - `round_end` {score, rank, takedowns, seconds, cause, won, revived, ...}
       - `ad_watched`
       - `skin_bought`
       - `purchase_start`
       - `open_screen` {shop|skins}
     - Android: `Analytics.kt` and `AndroidServices.logEvent`.
       - The google-services plugin is applied only when the json exists.
       - firebase-bom 33.7.0.
       - On the phone: no crash, and Firebase is inactive (no json yet).
     - Still to do (user):
       - a Firebase project for `com.greedyworm.snakebattle` (and `.debug`)
       - put the json in `app/`
       - Play Data safety: Analytics, app interactions
       - add analytics to the privacy policy
     - Optional: an EEA consent flag.
  5. Skin prompts batch 2 rewritten (v2) as real snakes:
     - File: `~/Desktop/snake-skin-kit/SKINS_v3_batch2.md`.
     - The v1 cartoon version is kept as `_v1_cartoon.md`.
     - Ids 122–128: Tiki Viper, Leaf Viper, Ruby Dew Viper, Crimson Brute, Street Cobra, Patchwork Viper, Tangerine
       Python.
     - Waiting for the user's generated files.
  6. Skins load only when needed (SERVER_PLAN step 1, agenda item 1):
     - SkinDef textures and material are lazy getters. `SkinLibrary.load_textures` loads them;
       `SkinDef.release()` drops them.
     - `SkinLibrary.prepare_round(player_skin)` runs from WormLayer._init. It picks the round's bot skins
       (4 plain + 1 fx), loads them and the player's skin, and releases every other art skin.
     - Bench result: 5 art skins in memory instead of 17. In the busiest shot texture memory went from 560 MB to
       364 MB.
     - Debug log: `GREEDY_SKINLOG=1`.
     - Skins without card.png (circuit_eel, ember_drake, nebula_serpent) still load fully when the Skins screen
       shows their card, because their card is a live preview.
  - Checks used: `scratchpad/run_tests.sh` pattern (check_scripts, skins_flow, shop_flow, bench_sim).
    - skins_flow and shop_flow fail before and after (pre-existing).
  - APK installed.
- **Agenda status, asked by the user on 2026-12-08:**
  - Done:
    - premium effects (fx_painter: boost + 40% idle past 200k)
    - Wild Garden + Food Truck + insects
    - Hedge Maze walls
    - 2 mythic skins + scale skins
  - Not done:
    - phase 0 (English names, K/M scores, analytics)
    - skins on demand (SERVER_PLAN 1–2)
    - shop relaunch / IAP
    - effect preview in the Skins screen, remote threshold
    - daily missions / bounty / cloud save / Season Pass
    - Shock Breath
    - **multiplayer: not started** (SERVER_PLAN step 4, planned last)

## Latest session (2026-12-07h): why skins aren't smooth + step 1 engine fixes (uncommitted) — START HERE

- Diagnosis (user asked why skins aren't smooth like LBS): the art is the main cause. Scale discs carry ~30 tiny scales
  plus a full dark rim, stacked every 0.32 widths: at the real ~34 px body it reads as noise / a stack of coins. The LBS
  teardown artifact (BcmgxnLZtGgrF4WkpkAj76) shows stride 0.55–0.65 (meaning unverified), one dark-edge tint, glow wave.
- Engine (SKIN_STANDARD §7c): `shadow` edge tint uniform (`shadow_tint`), glow wave by plate number in vertex COLOR.r
  (sweep off for stamped bodies via `stamp_body`; code worms `glow_wave` 0), plate spacing from width without gulp/
  breath (`g_base`), LOD 2 drops every other plate but keeps the pattern count, head flashes red (`Snake::hurt`, COLOR.r on
  head layers) on a red-zone burn or a shield bounce off the rim / a hedge. Linux lib rebuilt; **Android libs NOT rebuilt**.
- Kit preview (`~/Desktop/snake-skin-kit/preview.html`): my changes were reverted at the user's request (back to the
  original). Pink Python + Royal Cobra sprites are still in `sprites/` as `pink_*` / `cobra_*` (unused by the preview).
- Android libs rebuilt, debug APK installed on ZD222HYLL9 (launched, no errors in logcat).
- `PROMPTS_SCALE.md` is now v2 (v1 kept as `PROMPTS_SCALE_v1.md`): 9–12 plates ≥110 px, gaps 14–18 px, ball shading
  darkest at the back edge, soft see-through dark edge, rim bumps ≤10 px (was 25: needs the user's OK), stride 0.45.
  New `~/Desktop/snake-skin-kit/tools/check_disc.py <folder>` renders the snake at 34 px → `check.png`.
- **Superseded the same day (user decision, memory scale-skin-v3-seamless):** settings stride 0.23, pattern [0], full
  width, head = body (Ember Drake: `taper: 1.0, head: 1.0`; disc skins may now set taper/head in skin.yaml; Pink Python
  and Royal Cobra set to stride 0.23 / [0]). `PROMPTS_SCALE.md` is now **v3**: clean Ember-like scales, no disc
  outline/rings, side-to-side shading only, scale row height = stride (≈100 px on 512; tested: other heights smear).
  v2 kept as `PROMPTS_SCALE_v2.md` (not used). check_disc.py defaults stride 0.23, pattern 0. APK reinstalled.
- Next: user makes Pink Python from v3, then `python3 tools/skin_build.py pink_python`.

## Latest session (2026-12-07g): scale skins Pink Python (118) + Royal Cobra (119), on the phone (uncommitted) — START HERE

- New mode `body: scale` (SKIN_STANDARD §3d): kit discs covered in scales, tail keeps full width, head = body size.
  The stamp array can end with `-1, taper, head`; `SkinRef.taper_end` / `head_fit` replace the TAPER_END / HEAD_FIT
  constants per skin (defaults unchanged).
- `skin_build.py`: `body: scale` = disc + taper 1.0 + head 1.0, eyes not shifted; pupils now go to each eye white's
  centre for every kit skin (Ember still lands at the old 0.24 / ±0.45).
- Art: `sprites/pink_python`, `sprites/royal_cobra` (made by the user from `~/Desktop/snake-skin-kit/PROMPTS_SCALE.md`),
  copied to `art/skins/<id>/source`. Pink Python is the signature skin. Its card.png is a crop of the concept, which
  has a dirt background: it needs a clean card. Prices are drafts (epic 3000).
- Not yet: `accessories.gd` still sizes hats by HEAD_FIT 1.1; Tiger Python art not made.

## Latest session (2026-12-07f): stamped bodies, Worms Zone balls + LBS plates (uncommitted) — START HERE

- Three body modes (user decision, see SKIN_STANDARD §3c):
  - Old PNG skins: the bending strip, unchanged.
  - Code worms: a chain of glossy balls (`WormSim.make_code_ball`, `SkinLibrary.CODE_STAMP` stride 0.32).
  - Premium skins with `body: stamp` in skin.yaml: every recipe-v2 plate is its own rigid quad, tail first.
- Engine: `worm_render.cpp` `build_worm(..., Stamp)` walks the body by arc length, one plate every `stride × local body
  width`, pattern counted from the head, with a breathing wave (more on boost). `set_skin` and `render_preview` take an
  optional `stamp` array `[cells, stride, len, across, pattern...]`.
- `tools/skin_build.py` `build_stamp` writes `plates.png` + `plates_mask.png` and `skin.json.stamp`. Void Breaker and
  Thunder Ronin now use `body: stamp`.
- Tide Emperor: asset job for an image agent in `art/skins/tide_emperor/PROMPTS.md` (13 steps). Its skin.yaml still
  needs writing (use `body: stamp`, pattern AAAB, metal material).
- LBS teardown doc (user's): https://claude.ai/artifact/BcmgxnLZtGgrF4WkpkAj76. Next ideas from it, in order:
  - glow wave by part index, plus pupils that grow on boost
  - part animations in skin.yaml
  - `ground_dust` / `tail` fx
  - body-list skins (food chain)
  - skin pieces from chests with shown odds
  - water patches, event rounds
- Android libs rebuilt; the APK was NOT installed (phone disconnected). `tools/tests/v2_shapes.gd` is stale (it
  references `Game` from a -s script); use round_shot.gd.

## Session (2026-12-07e): lighting effects, rounder code worms, Hedge Maze with deadly walls (uncommitted)

User went to sleep and said "complete what you can". The phone was unplugged before the last install: the APK at
`app/build/outputs/apk/debug/app-debug.apk` (04:36) has everything below but is NOT on the phone yet. Run
`./gradlew :app:installDebug`, then push `MAZE` into the debug app's `files/floor.txt` (it holds `GARDEN` now) or
remove that file and buy the map in Themes.
- **Effects (roadmap 3.3, phase 1)**: `game/fx_painter.gd`, a GDScript layer (no native change): `under` (glow trail,
  flame tongues) below the worms, `over` (lightning, shed sprites, orbit motes, boost burst) above. Skins opt in with
  `fx:` in skin.yaml (SKIN_STANDARD §7b, passed into skin.json by skin_build.py). Rule: on while boosting; past
  `ALWAYS_ON_SCORE` 200000 idle at 40%; max 5 worms (player + nearest); bots wear an fx skin 1 in 15
  (`SkinLibrary.FX_BOT_ODDS`). Lightning arcs crackle AROUND the body (user: not on top of the skin). Atlas:
  `python3 tools/prep_fx.py` (art/fx/source -> assets/fx/fx_atlas.png, greyscale, tinted per skin). Debug:
  `GREEDY_FX=1` forces full effects. Void Breaker: red arcs + embers; Thunder Ronin: gold arcs + sparks.
  Not done: effect preview in the Skins screen, the remote-setting threshold.
- **Code skins ("pipe" worms)**: `make_code_strip` in `native/src/code_skin.cpp` now 512x128 with 6 rounded segment
  rings per strip that bow round the tube, deeper side shading, darker rim, back highlight. Looked like a flat hose
  before. Head unchanged.
- **Hedge Maze (`MAZE`, 2500 coins)**: garden floor/food with deadly hedge walls. Layout data in `game/maze.gd`
  (3 broken rings, spokes, scattered walls/L-corners/pillars; capsules) -> `WormSim.set_walls` before start. Sim:
  `Arena::walls`, `wall_gap/in_wall/wall_steer/wall_push`, nose in a wall = death (`lost_to_wall`, game over says
  "Crashed into a hedge"), shield bounces off, `Pilot::avoid_walls`, creatures/truck/critters steer round, no
  food/coins/spawns inside. `game/wall_painter.gd` draws the hedge strip along each wall; minimap shows walls; start
  note "Hedges are deadly!". Probe `tools/tests/maze_probe.gd` (3 sim min): heads inside walls 0; bot deaths 240 open
  vs ~420 maze, of which only ~24 on walls (the rest are body crashes from tighter traffic).
- Bench shots (GREEDY_BENCH) show worms across hedges: that is the bench's shield + debug_gather teleport, not a bug.
- User asked to reverse-engineer Little Big Snake / Worm Hunt skins with REA: declined (their art); ideas come from
  screenshots and our recipe v2.

## Session (2026-12-07d): first two recipe-v2 skins built (uncommitted)

- `art/skins/void_breaker/skin.yaml` (id 113, lava, emission on the red cracks, extra feathers) and
  `art/skins/thunder_ronin/skin.yaml` (id 114, lava with gold emission on the bolts, extra crest). Both legendary,
  price 6000 (draft). Ids 111/112 are the code skins. All SKIN_STANDARD checks pass (segment mode, fringe 44%/40%).
- Thunder Ronin uses the `_v2` segment plates (rounded top edge, detail in the upper half: matches recipe v2); the
  first plates are kept in `source_v1/`. Head stays the first master because the eye/mouth variants were made from it.
- `tools/tests/round_shot.gd`: `LOOK=<id>` now owns the look first, so a paid skin can be worn in a bench round.
- Debug APK installed. Next (user's ask): plain colour "pipe" code skins look bad when big; a new map with deadly
  walls/blocked sections inside the arena.

## Session (2026-12-07c): Wild Garden biome + Food Truck + moving insects (uncommitted)

User said "leave skins for now". Built roadmap phase 5. Debug APK installed on the phone (`.debug` app), with
`files/floor.txt` = GARDEN pushed so it opens on Wild Garden without buying it (user:// floor.txt hook, debug only).
- Assets: `python3 tools/prep_biome.py wild_garden` (art in `art/biomes/wild_garden/source/`) -> floor via
  prep_floor.py (`assets/floors/garden/`), food `assets/res/gfood_*.png`, props + hedge `assets/biomes/garden/`,
  truck `creatures/food_truck/master.png`, `assets/res/icon_truck.png`.
- Floor `GARDEN` (2000 coins): `game/fx/garden_floor.gdshader` (relief, wind sway, cloud shadows), fireflies
  particles, hedge wall along the arena edge (`FloorPainter.BORDERS`, `_wall`).
- Props: `game/prop_painter.gd`, hash-placed, decoration only; low props + shadows under worms (`prop_low`), mushroom
  caps / leaf canopies over worms (`prop_high`), see-through when the player is under. Still render:
  `FLOOR=GARDEN OUT=/tmp/x.png X=2000 Y=1000 ZOOM=2.5 godot --path godot-snake -s res://../tools/tests/biome_still.gd`.
- Food Truck: creature kind TRUCK in sim.cpp (`run_truck`, TRUCK_* in sim.h), every 130-180 s from ~50 s, 28 s, drops
  DROP food + a coin every 2 s, not deadly, bots trail it. Painter `_truck`, minimap dot, yellow off-screen arrow
  (`overlay._truck_pointer`), note "FOOD TRUCK!". Uses Cue.ARRIVE: a horn sound would be better (ask user).
  `round_shot.gd` now takes `CREATURE=4`.
- Moving insects: `WormSim.set_critters(moves, worth, keep)` before start (`PelletPainter.critters`); `Arena::run_critters`
  moves FOOD of critter art within 1500 of the player (crawl / hop away / flutter / run); `Pantry.dir`; renderer
  rotates them (`rquad`). Golden beetle 12x worth, ~1.6% of food. All other floors: off, same rng stream as before.
- Android libs rebuilt (needs `ANDROID_HOME=$HOME/Android/Sdk` for scons). skins_flow.gd has 2 FAILs that also fail on
  HEAD (pre-existing).
- Not done: Food Truck HUD icon unused, floor shop preview still shows generic food, roadmap phase 0 (names, K/M, analytics).

## Session (2026-12-07b): skin recipe v2 built (uncommitted)

- User approved recipe v2 (LBS-level skins) and said: map stays 2D, no real 3D. SKIN_STANDARD is now v2 (§3b).
- `tools/skin_build.py`: segment mode. `source/segment.png` (+ `segment_b.png`), `skin.yaml: segment: {pattern: AAAB,
  overlap: 0.45}` -> seamless strip; writes `fringe` to skin.json. Plates stack tail -> head, each over the one behind;
  the lower 45% of each plate is hidden, so details go in the upper half.
- Fringe (spikes past the body edge): `set_skin(..., fringe)` / `render_preview(..., fringe)` (default 0), edge width
  `r * (1 + fringe)` in `build_worm`, shader uniform `fringe` keeps cylinder light on the core. Tested in a bench round
  with a throwaway skin (removed). **Only the Linux debug lib was rebuilt; Android libs still need a rebuild.**
- Art in: `void_breaker/source/concept.png` = approved quality bar. `thunder_ronin/source/concept_alt.png` is v1-style
  (big smooth tubes, no fins, long helmet): asked the user to redo it with the v2 concept prompt.

## Session (2026-12-07): roadmap proposal (no code changed)

- `godot-snake/docs/ROADMAP.md`: verdicts on the user's 8 ideas, phases 0–10, and 7 decisions waiting for the user (§5).
- `art/PROMPTS_roadmap_assets.md`: full prompts for Void Breaker + Thunder Ronin, concepts for 6 more mythic
  skins, effect sprites, Wild Garden biome (floor, insect food, Food Truck, props, hedge border), mythic card frame.
- Key facts found: giant bots sit at 300k–800k score (clashes with a 200k "always-on effects" rule); no analytics in
  the app; the slim engine has no networking or noise module.

## Session (2026-12-05): sound mix, golden drop glow, skin picks (uncommitted) — START HERE

- **Sound:** `Game.CUE_FILE` = [file, pitch, gain]. "Game over" plays the moment the player dies (music dips), effects sit
  under the music, round music is louder (`MUSIC_VOLUME`). No sound on the results card any more.
- **Dead-worm food glow** (`assets/res/drop_glow.png`) is a soft dark-green glow (user asked: glow, not a ring, dark green).
- **Version is 17 / 2.0.6** again (user asked). Release file: `work/WormClash-2.0.6-v17-new.aab`. Click sound = old one (HEAD).
- **New skins the user picked:** bhains_ji, murga_pagal, baingan_babu, capy_bhai, sloth_don (art in `art/skins/`, not built
  into the game yet). The other 5 are in `~/Desktop/worm-clash-extra-files/skins-not-selected/`.
- **Themes (floor + matching food): only suggested, not built.** User wants Candy, Ocean, Neon.
- **Slim Godot engine:** `app/engine-libs/<abi>/libgodot_android.so` (git-ignored) replaces the Maven one
  (`pickFirsts` in app/build.gradle.kts). Built from Godot 4.7.2-stable source in `~/tools/godot-src/godot` with
  `tools/build_slim_engine.sh <arm64|arm32|x86_64>` (2D only, GL Compatibility, no physics/nav/XR/Vulkan/advanced GUI,
  only gdscript/freetype/text_server_fb/ogg/vorbis/webp/svg modules; needs NDK 29.0.14206865 + Swappy). Keep
  `deprecated` ON: the game uses Color8 / Image.create and godot-cpp needs get_godot_version. Engine 71 -> 24 MB,
  Play download ~42.5 -> ~27 MB. If engine-libs is missing, the build silently uses the full Maven engine.
  A new script/scene feature that needs a removed class (3D, physics, RichTextLabel, PopupMenu...) needs a rebuild.

## Session (2026-12-04b): version 18 / 2.0.7, new sounds + Accessories (uncommitted)

- **Sounds:** the user's 6 Pixabay files (originals in `art/audio/pixabay/`) replace the 12 disliked WAVs, which are in
  `~/Desktop/worm-clash-extra-files/old-sounds`. `Game.CUE_FILE` = [file, pitch] per Cue. New round music, cut to loop.
- **Skins -> Accessories:** data in `godot-snake/accessories/` (index.json + PNG), `game/accessories.gd`,
  `ui/skins/accessory_page.gd`. Only the player wears them. Starter art is SVG in `art/accessories/`. Coins only.
- **Prompts for the user to run:** `art/PROMPTS_10_new_skins.md`, `PROMPTS_floors.md`, `PROMPTS_accessories.md`.

## Session (2026-12-04): version 17 / 2.0.6 = old game, parked files moved out (uncommitted)

- Gameplay is the same as version 16. A smaller arena / fewer worms was tried and **reverted on the user's request**.
- `packaging { jniLibs { useLegacyPackaging = true } }` is on (user approved): Play's install screen 94 -> 45 MB.
- **Parked files are outside the repo** in `~/Desktop/worm-clash-extra-files/`: `new-skins/`, `neon-and-juice/`, promo
  images. Branch `hold/neon-juice` still exists too.
- Plan for downloadable skins and the server: `godot-snake/docs/SERVER_PLAN.md` (not started).

## Session (2026-12-03): version 16 / 2.0.5 cleanup pass (uncommitted)

- **On hold (user's call):** Neon Rush + Juice Splash floors are saved on branch `hold/neon-juice` (commit fd64c9b, a
  full snapshot that also holds the creatures/recorder work of that moment) and removed from this branch. The 10 v15
  skins (vetaal ... yamdoot_lekhak) moved to `art/skins_hold/` (build output, move back into `godot-snake/skins/` and
  rerun the index line in tools/skin_build.py to restore). Unknown saved skin ids fall back to the default skin.
- **Home banner removed** everywhere (Game.set_banner/track_modal, Kotlin setBanner/loadBanner, AD_BANNER).
- **Ad request loop fixed** (`AdMobAds.kt` Slot): retries back off 30 s .. 15 min, nothing loads in the background
  (`AdMobAds.onForeground` from GodotGameActivity onResume/onPause). It was 17K requests / 19 impressions.
- **Red Zone** no longer lands on the player (`RedZone::place`: edge 250..1500 from the player, retries near the wall).
- **Creature coins cut ~60%**, swapped for food (Piggy ~12, Slime ~9, Crab ~29 coins per catch).
- **CloseButton** (`ui/close_button.gd`): code-drawn red candy close button with squash/spring; used by every popup.
- **Sounds:** 12 new synthesised SFX in `assets/audio/*.wav` (red warn/armed/blast, burn, feast10, shield, perk, bonk,
  jackpot, boss, zone, gulp), mapped in play.gd `_react`. Made with a numpy script (scratchpad, not kept).
- **Code worms' face:** eyes moved back, huge grin with teeth (closed) / wide D with buck teeth + tongue (eating),
  `native/src/code_skin.cpp`.
- **Ad recorder:** player steers round bodies by simulating its real turning (`director.gd _safe_aim`); every take
  counts head-over-body frames and record.sh says CLEAN or record again. hunt/king/growth measured 0 in most runs.
- Release AAB built (version 16 / 2.0.5) at `app/build/outputs/bundle/release/app-release.aab`.

## Session (2026-11-29c): ad recorder + marketing plan

- `tools/ugc/record.sh <scene> <look>` records a staged round with Godot's movie writer (1080x1920, 60 fps, game
  audio) to `work/ugc/raw/` (+ `.json` event log). Scenes in `tools/ugc/director.gd`: growth, hunt, coil, creatures,
  king. Uses a throwaway save (`XDG_DATA_HOME=work/ugc/.userdata`) and a temporary `godot-snake/override.cfg`.
- `tools/ugc/make_ad.py` cuts a raw clip into an ad (hook text, cuts on events, counter, logo end card).
- Game hooks added for it (all off by default): `WormSim.debug_director(immortal, lure)` (Snake::immortal / lure in
  sim.h/.cpp), `play.world_height`, `Overlay.ad_clean`, `WormLayer.show_names`. Linux debug lib rebuilt; Android
  libs not rebuilt (the fields default to off, so nothing changes until the next Android build).
- Marketing: `marketing/30_DIN_PLAN.md` (30-day plan), `marketing/UGC_ADS.md` (ad scripts, edit prompts, where to post).

## Latest session (2026-11-29b): treasure creatures (v16 work, uncommitted)

- Sim: `Creature` + `Arena::run_creatures` in `native/src/sim.{h,cpp}`. PIGGY (3 bumps), SLIME (splits into 3
  SLIME_BITs), CRAB (legendary, once a round at 200-320 s, 3 bumps, hides when tired). First at 40 s, then every
  60-90 s, max 2 roaming. Flee from heads within 650, stamina drains while running (fresh 1.25x cruise, tired 0.75x),
  1 s panic dash faster than a sprint after each bump. Bots within 900 chase (`Pilot::seek_creature`). Loot =
  pantry COIN + DROP rings (`creature_loot`). Beats CREATURE_IN/HIT/CAUGHT (15/16/17).
- Draw: `game/creature_painter.gd` (placeholder shapes until `res://creatures/<id>/<variant>.png` exist; prompts in
  `art/PROMPTS_creatures.md`), minimap dots in `overlay.gd`, notes/sounds in `play.gd`.
- Test hook: `files/creatures.txt` on the phone (or desktop user dir) spawns all three right after the countdown
  (`WormSim.debug_creature`, 300 ahead of the player). Remove the file to stop it.

## Latest session (2026-11-29): version 15 (2.0.4) gameplay pass — START HERE

Uncommitted on `feat/godot-snake-game`; debug APK installed on the phone, user has not play-tested yet.
- Sim (`native/src/sim.{h,cpp}`): food 22000→13500 (eat reach / magnet pull left as before, user asked); bots 25% less sharp (seek ranges, `SHARP_SHARE` 0.22, lookahead, hunt lead, `BOT_WITS` 0.75 on dodge
  margin); death food laid along the body line (`drop_along`, ~1 pellet / 0.75 r, cap 240); Red Zone blast with head
  outside burns the share of segments inside (`Snake::cut_by`, new beat `RED_CUT`); Mystery box also bursts 18 food
  + 5 coins round the worm. `Snake::big_bites` counts specials / x5-x10 / worth>=8 bites.
- Renderer: swallow bulge only on big bites, slim (0.06..0.13), debounced (`GULP_JOIN`), no swell behind the head
  (`GULP_NECK`, fixes code skins' head looking detached); drop pellets a bit bigger.
- GDScript: crown behind the King's head (eased heading, `worm_layer.gd`); minimap draws the player's body shape
  (`Frame.trail`, `overlay.gd`; user wanted the shape, not a travel trail); floor-themed food sets (`PelletPainter.theme`); RED_CUT note.
- 5 more skins in index (aara_pishach, mahakaay_daitya, nau_poonch, oni_shogun, yamdoot_lekhak): all 10 new skins
  still have no sources in `art/skins/` (only Codex's generated_images).
- Test: scratchpad-style headless script stepping `WormSim` and counting feed beats (RED_CUT = 14).

## Latest session (2026-11-27e): release prep, rebrand, code skins — START HERE

Committed on `feat/godot-snake-game`; details in `godot-snake/docs/ARCHITECTURE.md` §8 (last entry). Release AAB
built with the upload key (version 11 / 2.0.0). Open: Yeti needs `v_eyes_wide.png`; Raja Bagh mouth redo; code-skin
names (Sunny/Splash) and palette are placeholders the user may rename. `tools/tests/round_shot.gd` takes screenshots
of a bench round (LOOK=<id>, AURA=<key>).

## Latest session (2026-11-27d): Cat, Bulldog, Robo in game — START HERE

Built and committed on `feat/godot-snake-game`; details in `godot-snake/docs/ARCHITECTURE.md` §8 (last entry).
- 5 skins built: raja_bagh, llama, cat (free default), bulldog, robo. Prompts and skin.yaml drafts are ready for
  panda, frog, gummy, yeti, phoenix (`art/skins/LINEUP.md`).
- Art goes in `art/skins/<name>/source/` (card in `art/skins/<name>/card.png`); `godot-snake/skins/<name>/` is
  build output and gets overwritten. The user once dropped art there by mistake.
- Still open: Raja Bagh `v_mouth_open` redo, Phase 4 effects, food on the graphics chip.

## Latest session (2026-11-27c): 720p world + Phase 2 skin engine + Raja Bagh in game — START HERE

Uncommitted on `feat/godot-snake-game`; details in `godot-snake/docs/ARCHITECTURE.md` §8 (last entry).
- Raja Bagh is built (`python3 tools/skin_build.py raja_bagh`, sources in `art/skins/raja_bagh/source/`) and worn by
  the player (`Game.skin_v2`) and ~35% of bots, with full face moods. Pending from the user: a new `body.png`
  (prompt v2 in `art/skins/raja_bagh/PROMPTS.md`; v1 is auto-fixed and works), `v_mouth_open.png` redone as an edit of
  the master (v1 was redrawn), and `card.png`.
- Next: Skins screen on the new engine (catalog, buy, equip), Phase 3 material presets (Raja Bagh = metal on gold via
  mask), and MultiMesh pellets if food floods still dip below 60.

## Latest session (2026-11-27b): Phase 0 + Phase 1 first pass — START HERE

Uncommitted on `feat/godot-snake-game`; APK installed on the phone. Full details, phone numbers and what's still open
are in `godot-snake/docs/ARCHITECTURE.md` §8. Short version:
- Renderer v2 is the default in rounds: `native/src/worm_render.cpp` (interpolation, strip meshes, gulps, ghosts,
  glow/shadow, LOD, native pellets) + `game/worm_layer.gd`. Placeholder skins only; the old painter stays behind
  pause → NEW RENDERER for A/B. Menus (WormPreview, Skins screen) still use the old painter.
- Perf HUD (pause → PERF STATS) and bench mode (`GREEDY_BENCH=1` or `files/bench.txt` on the phone).
- Phone, crowded scene: old 21–25 fps → v2 45–54 fps. Not yet 60 in the harshest fights: next are a 720p world
  SubViewport and MultiMesh pellets.
- Raja Bagh art arrived in `app/reference/outputs/head_master/` (body, master head, 4 variants). Flags reported to the
  user and waiting for their call: strip 6.3:1 instead of 4:1, shading 16.5% brighter on top, `v_eyes_happy` has a
  black background, 5 variants + card missing.
- Build gotcha: scons platforms share `native/src/*.os`, so build one at a time and delete them between platforms.

## Latest session (2026-11-27): v2 architecture + skin standard — START HERE

Analysis only, no game code changed. Read `godot-snake/docs/ARCHITECTURE.md` (current problems with measured costs,
verdicts on the suggested approaches, target design, phased plan) and `godot-snake/docs/SKIN_STANDARD.md` (asset rules
every new skin must pass). Old skins are dropped, not migrated. Status: **waiting for user sign-off**, then Phase 0/1
(on-device profiling, C++ WormMesher + world-space render). Bench scripts used: the scratchpad `bench_render.gd` /
`bench_layers.gd` pattern (time painters inside a probe Node2D's draw callback; headless frame time includes a ~6.9 ms
low-processor sleep, so ignore it).

Android Kotlin snake .io game. Repo: `~/Desktop/greedy-worm`, branch `perf/game-loop-optimizations`.
Also: Godot 4.x prototype on branch `feat/godot-snake-game`.

## Latest session (2026-11-23): all screens in Godot, floors, game over — START HERE

Uncommitted on `feat/godot-snake-game`. Installed on the phone (`.debug`) and it opens Home with the real save.
- **Screens** (built by Sonnet subagents, integrated): `app/splash.*` (main scene), `app/home.*` + `ui/home/` (arcade
  lobby, mode sheet, Daily, Settings), `app/skins.*` + `ui/skins/` (Explore/My Skins/Studio/Glow FX/Backgrounds/Free/
  detail), `app/shop.*` + `ui/shop/` (Coins/Offers/Free, `store_bridge.gd`), `app/spin.*` + `ui/spin/`. Test hooks:
  GREEDY_SKINS_TAB / GREEDY_SKINS_DETAIL, GREEDY_SHOP_TAB, GREEDY_SPIN_RESET / GREEDY_SPIN_AUTO;
  `tools/tests/{home_shots,skins_flow,shop_flow,game_over_shots}.gd`.
- **Game over / revive** redesigned: `ui/game_over/` (medal, count-up, NEW BEST stamp, confetti, icon tiles,
  revive ring). play.gd only calls `GameOverCard` / `ReviveCard`.
- **Coin ads** go through `Game.watch_coin_ad()`; Kotlin `requestAd("coins")` pays natively (`watchCoinAd`/
  `coinAdReady` removed). Callers must not add coins themselves.
- `ui/worm_preview.gd` WormPreview: shared wiggling worm for menus. `ui/drawable.gd` gradient corners fixed.
- **Floors:** `tools/prep_floor.py <name> [--crop] [--seam] [--flatten]` builds `assets/floors/<name>/` (floor,
  normal, fx = mask/halo/height, points). `FloorPainter.ANIMATED`: LAVA (`lava_floor.gdshader`, embers) and new
  LAGOON (`water_floor.gdshader`, caustics/foam, sparkles). Floor drawn in layers: floor_layer, tile_layer (shader),
  rim_layer, ember_layer. Worms cast a soft shadow (`SnakePainter._shadow`).
- **Skins plan (user approved direction):** 10 skins, 4 free, every snake (bots too) skinned. New skin prompts in
  `art/PROMPTS_new_skins.md` (Kitsune, Van Devta, Shaitan, Frosty Penguin, Cutting Chai, Sone ka Ajgar): 4 images
  each, shared face, round head = body width, seamless body strip. Not built yet: generic SkinRig from TiffinRig,
  bots always skinned, free skins unlocked, Legend Bundle still lists old skins 9/19/30.
- **Known:** the AdMob test banner on Home covers the bottom of "Watch Ad +50"; Power Play can't be tested on
  desktop (no ads there).

## Latest session (2026-11-22e): Tiffin Titan rig, strip bodies, gulps — START HERE

User tested on desktop and said it "looks amazing". Uncommitted on `feat/godot-snake-game`.
- **The .riv has no rig:** `app/reference/outputs/tiffin_titan/tiffin_titan.riv` holds only a `card` artboard plus
  Rive's sample Watermark/Brandmark artboards; no state machine inputs. The `rive_ready/` PNGs (all on one 512 canvas)
  are rigged natively instead.
- **Tiffin Titan = Look 46** (GDScript `sim/look.gd` and C++ `SNOUTS[47]`/`READY[9]` in `native/src/sim.cpp`; Linux
  lib rebuilt, **Android libs NOT rebuilt yet**: an interrupted scons run may have left partial output).
  Every player is gifted and equipped it once (`Game._gift_tiffin`, flag `tiffin_gift`) until the Skins screen exists.
- `game/tiffin_rig.gd`: face moods (idle+blink+roaming pupils, eat chomp + lid hop, boost brows + steam + lid rattle,
  danger wide eyes + sweat + alert, dead X eyes + lid flies off), head same width as body (`HEAD_FIT` 0.9; user wants
  head = body width). **Body is one bending textured strip** (`_strip`) from `assets/skins/tiffin_titan/body_strip.png`
  built by `tools/build_tiffin_strip.py`; tail cap drawn last. Stamped rigid pieces gapped on turns / broke on gulps.
- `game/worm_motion.gd`: per-worm animation memory: gulps (bulge sliding head→tail on every worm, from the `eaten`
  delta) and moods. Danger = `play.gd::_in_danger` (only rigged looks).
- Renderer switched to `gl_compatibility`, 2D MSAA removed (phone lag).
- Test: `OUT=x.png godot --path godot-snake -s res://../tools/tests/tiffin_moods.gd` renders all moods + U-turn + gulp.
- **Next:** render interpolation between 60 Hz sim steps (likely part of the phone lag); move other painted skins to
  strip bodies; build Android libs + APK and test on phone; Home screen still missing (death → home.tscn error).

## Latest session (2026-11-22d): faithful Godot rewrite — START HERE

User decision: migrate fully to Godot (branch `feat/godot-snake-game`) and make it play and look exactly like the
Kotlin game. Codex's port drifted from Kotlin, so it was replaced (backup: `work/godot-snake-codex-backup-2026-11-22.tgz`).

**Architecture (godot-snake/):**
- `native/` — C++ GDExtension `WormSim` (godot-cpp, scons). `src/sim.{h,cpp}` is a line-for-line port of Kotlin
  `sim/` (Tune, Snake, Pilot, Pantry, BodyIndex, Feed, Zone, RedZone, Arena). User chose C++ because the same sim in
  GDScript cost 17 ms/step; native is 0.3 ms. `src/worm_sim.cpp` exposes packed-array getters + hue tools.
  Build: `cd godot-snake/native && PATH=$HOME/.local/bin:$PATH scons platform=linux target=template_debug custom_api_file=extension_api.json`
  and for Android `platform=android arch=arm64|arm32|x86_64 target=template_release ndk_version=27.1.12297006`
  (ANDROID_HOME=~/Android/Sdk). Libs land in `godot-snake/bin/`; Gradle copies the release ones into jniLibs.
- `sim/` — GDScript data mirrors for drawing only: Tune (+math), Look catalog (all 46 + wild), Perk, Treat, Aura, enums.
- `game/` — painters ported from Kotlin `paint/` + `stage/`: SnakeArt, WormFace, SkinSprites (tube mesh), GlowFx
  (additive layers), SnakePainter/SnakeSlot, PelletPainter, FloorPainter, Popups, Overlay (HUD), WormView (camera,
  BASE_SPAN 460), SteerPad, Score, Fonts (Space Grotesk pulled from the phone — the font Kotlin showed there).
- `app/game.gd` autoload `Game` — Profile/Daily/Spin/Sfx/Music port. On Android it reads/writes the SAME
  SharedPreferences keys (`greedy_profile`) via the `WormAndroid` plugin (GodotGameActivity), so saves carry over.
  Desktop: `user://greedy_profile.cfg` (or env GREEDY_WORM_SAVE).
- `app/play.gd` — ArenaSurface + PlayActivity port (60 Hz fixed step, pause/revive/summary cards).
- `ui/` — `drawable.gd` renders Kotlin drawables converted by `tools/convert_drawables.py` (shapes→JSON, vectors→SVG,
  9-patch→PNG in assets/ui); DButton/DPanel/UI helpers in dp (density 400 → 2.5 px/dp).
- `assets/res/` = copy of `app/src/main/res/drawable-nodpi` (same names as Kotlin R.drawable).
- Test hooks: `GREEDY_SHOT=out.png,secs` saves a frame and quits; `tools/tests/check_scripts.gd` parses every script;
  `tools/tests/bench_sim.gd` benchmarks the sim.

**Done:** sim port, in-game rendering + HUD + pause/revive/summary (desktop screenshot matches Kotlin closely).
**Next:** Home screen, mode sheet, Skins (Explore/My Skins/Glow FX/Backgrounds/Free + detail + Studio), Daily Spin,
Challenges, Settings, Shop, splash. Reference screenshots of every Kotlin screen were taken from a `.kotlinref`
build (still installed on the phone as com.greedyworm.snakebattle.kotlinref).
Old `tools/test_godot.py` + `tools/tests/godot_migration.gd` test Codex's code and are obsolete.

## Latest session (2026-11-22c): review of Codex's Godot work — START HERE

Codex took the Godot port much further than the 22b notes below say (those are now stale):
- `godot-snake/` is a full port of the game (~3.5k lines of GDScript): 3 modes (Classic with boss and red zone,
  Time Rush 180 s, Zone Royale), 150-170 bots, painted and tube skins, perks and treats, revive (300 coins or an ad),
  lobby (skins, floors, glow, studio, shop, spin, gift, daily), plus saves.
- **The Android app now launches Godot.** `GodotGameActivity` (Godot as an AAR, `org.godotengine:godot:4.7.2.stable`)
  replaces the launcher. `.SplashActivity` is now an activity-alias pointing to it. The `WormAndroid` plugin bridges
  coins, profile, ads, billing and privacy to the existing Kotlin `Profile`/`Ads`/`PlayStore`. On first run it
  migrates the old profile from `legacy()`.
  The Kotlin game activities are still compiled but unreachable. versionCode is 10 / 1.3.0.
- Gradle runs `exportGodotGame` (headless `--export-pack`) before every build. `GODOT_BIN` or `~/tools/godot/...`.
- `python3 tools/test_godot.py` → 29 checks, all pass. `./gradlew :app:assembleDebug` builds.
  Installed on the phone (`.debug` package) and played a round: it runs.
- Fixed this session: tube skins spammed "Invalid polygon data, triangulation failed" every frame
  (`snake_renderer.gd::_tube` used `draw_polygon` per quad). The whole tube is now one triangle mesh via
  `RenderingServer.canvas_item_add_triangle_array`. 0 errors in logcat.

Open problems / pending user decisions:
- Godot lobby and HUD use the default Godot theme (plain buttons/labels). That is a big step down from the Kotlin
  Home/Skins/HUD design the user approved.
- APK size: debug APK is 376 MB, because `libgodot_android.so` is ~72-84 MB for each of 4 ABIs and the old Kotlin `res/`
  (27 MB) still ships. The AAB is 165 MB. Play splits by ABI, so the download is smaller, but x86/x86_64 could be dropped.
- None of the "LBS-level" upgrades (bone chain, eating bulge, shader FX) exist yet. The renderer is a straight port of
  the Kotlin sprite drawing.

## Session (2026-11-22b): Godot migration + skin prompts

### Committed (755d534 on `perf/game-loop-optimizations`)
- Jungle-python (Look 44) + sapphire-scale skins with LBS-style compact heads
- PixelLab prompts rewritten: "Smooth 3D cartoon render, NOT pixel art, 1024x1024"
- Head prompt fixed: "rounded front end of a sausage, NOT a lollipop" — user was frustrated with earlier pixel-art and lollipop-head outputs
- Prep script: jungle-python added to TUBE dict
- Game tuning: sharper bots, fatter worms, glow FX, floor painter updates

### Godot prototype (branch `feat/godot-snake-game`, uncommitted)
User wants to migrate the game to Godot for LBS-level smooth animations (bone chain, eating stretch, shader effects). Godot is free/open-source.

**Setup:** Godot 4.7.2 at `~/tools/godot/Godot_v4.7.2-stable_linux.x86_64`. Android export templates installed at `~/.local/share/godot/export_templates/4.7.2.stable/`. Android SDK, JDK 17, debug keystore all configured in `~/.config/godot/editor_settings-4.7.tres`.

**Project:** `godot-snake/` — 20 files, ~2600 lines of GDScript, built by 3 parallel Sonnet agents then integrated:

| System | Key files | What it does |
|---|---|---|
| Core | `project.godot`, `tune.gd`, `game_manager.gd` | Godot 4.3 project config (1080x1920 portrait), all constants ported from Tune.kt, save/load |
| Snake | `snake.gd`, `snake_renderer.gd`, `snake.tscn` | Trail ring-buffer body (ported from Snake.kt), circle rendering with eyes, sprint glow |
| Arena | `arena.gd`, `pantry.gd`, `collision_system.gd`, `food_renderer.gd` | Circular arena (radius 3000 for testing, original 15000), 32K food spatial grid, collision |
| AI Bots | `pilot.gd`, `nicknames.gd` | 3 personality types, 30% sharp bots, ported from Pilot.kt |
| UI | `main.gd`, `main.tscn`, hud/menu/game_over/touch_input | HUD with minimap, touch steering, sprint button, main menu, game over |
| Export | `export_presets.cfg` | Android debug APK export config |

**Integration done by coordinator (me):**
- Snake.gd: added `head_pos` property (was method), `body` as cached PackedVector2Array, `slim_girth`, `shielded`, `perished`, `pilot` properties, `position` sync in `advance()`
- Arena.gd: origin-centered (was 15000,15000), fixed `pilot.steer(self, snake, dt)` call (was 2 args), added `bodies_near()`, `nearest_drop/loot/food()`, `random_food()`, `has_pellet()` for Pilot
- Main.gd: full Arena integration with bot_factory, 25 bots, arena.step() in _process
- Tune.gd: synced ARENA_RADIUS=3000, added TAIL_GROW/BOTS constants

**NOT done yet — build & install:**
- `export_presets.cfg` created but `godot --headless --export-debug` not run yet
- User asked to build APK and install on phone — this is the immediate next task
- Phone: ZD222HYLL9, IP was 192.168.1.7, adb at `~/Android/Sdk/platform-tools/adb`
- Scan ports 30000-49999 to find wireless adb port, connect, then install

**Known issues (untested):**
- Code is structurally integrated but never run in Godot — expect runtime errors on first launch
- Pantry.near() parameter name `rng` shadows RandomNumberGenerator — may cause Godot parse error
- CollisionSystem.query() same `rng` parameter name issue
- Arena.kill() sets `s.perished = true` but Snake's `perished` is a plain var, not synced with `alive`
- Food worth values are placeholder (food=1, coin=1, flask=15, treat=8)
- Arena radius is 3000 (small for testing), original game uses 15000

### 4 more skins still pending (prompts ready in `art/PROMPTS_skin_screen.md`)
- kala-naag (black snake), chain-link, narangi (orange), peela-saanp (yellow)
- Pipeline: user generates art in PixelLab → copy to reference/outputs → prep script → compose cards → add Look + SkinSprites

## Previous session (2026-11-22): start here for Android work

Four fixes the user asked for after playing: tail pop, tube-skin overlap, mismatched skins, long tails.

### 1. Tail grows out instead of popping
- `Tune.segmentsForF(mass)` is the old `segmentsFor` kept fractional. `Tune.TAIL_GROW` (0.55) and `TAIL_GROW_MIN` (1.5/s).
- `Snake.lengthF` is the smooth length; `Snake.tailT` (0..1) is how far the LAST point sits past the one before it.
  `rebuildBody()` shortens only that last step, so the tail slides out of the worm.
- `Snake.growTail()` lets `lengthF` chase the mass's length at most `TAIL_GROW` segments per segment the head travels,
  so a big meal grows the tail over the next few strides rather than in one frame.
- The straight-back fallback in `rebuildBody()` now follows the body's own last direction, not the trail's wobble, so
  a fast-growing tail can't kink sideways.
- `SkinSprites.awayAngle()` steps back past points that are too close together, so the tail sprite's angle is steady
  while `tailT` is small.

### 2. Tube (pipe) skins stack right
- `SkinSprites.body()` now draws the tail FIRST for tube skins too, and `tube()` lays its tiles tail-to-head
  (`tile` counts down, columns run `0..cols`, `k` walks backwards). Where a worm crosses itself the part nearer the
  head is on top, like the disc skins and `SnakeArt` already did.

### 3 + 4. Only eight skins ship, and their tails are redesigned
- `Look.READY` = `32, 33, 31, 36, 44, 45, 40, 43` (Doodle Blue starter, Doodle Orange, Cherry Racer, Pink Python,
  Jungle Python, Sapphire Scale, Magma Titan, Astro Mech). `Look.SHOP` is built from it; everything else stays in
  `Look.ALL` so saved selections and the art keep working but is out of the shop, off the bots and out of the Studio.
- Dropped for head/tail mismatch: Fire Dragon (10, head far too small), Bijli (25), Baby Boy (29, its tail art is a
  rattle on a stalk, not a tail), Galaxy (9), Surya (30), Geometric (34), Retro LCD (37, head unreadable),
  Sharkbite (38, tiny head + smooth tail on a disc body), Soldier Armor (39), Frost Wyrm (41, head reads as a helmet),
  Piranha Commander (42, body tile's colour and scale don't match head or tail), Doomsday (19, fine but over the cap).
- Orange Crab (35) is fine but was bumped to keep the list at eight when Sapphire Scale came in; swap it back by
  editing `Look.READY` alone.
- `Arena.BOSS_LOOKS` = `40, 43, 44, 45, 36`. `SkinSprites.PAINTED` (Studio parts) follows `Look.READY`.
  `Profile.lookId` falls back to `Look.STARTER_ID`, not 0.
- `SkinsActivity` explore filters are now Featured / Free / All; Featured keeps `Look.READY`'s order.
- **Tails:** `tools/prep_reference_skins.py` rebuilds any tail longer than `TAIL_LEN` (1.8 radii) as a stub:
  the rounded joint end is kept at its own scale, the needle is cut where the art is already `TAIL_TIP` (0.55) of the
  body's width and stretched to fit, then `slope()` cuts it to one clean wedge with a rounded tip and `draw_rim()`
  paints the skin's own outline colour (read `RIM_DEPTH` = 3 px inside the edge, so crayon art doesn't get a black
  crescent). `anchor_x()` keeps `JOINT_OVERLAP` = 0.4 radii tucked under the last body piece.
  Re-run `python3 tools/prep_reference_skins.py` then `python3 tools/compose_cards.py card`, and paste the printed
  `tailX`/`tailR` into `SkinSprites.fitted(...)`.
- To check proportions without a device: `python3 tools/compose_cards.py preview out.png`.

### 5. New skin: 45 Sapphire Scale (Worms Zone style, tube)
- Art from the user in `app/reference/outputs/sapphire-scale-{head,body,tail}.png`; a `TUBE` skin.
- Its head is fitted by `NECK_FIT`, which now takes no `point`: `fit_neck` measures the head point as the last column
  still at the full body width, which for a head with a round front puts the head point at that circle's own centre.
  The head is then exactly one body width all the way back, with no step where it meets the strip — this was the
  user's main complaint. Use the same recipe for any further Worms Zone style head.
- `Look(45, "Sapphire Scale", price 3000, snout 0)`: the head reaches no further forward than a plain one, and
  `Arena` treats a negative snout badly, so it is 0 rather than the -0.16 the script printed.
- `stub_tail` now keeps at least `JOINT_OVERLAP` radii of full-width art past the joint, so a tail cut flat at its
  base (this one, Jungle Python) still tucks under the last body piece. `fit_tail` also measures a tail's length from
  the joint the renderer anchors on, not from the image's right edge, so flat-based tails get stubbed too.

### Not done / next
- Nothing is checked in a real round yet: install and play before committing.
- The user wants NEW skins rather than repairs of the dropped ones. Add them through
  `app/reference/outputs/<skin>-{head,body,tail}.png` + the prep script, then put the id in `Look.READY`.
  Worms Zone sets (head facing right with the body band running off its left edge, a seamless body tile, a tapered
  tail) are the shape that works best: add the name to `TUBE` and to `NECK_FIT` with no `point`.

## Earlier sessions

The goal is to make the game stand out for Gen Z (Indian audience).

## Gameplay tuning (2026-11-21, uncommitted)
- **Fatter worms:** `Tune.girth` = 1 + 1.25·ln(1 + m/250), MAX_GIRTH 8. `Tune.slimGirth` keeps the old curve for three things: segment count (so length on the ground is unchanged), `Snake.eatReach`, and bot clearance in `Pilot.bounceBodies`. The `Viewport` zoom factor dropped from 0.6 to 0.4, so worms read thicker on screen. `turnRate` was retuned to 0.76 + 0.22g.
- **Sharp bots:** `Pilot.sharp` (20%, `SHARP_*` in Tune). They are always alert, have no box blind spot, use 3-point `dodgeAhead` through `arena.bodies`, get 1.5x food/drop seek, cut off the player above mass 150, and are preferred as hunters.
- **Food:** `FOOD_TARGET` went from 35k to 33k. 31.5k failed the empty-screen test.
- **Head-on fix:** `Arena.pairHeadOns()`. The bigger worm's snout used to touch first and it died alone. Now it is settled by `keeps()`.
- BalanceProbe is at baseline: 47 deaths/min, 16 food on screen, 2% empty.

## Latest session (2026-11-21), all uncommitted: start here
The user is fixing the game UI screen by screen: Home, then the Mode sheet, then the Skins screen.
Later sections below are older and partly stale. In particular, the old code-drawn Customize (Face/Head/Pattern/Spikes) is gone.

### Home and Mode sheet (done, approved)
- **Home** (`activity_home.xml` + `HomeActivity`) uses `ui/LobbyLayout`, which places children from a percent tag `"left,top,width,height"`.
  - Side shades, a head-only avatar (`LookSwatch.headOnly`) and a name box.
  - A PERSONAL BESTS card: Top kills shows "—" until `best_kills` exists.
  - Menu buttons with icons (`icon_themes`, `icon_watch_ad` webp from the user's PNGs in `art/icons-src/`).
  - A pulsing Daily Spin and a PLAY button in place of the old mode dropdown.
- **Mode sheet:**
  - Blur is done at runtime (RenderEffect on API 31+, a downscaled snapshot below that).
  - The selection ring is a foreground stroke inside a rounded outline clip.
  - POWER PLAY is yellow, with the "Watch Ad" tab (`power_ad_tab`) attached under it.

### Skins screen (`SkinsActivity`)
- **Rail:** Explore · My Skins · Glow FX · Backgrounds · Free.
  - Active tab styling comes from `Kit.tabFace()` / `Kit.styleTab()`: gold with dark ink when active, dim glass otherwise. It is used by every `kit.tabs`.
  - `Kit.heavy` = sans-serif-black + BOLD.
- **Tab ids:** EXPLORE 0, MINE 1, CUSTOMIZE 2, FREE 3, BACKGROUNDS 4, STORE 5, GLOW 6.
  - Customize is opened from the "My Worm" card in My Skins.
- **Skin tap** opens an in-page detail panel (`detailPanel()` / `showDetail()`), not an AlertDialog. Back closes it.
- **SkinCard:** a rarity pill (STARTER for price 0) and a state bar (green equipped, dim owned, gold price).
- **Starter skins:** 29 Baby Boy, 32 Doodle Blue and 33 Doodle Orange are now price 0. New players default to `Look.STARTER_ID` = 32.
- **Glow FX** (`sim/Aura.kt`, `ui/GlowPage.kt`):
  - Glows are worn over any skin. The worn glow is stored in `Profile.aura` / `equipAura`, using the `owns_aura_<NAME>` keys.
  - The aura is threaded through `ArenaSurface.setup`, then `Arena.start(aura=)`, then `Snake.aura`, then `SnakePainter.paint(aura)`.
  - About 12% of bots wear a random aura.
  - `LookSwatch.aura` animates while shown.
- **Backgrounds** (`ui/ArenaBackground.kt`, `ui/BackgroundPage.kt`, `ui/OptionCard.kt`):
  - Each theme has a tile name, price and rim colour. A tile is looked up by name with `getIdentifier`, and themes without a tile are hidden.
  - `res/raw/keep.xml` keeps `floor_*` from the release shrinker.
  - Ownership uses the `owns_bg_<NAME>` keys (with legacy `owns_circuit`).
  - `FloorPainter` takes the rim colour.
- **Customize = painted-parts Studio:**
  - Pick the head, body and tail from any painted skin (`SkinSprites.PAINTED`), plus one colour for the whole worm.
  - The model is `sim/Kitbash(head, body, tail, hue)` in `Look.kitbash` and `Design.kitbash`, saved in the `kit_*` prefs.
  - `SkinSprites.kit()` merges the three specs, and `paint/Recolor` hue-rotates the bitmaps. It measures each part's dominant hue, then applies a luminance-preserving matrix.
  - Up to 3 kits are cached and the evicted ones are recycled.
  - Parts from unowned skins show a lock and price, and a tap opens the detail panel.
  - The part tiles are built lazily (`buildStudio()`).

### New art pipeline (prompts: `art/PROMPTS_skin_screen.md`)
- **Backgrounds:** the user's PNGs go in `art/backgrounds/<name>.png`. Then run `python3 tools/prep_floors.py`.
  - It blends the edges seamless, dims per `BRIGHTNESS`, and writes `floor_<name>.webp` at 1024.
  - Done: lava, frozen, ocean, space, jungle, crystal.
- **Skins:** the user's transparent triplets go in `app/reference/outputs/<skin>-{head,body,tail}.png`.
  1. Run `python3 tools/prep_reference_skins.py`. Incomplete sets are skipped. `HEAD_OVERRIDES` holds hand-measured fits for heads the auto skull-finder misreads (frost-wyrm).
  2. Run `python3 tools/compose_cards.py card` to make the cards.
  3. Add a `Look` in `sim/Look.kt` and a `fitted(...)` entry in `SkinSprites.SPECS`, using the printed numbers and a glow palette.
  4. Add the skin to `featured` / `monsters` in `SkinsActivity.fillExplore`, and to `BOSS_LOOKS` if it's a boss.
- **Added:** 40 Magma Titan and 41 Frost Wyrm (4000 each, featured, boss looks).
- **Added:** 42 Piranha Commander (PixelLab Pro, 256px; 4000, featured first, boss look).
- **Tube bodies (new, for the Little Big Snake feel):** the user felt round body discs read as beads or a coin stack. A tube skin's body is a seamless horizontal tile (pattern runs off left/right, outline only top/bottom).
  - The prep script's `TUBE` set crops it, upscales it 2x nearest, and writes `tubeTop`/`tubeBottom`. `HEAD_SCALE` makes the piranha head 1.3x.
  - `SkinSprites.tube()` wraps the tile along the worm with `drawBitmapMesh`, pinned to segment idx from the head. The tail is drawn over the strip's end. `compose_cards.py` mimics it with thin strips.
  - The old ball body is kept as `app/reference/outputs/_piranha-commander-body-ball.png`.
  - **43 Astro Mech** (robot, tube skin, 4000, featured first). Source art was ChatGPT-size RGB with a fake checkerboard; the cutout was done by flood-fill from the borders (a scratch script), and the tail's cyan-line hole was filled.
    - Head and tail use `NECK_FIT` / `TAIL_FIT`: they are scaled by the band height at the neck and base, not by the skull.
    - The body tile is 4 plates, cut joint-centre to joint-centre. `tubeStart` shifts the strip so a joint lands at the head image's back edge.
    - Installed over Wi-Fi.
- **Wireless adb:** the phone ZD222HYLL9 is paired with this laptop. adb is at `~/Android/Sdk/platform-tools/adb` (not on PATH).
  - The connect port changes whenever Wireless debugging restarts. mDNS doesn't advertise it, so scan 30000-49999 on the phone's IP with a quick Python socket probe, then run `adb connect IP:port`.
  - The phone's IP was 192.168.1.7.
  - Installed, but not yet checked in a real round. The body tile is lighter grey with chevrons, while the head/tail have darker round scales: a colour/scale mismatch the user may want to regenerate.
- The user does use PixelLab (pixellab.ai, "Create image" → Pro, Remove background on).

### Pending / next
1. **Abyss Eel:** only the head is in `app/reference/outputs/`. The body and tail are still needed.
2. **Skins not made yet:** astro-mech, jungle-viper, golden-pharaoh, neon-phantom, thunder-tiger.
3. **Animated backgrounds**, promised to the user and not started:
   - Lava: pulse the bright (emissive) pixels taken from the tile, plus rising embers.
   - Ocean: moving caustics.
   - Space: twinkling stars and a parallax layer.
   - Frozen: sparkles.
   - A slight vignette.
   Do this in `FloorPainter`.
4. **Not checked in a real round:** the new floors (tile scale is `tileWorld = 480`, which may need tuning for the detailed art), Studio kitbash worms, and Glow FX in game.
5. **Optional rail icons** (tab_explore etc.): prompts are in the prompts file. The rail currently uses `pic_chest`, `icon_tshirt`, `icon_streak`, `icon_themes` and `icon_watch_ad`.
6. **Phone notes:** the user also uses the phone during testing. Don't buy things with their coins.
   - `SkinsActivity` is not exported, so open it via Home and tap the Skins button (about 1220,450 on a 2400×1080 screen).
   - The emulator can't start because the disk is full.

## About the user
- Prefers replies in Hinglish.
- Use they/them.
- Commit only when they ask.
- Skins must look uniform, like Worms Zone. The user hates a head that looks like a helmet on a plain pipe body.
- The user makes skin art in PixelLab. Claude writes the prompts, one skin at a time, as 3 prompts: head, then body disc, then tail.

## Commit state
- Last commit: `e975563` (Checkpoint Android game updates and redesign previews).
- Everything from the 2026-11-21 session is uncommitted.

## Done since 39a73e2, all uncommitted

### Modes and features
**Red Zone** (`sim/RedZone.kt`, Classic only)
- A circle appears near the player and warns for 3s.
- It then arms for 7s and drops bait food.
- Any head still inside when it blasts dies.

**Boss Worm** (in `sim/Arena.kt` `runBoss`)
- First boss at 100s, then every 160s.
- Mass is player×5, kept between 2500 and 30000.
- Killing it pays +100 coins.

**Daily Challenge** (`ui/Daily.kt`)
- The task is picked from the date.
- Base reward 100, plus 20 per streak day, capped at 5 days.
- Shown as a card on the Home screen.

**Studio HEAD tab**
- Lets the player pick a code-drawn head.
- Code: `ui/Design.kt`, `StudioActivity.kt`.

### Painted skins (`paint/SkinSprites.kt` SPECS)

| Look id | Skin | Notes |
|---|---|---|
| 19 | Doomsday | |
| 25 | Bijli Bolt | Blue; replaces the old vector version |
| 9 | Galaxy Naag | Renamed from Galaxy Serpent, price 4000 |
| 29 | Baby Boy | New, 2500 |
| 30 | Surya Dev | New, 4500 |
| 10 | Fire Dragon | Older sprite skin; now also has a glow palette |

- **Sources:** the original art is in `art/skins/pixellab/` and `art/skins/doomsday/`.
- **Game files:** they are `res/drawable-nodpi/{head,body,tail,card}_<name>.webp`.
- **Cutter script:** the images were cut with a scratchpad script. It is not in the repo.
  - It trims the neck's left outline (22px) and feathers it over 44px.
  - It crops the body disc to a square.
  - It measures the tail's round end to get `tailCoreX` and `tailCoreR`.
  - It builds shop cards by laying the sprites along a curve.
  - Recreate it as `tools/` if more skins come. The card step now lives in `tools/compose_cards.py` (`card` or `preview out.png`); keep its SPECS in step with SkinSprites.
- **`pixel()` helper in SkinSprites:**
  - `headLength = neckLength * HEAD_FIT / skull` (HEAD_FIT 1.1): the skull is drawn 1.1x the body width. `skull` is each head image's widest part (spikes aside) over its neck. The old 1.25x made heads look too big; the user asked for a matching size.
  - Fixed values: `headBack 1.0`, `pieceGap 0.9`, `bodyCore 0.962`.
  - Each painted skin has one body bitmap. Flipping a second copy made the gloss flicker.
- **`Spec.glow`:** each Spec has a `glow: IntArray` palette for the glow effect.

### New glow (`paint/GlowFx.kt`)
**How it works**
- Soft blob bitmaps, one per colour, are stamped along the body with `PorterDuff.Mode.ADD`.
- Each blob has its own size, flicker and drift.
- A wave of brightness runs from head to tail.
- A flare sits round the head.
- Sparks are stateless and fly off the body.

**Tuning**
- Sprinting boosts the glow.
- The glow shows when the on-screen head radius is at least 4px.
- Sparks show when it is at least 7px.

**Code**
- It replaced the old uniform `SnakeArt.glow`, which has been removed.
- `SnakePainter.palette(look)` takes colours from `SkinSprites.glow(look)`, or else builds them from `vec.glow`.
- `LookSwatch` uses it too.

### Removed
- The drop shadow under every snake (`SnakeArt.underlay` → `chunks(0x38000000)`), on all skins.
- If the user meant the body gloss (the white shine) instead, remove that too.

## Not verified on the phone yet
- The latest build is installed on device `ZD222HYLL9`, but the phone was PIN-locked.
- Glow and the 4 new skins were checked only in an offline Python render.

**To test**
- In game: the 4 new skins at small and large size, then glow strength and FPS with many glowing bots.
- Red Zone: the death message.
- Boss: the +100 coins on a kill.
- Daily: the streak on the next day.
- Zone Royale: the win screen.

## Device and testing tips
- adb is at `~/Android/Sdk/platform-tools/adb`; it is not on PATH.
- The debug package is `com.greedyworm.snakebattle.debug`. Launch it with `monkey -p ... -c android.intent.category.LAUNCHER 1`.
- If `exec-out screencap` comes back black, the screen is off or locked.
- Debug builds:
  - All skins are unlocked.
  - The volume keys resize the player.
  - `KEYCODE_MEDIA_FAST_FORWARD` skips the clock 20s, which also advances the Red Zone and boss timers.
- Tap coordinates, landscape:

| Target | x, y |
|---|---|
| Classic chip | 810, 635 |
| Time Rush chip | 1135, 635 |
| Zone Royale chip | 1520, 635 |
| PLAY | 970, 845 |
| Skins tile | 170, 380 |
| Studio tile | 170, 610 |

## Next ideas the user liked
- **Baby Girl skin:** pink, with a bow; could be sold as a Baby Boy + Baby Girl combo.
- **More skins:** Cyber Glitch (prompts already given; it could get a glitch-shift effect), Diwali Patakha, Ice Cobra, Cutting Chai, and Sone ka Ajgar.
- **Per-skin spark shapes:** embers, stars, bubbles or hearts instead of round dots.

## Painted UI art (added 2026-11-13, uncommitted)
- **Sources:** green-screen PNGs are keyed with `tools/key_green.py <image> <name> [--keep-green]` into `art/source/`; then `python3 tools/prep_art.py [stem ...]` builds the game files (no stems = everything).
  `key_green.py` removes only backdrop connected to the border, so lime art (green button, tick) keeps its face. PIL's `ImageDraw.floodfill` returned 0 pixels here, hence the own `flood()`.
- **Wired:** `btn_gold`, `btn_green`, `btn_power`, `tile_blue/purple/pink` and the mode chips (`chip_on`, `chip_off`, from short `chipbg_*.9.png`; a background 9-patch sets the view's min width to its own width, so chips need short bitmaps). Home tiles use `icon_tshirt` and `pic_gift`.
  Chip padding is restored in `HomeActivity.showMode()` because `setBackgroundResource` overwrites padding.
- **Imported but not placed yet:** `button_red`, `icon_play_tri`, `icon_lock`, `icon_check`, `icon_stopwatch`, `icon_redzone`, `icon_streak`, `icon_crown`, `pic_gift_open`, `pic_coins`, `pic_chest`, `pic_ring`.
- **Still missing:** a painted palette icon for the Studio tile (still the 🎨 emoji).
- **Audio conflict:** `res/raw/sfx_kill.mp3` (new) and `loop_new.wav` were dropped in by the user. `sfx_kill.mp3` duplicates `sfx_kill.ogg`, so the real project does not build until one is removed or converted. Phone builds were made from a copy without those two files.

## Audio (2026-11-13)
- Home plays `music_home.ogg` (from `loop_new.wav`), gameplay plays `music_game.ogg` (from `energetic_running_game_loop_75s.mp3`), both levelled to about -15.5 LUFS like the old loops. `sfx_kill.ogg` is the new kill sound (Sfx.Cue.TAKEDOWN, plays on every kill the player makes, bosses included; bot-vs-bot kills stay silent on purpose).
- Original files live in `art/audio/` (not in `res/raw/`, a stray mp3/wav there collides with the ogg of the same name). `chill_playful_game_loop_75s.mp3` is unused. `music_loop.ogg` and `music_loop2.ogg` are now unused too.

## UI redesign (2026-11-15, uncommitted)
- **Lobby** (`HomeActivity`, `activity_home.xml`): a `ui/DiscoRoom` backdrop (ceiling lamps, swinging additive beams, a lit dance floor, the equipped worm crawling on it). The left side has only Shop and Skins. The bottom has the Ad (+50) and Daily chips above one green PLAY. PLAY opens the mode picker (mode cards plus PLAY / PLAY WITH POWER). Daily opens a popup.
- **Buttons:** every `btn_*`, `tile_*`, `chip_*` and ribbon drawable is now a "sticker" layer-list: flat face, 3dp ink outline, darker lip, sinks when pressed. The new colours are `btn_blue/pink/red/white/dark`.
- **Skins** (`SkinsActivity`, which replaces `StudioActivity`): EXPLORE (rarity filter), MY SKINS and CUSTOMIZE (Face/Head/Body/Pattern/Spikes). The cards are `ui/SkinCard`; shared helpers are in `ui/Kit`.
- **Faces** (`paint/WormFace.kt`, `sim/Face`): cartoon faces for round-headed worms. They show angry brows and a gritted grin while sprinting, and blink and chomp. Shop skins have fixed faces; bots get one from their id.
- **Fitted skin heads and tails:** `tools/prep_reference_skins.py` now scales each head by its skull and crops the neck stub. It also caps the snout at 1.9 radii and the tail at 3.2 radii. These numbers feed `SkinSprites.fitted()` and `Look.snout`.
- **Shop** (`ShopActivity`, `store/`): COINS, OFFERS and FREE tabs, on Play Billing 8.0.0 (`PlayStore`).
  - Create these in-app products in the Play Console with these exact IDs: `coins_1000` (₹19), `coins_2800` (₹49), `coins_6000` (₹99), `coins_13000` (₹199), `coins_35000` (₹499), `coins_75000` (₹999), `starter_pack` (₹29), `no_ads` (₹149), `legend_bundle` (₹249).
  - Until they exist, debug builds grant a product on tap; release builds show "couldn't start".
  - Grants are client-side only, with no receipt verification yet.
