# Villain-vibe skins – anime/movie villains ka "feel", design apna (ChatGPT prompts)

**Zaroori:** Kurama, Chainsaw Man, Ryuk, Titans jaise characters ki copy (naam, shakal, signature cheez) bechna
copyright todna hai — Play Store app hata sakta hai aur notice aa sakta hai. Isliye har skin us villain ka
**vibe** leta hai (darr, power, theme), par design **original** hai aur signature cheezein jaan-boojh ke hatai hain.
Folklore jeev (nine-tailed fox, oni, vetaal) kisi ke nahi hain — wo free hain.

Prompts me kabhi bhi anime/character ka naam mat likhna (ChatGPT copy bana dega ya mana kar dega).

Sab `godot-snake/docs/SKIN_STANDARD.md` follow karte hain: round head (no snout), head **neeche (facing DOWN)**,
light beech se, bahar koi shadow/glow nahi. Cartoon khatarnak — blood/gore nahi.

## Workflow
1. Har skin: naya ChatGPT chat → **CONCEPT** → pasand aaye tabhi aage.
2. Usi chat me concept attach karke: **1 body → 2 head master → 3 variants (EDIT) → 4 card**.
3. PNG, transparent. White/checker aaye to: `Same image, real transparent background (alpha), nothing else changed.`
4. Save: `art/skins/<skin_id>/source/` (card: `art/skins/<skin_id>/card.png`). Phir mujhe bolo "<skin_id> ready".

## Step 3 – Head variants (sab skins): `head_master.png` upload → EDIT mode
Har edit ke end me: **"Keep everything else exactly identical: same size, position, pose, colours, horns, decorations and background. Do not redraw the head."**

| Save as | Edit prompt |
|---|---|
| `v_no_face.png` | Remove the eyes and the mouth completely; fill those areas with the same surface around them. |
| `v_no_pupils.png` | Remove only the pupils; the eyes keep their colour/glow but have no pupils. |
| `v_eyes_closed.png` | Change only the eyes: closed, as curved lines. |
| `v_eyes_happy.png` | Change only the eyes: closed in happy upward arcs (^ ^), an evil cocky grin feeling. |
| `v_eyes_angry.png` | Change only the eyes: narrowed and furious, with thick angry brows slanting down toward the middle. |
| `v_eyes_wide.png` | Change only the eyes: wide open in shock, round eyes with tiny pupils. |
| `v_eyes_x.png` | Change only the eyes: replace them with cartoon X marks (knocked out). |
| `v_mouth_open.png` | Change only the mouth at the bottom: wide open roar showing the fangs and the inside of the mouth. Do NOT move or resize the eyes, horns or head. |

---

| # | skin_id | Naam | Vibe kahan se | Kya alag rakha (copy na lage) | Material | ₹ |
|---|---|---|---|---|---|---|
| 1 | `nau_poonch` | Nau-Poonch | nine-tailed fox demon | orange nahi — safed-jamuni spirit fox, neeli lomdi-aag, mandala mark | neon | 299 |
| 2 | `mahakaay_daitya` | Mahakaay Daitya | colossal giants | khuli maaspeshiyan nahi — neela-patthar skin, sone ke kade, war paint | standard | 149 |
| 3 | `aara_pishach` | Aara Pishach | saw/blade devil | maathe pe chainsaw nahi — side me gol aara-blades (kaan jaise), grinder jabda | metal | 149 |
| 4 | `yamdoot_lekhak` | Yamdoot Lekhak | death god with a death book | seb/notebook nahi — Yamlok ka bahi-khata, kauwe ke pankh, teesri aankh | neon | 149 |
| 5 | `oni_shogun` | Oni Shogun | anime demon general | folklore oni + samurai armour, laal-kaala | metal | 149 |
| 6 | `vetaal` | Vetaal | desi horror villain | Vikram-Betal ka bhoot, neela-safed, ulta latakta feel | neon | 79 |
| 7 | `chhaya_asur` | Chhaya Asur | shadow demon (many eyes) | jeeta-jaagta andhera, body pe kai peeli aankhein | neon | 79 |
| 8 | `kaiju_gajraj` | Kaiju Gajraj | city-crushing kaiju movie monster | magma-orange gills, haathi-jaise daant, chattan ki peeth | lava | 149 |

