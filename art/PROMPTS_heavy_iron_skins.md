# Heavy Iron skins – bhaari, lohe ke, "boss" creatures (ChatGPT prompts)

Feel: **bhaari armour, mote lohe ke plates, rivets, kaante, ladaai ke nishaan, chamakti aankhein** — jaise koi boss.
Sab designs original hain (kisi game ke skin ki copy nahi), aur `godot-snake/docs/SKIN_STANDARD.md` follow karte hain:
round head (no snout), head **neeche (facing DOWN)**, light beech se, bahar koi shadow/glow nahi.

## Workflow (pichhli file jaisa)
1. Har skin ke liye naya ChatGPT chat → **CONCEPT** prompt → pasand aaye tabhi aage.
2. Usi chat me concept attach karke: **1 body → 2 head master → 3 variants (EDIT) → 4 card**.
3. PNG, transparent background. White/checker aaye to: `Same image, real transparent background (alpha), nothing else changed.`
4. Save: `art/skins/<skin_id>/source/` (card: `art/skins/<skin_id>/card.png`). Phir mujhe bolo "<skin_id> ready".

## Heavy feel ke rules
- **Mote, bade plates** (strip me 3–4), har plate ke kinare pe bade rivets. Chhote-chhote scales nahi.
- **Ek garam accent**: plates ke beech laal/narangi forge glow, ya hara/neela energy glow. Baaki matte/dark metal.
- **Head bhaari aur chauda**: mota helmet/jaw plate, side me horns ya tusks (disc ke bahar thoda sa hi).
- Scratches/dents thode se, taaki "ladaai se aaya" lage — par bareek nahi.

## Step 3 – Head variants (sab skins): `head_master.png` upload → EDIT mode
Har edit ke end me: **"Keep everything else exactly identical: same size, position, pose, colours, armour, horns and background. Do not redraw the head."**

| Save as | Edit prompt |
|---|---|
| `v_no_face.png` | Remove the eyes and the mouth completely; fill those areas with the same armour/surface around them. |
| `v_no_pupils.png` | Remove only the pupils; the eyes keep their colour/glow but have no pupils. |
| `v_eyes_closed.png` | Change only the eyes: closed, as heavy curved lines. |
| `v_eyes_happy.png` | Change only the eyes: closed in happy upward arcs (^ ^), a cocky grin feeling. |
| `v_eyes_angry.png` | Change only the eyes: narrowed and furious, with thick angry metal brows slanting down toward the middle. |
| `v_eyes_wide.png` | Change only the eyes: wide open in shock, round eyes with tiny pupils. |
| `v_eyes_x.png` | Change only the eyes: replace them with cartoon X marks (knocked out). |
| `v_mouth_open.png` | Change only the mouth at the bottom: wide open roar showing heavy fangs and the inside of the mouth. Do NOT move or resize the eyes, horns or head. |

Variants ko master pe rakh ke flip karo: sirf aankh/muh badle.

---

| # | skin_id | Naam | Kya hai | Material | Coins | ₹ |
|---|---|---|---|---|---|---|
| 1 | `lohasur` | Lohasur | lohaar ki bhatti se bana iron demon, plates ke beech laal-garam glow | lava | 6,000 | 149 |
| 2 | `tank_naag` | Tank Naag | jungi tank serpent, dono side tank ki chain (tracks) | metal | 6,000 | 149 |
| 3 | `hathi_yoddha` | Hathi Yoddha | shahi jungi haathi ka steel-gold armour | metal | 6,000 | 149 |
| 4 | `zanjeer_raja` | Zanjeer Raja | bhaari zanjeeron aur taalon me bandha kaidi-daanav, iron mask | metal | 6,000 | 149 |
| 5 | `saand_yoddha` | Saand Yoddha | lohe ka jungi saand, bade side horns, naak me kada | metal | 3,500 | 79 |
| 6 | `loha_magar` | Loha Magar | lohe ke plates wala magarmachh | metal | 3,500 | 79 |
| 7 | `vajra_kachhua` | Vajra Kachhua | kaanton wale kaanse (bronze) ke kavach wala dragon-kachhua | metal | 3,500 | 79 |
| 8 | `bhrung_titan` | Bhrung Titan | gainda-bhaunra (rhino beetle), mota hara-kaansa chitin, energy glow | neon | 12,000 | 299 |

---

## 1. `lohasur` — Lohasur (forge iron demon)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a huge heavy iron demon-serpent forged in a blacksmith furnace. Body made of thick blackened iron plates with big rivets and battle dents, glowing red-hot orange metal showing in the seams between the plates, a row of short heavy iron spikes down the middle. Head: a massive iron helmet-skull with two thick curved iron horns, a heavy riveted jaw plate, glowing furnace-orange eyes, iron fangs. Whole snake from directly above in an S-curve, head facing down. Heavy, powerful boss feeling.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Three thick overlapping blackened iron plates stacked down the band, each with big round rivets along both sides and a few dents, glowing red-hot orange metal visible in the seams between the plates, one short heavy iron spike on the centre line of each plate.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the forge iron demon. A massive round blackened-iron helmet with big rivets, two thick curved iron horns on the left and right edges toward the top, glowing red-hot seams across the back (top) of the helmet. Face in the lower half: two glowing furnace-orange eyes deep under a heavy iron brow, a closed mouth behind a thick riveted jaw plate with four heavy iron fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Horns may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
`v_mouth_open.png` me add: "with orange furnace fire glowing inside the mouth (inside the head shape only)".

