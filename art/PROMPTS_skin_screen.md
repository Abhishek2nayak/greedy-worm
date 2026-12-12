# Asset prompts — Skin screen update

## 1. Arena backgrounds (seamless floor tiles) — v2, realistic

Save as `art/backgrounds/<name>.png` (lava, frozen, ocean, space, jungle, crystal). 2048x2048 if possible.
Go for full drama and realism: the game dims the floor slightly and animates the glowing parts (lava flow,
caustics, twinkling stars) in code, so the image itself should be rich and bold.

**Shared prefix (put in front of every background prompt):**

> Seamless tileable texture that repeats perfectly on all four edges, viewed exactly top-down (orthographic, camera pointing straight down at the ground), 2048x2048. Ultra-detailed, realistic AAA game environment material, cinematic, rich colour, real depth with surface relief and ambient occlusion, emissive glowing elements where described. No horizon, no sky, no perspective, no vanishing point, no objects taller than the ground, no text, no watermark, no single dominant feature, evenly distributed detail so the tiling is invisible.

- **lava**: An active volcanic lava field seen from directly above. Rivers and pools of molten lava, bright yellow-white at the hottest core, fading to orange and deep red. They flow between cracked, crusted black basalt rock islands with a hot orange rim glow. Thin veins of glowing magma run through the rock, with a heat haze shimmer, small glowing embers, and cooling grey crust floating on the lava. Intense emissive glow, high contrast between the black rock and the blazing lava.
- **frozen**: A thick frozen glacier lake seen from above. Deep translucent blue ice with visible depth, trapped air bubbles and white fracture planes deep inside. Sharp crystalline crack networks, patches of powdery snow and frost feathers on the surface, glinting ice crystals catching light, subtle cyan subsurface glow. Realistic cold, glassy material.
- **ocean**: A shallow tropical sea floor seen from directly above through crystal-clear water. Rippled white-gold sand, scattered small pebbles, shells, starfish and small coral patches. Bright dancing caustic light networks across everything, deep turquoise and teal water tint, soft blue depth toward darker sand patches. Realistic underwater lighting.
- **space**: Deep space as a floor. Rich colourful nebula clouds in magenta, violet, deep blue and teal with glowing gas filaments and dark dust lanes. Dense star fields with thousands of tiny stars, some bright blue-white stars with soft diffraction glow, faint distant galaxies. Cinematic, Hubble-photo realism.
- **jungle** (extra): A rainforest floor seen from directly above. Lush green moss, damp dark soil, big fallen tropical leaves in varied greens and yellows, small ferns, twigs, roots, little mushrooms and dew drops. Dappled sunlight patches falling through the canopy. Realistic and vibrant.
- **crystal** (extra): The floor of a magical crystal cave seen from above. Dark rock studded with clusters of glowing amethyst, pink and cyan crystals, with emissive light spilling onto the surrounding stone, sparkling mineral dust and faint magical mist. High contrast between the glowing crystals and the dark rock.

**If the tool can't make it seamless:** generate it anyway and leave the tiling to me. I'll make the edges seamless in code.

## 2. Premium snake skins (head + body + tail)

Each skin needs 3 PNGs with transparent backgrounds. Save them in `app/reference/outputs/` as `<skin>-head.png`, `<skin>-body.png` and `<skin>-tail.png`. These are the same rules as the existing Sharkbite and Galaxy sets.

**Shared prefix for every part:**

> Top-down orthographic sprite for a mobile snake battle game, viewed straight from above. Polished stylized 3D-cartoon render, glossy highlights, thick clean dark outline, vibrant saturated colours. Transparent background, no shadow, no text, centred, 1024x1024.

**Part rules (add the matching one after the prefix):**

- **HEAD**: "Snake head only, seen from directly above, mirror-symmetric left to right. The snout points to the RIGHT. The neck is on the LEFT edge, cut straight and flat, with the same width and style as the body disc. Two eyes, one on each side of the head."
- **BODY**: "One single round body segment seen from above: a perfect circle filling the frame. The surface pattern of the skin, with a soft glossy highlight on the top-left."
- **TAIL**: "Tapered snake tail seen from above. The round, wide base is on the RIGHT, matching the body disc. It narrows to a pointed tip on the LEFT. Mirror-symmetric top to bottom."

**Skins (add after the part rule):**

