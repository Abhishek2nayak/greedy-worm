# Worm Clash roadmap: premium skins, effects, new map, multiplayer

Written 2026-12-07. Status: **proposal, waiting for sign-off.** Nothing here is built yet.
Related: [ARCHITECTURE.md](ARCHITECTURE.md), [SKIN_STANDARD.md](SKIN_STANDARD.md), [SERVER_PLAN.md](SERVER_PLAN.md).
Asset prompts for the first batch: [`art/PROMPTS_roadmap_assets.md`](../../art/PROMPTS_roadmap_assets.md).

## 1. Short answer

| # | Question | Answer |
|---|---|---|
| 1 | What first? | A one-week **global clean-up** (English names, K/M scores, analytics), then the **effects engine with 2 flagship premium skins**. That proves the "premium" look before anything else is built on it. |
| 2 | Biggest user-experience impact? | Premium effect skins (what players see every round), then the new map with moving insect food and the Food Truck. |
| 3 | Monetization first? | Premium effect skins sold as one-time Google Play products, plus coin packs and Remove Ads. Season Pass later. |
| 4 | Postpone? | Solid obstacles, the 3D look beyond props, and live multiplayer. |
| 5 | Avoid? | The mouth energy attack as a normal weapon; real 3D; anything pay-to-win; named anime characters. |
| 6 | Also add? | Analytics now; daily missions; a bounty on the King; Season Pass; cloud save before coin packs. |

## 2. What we already have

This roadmap builds on what exists, so most items are smaller than they look.

| Area | Already in the game | Gap |
|---|---|---|
| Skin engine | Strip-mesh bodies, face moods, 7 shader materials (standard, metal, lava, ice, neon, cosmic, jelly), 8 glow auras | No boost effects (bolts, flames, particles); auras are a flat glow |
| Asset download | Plan written (SERVER_PLAN steps 1–2); slim engine cut the Play download to about 27 MB | All skins load at start and ship inside the app |
| Purchases | `PlayStore.kt` on Billing 8.0; shop hidden since version 13 | No server check of purchases, no cloud save |
| Creatures | Loot Crab, Piggy Vault, Crystal Slime (treasure creatures) | Nothing that moves on a route and drops food |
| Floors | Lava and Water floors, themed food sets | One look per floor; no props, no obstacles |
| Simulation | `native/src/sim.cpp` is plain C++ with no Godot code: it can run on a server later | Nothing networked |
| Analytics | **None.** Only AdMob | We cannot measure what sells or where players quit |

## 3. Verdict on each idea

### 3.1 Asset download system: yes, in two steps

Follow SERVER_PLAN steps 1 and 2: load skins only when worn, then download new skins from file storage (Cloudflare R2)
into `user://skins/`. Two rules shape the rest of this roadmap:

- **Only pictures and JSON are downloaded.** Google Play forbids downloading code, so shaders and effect code stay in
  the app. A downloaded skin can only *pick and tune* effects the app already has. This is why the effects engine
  (3.3) comes first: it fixes the list of effects every future skin can use.
- Cat, Panda and the two code skins stay built in, so the game works offline on first launch.

Gain: new skins ship without an app update; memory stays near 45 MB however many skins exist.

### 3.2 New premium skins and English names: yes, high priority

**Rename now.** Hindi names (and the lakh/crore score format) read as local to a global player. Proposed renames,
yours to change:

| Now | Proposed | | Now | Proposed |
|---|---|---|---|---|
| Raja Bagh | Tiger King | | Capy Bhai | Capy Bro |
| Agni Phoenix | Blaze Phoenix | | Sloth Don | Sloth Boss |
| Bhains Ji | Big Buffalo | | Murga Pagal | Crazy Rooster |
| Baingan Babu | Sir Eggplant | | Score 3.2L / 1.5Cr | 320K / 15M (lakh format only for Indian-language phones) |

**Anime inspiration, but original characters.** Asta (Black Clover) and Zenitsu (Demon Slayer) belong to their
publishers. A skin that copies a character's name, face, outfit or signature item (Asta's grimoire or demon wing,
Zenitsu's triangle-pattern haori) can get the game taken down from Play. We take the *feeling*: red-black anti-energy,
golden thunder, cyan lightning, foxfire. Each skin below is our own character.