**4. Card → `card.png` (1536×1024, body + head attach)**
```
Using the attached head and body designs exactly, show the whole Lohasur iron demon snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a heavy tapered iron tail with a spiked tip. Same iron plates, red-hot seams, horns and jaw plate, fierce face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 2. `tank_naag` — Tank Naag (siege tank serpent)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a heavy military siege-tank serpent. Body is thick olive-green riveted steel armour with heavy tank tracks (caterpillar treads) running along both the left and the right side of the body, yellow-black hazard stripes, small hatch lids on top. Head: a heavy armoured tank-turret head with a short thick cannon-style horn on the back, two glowing red targeting-light eyes in a dark visor slit, a steel bumper jaw with blunt teeth. Whole snake from directly above in an S-curve, head facing down. Heavy war-machine boss.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
A strip of dark steel tank tracks (caterpillar treads) runs down the left edge and another down the right edge of the band; between them, thick olive-green riveted armour plates with three small round hatch lids exactly on the centre line and short yellow-black hazard stripes.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the siege tank serpent. A heavy round olive-green armoured turret with big rivets and a hazard stripe, a short thick steel cannon-barrel horn pointing up from the back (top) edge, two small side armour flaps on the left and right edges. Face in the lower half: a dark visor slit with two glowing red targeting-light eyes, a closed heavy steel bumper jaw with blunt steel teeth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The cannon horn and flaps may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Tank Naag serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered armoured tail with an exhaust pipe tip. Same tank tracks, olive armour, hatches and red visor eyes, fierce face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 3. `hathi_yoddha` — Hathi Yoddha (royal war elephant)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a giant royal Indian war-elephant serpent in battle armour. Body covered in heavy polished steel plates trimmed with gold, a deep red velvet war blanket with gold tassels showing between plates, big round steel studs. Head: a massive steel-and-gold elephant war mask covering the forehead, two big round armoured elephant ears on the sides, two short thick gold-capped tusks at the lower sides, fierce amber eyes. Whole snake from directly above in an S-curve, head facing down. Heavy, royal, unstoppable.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Three heavy polished steel armour plates with gold trim stacked down the band, a deep red velvet war blanket with small gold tassels visible in the gaps between plates, one big round steel stud on the centre line of each plate. Grey elephant skin peeks out at the very edges.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the war elephant. Round grey elephant head with a heavy steel-and-gold war mask over the top half and forehead, a small ruby on the mask, two big round armoured ears with gold rims on the left and right edges, two short thick ivory tusks with gold caps at the lower left and lower right of the disc (short, not past the bottom). Face in the lower half: two fierce amber eyes under the mask edge, a closed mouth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO trunk, NO long snout sticking out, no neck, no body. Ears may stick out a little at the left and right edges; nothing goes below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Hathi Yoddha serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail with a gold tassel tip. Same steel-gold armour, red war blanket, war mask, ears and tusks, fierce face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 4. `zanjeer_raja` — Zanjeer Raja (chained prisoner beast)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a dangerous chained prisoner beast serpent. Body is dark gunmetal iron bands wrapped with thick heavy iron chains crossing over it, big iron padlocks hanging at intervals, glowing toxic-green energy leaking from the cracks. Head: a heavy riveted iron prison mask with bars over the mouth, two glowing toxic-green eyes behind it, a broken iron collar with chain links on the back. Whole snake from directly above in an S-curve, head facing down. Menacing escaped-boss feeling, cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Dark gunmetal iron bands with rivets, crossed by two thick heavy iron chains wrapping across the body in an X pattern, one big iron padlock exactly on the centre line where the chains cross, glowing toxic-green light leaking from thin cracks between the bands.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the chained beast. A round dark gunmetal head covered by a heavy riveted iron prison mask, a broken thick iron collar around the back (top) with two hanging chain links sticking out at the top edge. Face in the lower half: two glowing toxic-green eyes behind the mask's eye holes, and over the mouth a grille of thick iron bars with sharp fangs visible behind it.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Chain links may stick out a little at the top edge but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_chains.png` — "Remove only the two hanging chain links; keep the collar." (marne pe udenge)

