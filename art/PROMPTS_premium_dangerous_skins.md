# Premium skins v2 – unique "khatarnak" combos (ChatGPT prompts)

v1 rejected (2026-11-28): ninja, skull, kraken, vampire, fire-dragon = wahi themes jo Little Big Snake me
pehle se hain (Shinobi San, Skull-Faced Serpent, Sea/Lake Cthulhu, Vampire, Reaper, Serpent of the Flame).
v2 ka rule: **har skin = ek khatarnak jeev × ek unexpected material × ek desi twist.** Market me aisa koi nahi.

Sab `godot-snake/docs/SKIN_STANDARD.md` follow karte hain: round head (no snout), head **neeche (facing DOWN)**,
light beech se, bahar koi shadow/glow nahi. Cartoon khatarnak — blood/gore nahi.

---

## Skin ko "ubhar ke" laane ke 6 rules (game me worm chhota dikhta hai!)

1. **Head ka ek bold feature** (horns, crown, plume) — 30 px pe bhi pehchaan aaye.
2. **2 main colours + 1 glow accent.** Zyada colours = door se kichdi.
3. **Bada pattern, kam detail.** Strip me 3–4 bade motifs. Bareek kaam phone pe gayab ho jaata hai.
4. **Ek "wow" cheez jo engine chalaye**: glow (neon/lava), chamak (metal), transparent (jelly/ice), stars (cosmic),
   ya ek extra jo khaane pe uchhle / marne pe ude.
5. **Material contrast**: chamakdar vs matte, garam vs thanda — ek hi skin me.
6. **Desi twist jo kisi aur game me nahi**: truck art, choodi, kathputli, Holi, Mughal steel.

---

## Naya workflow (time aur subscription bachega)

**Step 0 – Concept pehle (har skin ke liye):** naya chat → neeche diya "CONCEPT" prompt → 1 image.
Pasand na aaye to: `Make 2 more different versions of this concept.` Pasand aaye tabhi aage badho.
Concept image mujhe bhi bhej sakte ho, main bata dunga game me chalega ya nahi.

**Step 1–4 (usi chat me, concept attach karke):** 1 body → 2 head master → 3 head variants (EDIT) → 4 card.
Har output PNG, transparent background. White/checker aaye to: `Same image, real transparent background (alpha), nothing else changed.`
Save: `art/skins/<skin_id>/source/` (card: `art/skins/<skin_id>/card.png`). Phir mujhe bolo "<skin_id> ready".

---

## Common blocks (har prompt me already jude hue hain — bas copy karo)

STYLE = `Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.`

## Step 3 – Head variants (sab skins ke liye same): `head_master.png` upload → EDIT mode

Har edit ke end me: **"Keep everything else exactly identical: same size, position, pose, colours, horns, decorations and background. Do not redraw the head."**

| Save as | Edit prompt |
|---|---|
| `v_no_face.png` | Remove the eyes and the mouth completely; fill those areas with the same surface around them. |
| `v_no_pupils.png` | Remove only the pupils; the eyes keep their colour/glow but have no pupils. |
| `v_eyes_closed.png` | Change only the eyes: closed, as curved lines. |
| `v_eyes_happy.png` | Change only the eyes: closed in happy upward arcs (^ ^), a cocky grin feeling. |
| `v_eyes_angry.png` | Change only the eyes: narrowed and furious, with thick angry eyebrows slanting down toward the middle. |
| `v_eyes_wide.png` | Change only the eyes: wide open in shock, round eyes with tiny pupils. |
| `v_eyes_x.png` | Change only the eyes: replace them with cartoon X marks (knocked out). |
| `v_mouth_open.png` | Change only the mouth at the bottom: wide open roar showing the fangs and the inside of the mouth. Do NOT move or resize the eyes, horns or head. |

Har variant ko master pe rakh ke flip karo: sirf aankh/muh badle. Skin ka "extra" variant uske section me hai.

---

# The 10 skins

| # | skin_id | Naam | Combo | Material | Coins | ₹ |
|---|---|---|---|---|---|---|
| 1 | `highway_rakshas` | Highway Rakshas | dragon × Indian truck art × chrome | metal | 6,000 | 149 |
| 2 | `ghadi_naag` | Ghadi Naag | cobra × clockwork × antique brass | metal | 6,000 | 149 |
| 3 | `choodi_naagin` | Choodi Naagin | serpent × stacked glass bangles | jelly | 6,000 | 149 |
| 4 | `holi_asur` | Holi Asur | demon × exploding gulal powder | standard | 3,500 | 79 |
| 5 | `kathputli_shaitan` | Kathputli Shaitan | creepy puppet × Rajasthani mirror-work | metal (mirrors) | 3,500 | 79 |
| 6 | `jugnu_pret` | Jugnu Pret | ghost × firefly swarm | neon | 3,500 | 79 |
| 7 | `megh_garjan` | Megh Garjan | serpent × living thunderstorm cloud | neon (lightning) | 6,000 | 149 |
| 8 | `geode_bhasmasur` | Geode Bhasmasur | rock monster × glowing crystal core | neon (crystals) | 3,500 | 79 |
| 9 | `shahi_shamsher` | Shahi Shamsher | war serpent × Mughal damascus steel × peacock plume | metal | 6,000 | 149 |
| 10 | `agni_hima` | Agni-Hima (top) | half lava × half ice, split down the middle | lava | 12,000 | 299 |