**First premium line: "Mythic" skins with effects.** Built with recipe v2 (asset file, Part S): one detailed
armour segment repeated with overlap, side spikes or legs, dark base with one accent colour, glowing parts inside.
Concepts for your approval:

| # | id | Name | Look | Material | Effect while boosting | Reference it answers |
|---|---|---|---|---|---|---|
| 1 | `void_breaker` | Void Breaker | Cracked black armour, crimson rifts, torn black-feather crest | lava (red emission) | Black-core crimson bolts, falling ash | Asta red-black |
| 2 | `thunder_ronin` | Thunder Ronin | Black lacquer samurai plates, molten-gold seams, short kabuto crest | metal + neon | Gold zig-zag bolts, embers | Golden thunder sword |
| 3 | `storm_fang` | Storm Fang | Gunmetal dragon scales, glowing cyan veins | metal + neon | Cyan arcs jumping between segments, sparks | Cyan lightning panel |
| 4 | `magma_wyrm` | Magma Wyrm | Obsidian plates over flowing lava | lava | Ember trail, lava drops left behind | Lava request |
| 5 | `foxfire_spirit` | Foxfire Spirit | White fox fur, violet flame markings | standard + neon | Violet foxfire wisps orbiting, flame rim | Purple flame VFX |
| 6 | `venom_surge` | Venom Surge | Dark green scales, toxic green veins | neon | Green crackle, rising bubbles | Green lightning VFX |
| 7 | `astral_dragon` | Astral Dragon | Night-sky body with a galaxy inside | cosmic | Orbiting stars, comet trail | Cosmic orb VFX |
| 8 | `mecha_cobra` | Mecha Cobra | Gunmetal robot plates, cyan light cells, short hood | metal + neon | Cyan sparks, exhaust puffs | Mech skin reference |

Build 1 and 2 first as the quality bar. If they look right on the phone, the other six follow the same recipe.

The five already-picked funny skins (Big Buffalo, Sir Eggplant, Crazy Rooster, Capy Bro, Sloth Boss) stay as the
cheaper coin tier. A healthy shop has both: funny skins for coins, mythic skins for real money.

### 3.3 Premium effects: yes, with three changes to the rule

The rule as written: effects show only while boosting; above 200,000 score they show all the time. Three changes:

1. **The 200,000 threshold collides with the giant bots.** Giant bots roam every Classic round at 300,000–800,000.
   If they wear effect skins, they would all glow all the time, and a glowing worm stops meaning "someone paid".
   Proposal: bots wear effect skins rarely (about 1 in 15), and the threshold is a remote setting
   (`fx_always_on_score`), so we can tune it without an update.
2. **Above the threshold, effects idle at about 40% strength and go to full while boosting.** Otherwise boosting
   stops looking special for exactly the players who paid the most.
3. **Performance cap.** Full effects on the player and the 4 nearest effect worms; any others on screen get only
   their colour glow. With 150+ worms in a round this keeps the phone at 60 fps.

**How it is built: 6 effect modules, no per-skin code.** Every skin picks modules and colours in `skin.yaml`, so a
downloaded skin can use them (see 3.1):

| Module | What it draws | Cost |
|---|---|---|
| `arc_bolts` | Lightning polylines along the body, re-drawn 15–20 times a second, additive | Very low (lines) |
| `flame_aura` | A wider copy of the body strip with a scrolling flame shader on its rim | Low (one mesh) |
| `ember_trail` | Sprites shed from the body (embers, ash, shards, bubbles, drops) | Low, pooled |
| `orbit_motes` | Sprites orbiting the head or body (stars, wisps) | Very low |
| `boost_burst` | A short flash and ring at the head when boosting starts | Very low |
| `glow_trail` | A soft additive light ribbon along the last part of the path while boosting | Very low (one mesh) |

Drawn in the C++ renderer (`worm_render.cpp`) next to the existing glow, with one shared sprite atlas. Effect
textures are few; noise textures are baked by a Python tool because the slim engine has no noise module.

### 3.4 New gameplay

**Food Truck: yes, build it.** It fits the game: no new controls, no fairness problem, and it pulls players across
the map. It reuses the treasure-creature system.