**4. Card**
```
Using the attached head and body designs exactly, show the whole Zanjeer Raja serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail with a broken shackle tip. Same iron bands, crossing chains, padlocks, green glow and prison mask, menacing face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 5. `saand_yoddha` — Saand Yoddha (iron war bull)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a raging iron war-bull serpent. Body is dark brown bull hide covered with heavy dented iron armour plates, thick leather straps with brass buckles. Head: a massive iron bull helmet with two huge curved horns sweeping out to the left and right, a big brass ring through the nose, flaring nostrils, angry red eyes, steam puffs. Whole snake from directly above in an S-curve, head facing down. Raging heavy charger.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Dark brown bull hide under three heavy dented iron armour plates stacked down the band, a thick leather strap with a big brass buckle crossing between each pair of plates, big rivets along both sides.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the iron war bull. A round heavy iron bull helmet over dark brown hide, two big thick curved horns sweeping out from the left and right edges toward the top, a riveted ridge down the back (top). Face in the lower half: two angry glowing red eyes under heavy iron brows, wide flaring nostrils with a big brass ring through the nose near the bottom edge, a closed mouth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The horns may stick out at the left, right and top edges but never below the disc; the nose ring stays inside the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_ring.png` — "Remove only the brass nose ring; keep the nostrils." (khaane pe uchhlega)

**4. Card**
```
Using the attached head and body designs exactly, show the whole Saand Yoddha serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered tail with a tufted bull-tail tip. Same iron plates, leather straps, horns and nose ring, raging face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 6. `loha_magar` — Loha Magar (iron-plated crocodile)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a brutal armoured crocodile serpent. Body is dark swamp-green crocodile hide with rows of heavy riveted iron scute plates down the back, thick bony ridges, a few iron bolts. Head: a broad round armoured crocodile head (short, not long) with an iron plate across the top, heavy brow ridges, cold yellow eyes with slit pupils, a closed wide jaw with jagged teeth showing at the sides. Whole snake from directly above in an S-curve, head facing down. Brutal swamp predator, cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Dark swamp-green crocodile hide with two rows of heavy riveted iron scute plates running down either side of the centre line (four pairs per image height), thick bony ridges between them, a lighter olive belly colour at the very edges.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the armoured crocodile, made ROUND and compact. Dark swamp-green hide, a heavy riveted iron plate across the back (top) half, thick bony brow ridges, two small iron spikes on the left and right edges toward the top. Face in the lower half: two cold yellow eyes with black slit pupils, two small nostrils, a closed wide jaw line with jagged white teeth poking out at the lower sides.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long crocodile snout, no muzzle sticking out, no neck, no body. Spikes may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Loha Magar serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered ridged crocodile tail with an iron tip. Same hide, iron scutes and bony ridges, cold predator face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 7. `vajra_kachhua` — Vajra Kachhua (spiked bronze dragon-turtle)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: an ancient dragon-turtle serpent with a fortress-like bronze shell. Body is a chain of thick domed hexagon shell plates in aged bronze with turquoise patina, each with a heavy blunt spike in the centre, dark green scaly skin between. Head: a round heavy armoured turtle-dragon head with a bronze crown-shell on top, two short swept-back horns, wise but furious orange eyes, a heavy beak-like jaw kept short, small fangs. Whole snake from directly above in an S-curve, head facing down. Ancient tank-like guardian.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Three thick domed hexagonal shell plates stacked down the band, aged bronze with turquoise patina in the grooves, each with one heavy blunt bronze spike exactly on the centre line, dark green scaly skin visible at the edges and between plates.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the dragon-turtle. Round dark green scaly head with a domed bronze shell-crown with turquoise patina on the back (top) half, two short swept-back bronze horns on the left and right edges toward the top. Face in the lower half: two furious glowing orange eyes under heavy brows, a short hooked beak-like jaw kept inside the disc, two small fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or beak sticking out, no neck, no body. Horns may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Vajra Kachhua serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered scaly tail with a small bronze spike tip. Same bronze shell plates, patina and spikes, furious face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 8. `bhrung_titan` — Bhrung Titan (rhino-beetle titan) — TOP skin ₹299

**CONCEPT**
```
Concept art for the top premium skin in a top-down mobile snake .io game: a colossal rhino-beetle titan serpent. Body made of thick glossy armoured beetle shell segments in deep metallic emerald and bronze, heavy and layered like a fortress, with glowing electric-lime energy veins in the seams between segments. Head: a massive armoured beetle head with one huge curved rhino-beetle horn rising from the back toward the top, two short side mandibles, glowing lime compound eyes, heavy plated jaw. Whole snake from directly above in an S-curve, head facing down. Colossal unstoppable boss.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Three thick layered beetle shell segments stacked down the band in glossy metallic emerald with bronze rims, each segment with a raised ridge on the centre line, and glowing electric-lime energy veins in the seams between the segments.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the rhino-beetle titan. A round massive armoured head of glossy metallic emerald shell with bronze rims, one big curved rhino-beetle horn rising from the back and curving up past the top edge, two short curved mandibles on the left and right edges. Face in the lower half: two glowing electric-lime compound eyes, a heavy plated closed jaw with small bronze fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. The horn may stick out at the top edge and the mandibles a little at the sides, never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature, thick forged metal plates with big rivets and a few battle scratches. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Bhrung Titan serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered armoured tail with a short pointed shell tip. Same emerald-bronze shell segments, lime energy veins, big horn and mandibles, colossal fierce face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Chunky heavy armoured creature. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## Order
Pehle 8 CONCEPT images banao. Jo sabse bhaari aur "boss" lage, unke parts banao. Suggestion:
**Lohasur, Tank Naag, Hathi Yoddha, Bhrung Titan**.
