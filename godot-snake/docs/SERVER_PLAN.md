# Plan: downloadable skins and the server

Written 2026-12-04. Nothing here is built yet. Build the steps in order; each one is useful without the next.

## The problem, measured

| | Now (8 skins) | With 50 skins, same design |
|---|---|---|
| Added to the app download | about 5.6 MB | about 35 MB |
| Memory, all skins loaded at once | 68 MB | about 425 MB |
| To add one skin | new AAB, Google review, every player updates | same |

`SkinLibrary.all()` loads every skin's textures the first time it is called, worn or not.

## The big picture

```
 You: art -> skin_build.py -> upload script
                                  |
                                  v
                  File storage (Cloudflare R2)          Small server (Cloudflare Worker + D1 database)
                  catalog.json + skin files             accounts, coins, purchases, scores   [step 3]
                                  \                        /
                                   \                      /
                                    v                    v
                                        Worm Clash app
                         built in: Cat, Panda, Sunny, Splash
                         downloaded once, then kept on the phone: all other skins
```

The game must always work offline. If the server is down, the player only misses new skins and leaderboards.

## Step 1: load skins only when needed (no server)

- At startup read only each skin's `skin.json` and its small `card.png`.
- Load `body.png` / `face.png` when a worm wears the skin; free them when nobody does.
- Let the bots in a round share at most 4-5 skins (plus the colour worms, which cost almost nothing).
- Result: about 45 MB of skin memory, however many skins exist.

## Step 2: download skins from file storage (no server code)

**Storage.** One R2 bucket on your own domain. Never change a file after upload; a fixed skin gets a new version folder.

```
catalog.json
skins/vetaal/1/skin.json  body.webp  face.webp  mask.webp  card.webp
```

**catalog.json**

```json
{
  "version": 12,
  "skins": [
    {"id": 118, "name": "vetaal", "title": "Vetaal", "price": 4000, "rarity": "epic",
     "version": 1, "min_app": 18, "enabled": true,
     "files": {"body.webp": {"size": 410233, "sha256": "..."}}}
  ]
}
```

**In the app**
1. On Home, fetch `catalog.json` (at most once every few hours) and keep the last good copy.
2. The Skins screen shows the cards. The full skin downloads when the player opens or buys it (about 0.7 MB).
3. Check size and sha256, save to `user://skins/<name>/<version>/`, then use it like a built-in skin.
4. No internet or a bad file: keep the old skin, show "Try again". Never take coins before the download succeeds.

**Rules**
- Download pictures and JSON only. Never `.pck`, `.gd` or `.so`: Google Play forbids downloading executable code, and a
  `.pck` can carry scripts. Shaders stay in the app too, so a new skin picks one of the existing materials.
- `enabled: false` hides a skin for new buyers; owners keep it.
- `min_app` hides skins that need a newer app.
- Optional per skin (added 2026-12-08, after studying how a big snake .io game ships skins):
  - `starts` / `ends` (ISO dates): an event skin shows only in that window, and owners keep it.
  - `sale_price`: a sale with no app update.
- The skin format is fixed by the app: a new skin may only use fields and materials the installed renderer knows.
  - A new renderer feature ships in an app update first, then the content that uses it, gated by `min_app`.
  - The same pattern is used by big Unity snake games: CDN manifest + hashes, recipes and atlases as data, code only
    through store updates.

**Adding a skin becomes:** build it, run `tools/publish_skin.py vetaal` (to be written), done. No app update.

## Step 3: a small server

Needed for leaderboards, cloud save and safe purchases. One Cloudflare Worker (HTTPS + JSON) and one D1 (SQL) database.

| Endpoint | What it does |
|---|---|
| `POST /v1/auth/guest` | Creates a player on first launch, returns a secret token. No login screen |
| `POST /v1/auth/google` | Optional: links the player to Google, so progress survives a new phone |
| `GET /v1/config` | Switches you can change without an update: ad timing, events, offers |
| `GET /v1/save`, `PUT /v1/save` | Cloud save of coins, skins and settings |
| `POST /v1/skins/buy` | Server checks the price, takes coins, grants the skin |
| `POST /v1/purchases` | Checks a real-money purchase with Google before giving coins |
| `POST /v1/scores`, `GET /v1/leaderboard` | Daily and weekly leaderboards |
| `DELETE /v1/me` | Deletes the account (Google Play requires this once accounts exist) |

| Table | Main columns |
|---|---|
| `players` | id, token_hash, google_id, name, created_at, last_seen |
| `wallets` | player_id, coins, updated_at |
| `coin_log` | id, player_id, change, reason, request_id (unique), created_at |
| `owned_skins` | player_id, skin_id, got_at |
| `purchases` | google_token (unique), player_id, product, status |
| `scores` | player_id, mode, score, seconds, day |

**Safety rules**
- The phone says what happened ("buy skin 118"); the server decides the new coin balance.
- Every coin change carries a unique `request_id`, so a retry on bad internet never pays or charges twice.
- Reject impossible scores (too high for the time played) and limit requests per player.
- Keep all keys on the server, none in the app. Update the privacy page and Play's Data safety form before launch.

Rounds are played on the phone, so a determined cheater can still fake coins or a believable score. That is fine for now.

## Step 4: real online multiplayer (later)

Today every other worm is a bot on the player's phone, which costs nothing to run. Live multiplayer needs servers running
all the time and enough players online at once. Start when about 100 people are online together at peak.

- **Server:** run the game's C++ simulation (`native/src/sim.cpp`). It has no Godot code in it, so it can run on Linux.
- **Who decides:** phones send only direction and sprint; the server moves every worm and decides who dies.
- **Rooms:** 20-30 real players, filled up with bots, so a room is never empty.
- **Network:** the server sends each phone about 15-20 updates a second, only for worms and food near its screen. The app
  smooths the movement in between.
- **Place:** one server in Mumbai first. A matchmaker (the Worker from step 3) sends players to a room.
- **Load:** one round took about 0.35 ms per step on the desktop, or about 2% of one core at 60 steps a second. Network
  traffic will be the real limit, so test that first.

## Cost

| Step | Expected monthly cost |
|---|---|
| 1 | 0 |
| 2 | 0 on R2's free tier (10 GB stored, 10 million reads, no download fee), plus a domain name |
| 3 | 0 while small: the Workers free plan is listed at 100,000 requests a day. Check D1's limits before building |
| 4 | A paid server, all month |

**Why not GitHub?** GitHub Pages works for a first test. It has a soft limit of 100 GB a month, and GitHub's docs say it is
not meant for running an online business.

## Order

1. Step 1 now.
2. Step 2 before bringing back the parked skins (`~/Desktop/worm-clash-extra-files/new-skins`).
3. Step 3 at around 1,000 daily players, or when the real-money shop opens, whichever is first.
4. Step 4 at around 100 players online at once.

Sources: [R2 pricing](https://developers.cloudflare.com/r2/pricing),
[Cloudflare plans](https://www.cloudflare.com/plans.md),
[Google Play: Device and Network Abuse](https://support.google.com/googleplay/android-developer/answer/9888379?hl=en),
[GitHub Pages limits](https://docs.github.com/en/pages/getting-started-with-github-pages/github-pages-limits)