1. **magma-titan**: Living volcanic rock snake: black-brown obsidian scales with bright orange-yellow lava glowing through the cracks between them. Head: horned rock brow, fiery yellow eyes, small lava drip at the jaw.
2. **frost-wyrm**: Ice dragon snake: pale cyan and white crystal scales with translucent ice spikes along the edges and frosty sparkle. Head: icicle horns, glowing icy-blue eyes.
3. **abyss-eel**: Deep-sea bioluminescent eel: dark navy skin with glowing cyan and aqua spots and stripes. Head: a small glowing lure antenna and big reflective teal eyes.
4. **astro-mech**: Robot snake: white and chrome armour plates with glowing cyan seams and small bolts. Head: smooth helmet with a wide glowing cyan visor instead of eyes.
5. **jungle-viper**: Emerald jungle viper: bright green scales with leaf-shaped yellow-green markings and small vine details. Head: sharp viper shape with golden slit eyes.
6. **golden-pharaoh**: Royal snake: polished gold scales with deep lapis-blue bands and small gem inlays. Head: cobra hood with gold and blue stripes, emerald eyes.
7. **neon-phantom**: Cyberpunk snake: matte black body with glowing hot-pink and electric-cyan neon circuit lines. Head: angular, with glowing neon slit eyes.
8. **thunder-tiger**: Tiger snake: orange fur with black tiger stripes and small electric-blue lightning sparks. Head: tiger face from above with ears, fierce yellow eyes.
9. **piranha-commander**: Armoured piranha warlord fish-snake: steel-grey and dark gunmetal fish scales on the back, a blood-red belly edge showing at both sides, small gold rivets and short spiky red fins. Head: wide piranha head from above with a big underbite jaw and a row of sharp white teeth poking out at the snout tip, angry glowing red eyes under a heavy frowning brow, one gold scar-plate over the left eye, and a small spiky red dorsal crest. Body: the same scales and colours as the head (no plain tube), with one short red fin spike sticking out on each side. Tail: forked fish tail fin in red with gold tips.

**Tip:** generate the HEAD first, then attach that image as a reference when generating the BODY and TAIL so all three match.

### Tube skins (continuous body, preferred from piranha-commander on)

The body is a seamless horizontal tile that the game wraps along the worm (`TUBE` in `tools/prep_reference_skins.py`). Order: **BODY first**, then HEAD and TAIL, each with the body attached as a reference. Paste the same STYLE LOCK block into all three prompts so they share one material.

**astro-mech** STYLE LOCK:
> Glossy white armour plates with chrome-silver edges, dark gunmetal joint gaps between plates, one glowing cyan light line running along the centre, small dark bolts, thin black outline. Exactly these colours: white, chrome silver, dark gunmetal, glowing cyan. Pixel art, 256x256, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless robot snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Repeating armour plates separated by gunmetal joint gaps running top to bottom, the cyan light line along the middle, shading top to bottom only, no round ball shading. A small gunmetal vent fin pokes out of the top and bottom edges on every plate. + STYLE LOCK.
- **HEAD**: Robot snake head facing RIGHT, mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with exactly the same height, plates, cyan centre line and outline as the attached body tile, so the body continues into the head with no change. The skull grows a little wider than the neck, then narrows to a rounded snout. A wide glowing cyan visor across the front instead of eyes, two small antenna fins at the back of the skull, a gunmetal jaw grille at the snout. + STYLE LOCK.
- **TAIL**: Robot snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut with exactly the same height, plates, cyan centre line and outline as the attached body tile. The plates get smaller toward the LEFT and end in a small chrome thruster nozzle with a short cyan glow. + STYLE LOCK.

## 3. Rail tab icons (optional, nice-to-have)

Save as `art/icons-src/<name>.png`. Use the same style as `theme.png` and `watch_ads.png`.

> Single game UI icon, glossy 3D cartoon style, thick dark outline, centred on a transparent background, no text, 512x512.

- **tab_explore**: a treasure chest with a sparkle
- **tab_my_skins**: a coiled cartoon snake
- **tab_glow**: a glowing magic orb with light rays
- **tab_backgrounds**: a small landscape picture frame with mountains
- **tab_free**: a stack of gold coins with a gift ribbon

**Head rule for every tube skin from now on:** the head is ROUND and SHORT, like Worms Zone. It is a round disc about 1.3x the body width, as long as it is wide, with only a short stub of the body band entering it on the LEFT. No long snout.