- Appears every 2–3 minutes for 25–30 seconds; a horn sound, a HUD arrow and a minimap icon announce it.
- Drives a curved route and drops a stream of the map's food, with a rare golden drop.
- **Not deadly.** Worms pass under it. A truck that kills would feel unfair, since you can't see it coming.
- Bots get a "chase the truck" goal so the area fills up and fights start there.
- One truck design per map (food truck on the default floor, ice-cream truck on Candy, and so on).

**Mouth energy attack: not as a normal weapon.** Problems:

- **It changes the genre.** In a snake .io game, skill is steering and cutting off. A ranged attack lets a player
  win without that, and aiming with one thumb while steering is hard on a phone.
- **Losing score to something you didn't see feels unfair**, and it is the fastest way to make players quit.
- **Pay-to-win risk** if it is ever tied to a skin or sold.
- **Bots and multiplayer:** bots must aim and dodge; online, projectiles need lag compensation.

**Better version, for testing later:** a rare pickup bottle, **Shock Breath**, using the existing perk system. A short
cone, not a projectile. A hit worm's steering wobbles for half a second and it **drops** a little food you can eat:
the score turns into food instead of vanishing. One use per bottle, never sold. Test it in a separate "Brawl" mode
before Classic.

**More ideas worth more than the attack:**

| Idea | Why | Size |
|---|---|---|
| **Moving insect food** (new map) | Beetles walk, crickets hop away from you: chasing food is new and fun, and nobody can complain about it | M |
| **Bounty on the King** | The crown already exists; killing the King pays bonus coins. Gives every round a goal | S |
| **Daily missions** (3 a day) | "Eat 2 beetles", "Cut off 3 worms": the main reason players return daily | M |
| **Season Pass** | Free and paid tracks of skins, effects and coins. Usually the biggest earner in this genre | L, after missions |
| **Feeding Frenzy zone** | A moving circle with double food for 30 s, reuses Zone Royale code | S |

### 3.5 New map, floor and food: yes, as a full "biome"

A new map must change more than the floor picture. One biome = floor + its own food + a truck design + 6–8 props +
light ambient particles + music.

**First biome: Wild Garden.** Grass and soil, giant mushrooms, flowers, logs. Food is insects and berries: ladybugs
and beetles that walk, crickets that hop away, glowing fireflies (worth more), caterpillars, a rare golden beetle.
It looks nothing like Lava or Water, and the insects fit your idea directly. Prompts are in the asset file.

Next biomes in order: Candy, Ocean, Neon (your earlier picks).

### 3.6 3D look and obstacles: 2D only (decided 2026-12-07), obstacles later

**Real 3D: avoid.** The slim engine is 2D-only (that is how the download dropped from 42 to 27 MB), and a 3D camera
would make 150 worms far slower on mid-range phones. We can get a convincing 3D feel in 2D:

- Floor lit from its height map (we already make height maps for floors).
- Props with soft engine-drawn shadows.
- **Tall props drawn above the worms** (mushroom caps, leaf canopies, tree tops) that turn see-through when a worm is
  under them. This is the effect that reads as "3D" in Little Big Snake.
- Slight parallax on the tallest props as the camera moves.

**Solid obstacles: later.** They need collision in the C++ simulation (worms slide along instead of dying), bot
avoidance, and a map layout. Step one: props are decoration only (no gameplay risk). Step two, after the biome
ships: a few non-deadly solid rocks and logs in one map, measured against round length and deaths. Arena border:
replace the plain edge with a biome wall (a hedge on Wild Garden) in step one, because it is art only.

### 3.7 Multiplayer: plan now, build last

SERVER_PLAN step 4 holds. Decisions that protect it from today, so nothing needs rebuilding later:

1. **All new gameplay goes in the C++ simulation** (truck, insects, obstacles, Shock Breath), never in GDScript.
   The server will run the same `sim.cpp`.
2. **Phones send only direction and boost.** The simulation decides everything else, already true today.
3. **Effects and skins are client-side only.** They are driven by state the server will send anyway (skin id,
   boosting, score), so the effect rules in 3.3 work online unchanged.
4. **Every entity keeps a stable id** (worms, food, truck), so updates can be sent as changes.
5. **The slim engine has no networking module.** A WebSocket or ENet module must be added back to the engine build
   when this starts (about +1 MB).

