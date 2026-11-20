# Golden Carnival redesign

The home, mode picker, unified shop, daily spin and settings use a burgundy/red, gold, cream and green palette. Existing skin colors are preserved.

## Assets

`prompts.json` records the image generation prompts. The five generated production images are in `app/src/main/res/drawable-nodpi/`: `carnival_backdrop.png`, `carnival_logo.png`, `mode_classic.png`, `mode_rush.png`, and `mode_royale.png`.

Buttons, borders, icons, the spin wheel and the preview platform are native Android XML/Canvas elements so they scale and stay interactive. The home and shop previews render the actual equipped/selected worm using the gameplay painter. No generated mascot replaces the user's skin.

## Navigation and behavior

- Home PLAY opens the three-mode modal; normal play and rewarded-ad power play retain their existing callbacks.
- Skins and Shop open one hub: Explore, My Skins, Customize, Coins, Offers and Free. The compatibility ShopActivity forwards older entry points to that hub.
- All existing customization controls remain: face, head, body colors, smooth/stripes, patterns, spikes, tint, randomize and save.
- Collection filter display names are Lineup, Original, Remix, Spotlight and Headliner. Saved enum values, prices and ownership are unchanged.
- Daily Spin is a new free reward, separate from the existing daily challenge, gift and rewarded ads. Eight equal-probability coin segments pay 25, 50, 75, 100, 150, 200, 300 or 500. The local calendar day gates eligibility. The date, result and coin credit are persisted in one editor commit before animation. A pending result survives interruption and is acknowledged without paying again. This uses the game's existing local profile, not server-authoritative rewards.
- Gameplay's gear opens the existing pause flow with sound/music switches, resume and leave. Sound updates the existing SFX controller without restarting the arena.
- Compact home dimensions, smaller collection cards and scrollable dialogs keep controls reachable on short landscape screens.
- The existing ad-reward date key retains its `yyyy-MM-dd` format using an API-24-compatible formatter instead of `LocalDate`.

## Verification

Run `./gradlew testDebugUnitTest assembleDebug lintDebug`. Runtime screenshots and the final verification notes are in `app/build/reports/carnival/` (build output, intentionally untracked).

The debug APK uses Google's test ad IDs. Real rewarded-ad completion and Play Billing require a device/store environment capable of serving those flows; no live purchase is needed to review the design.