**royal-king** STYLE LOCK:
> Deep royal purple glossy scales, polished gold trim and gold studs, small red ruby gems, thick dark outline. Exactly these colours: royal purple, gold, ruby red, a little white. Pixel art, 256x256, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless royal snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Purple scales with a gold trim stripe along the top and bottom edges, one row of small red ruby gems set in gold along the middle, evenly spaced, shading top to bottom only, no round ball shading. Small gold crown-point spikes poke out of the top and bottom edges, evenly spaced. + STYLE LOCK.
- **HEAD**: Cute round royal snake head seen from directly above, facing RIGHT, mirror-symmetric top to bottom. The head is a ROUND disc about 1.3 times the body width and as long as it is wide, no long snout. A short stub of the attached body tile (same height, gold trim, ruby row, outline) enters the head from the LEFT edge, cut straight and flat. A small golden crown with red rubies sits on top of the head, seen from above as a ring of gold points. Two big confident eyes near the front edge, a small curled gold royal moustache under them. + STYLE LOCK.
- **TAIL**: Short tapered royal snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut with exactly the same height, purple scales, gold trim, ruby row and outline as the attached body tile. It narrows quickly and ends in a small round gold orb with a ruby, like the tip of a king's sceptre. + STYLE LOCK.

## 4. Little Big Snake–style skins (tube body, head same width as body)

These skins look like Little Big Snake: the head is the same width as the body — just the rounded front end of the tube, NOT a separate big ball. The body is a seamless horizontal tube tile. The tail tapers short. All three share the same texture so the worm reads as one creature.

Generate **BODY first**, then HEAD and TAIL each with the body image attached as reference.

**Shared prefix for all parts:**

> Top-down orthographic sprite for a mobile snake battle game, viewed straight from above. Polished stylized 3D-cartoon render, smooth round surfaces, glossy specular highlights, thick clean dark outline, vibrant saturated colours, NOT pixel art, smooth anti-aliased edges. Transparent background, no shadow, no text, centred, 1024x1024.

**Head rule (ALL skins below):** The head faces RIGHT and is mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with EXACTLY the same height and style as the body tile — same scales, colours, outline — so the body continues straight into the head with no change. The skull then grows only a TINY bit wider (barely noticeable), then rounds off smoothly at the front into a short blunt snout. NOT a big circle, NOT a lollipop — just the rounded front end of a sausage. Two eyes, one on each side (top and bottom in this top-down view), near the front.

**Tail rule (ALL skins below):** The tail faces LEFT, mirror-symmetric top to bottom. The base on the RIGHT is a straight flat cut with EXACTLY the same height, texture and outline as the body tile. It narrows quickly over a short distance to a rounded tip. No fins, no flourishes.

---

### 4a. jungle-python