Start when about 100 players are online at once at peak. Rooms of 20–30 real players filled with bots, one region
first (Mumbai), more regions as traffic shows where players are.

### 3.8 Purchases (IAP)

| Product | Type | Notes |
|---|---|---|
| Mythic skins (each) | One-time (non-consumable) | Google restores these on a new phone with no server of ours |
| Coin packs | Consumable | Lost on reinstall without cloud save, so cloud save (SERVER_PLAN step 3) comes first |
| Remove Ads | One-time | Cheap and popular; keeps rewarded ads opt-in |
| Starter Bundle | One-time, first 3 days | One mythic skin + coins at a discount |
| Season Pass | Monthly | After daily missions exist |

Prices set in USD in Play Console with automatic local prices; check them by hand for India, Indonesia and Brazil.
Agree with your advice: launch in stages. First the mythic skins + Remove Ads, then coin packs once cloud save works.

## 4. Roadmap

Sizes: S = up to 1 week, M = 1–2 weeks, L = 3+ weeks.

| Phase | Work | Size | Depends on | Done when |
|---|---|---|---|---|
| **0. Global clean-up** | English skin names; K/M scores; Firebase Analytics events (round start/end, death cause, shop view, purchase, ad watched); remote settings file | S | none | Renamed build on the phone; events visible in the dashboard |
| **1. Effects engine + 2 flagship skins** | Segment mode + fringe in the build tool (asset file S4); 6 effect modules in `worm_render.cpp`; boost and threshold rules; FX atlas; game-rendered cards; Void Breaker and Thunder Ronin built | M | 0; art for 2 skins | Both skins hold 60 fps in a crowded bench round; you approve the look on the phone |
| **2. Skins on demand** | SERVER_PLAN step 1 (load when worn), then step 2 (R2 catalog + download) | M | 1 (effect schema fixed) | A skin uploaded to R2 appears in the shop without an update; offline still works |
| **3. Shop relaunch** | Mythic tier in the Skins screen with effect preview; Play products for mythic skins, Remove Ads, Starter Bundle | M | 1, 2 | Test purchase, refund and restore pass on a test account |
| **4. Remaining 6 mythic skins** | Art + build, released 1–2 at a time through the catalog | M, spread out | 2, 3 | Each passes the SKIN_STANDARD check and the phone test |
| **5. Wild Garden biome + Food Truck** | Floor, insect food (moving food in C++ sim), truck, props drawn above worms, hedge border, music | L | 0 | Selectable map; truck rounds measured against normal rounds in analytics |
| **6. Retention** | Bounty on the King; daily missions; cloud save (SERVER_PLAN step 3); coin packs on | M–L | 3, server step 3 | Day-1 and day-7 return rates measured before and after |
| **7. Season Pass** | Free + paid track | L | 6 | One full season run |
| **8. Obstacles** | Deadly walls inside one map (user decided 2026-12-07: touch = death), bot avoidance. First version built: Hedge Maze | M | 5 | Deaths and round length stay in a healthy range |
| **9. Shock Breath test** | Pickup perk in a Brawl mode | S–M | 5 | Players pick Brawl often enough to keep it |
| **10. Multiplayer** | SERVER_PLAN step 4 | L | 6 (server), ~100 concurrent players | Stable rooms at 15–20 updates a second in one region |

Phases 4 and 5 can overlap: skin art comes from you, the biome is mostly code.

```
0 Clean-up ──> 1 Effects + 2 skins ──> 2 Skins on demand ──> 3 Shop relaunch ──> 4 More mythic skins
     │                                                              │
     └──────────> 5 Wild Garden + Food Truck ──> 8 Obstacles        └──> 6 Retention + cloud save ──> 7 Season Pass
                                │                                                    │
                                └──> 9 Shock Breath test                             └──> 10 Multiplayer
```

## 5. Decisions needed from you

1. The 8 mythic skin concepts and names (3.2): keep, change or drop any?
2. The renames of existing skins (3.2).
3. The effect rule changes (3.3): bots rarely wear effect skins, 40% idle above the threshold, remote threshold.
4. Food Truck not deadly (3.4).
5. Mouth attack replaced by the Shock Breath bottle, tested later in its own mode (3.4).
6. Wild Garden as the first new biome (3.5).
7. Firebase Analytics in phase 0. It adds a library and needs a Play Data safety form update.