---

## 1. `nau_poonch` — Nau-Poonch (nine-tailed spirit fox) — TOP ₹299

**CONCEPT**
```
Concept art for the top premium skin in a top-down mobile snake .io game: an ancient nine-tailed spirit fox demon turned into a serpent. White fur with deep violet tips, glowing sapphire-blue foxfire flames licking along both sides of the body, a glowing violet mandala marking on the back. Head: a white fox head with tall violet-tipped ears, a glowing blue mandala mark on the forehead, sly narrow golden eyes, a sharp-fanged smirk. The tail end splits into nine flowing blue-flame fox tails. Whole snake from directly above in an S-curve, head facing down. Mystic, dangerous, elegant cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Soft white fox fur with deep violet fur tips along both edges, three glowing violet mandala markings exactly on the centre line, and stylised sapphire-blue foxfire flame shapes painted on the fur along both sides (inside the band).
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the nine-tailed spirit fox. Round white fur head, two tall pointed fox ears with deep violet tips on the left and right edges toward the top, a glowing sapphire-blue mandala mark in the centre of the back (top). Face in the lower half: two sly narrow golden eyes with dark slit pupils and violet eye markings, a small black nose, a closed smirk with two sharp fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long fox snout or muzzle sticking out, no neck, no body. Ears may stick out at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card → `card.png` (1536×1024, body + head attach)**
```
Using the attached head and body designs exactly, show the whole Nau-Poonch serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, the tail end splitting into nine flowing blue-flame fox tails. Same white-violet fur, mandala marks and blue foxfire, sly smirk.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 2. `mahakaay_daitya` — Mahakaay Daitya (colossal giant)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a colossal ancient giant turned into a serpent, huge and unstoppable. Thick cracked slate-blue stone-like skin, heavy gold arm-rings (kada) clamped around the body, white tribal war-paint stripes, glowing amber light in the deep cracks. Head: a huge round giant face with a heavy brow, wild dark hair tied in a top knot at the back, white war-paint, glowing amber eyes, an enormous wide closed grin with big square teeth. Whole snake from directly above in an S-curve, head facing down. Massive and creepy-powerful, cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Thick cracked slate-blue giant skin with glowing amber light in the deep cracks, two heavy polished gold arm-rings (kada) clamped across the body, and bold white war-paint chevrons on the centre line between the rings.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the colossal giant. Round slate-blue cracked-skin head, wild dark hair tied in a big top knot with a gold ring at the back (top), small pointed ears on the left and right edges. Face in the lower half: a heavy brow, two glowing amber eyes with small dark pupils, white war-paint lines on the cheeks, an enormous wide closed grin full of big square teeth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. The top knot and ears may stick out a little at the top and side edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Mahakaay Daitya serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered cracked-stone tail with a gold ring near the tip. Same slate-blue skin, amber cracks, gold kadas and war paint, huge grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 3. `aara_pishach` — Aara Pishach (saw-blade devil)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a wild saw-blade devil serpent made of industrial machinery. Body is scratched safety-yellow and black steel armour with a row of round spinning circular saw blades sticking up along the spine, exposed gears and bolts at the sides. Head: a heavy steel devil head with two big round circular saw blades mounted on the left and right sides like ears, a jagged grinder jaw full of metal teeth, crazy glowing red eyes, small devil horns. Whole snake from directly above in an S-curve, head facing down. Unhinged, dangerous cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Scratched safety-yellow steel armour plates with black hazard edges, three round silver circular saw blades seen from above lying exactly on the centre line, small gears and bolts along both sides.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the saw-blade devil. Round scratched safety-yellow steel head with black hazard edges, two round silver circular saw blades mounted on the left and right sides like ears, two short black devil horns on the top (back) edge. Face in the lower half: two crazy glowing red eyes with tiny pupils, a closed jagged grinder jaw with rows of metal teeth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. Saw blades and horns may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Aara Pishach serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered steel tail with a small saw-blade tip. Same yellow-black steel, saw blades and red eyes, crazy grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 4. `yamdoot_lekhak` — Yamdoot Lekhak (death scribe)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a sinister death-scribe spirit serpent who writes everyone's fate. Body wrapped in tattered black robes with glowing crimson ancient script-like symbols (not readable letters), a thick old red ledger book with brass corners chained to the back, black crow feathers along the sides. Head: a pale bone-white mask face under a black hood, a glowing crimson third eye on the forehead, two hollow eyes with red pinpoint pupils, a long thin evil grin with sharp teeth, a quill pen tucked in the hood. Whole snake from directly above in an S-curve, head facing down. Creepy, calm, deadly cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Tattered black robe cloth wrapped around the body, glowing crimson abstract rune-like symbols (no real letters) in a column down the centre line, black crow feathers tucked along both sides, one thin brass chain crossing the body.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the death scribe. A round pale bone-white mask face inside a black hood that covers the back (top) half, a quill pen tucked into the hood at the top edge, two black crow feathers on the left and right edges. Face in the lower half: a glowing crimson third eye on the forehead, two hollow dark eyes with red pinpoint pupils, a long thin closed evil grin.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. The quill and feathers may stick out a little at the top and side edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
Extra: `v_no_quill.png` — "Remove only the quill pen; keep the hood." (khaane pe uchhlegi)