Bundle: "Desi Danger Pack" = koi 3 (₹149 wale) ₹299 me.

---

## 1. `highway_rakshas` — Highway Rakshas (truck-art dragon)

**CONCEPT (pehle ye)**
```
Concept art for a premium skin in a top-down mobile snake .io game: a fierce dragon-snake painted in bold Indian truck-art style. Body panels in bright truck-art colours (hot pink, sunflower yellow, parrot green, royal blue) with bold folk flower and peacock-eye patterns, polished chrome bands between panels, little round mirror inlays, tiny tassels. Head: chrome bumper-grille teeth, two big round glowing headlight eyes, short chrome horns, colourful tassels on the back. Whole snake seen from directly above in an S-curve, head facing down. Fierce but fun cartoon character.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Three large painted truck-art panels stacked down the band (hot pink, sunflower yellow, parrot green) with bold folk flower and peacock-eye motifs, separated by polished chrome bands with small round mirror inlays exactly on the centre line.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the truck-art dragon. Royal-blue painted head with a bold pink-and-yellow folk flower on the back, two short polished chrome horns on the left and right edges toward the top, a fan of colourful tassels along the top (back) edge. Face in the lower half: two big round glowing headlight eyes with chrome rims and dark pupils, a closed mouth that is a chrome bumper grille with blunt chrome teeth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Horns and tassels may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_tassels.png` — "Remove only the tassels on the back edge; fill with the same blue paint."

**4. Card → `card.png` (1536×1024, body + head attach)**
```
Using the attached head and body designs exactly, show the whole Highway Rakshas snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail with a chrome tip and one tassel. Same truck-art panels, chrome bands and headlight eyes, fierce grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 2. `ghadi_naag` — Ghadi Naag (clockwork brass cobra)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a menacing clockwork cobra built from antique Indian brass and copper. Body segments are glass-domed windows showing large golden gears inside, joined by engraved brass rings with rivets. Head: a small brass cobra hood with engraved paisley lines, a clock face on the back of the head, two glowing ruby-red eyes, brass fangs. Whole snake from directly above in an S-curve, head facing down. Menacing but cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Three clear glass-domed windows stacked down the band, each showing one large golden gear inside, joined by engraved polished brass rings with copper rivets on both sides.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the clockwork cobra. Polished antique brass with engraved paisley lines, a short cobra hood flaring a little on the left and right sides, a round clock face with two hands on the back (top) of the head, a small brass wind-up key on the top edge. Face in the lower half: two glowing ruby-red eyes with dark slit pupils, a closed mouth with two brass fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The hood and key may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_key.png` — "Remove only the wind-up key; fill with the same brass." (key marne pe udegi)

**4. Card**
```
Using the attached head and body designs exactly, show the whole Ghadi Naag clockwork cobra from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered brass tail with a small gear tip. Same glass gear windows, brass rings and ruby eyes, menacing grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 3. `choodi_naagin` — Choodi Naagin (glass bangle serpent)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a dangerous serpent queen whose whole body is made of stacked shiny glass bangles in ruby red, emerald green and gold, slightly see-through, with gold glitter bangles between them. Head: a glossy ruby-glass head with a gold maang-tikka jewel on the forehead, a small crown of gold bangles on the back, sharp gold fangs, emerald eyes. Whole snake from directly above in an S-curve, head facing down. Elegant and deadly, cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
The body is made of thick glossy glass bangles stacked across it, in a repeating order ruby red, gold glitter, emerald green, gold glitter (each bangle runs across the band from the left edge to the right edge), slightly translucent glass.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the bangle serpent queen. Glossy deep ruby-red glass head, a ring of small gold bangles stacked like a crown on the back (top) of the head, a gold maang-tikka jewel with an emerald hanging on the centre of the forehead. Face in the lower half: two sharp almond emerald-green eyes with dark slit pupils and gold eyeliner, a closed sly smile with two sharp gold fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The bangle crown may stick out a little at the top edge but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_tikka.png` — "Remove only the maang-tikka jewel; fill with the same ruby glass."