**STYLE LOCK:**
> Olive-green and dark-brown python scales with large tan-gold diamond patches along the centre, thick dark outline. Exactly these colours: olive green (#6B7D3A), dark brown (#3A2A1A), tan gold (#D4B86A), cream (#F0E8C8). Smooth 3D cartoon render, NOT pixel art, smooth anti-aliased edges, 1024x1024, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless python snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Olive-green scales on the sides, a row of large tan-gold diamond-shaped patches running along the centre of the band with dark brown borders around each diamond, shading top to bottom only, no round ball shading. + STYLE LOCK.
- **HEAD**: Python snake head facing RIGHT, mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with EXACTLY the same height, olive-green scales, dark-brown zigzag, diamond pattern and outline as the attached body tile — the body continues into the head with no width change. The skull grows only slightly wider than the neck, then rounds off at the front into a short blunt snout — like the rounded end of a sausage, NOT a big circle. Same olive-green scales on the head, one tan-gold diamond patch between the eyes. Two round eyes with a golden iris, one on the top side and one on the bottom side of the head, near the front. + STYLE LOCK.
- **TAIL**: Python snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut with EXACTLY the same height, olive scales, diamond pattern and outline as the attached body tile. It tapers quickly over a short length to a rounded dark-brown tip. + STYLE LOCK.

---

### 4b. kala-naag (Black Snake)

**STYLE LOCK:**
> Glossy jet-black scales with a subtle dark-purple sheen, faint charcoal scale edges, two thin blood-red racing stripes along the sides, thick dark outline. Exactly these colours: jet black (#1A1A1A), charcoal (#2E2E2E), dark purple sheen (#3A1A4A), blood red (#CC1A1A). Smooth 3D cartoon render, NOT pixel art, smooth anti-aliased edges, 1024x1024, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless black snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Jet-black glossy scales with a faint purple sheen, charcoal edges barely visible, one thin blood-red stripe running near the top edge and one near the bottom edge, shading top to bottom only, no round ball shading. + STYLE LOCK.
- **HEAD**: Black snake head facing RIGHT, mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with EXACTLY the same height, black scales, red stripes and outline as the attached body tile — the body continues into the head with no width change. The skull grows only slightly wider, then rounds off at the front into a short blunt snout — like the end of a sausage, NOT a big circle. Same glossy black scales on the head. Two glowing red eyes, one on the top side and one on the bottom side, near the front. The red stripes curve around the back of the head. + STYLE LOCK.
- **TAIL**: Black snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut matching the body tile exactly (same black scales, red stripes, outline). It tapers quickly to a sharp pointed tip. + STYLE LOCK.

---

### 4c. chain-link

**STYLE LOCK:**
> Polished chrome-silver chain links with dark gunmetal gaps between them, small gold rivets at each link joint, thick dark outline. Exactly these colours: chrome silver (#C8D0D8), gunmetal grey (#3A3E44), gold (#FFD43B), dark steel (#2A2E34). Smooth 3D cartoon render, NOT pixel art, smooth anti-aliased edges, 1024x1024, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless chain snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Repeating thick oval chrome-silver chain links laid end to end horizontally, each link's hole shows the dark gunmetal gap, a small gold rivet dot at the top and bottom where links connect, metallic glossy reflection on each link, shading top to bottom only, no round ball shading. + STYLE LOCK.
- **HEAD**: Chain snake head facing RIGHT, mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with EXACTLY the same height, chain link pattern, gold rivets and outline as the attached body tile — the body continues into the head with no width change. The skull grows only slightly wider, then rounds off at the front into a short blunt snout — like the end of a sausage, NOT a big circle. The head surface is one smooth domed chrome plate. Two round dark eyes with a gold iris, one on the top side and one on the bottom side, near the front. + STYLE LOCK.
- **TAIL**: Chain snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut matching the body tile exactly (same chain links, rivets, outline). The links get smaller as it tapers, ending in one tiny round link at the tip. + STYLE LOCK.

---

### 4d. narangi (Orange Snake)

**STYLE LOCK:**
> Bright warm orange scales with a lighter peach-cream belly stripe along the centre, faint darker orange scale edges, thick dark outline. Exactly these colours: bright orange (#FF8A1F), dark orange (#E06A0A), peach cream (#FFD8A8), warm yellow (#FFB84D). Smooth 3D cartoon render, NOT pixel art, smooth anti-aliased edges, 1024x1024, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless orange snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Bright orange scales on the outer thirds with darker orange edges, a lighter peach-cream stripe running along the centre, warm yellow highlights near the top, shading top to bottom only, no round ball shading. + STYLE LOCK.
- **HEAD**: Orange snake head facing RIGHT, mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with EXACTLY the same height, orange scales, cream stripe and outline as the attached body tile — the body continues into the head with no width change. The skull grows only slightly wider, then rounds off at the front into a short blunt snout — like the end of a sausage, NOT a big circle. Same bright orange scales on the head, peach-cream colour on the cheeks. Two big round happy dark eyes with a white shine, one on the top side and one on the bottom side, near the front. + STYLE LOCK.
- **TAIL**: Orange snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut matching the body tile exactly (same orange scales, cream stripe, outline). It tapers quickly to a rounded warm-yellow tip. + STYLE LOCK.

---

### 4e. peela-saanp (Yellow Snake)

**STYLE LOCK:**
> Bright sunny yellow scales with a lemon-white glossy centre stripe, golden-amber scale edges, thick dark outline. Exactly these colours: sunny yellow (#FFD43B), golden amber (#E6A817), lemon white (#FFF8D6), warm gold (#FFC21A). Smooth 3D cartoon render, NOT pixel art, smooth anti-aliased edges, 1024x1024, transparent background, seen straight from above, light from the top.

- **BODY**: Seamless yellow snake body section as a horizontal tile. The pattern runs straight off the LEFT and RIGHT edges with no outline there, so copies join with no seam. The band fills the middle half of the image height, with a dark outline only on its top and bottom edges. Bright sunny yellow scales with golden-amber edges, a lighter lemon-white glossy stripe along the centre, warm gold highlights near the edges, shading top to bottom only, no round ball shading. + STYLE LOCK.
- **HEAD**: Yellow snake head facing RIGHT, mirror-symmetric top to bottom. The neck on the LEFT edge is a straight flat cut with EXACTLY the same height, yellow scales, lemon stripe and outline as the attached body tile — the body continues into the head with no width change. The skull grows only slightly wider, then rounds off at the front into a short blunt snout — like the end of a sausage, NOT a big circle. Same sunny yellow scales on the head. Two big round cute dark eyes with a bright white shine, one on the top side and one on the bottom side, near the front. + STYLE LOCK.
- **TAIL**: Yellow snake tail facing LEFT, mirror-symmetric top to bottom. The base on the RIGHT edge is a straight flat cut matching the body tile exactly (same yellow scales, lemon stripe, outline). It tapers quickly to a rounded warm-gold tip. + STYLE LOCK.