**4. Card**
```
Using the attached head and body designs exactly, show the whole Yamdoot Lekhak serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, with the red brass-cornered ledger book chained to the middle of the back, ending in a tapered tail of ragged black cloth. Same robes, crimson runes and crow feathers, evil grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 5. `oni_shogun` — Oni Shogun (demon general)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a demon general serpent from folklore wearing heavy lacquered samurai armour. Body in overlapping glossy black-and-crimson lacquered armour plates laced with gold cords, small gold crest discs. Head: a red oni demon face with two big curved ivory horns, a wild white mane at the back, a gold-trimmed samurai helmet rim, furious yellow eyes, a closed snarl with two big tusks pointing up from the lower jaw. Whole snake from directly above in an S-curve, head facing down. Fearsome warlord cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Four overlapping glossy lacquered armour plates stacked down the band, alternating black and deep crimson, laced together with gold cords, one small round gold crest disc exactly on the centre line of each crimson plate.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the oni demon general. Round crimson-red demon head with a gold-trimmed black lacquered helmet rim across the back (top), a wild white mane flowing out at the top edge, two big curved ivory horns on the left and right edges toward the top. Face in the lower half: heavy black brows, two furious yellow eyes with dark pupils, a closed snarl with two big ivory tusks pointing up from the lower jaw.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. Horns and mane may stick out at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Oni Shogun serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tapered armoured tail with a gold tassel. Same black-crimson lacquer armour, gold cords, horns and tusks, furious face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 6. `vetaal` — Vetaal (desi ghost king)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: an Indian folklore ghost king who haunts an old banyan tree, turned into a serpent. Body is pale ghostly blue-white skin wrapped with dark banyan roots and vines, faint cyan spirit glow in the gaps, small dry leaves. Head: a pale blue ghost face with long wild white hair flowing back, hollow glowing cyan eyes, a wide mischievous laughing grin with small fangs, tiny banyan roots around it like a crown. Whole snake from directly above in an S-curve, head facing down. Spooky-funny desi horror cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Pale ghostly blue-white skin, wrapped by three thick dark-brown banyan roots crossing the body diagonally, soft cyan spirit glow in the gaps between roots, a few small dry green-brown leaves on the roots.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the ghost king. Round pale ghostly blue head, long wild white hair flowing back over the top half and out at the top edge, a few thin banyan roots curling around it like a crown. Face in the lower half: two hollow glowing cyan eyes with tiny pupils, dark eye rings, a wide closed mischievous grin with small fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. Hair and roots may stick out a little at the top and side edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Vetaal serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tail that fades into wispy ghost mist. Same pale skin, banyan roots and cyan glow, mischievous grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 7. `chhaya_asur` — Chhaya Asur (many-eyed shadow)

**CONCEPT**
```
Concept art for a skin in a top-down mobile snake .io game: a living shadow demon serpent made of pure darkness. Body is thick inky black-purple shadow with a smooth glossy surface, many glowing yellow eyes of different sizes opening along the body, some half-closed. Head: a round shadow head with two big glowing yellow eyes and three smaller eyes above them, a wide jagged white grin, wisps of shadow curling back like horns. Whole snake from directly above in an S-curve, head facing down. Creepy but cartoon, not horror.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Thick glossy inky black-purple shadow body, with five glowing yellow cartoon eyes of different sizes spread down the band (two big ones on the centre line, three small ones nearer the sides, one of them half-closed), faint violet swirl lines in the shadow.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the shadow demon. Round glossy inky black-purple shadow head, two curling shadow wisps like horns on the left and right edges toward the top, three small glowing yellow eyes in a row on the back (top) half. Face in the lower half: two big glowing yellow eyes with dark slit pupils, a wide closed jagged white grin.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. Shadow wisps may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**4. Card**
```
Using the attached head and body designs exactly, show the whole Chhaya Asur serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a tail that thins into curling shadow wisps. Same shadow body and many yellow eyes, jagged grin.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## 8. `kaiju_gajraj` — Kaiju Gajraj (city-crushing monster)

**CONCEPT**
```
Concept art for a premium skin in a top-down mobile snake .io game: a giant city-crushing kaiju monster serpent. Body is thick charcoal-grey rocky hide with big jagged rock-plate ridges down the back, glowing magma-orange gill slits along both sides. Head: a heavy round kaiju head with thick rock brows, two short elephant-like ivory tusks at the lower sides, small rock horns at the back, furious orange eyes, a closed jaw with big blunt teeth and orange glow at the corners. Whole snake from directly above in an S-curve, head facing down. Giant destructive movie-monster feeling, cartoon.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**1. Body → `body.png` (1024×1536)**
```
Using the attached concept's design: top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Thick charcoal-grey rocky kaiju hide, three big jagged rock-plate ridges exactly on the centre line, and a row of glowing magma-orange gill slits along both the left and the right side.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line; the band gets gradually darker toward the left AND right edges by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**2. Head master → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of the kaiju. Round heavy charcoal-grey rocky head, a cluster of small jagged rock horns on the back (top) edge, glowing magma-orange gill slits on the left and right sides. Face in the lower half: thick rock brows over two furious glowing orange eyes, a closed jaw with big blunt teeth, two short ivory tusks at the lower left and lower right inside the disc.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO snout or muzzle sticking out, no neck, no body. Horns may stick out a little at the top edge but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Bold readable shapes, few large details. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```
`v_mouth_open.png` me add: "with a glowing orange magma roar inside the mouth (inside the head shape only)".

**4. Card**
```
Using the attached head and body designs exactly, show the whole Kaiju Gajraj serpent from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a heavy tapered rocky tail with a spiked tip. Same rocky hide, ridges, magma gills and tusks, furious face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## Order
Pehle 8 CONCEPT banao. Suggestion: **Nau-Poonch, Aara Pishach, Yamdoot Lekhak, Mahakaay Daitya** — ye anime fans ko
turant "wahi wala vibe" denge, par copy nahi hain.