**4. Card**
```
Using the attached head and body designs exactly, show the whole Choodi Naagin serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail of smaller bangles with a gold tip. Same glass bangles, crown and tikka, sly deadly smile.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 4. `holi_asur` — Holi Asur (gulal powder demon)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a wild demon-snake made of bursting Holi colour powder. Body is soft puffy clouds of bright gulal powder in magenta, lime green, turquoise and saffron, packed into round puffs, with glossy black demon spikes poking out along the middle. Head: glossy black demon horns, a face splashed with colour, wild grin, glowing yellow eyes. Whole snake from directly above in an S-curve, head facing down. Crazy, fierce, fun cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
The body is packed round puffs of soft Holi colour powder, four big puffs down the band in magenta, lime green, turquoise and saffron, with short glossy black demon spikes on the centre line between the puffs. The outer edge of the band stays a clean smooth line.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the Holi powder demon. A round head of packed magenta powder with big splashes of lime, turquoise and saffron, two curved glossy black demon horns on the left and right edges toward the top. Face in the lower half: two glowing yellow eyes with dark pupils, a closed wild grin with small white fangs, colour smudges on the cheeks.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Horns may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Holi Asur snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail of small powder puffs. Same colours, black spikes and horns, wild grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 5. `kathputli_shaitan` — Kathputli Shaitan (cursed Rajasthani puppet)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a cursed Rajasthani kathputli puppet turned into a snake. Body is red and mustard-yellow fabric with bold shisha mirror-work embroidery (round little mirrors) and gold gota borders. Head: a carved painted wooden puppet face with big painted eyes, sharp curled black moustache, a red-and-gold turban on the back, a creepy wide painted smile with little fangs. Whole snake from directly above in an S-curve, head facing down. Spooky-fun cartoon, not horror.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Rich red fabric with three big mustard-yellow embroidered diamonds down the centre line, each diamond holding one round shiny shisha mirror, and gold gota ribbon borders along both sides.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the cursed puppet. A carved, glossy painted wooden face in pale cream, a red-and-gold tied turban covering the back (top) half of the head with a small feather plume on top. Face in the lower half: two big painted almond eyes with black outlines and dark pupils, a sharp curled black moustache, a closed creepy wide painted red smile with two tiny fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The turban plume may stick out a little at the top edge but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_plume.png` — "Remove only the feather plume; keep the turban."

**4. Card**
```
Using the attached head and body designs exactly, show the whole Kathputli Shaitan snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail with a gold tassel. Same red fabric, mirror-work and puppet face, creepy smile.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 6. `jugnu_pret` — Jugnu Pret (firefly swarm ghost)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a ghost-snake made of a swarm of fireflies. Body is dark see-through bottle-green smoke packed with many glowing yellow-green firefly lights, a few tiny fireflies with wings visible. Head: a hollow ghostly face in the smoke, two big glowing lantern-yellow eyes, an open-ish shadowy grin, small swirls of smoke on the back. Whole snake from directly above in an S-curve, head facing down. Eerie but cute cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Deep bottle-green ghostly smoke filling the band, with about twelve glowing yellow-green firefly dots of different sizes spread evenly through it and three larger fireflies with tiny wings on the centre line. The band keeps a clean smooth outer edge.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the firefly ghost. Round head of deep bottle-green ghost smoke with a few glowing firefly dots, two soft smoke wisps curling up on the left and right edges toward the top. Face in the lower half: two big glowing lantern-yellow eyes with dark pupils, a closed shadowy grin with small pale fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Smoke wisps may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Jugnu Pret ghost snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tail that thins into a few fireflies. Same green smoke and glowing fireflies, eerie grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 7. `megh_garjan` — Megh Garjan (living thunderstorm)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a serpent that is a living thunderstorm. Body is puffy dark slate-blue and purple storm clouds with bright white-blue lightning bolts crackling inside, small rain-drop shapes on the edges. Head: a dark cloud head with a crown of three jagged lightning bolts on the back, two blazing white electric eyes, a closed thunder-grin with white teeth. Whole snake from directly above in an S-curve, head facing down. Powerful, fierce cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Puffy dark slate-blue and purple storm clouds filling the band, with three bright white-blue zig-zag lightning bolts crackling across the band from side to side, and small rain-drop shapes along both edges. Clean smooth outer edge.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the thunderstorm serpent. Round head of puffy dark slate-blue storm cloud, a crown of three short jagged white-blue lightning bolts standing on the back (top) edge. Face in the lower half: two blazing white electric eyes with small blue pupils, a closed fierce grin with white teeth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The lightning crown may stick out a little at the top edge but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_crown.png` — "Remove only the lightning crown; fill with the same storm cloud."

