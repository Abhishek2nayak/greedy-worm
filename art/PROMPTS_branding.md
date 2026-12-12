# Worm Clash: Snake Battle — branding image prompts (2026-11-27)

## 1. New arena background (seamless floor tile)

Top-down view of a game arena floor for a mobile snake battle game, seen straight from above with no perspective
and no horizon. A dark, calm battleground: smooth deep teal-slate ground (base colour around #12303A) with softly
worn, rounded flagstones and patches of low velvety moss, the stones only slightly lighter than the ground
(#1A3C46 to #21474F), outlined by thin, soft dark grooves. A few tiny scattered details: small pebbles, faint
hairline cracks, a sprinkle of tiny dim cyan glow-specks like fireflies resting on the moss. Gentle, even lighting
from the top-left with very soft ambient occlusion in the grooves; no hard shadows, no strong highlights.
Low contrast and low saturation overall, so colourful worms and bright food items placed on top stay clearly
readable. Stylised, polished casual-mobile-game art (like a premium .io game), painterly but clean, crisp at small
size. Perfectly seamless tileable texture: all four edges wrap with no visible seam, no single focal point, details
evenly distributed, no vignette, no border, no frame. No characters, no worms, no food, no text, no logos, no UI.
Square, 2048 x 2048 px.

Negative: perspective, horizon, vignette, borders, text, watermark, characters, food, high contrast, bright colours,
busy pattern, large repeating motifs, lens blur, photo-realism.

Bringing it in: save as PNG, then `python3 tools/prep_floor.py <name> --seam` (add `--flatten` if the lighting is
uneven).

## 2. App icon

Square mobile game app icon, 1024 x 1024 px, full bleed, for a game called "Worm Clash: Snake Battle".
Bold, glossy 3D cartoon style like a top casual mobile game, thick clean outlines, rich saturated colours, strong
rim light, high contrast so it reads at tiny sizes.

Scene: two cartoon worms clashing.
- The BIG worm fills about half of the icon, from the lower-left up to the centre-right: a royal tiger worm with
  bright orange fur, bold black tiger stripes and a gold chain with a ruby medallion around its neck. Its head is
  ROUND and compact, the same width as its body (no long snout, no neck), with small rounded tiger ears. Expression:
  angry and greedily laughing at the same time: heavy furrowed eyebrows angled down, narrowed gleeful eyes, a huge
  wide-open evil grin showing white teeth, mouth open in a "MWAHAHA" laugh, a tiny drool drop of greed.
  Its thick body is coiled tightly around the small worm, squeezing it.
- The SMALL worm is trapped inside the big worm's coil, at the lower right: a cute calico cat worm (white with
  orange and black patches, round head with little cat ears and whiskers), about one-third the size of the big
  worm. Expression: panicked: huge wide eyes, tiny pupils, open wobbly mouth, sweat drops flying off, cartoon
  squeeze lines and little impact stars around the coil.
- "10x" text, big and clearly visible in the upper-right area: chunky rounded bold numerals, golden-yellow fill,
  thick dark-red outline, a bright white highlight on top, a soft orange glow behind it, slightly tilted for energy,
  like a power-up badge. It is the only text in the icon.

Background: the game's default arena floor: a smooth dark teal ground (#102A2F) with faint, soft, slightly lighter
rounded pebble shapes (#16323A), a few colourful game food items scattered around the edges (a red strawberry, a
yellow lemon, a pink jelly bean, a glossy cherry), a soft light burst behind the clash to make the worms pop.

Composition: keep the big worm's face, the small worm and "10x" inside the central 80% safe area (stores crop the
corners into a rounded square or circle). No border, no frame, no game title text, no other words.

Negative: long snout, crocodile or snake-like head, realistic snake, scary horror, gore, extra text, letters other
than "10x", watermark, border, frame, dull colours, flat lighting, tiny details that disappear at small size.

## 3. Logo (the name changed; the current logo image still says "GREEDY WORM")

Game logo for "WORM CLASH" with a smaller subtitle "SNAKE BATTLE" underneath, on a transparent background.
"WORM CLASH" in big, chunky, rounded, bubbly 3D letters: "WORM" in creamy off-white, "CLASH" in glossy golden
yellow, each letter with a thick dark-red outline, a soft inner highlight on top and a deep drop shadow, letters
slightly bouncing for energy. A small cartoon worm (round head, no snout) peeks over the top of the "O" in WORM.
Two short golden energy splashes on the left and right of "CLASH", a small gold star above the middle.
"SNAKE BATTLE" below in a smaller bold rounded font, white letters on a dark-red ribbon banner.
Polished casual mobile game style, matching a bright cartoon snake .io game. Wide layout about 2:1,
2048 x 1024 px, transparent PNG, no other text.

Bringing it in: replace `godot-snake/assets/res/carnival_logo.png` (used on Splash, Home, Skins and Shop).
