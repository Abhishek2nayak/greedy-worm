# Handoff: Greedy Worm session (2026-11-13)

Android Kotlin snake .io game. Repo: `~/Desktop/greedy-worm`, branch `experiment/disc-worm`.

The goal is to make the game stand out for Gen Z (Indian audience).

## About the user
- Prefers replies in Hinglish.
- Use they/them.
- Commit only when they ask.
- Skins must look uniform, like Worms Zone. The user hates a head that looks like a helmet on a plain pipe body.
- The user makes skin art in PixelLab. Claude writes the prompts, one skin at a time, as 3 prompts: head, then body disc, then tail.

## Commit state
- Last commit: `39a73e2` (Space home, Skin Studio, code-drawn skins, Time Rush, Zone Royale).
- Everything below is uncommitted.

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