**4. Card**
```
Using the attached head and body designs exactly, show the whole Megh Garjan storm serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tail that thins into a small lightning tip. Same storm clouds and lightning, fierce grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 8. `geode_bhasmasur` — Geode Bhasmasur (cracked rock, crystal core)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a rock monster snake cracked open to show a glowing crystal core. Body is rough dark grey-brown volcanic rock plates, with big cracks revealing bright glowing purple-and-pink amethyst crystals inside. Head: a heavy rock head with a cracked forehead showing a big purple crystal, two crystal horns, glowing violet eyes, rocky teeth. Whole snake from directly above in an S-curve, head facing down. Heavy, fierce cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Rough dark grey-brown volcanic rock plates, with three big cracks down the band, each crack open to show a cluster of bright glowing purple-and-pink amethyst crystals inside, centred on the centre line.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the geode rock monster. Heavy rough grey-brown rock head, the back (top) half cracked open showing one big glowing purple amethyst crystal, two short purple crystal horns on the left and right edges toward the top. Face in the lower half: two glowing violet eyes under heavy rock brows, a closed mouth with blocky rock teeth and two small crystal fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Horns may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Geode Bhasmasur snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered rock tail with a crystal tip. Same rock plates and glowing crystals, fierce face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 9. `shahi_shamsher` — Shahi Shamsher (Mughal war serpent)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a royal Mughal war serpent in armour. Body is dark damascus-steel armour scales with flowing wavy steel patterns, gold inlay vine borders, a ruby set in every third plate. Head: a steel war helmet with gold engraving, a tall peacock-feather plume on the back held by a jewelled clasp, glowing amber eyes, a proud fierce snarl with gold fangs. Whole snake from directly above in an S-curve, head facing down. Royal and deadly cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Overlapping dark damascus-steel armour plates with flowing wavy steel grain, four plates down the band, gold inlay vine borders along both sides, one red ruby set on the centre line of every second plate.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the Mughal war serpent. A round dark damascus-steel war helmet with gold engraved vines, a jewelled gold clasp with a ruby on the back (top) holding a short fan of three peacock feathers standing up at the top edge. Face in the lower half: two glowing amber eyes with dark slit pupils under a steel brow guard, a closed proud snarl with two gold fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The feathers may stick out a little at the top edge but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_plume.png` — "Remove only the peacock feathers and the clasp; fill with the same steel helmet."

**4. Card**
```
Using the attached head and body designs exactly, show the whole Shahi Shamsher war serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered steel tail shaped like a curved sword tip. Same damascus armour, gold vines, rubies and peacock plume, proud snarl.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 10. `agni_hima` — Agni-Hima (half lava, half ice) — TOP skin ₹299

Market me unique hook: ek hi worm, **left side aag, right side barf**. Engine me lava glow sirf aag wale hisse pe.

**CONCEPT**
```
Concept art for the top premium skin in a top-down mobile snake .io game: a legendary serpent split exactly down its length into two elements. The left half of the body is black volcanic rock with glowing orange lava cracks; the right half is glassy pale-blue ice with frost crystals; where they meet down the centre, a jagged seam of steam and gold. Head: same split, left half lava with a fire horn and a burning orange eye, right half ice with an ice horn and a frozen blue eye, a fierce grin with one lava fang and one ice fang. Whole snake from directly above in an S-curve, head facing down. Epic and fierce cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
The band is split exactly down its vertical centre line: the LEFT half is black volcanic rock with three bright glowing orange lava cracks, the RIGHT half is glassy pale-blue ice with three frost crystal shapes, and down the centre runs a thin jagged gold seam.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the fire-and-ice serpent, split exactly down its vertical centre line. LEFT half: black volcanic rock with glowing orange lava cracks and a short curved fire-rock horn on the left edge toward the top. RIGHT half: glassy pale-blue ice with frost and a short curved ice horn on the right edge toward the top. A thin jagged gold seam down the middle. Face in the lower half: the left eye a burning orange eye, the right eye a frozen icy-blue eye, both with dark slit pupils; a closed fierce grin with one orange lava fang on the left and one ice fang on the right.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Horns may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Agni-Hima serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail whose tip is half flame and half ice crystal. Same split lava and ice halves with the gold seam, fierce grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## Order

Pehle sirf **CONCEPT** prompts chalao, sab 10 ke (10 images, sasta). Jo 3–4 sabse pasand aayein, unhi ke parts
banao. Suggestion: **Agni-Hima, Highway Rakshas, Choodi Naagin, Ghadi Naag**.
