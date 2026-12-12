# Roadmap assets: mythic skins (recipe v2), effect sprites, Wild Garden biome

Goes with `godot-snake/docs/ROADMAP.md`. Every prompt block is complete: copy one block at a time.

| Part | What | Phase | Status |
|---|---|---|---|
| S | Why top skins sell, and recipe v2 | — | Read first |
| A | Void Breaker, Thunder Ronin (full sets, recipe v2) | 1 | Ready to make (segment mode and fringe are built) |
| B | 6 more mythic skins (concepts, recipe v2) | 4 | Make concepts, show me, then segment/head prompts |
| T | Blank template for any new skin | — | Reusable |
| C | Effect sprites (8 small images) | 1 | Ready to make |
| D | Wild Garden: floor, insect food, Food Truck, props, border | 5 | Ready to make |
| E | Shop: mythic card frame | 3 | Ready to make |

---

## S. Why the top skins sell, and what changes in our recipe

### S1. What the reference skins do (zoomed in)

| # | What they do | Seen in | Why it works on players |
|---|---|---|---|
| 1 | **Detail at two distances.** From far: one bold colour pair (purple + lime, blue + gold, red + yellow). Up close: dozens of small scales, rivets, gems, each with its own shine | Blue-gold dragon, purple-lime spiked skin, mech skin | Reads instantly in a crowd, and rewards zooming in. Looks "expensive" |
| 2 | **Many short segments that repeat like beads on a necklace.** A body is 30–100 small units, not 3 big rolls | Every reference | The rhythm makes bending look alive or mechanical. Each segment overlaps the next like scales or armour plates |
| 3 | **Broken silhouette.** Spikes, legs, thorns or fins stick out of the sides | Centipede, purple spiked skin, gold-spike blue skin | A smooth tube looks like a toy; a spiked edge looks dangerous and rare |
| 4 | **Dark base + one hot accent + glowing parts inside the body.** Gems, cores, veins and lights glow, the rest stays darker | Mech skin (blue lights), purple skin (glowing sparks) | Pops on the brown ground and on dark maps |
| 5 | **A clear fantasy.** Dragon, mech, centipede, toxic beast, royal cobra | All | Players buy an identity and a power fantasy, not a colour |
| 6 | **Status others can see.** Big bodies, glow, a light trail when boosting, a flag or sticker on the back | Purple boost trail, flags, frog card | Paying shows. Other players notice it, and that sells the next skin |
| 7 | **Cheap funny skins sit next to the epic ones** | Tomato | Funny skins are coin skins; epic ones are what people pay money for |

### S2. Why ours look weaker

1. **Our prompts say "few large details".** That gives 3 big smooth rolls per strip, the opposite of point 1–2.
2. **Smooth tube edges.** The standard asks the band to fill its full height, so nothing can stick out of the sides.
3. **Asking an image model for a long seamless strip** gives soft, repeated, slightly blurry detail and visible seams.
4. **Pastel, softly lit funny faces** on most skins. Fine for coin skins, wrong for paid ones.
5. **AI-drawn cards** don't match the in-game skin exactly.

### S3. Recipe v2

1. **Draw ONE segment, not a strip.** The image model draws a single armour plate / scale ring at high detail. The build
   tool stacks it 10–20 times per strip with overlap: each plate's rounded top (tail-side) edge lies over the plate
   behind it, like real scales, and its lower 45% is hidden. Details belong in the upper half.
   Seamless by construction, crisp, and the rhythm comes free.
2. **Optional accent segment** (a gem, a band of colour, a glowing core) repeated every 3rd or 4th plate: pattern
   `AAAB`. This gives the "yellow band every few segments" look of the blue-gold dragon.
3. **Side fringe allowed.** Spikes, legs and fins may reach outside the body edge, into a transparent zone. Collision
   stays the same size; only the picture is wider.
4. **Detail density.** Every prompt asks for many small crisp details, each with its own highlight, on a dark base
   with one complementary accent and glowing parts inside the shape.
5. **Heads stay round and short** (no snout, our rule), but get a strong silhouette: horns, crest, mandibles,
   helmet ridges, all short.
6. **Cards are rendered by the game**, from the real skin with its effect on. No AI card.

### S4. Engine and tool changes (approved 2026-12-07)

| Change | Status |
|---|---|
| Segment mode: `segment.png` (+ optional `segment_b.png`) stacked into `body.png`, `skin.yaml: segment: {pattern: AAAB, overlap: 0.45}` | **Built** (`tools/skin_build.py`) |
| Fringe: spikes past the body edge; measured by the build tool, written to `skin.json`, drawn by `worm_render.cpp`, lighting kept on the body | **Built** |
| Card rendered from the game (S-curve, effect on) | Phase 1 |
| `glow_trail` effect module (the purple boost trail in your reference) | Phase 1 |

All four are generic: no skin gets its own code.

### S5. The style line (inside every prompt below)

```
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

### S6. How to run it

One ChatGPT chat per skin: **Concept** (make 2–3, pick one) → **Segment** → **Accent segment** (if any) → **Head**
→ face edits (list at the end of `PROMPTS_10_new_skins.md`) → extras. Attach the concept to every later step.
Save in `art/skins/<skin_id>/source/`. If a segment comes out blurry, ask: `Same image at higher detail: sharper
scales and rivets, crisper highlights, nothing else changed.`

The concept may show bolts and flames so we agree on the effect. Segment and head must not: the game draws effects.

---

## A1. `void_breaker` — Void Breaker (mythic)

Red-black anti-energy feeling, our own character: no grimoire, no clover, no human face.
Pattern `AAAB`: A = black armour plate with crimson rifts, B = plate with a glowing crimson core gem.
Material: lava (crimson emission). Effects: `arc_bolts` black-core crimson, `ember_trail` ash, `glow_trail` crimson.

**Concept**
```
Concept art for a premium legendary skin in a top-down snake .io game: Void Breaker, a demon-armoured serpent of anti-energy. The body is a long chain of many short overlapping jet-black armour plates, like dragon scales or samurai armour, about 40 plates from head to tail. Every plate is covered in tiny engraved ridges and rivets and has jagged glowing crimson rift cracks; short curved black thorns stick out of both sides of every plate; every fourth plate carries a round glowing crimson core gem in a black claw setting. Head: a round black demon helmet, two short swept-back horns, a short crest of torn black feathers at the back, glowing crimson eyes under sharp brows, a grin of white fangs. Around it, black-core crimson lightning, drifting ash and a crimson light trail behind the tail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms. Mood: dark anime power-up, intimidating, expensive.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**Segment A → `segment.png` (1024×1024)**
```
Using the attached concept's design: ONE single armour plate of the snake's body, seen from directly above, centred. The plate is a wide curved shield shape: its main body is 62% of the image width and 55% of the image height; its TOP edge is rounded like a scale (it shows on top of the plate behind it); the BOTTOM 45% of the plate will be hidden under the next plate, so keep that lower part plain and put the most striking details in the upper half. Jet-black armour covered in tiny engraved ridges and rivets, one raised spine ridge down the vertical centre, two jagged bright crimson rift cracks glowing from inside (bright red-orange centre, deep red edges). Two short curved black thorns stick out sideways from the left and right edges of the plate, reaching out to about 88% of the image width in total. Everything around the plate is fully transparent.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**Segment B → `segment_b.png`** (edit of segment A)
```
Same plate, same size, shape, position, outline, thorns and lighting. Only change: put one round glowing crimson core gem in a black three-claw setting in the UPPER half of the plate, centred left-to-right, about 30% of the plate's width, bright red-white in its middle. Keep everything else identical. Transparent background.
```
**Head → `head_master.png` (1024×1024)**
```
Using the attached concept's design: head of Void Breaker. A round jet-black demon helmet covered in fine engraved ridges and rivets, one jagged glowing crimson crack across the top, two short swept-back black horns on the left and right edges toward the top, a short crest of torn black feathers at the very top (the back of the head). Face in the lower half: two glowing crimson eyes with sharp angled black brows, a wide grin of white fangs.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout, muzzle or beak, no neck, no body. Horns and feathers may stick out a little at the left, right and top edges but never below the disc. Both eyes open, pupils looking straight down (forward). Mouth closed in a grin.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**Extra → `v_no_feathers.png`** (edit of the head)
```
Remove only the crest of black feathers at the top of the head; fill the area with the same black armour, or make it transparent where it was outside the head. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the head.
```

---

## A2. `thunder_ronin` — Thunder Ronin (mythic)

Golden thunder swordsman feeling, our own character: a samurai-armoured serpent, no human face or outfit pattern.
Pattern `AAAB`: A = black lacquer plate with gold trim and blade fins, B = plate with a gold lightning crest.
Material: metal + neon (gold). Effects: `arc_bolts` gold, `ember_trail` embers, `glow_trail` gold.
v2 (2026-12-07): the first concept came out as big smooth tubes with no fins and a long helmet; these prompts fix that.

**1. Concept** (make 2–3, keep the best)
```
Concept art for a premium legendary skin in a top-down snake .io game: Thunder Ronin, a lightning-fast samurai serpent. NOT a smooth tube: the body is a long chain of about 40 SHORT overlapping armour plates from head to tail, each plate only about half as long as the body is wide, like the overlapping lames of real samurai armour or the scales of a dragon. Every plate is glossy black lacquer with deep reflections, a thin brushed-gold trim along its rounded edge, a row of 5 tiny gold rivets, a small engraved gold cherry-blossom mark, and one thin glowing molten-gold seam with a small zig-zag like trapped lightning. Two short curved golden blade-shaped fins, like little katana blades, stick out of the left and right side of EVERY plate, so the whole body edge looks sharp and serrated. Braided gold cords lace the plates together down the centre. Every fourth plate carries a bold polished gold lightning-bolt crest. The body tapers to a thin tail ending in a small gold blade.
Head: ONE ROUND compact black lacquered samurai helmet (kabuto), as wide as it is long and only a little wider than the body, with a SHORT golden crescent crest lying flat on top, gold-edged side flaps (fukigaeshi) with a small gold cherry-blossom mark, a narrow gold face guard that stays inside the round head outline, and two fierce focused glowing golden eyes under sharp brows. No long snout, the face guard does not stick out.
Around the snake, golden zig-zag lightning, flying embers and a gold light trail behind the tail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms. Mood: anime thunder swordsman, sharp, fast, elegant, expensive.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

**2. Segment A → `segment.png` (1024×1024)** (same chat, concept attached)
```
Using the attached concept's design: ONE single armour plate of the snake's body, seen from directly above, centred, alone on a transparent background. The plate is a wide curved samurai armour lame: its solid part is 62% of the image width and 55% of the image height. Its TOP edge is rounded like a scale and trimmed with a thin band of brushed gold (this edge shows on top of the plate behind it). The BOTTOM 45% of the plate will be hidden under the next plate, so keep that lower part plain black lacquer and put every striking detail in the UPPER half.
Upper half details: glossy black lacquer with deep soft reflections, a row of 5 tiny round gold rivets just below the gold trim, a small engraved gold cherry-blossom mark at the centre, one thin glowing molten-gold seam with a small zig-zag running across, and two braided gold cords crossing the vertical centre line.
Two short curved golden blade-shaped fins, like small katana blades pointing slightly toward the top, stick out sideways from the left and right edges of the plate, reaching out to about 88% of the image width in total. Both sides are mirror images.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

**3. Segment B → `segment_b.png`** (edit of segment A)
```
Same plate, same size, shape, position, outline, fins and lighting. Only change: replace the cherry-blossom mark and the cords with one bold polished gold lightning-bolt crest lying flat across the UPPER half of the plate, about 45% of the plate's width, its middle glowing pale gold. Keep everything else identical. Transparent background.
```

**4. Head → `head_master.png` (1024×1024)** (same chat, concept attached)
```
Using the attached concept's design: head of Thunder Ronin. ONE ROUND compact glossy black lacquered samurai helmet with fine brushed-gold trim and a ring of tiny gold rivets. A SHORT golden crescent crest lies flat on top of the helmet near the top edge. Small gold-edged side flaps on the left and right, each with a small gold cherry-blossom mark. Face in the lower half: a narrow gold face guard across the cheeks that stays INSIDE the round outline, two fierce focused glowing golden eyes with sharp black brows, a small calm closed mouth.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout, muzzle or chin guard sticking out below the disc, no neck, no body. The crest and side flaps may stick out a little at the left, right and top edges but never below the disc. Both eyes open, pupils looking straight down (forward). Mouth closed.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

**5. Extra → `v_no_crest.png`** (edit of the head)
```
Remove only the golden crescent crest on top of the helmet; fill the area with the same black lacquer, or make it transparent where it was outside the head. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the head.
```

**6. Face edits:** the 8 prompts at the end of `PROMPTS_10_new_skins.md` (v_no_face, v_no_pupils, v_eyes_closed,
v_eyes_happy, v_eyes_angry, v_eyes_wide, v_eyes_x, v_mouth_open), each made from the original head.

---

## B. Six more mythic skins: concepts (recipe v2)

Make 2–3 versions of each, show me, then I write the segment and head prompts for the ones you keep.

**B1. `storm_fang` — Storm Fang** (deep blue + gold, like the blue-gold dragon reference, but ours)
```
Concept art for a premium legendary skin in a top-down snake .io game: Storm Fang, a storm dragon serpent. The body is a long chain of many short overlapping deep-blue dragon scale plates, about 40 from head to tail; every plate is made of dozens of tiny glossy blue scales with gold rims, with branching bright cyan lightning veins glowing between them; short golden spikes stick out of both sides of every plate; every fourth plate has a glowing cyan orb set in gold. Head: a round armoured dragon head with two short swept-back gold horns, a short spiky mane at the back, sharp electric-cyan eyes and two small fangs. Around it, cyan electric arcs jumping between plates, sparks and a cyan light trail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**B2. `magma_wyrm` — Magma Wyrm** (black + orange, centipede-like legs)
```
Concept art for a premium legendary skin in a top-down snake .io game: Magma Wyrm, a volcano centipede-serpent. The body is a long chain of many short overlapping rough obsidian plates, about 45 from head to tail, each with fine cracks and a glowing orange-yellow lava seam at its rim; a pair of short sharp obsidian legs sticks out of both sides of every plate like a centipede; every fourth plate has a bubbling lava pool in its centre. Head: a round obsidian head with two short curved mandibles, lava glowing through cracks on the brow, fierce yellow-white eyes. Around it, rising embers, falling lava drops and an orange light trail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**B3. `foxfire_spirit` — Foxfire Spirit** (white + violet)
```
Concept art for a premium legendary skin in a top-down snake .io game: Foxfire Spirit, a mystical fox spirit serpent. The body is a long chain of many short overlapping plates of layered white fur tufts, about 40 from head to tail, each tuft tipped in violet, with flowing violet flame markings and tiny gold bead chains; soft pointed fur tufts stick out of both sides of every plate; every fourth plate carries a small gold bell on a red cord with a glowing violet charm. Head: a round fluffy white fox head with two short pointed violet-tipped ears, red-and-gold spirit markings on the forehead, calm amethyst eyes, a sly small smile. Around it, violet-blue foxfire wisps orbit and a violet light trail follows, showing the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**B4. `venom_surge` — Venom Surge** (purple + lime, like the spiked purple reference, but ours)
```
Concept art for a premium legendary skin in a top-down snake .io game: Venom Surge, a toxic spiked serpent. The body is a long chain of many short overlapping dark purple armour plates, about 40 from head to tail, with fine ridges and glossy highlights; rows of small white-tipped purple spikes stick out of both sides of every plate; every third plate is a cluster of glossy lime-green toxic egg sacs that glow softly from inside. Head: a round dark purple head with a short jagged crest, big glossy lime-green eyes with slit pupils, two small dripping fangs. Around it, green electric crackle, rising toxic bubbles and a purple-white light trail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**B5. `astral_dragon` — Astral Dragon** (navy + silver, cosmic)
```
Concept art for a premium legendary skin in a top-down snake .io game: Astral Dragon, a cosmic serpent. The body is a long chain of many short overlapping crystal plates, about 40 from head to tail; each plate is a window into deep space (dark navy and purple with tiny stars and soft nebula colour inside) framed by thin polished silver scale lines and tiny silver rivets; short crystal fins stick out of both sides of every plate; every fourth plate holds a small glowing planet-like orb with a silver ring. Head: a round dark cosmic dragon head with two short crystal horns, a glowing crescent moon on the forehead, wise glowing white-blue eyes. Around it, orbiting stars and a comet-like light trail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
**B6. `mecha_cobra` — Mecha Cobra** (gunmetal + cyan lights, replaces Frost Phantom; like the mech reference, but ours)
```
Concept art for a premium legendary skin in a top-down snake .io game: Mecha Cobra, a battle robot serpent. The body is a long chain of many short overlapping gunmetal mechanical plates, about 45 from head to tail, each with fine panel lines, hex bolts, small vents and a row of glowing cyan light cells; short chrome piston-fins stick out of both sides of every plate; every fourth plate has a glowing cyan reactor core behind a round glass window. Head: a round armoured robot cobra head with a short hood flaring at the sides, a glowing cyan visor with two bright eye lights, small chrome fangs. Around it, cyan electric sparks, small exhaust puffs and a cyan light trail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

---

## T. Template for any new skin

Fill the `<...>` parts. Keep the style line unchanged.

**Concept**
```
Concept art for a premium legendary skin in a top-down snake .io game: <Name>, <one-line fantasy, e.g. a royal cobra made of jade>. The body is a long chain of many short overlapping <material> plates, about 40 from head to tail; every plate has <3 small details: scales / rivets / engravings / gems>, in <base colour> with <accent colour>; <short spikes / legs / fins / tufts> stick out of both sides of every plate; every fourth plate has <accent feature, e.g. a glowing gem>. Head: a round <head design> with <2 short silhouette features: horns / crest / mandibles / ears>, <eye style>, <mouth style>. Around it, <effect, e.g. green lightning> and a <colour> light trail show the effect it makes while sprinting. Seen from directly above in an S-curve on a dark brown ground, round head facing down, no legs or arms. Mood: <mood>.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```
For the segment, head and extra prompts, copy A1's and change only the description sentences.

**Colour pairs that pop on brown and dark maps:** purple + lime, deep blue + gold, black + crimson, black + gold,
navy + silver, gunmetal + cyan, emerald + pink, white + violet. Avoid brown, olive and mid-grey as the base.

---

## C. Effect sprites

Lightning bolts, glow and flame noise are drawn by code, so only these small sprites are needed. They are drawn
**additively**, so pure black means invisible: ask for a **pure black background, not transparent**.
Make each at 1024×1024; I shrink them into one atlas. Save in `art/fx/source/`.

**C1. `fx_ember.png`**
```
One single glowing ember spark, centred, on a pure black background. A small bright white-yellow core fading to orange and then to deep red at its soft edges, slightly teardrop-shaped pointing up. It fills about half the image. Clean game VFX sprite, soft and smooth, no other particles, no noise, no text, no watermark.
```
**C2. `fx_ash.png`**
```
One single flake of burning ash, centred, on a pure black background: an irregular torn flake, dark grey in the middle with a thin glowing crimson-orange edge. It fills about half the image. Clean game VFX sprite, no other particles, no text, no watermark.
```
**C3. `fx_spark.png`**
```
One single four-pointed sharp star spark, centred, on a pure black background. Pure white hot centre, the four thin points fade out softly. It fills about two thirds of the image. Clean game VFX sprite, no other particles, no text, no watermark.
```
**C4. `fx_wisp_sheet.png`** (4 frames)
```
A sprite sheet of 4 frames side by side in one row, each frame square, on a pure black background: a small soft flame wisp (a foxfire spirit flame) in white, shading to light violet and then deep blue-violet at its edges, flickering upward. The 4 frames show one smooth flicker loop; the flame stays centred in each frame at the same size. Clean game VFX sprite, no text, no watermark, no lines between frames.
```
**C5. `fx_ice_shard.png`**
```
One single sharp ice shard, centred and pointing up, on a pure black background. Glass-clear pale blue crystal with a bright white edge highlight and a faint cyan inner glow. It fills about two thirds of the image height. Clean game VFX sprite, no text, no watermark.
```
**C6. `fx_bubble.png`**
```
One single toxic bubble, centred, on a pure black background: a thin bright acid-green ring with a soft green inner glow and one small white highlight at the upper left. Clean game VFX sprite, no text, no watermark.
```
**C7. `fx_star.png`**
```
One single tiny glowing star, centred, on a pure black background: a white core with soft cyan-violet glow and six faint thin rays. It fills about one third of the image. Clean game VFX sprite, no text, no watermark.
```
**C8. `fx_burst_sheet.png`** (6 frames, boost start)
```
A sprite sheet of 6 frames side by side in one row, each frame square, on a pure black background: a white energy burst seen from directly above. Frame 1 a bright white flash point, frames 2-4 a growing ring of light with short streaks shooting outward, frames 5-6 the ring thin and fading. Pure white and greys only (the game colours it). Centred in every frame. Clean game VFX sprite, no text, no watermark, no lines between frames.
```

---

## D. Wild Garden biome

Save everything in `art/biomes/wild_garden/source/`.

### D1. Floor (three matching images, same chat, in this order)

**Floor → `wild_garden_floor.png` (2048×2048)**
```
Seamless repeating game ground texture: a lush garden floor seen from very close above, as an insect would see it: short soft grass in patches, dark rich soil between them, small clover leaves, fallen petals in a few soft colours, tiny pebbles and a few moss patches. Straight top-down view, no perspective, no horizon. One continuous natural ground: NO square tiles, NO grid, NO repeated stamps, no border or frame. Shapes are organic, different sizes and spread unevenly, and they run across the image edges. The left edge continues perfectly into the right edge, and the top edge into the bottom edge.
It is a background for a snake game: medium-dark brightness, soft contrast and slightly muted colours, so bright worms and food stand out on top. Even lighting everywhere, no spotlight, no dark corners, no long shadows. Nothing that looks like food, insects, coins, walls or characters.
Polished semi-realistic hand-painted mobile game art, crisp detail. No text, no watermark.
```
**Height → `wild_garden_height.png`** (edit of the floor)
```
Turn this exact image into a greyscale height map. White = highest, black = lowest: grass tufts and pebbles high, soil low. Keep every shape in exactly the same position and size, and keep the edges seamless. No colour, no lighting, no shadows.
```
**Mask → `wild_garden_mask.png`** (edit of the floor)
```
Turn this exact image into a pure black and white mask: the grass and clover pure white, everything else pure black. Keep every shape in exactly the same position and size, and keep the edges seamless. No grey, no shading.
```

### D2. Insect food (one image each, 1024×1024)

Shared ending for every food prompt (already included in each block): top-down, facing down, round chunky readable
shapes, no shadow. The game moves them (walk wiggle, hop, flutter), so legs stay short and tucked.

| File | Food | Behaviour in game | Value |
|---|---|---|---|
| `food_berry_red.png`, `food_berry_blue.png`, `food_seed.png` | Berries and seeds | Still, normal pellets | 1 |
| `food_ladybug.png` | Ladybug | Walks slowly | 3 |
| `food_caterpillar.png` | Caterpillar | Crawls slowly | 4 |
| `food_cricket.png` | Cricket | Hops away when a worm comes near | 6 |
| `food_firefly.png` | Firefly | Drifts, glows (the game adds the glow) | 8 |
| `food_beetle_gold.png` | Golden beetle | Rare, runs away | 25 |

**`food_berry_red.png`**
```
One single plump shiny red berry with a tiny green leaf on top, seen from directly above, centred, filling about 70% of the image. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker red, saturated colour, lit straight from the camera with a soft highlight in the middle. No shadow, no glow outside the shape. Transparent background. No text, no watermark.
```
**`food_berry_blue.png`**
```
One single plump shiny blueberry with a small star-shaped crown on top, seen from directly above, centred, filling about 70% of the image. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker blue, saturated colour, lit straight from the camera with a soft highlight in the middle. No shadow, no glow outside the shape. Transparent background. No text, no watermark.
```
**`food_seed.png`**
```
One single plump golden sunflower seed, striped cream and brown, seen from directly above, pointing down, centred, filling about 70% of the image. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker brown, saturated colour, lit straight from the camera with a soft highlight in the middle. No shadow, no glow outside the shape. Transparent background. No text, no watermark.
```
**`food_ladybug.png`**
```
One single cute round ladybug seen from directly above, head pointing DOWN, centred, filling about 70% of the image: glossy bright red shell with big black spots, small black head with two tiny white eye dots, very short legs tucked under the shell. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker shade of the local colour, never pure black. Saturated colours, lit straight from the camera with a soft highlight in the middle. No shadow, no glow outside the shape. Transparent background. No text, no watermark.
```
**`food_caterpillar.png`**
```
One single chubby cute caterpillar seen from directly above, head pointing DOWN, body in a gentle S-curve, centred: five round lime-green segments with a yellow dot on each, a round head with two tiny antennae and happy closed eyes, tiny stubby feet. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker green, saturated colours, lit straight from the camera with a soft highlight in the middle. No shadow, no glow outside the shape. Transparent background. No text, no watermark.
```
**`food_cricket.png`**
```
One single cute chunky cricket seen from directly above, head pointing DOWN, centred, filling about 70% of the image: rounded olive-green body, folded wings with a lighter stripe, two big folded back legs close to the body, two long thin antennae curving forward, big shiny black eyes. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker green, saturated colours, lit straight from the camera with a soft highlight in the middle. No shadow, no glow outside the shape. Transparent background. No text, no watermark.
```
**`food_firefly.png`**
```
One single cute round firefly seen from directly above, head pointing DOWN, centred, filling about 70% of the image: small dark brown head and thorax with tiny orange marks, two small see-through wings spread to the sides, a big round abdomen at the back that is bright pale yellow-green as if glowing from inside. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker shade of the local colour, never pure black. Saturated colours, lit straight from the camera. No shadow, no glow or light rays outside the shape. Transparent background. No text, no watermark.
```
**`food_beetle_gold.png`**
```
One single cute round scarab beetle seen from directly above, head pointing DOWN, centred, filling about 70% of the image: polished shiny gold shell with a small embossed sun pattern, small dark gold head with two tiny curved horns, short legs tucked under the shell. Looks rare and valuable. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker gold-brown, saturated colours, lit straight from the camera with a soft highlight in the middle. No shadow, no sparkles or glow outside the shape. Transparent background. No text, no watermark.
```

### D3. Food Truck

**`truck_garden.png` (1536×1024)**
```
A cute chunky cartoon food truck seen from DIRECTLY ABOVE (only the roof and the top of the sides visible), driving to the RIGHT, centred. Rounded toy-like shape, bright cream and tomato-red body, a big striped red-and-white awning folded open on one side, a giant cartoon burger sign on the roof, a few crates of colourful fruit on the roof rack. Wheels hidden under the body. It must read clearly as a food truck from above at small size. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker shade of the local colour, never pure black. Saturated colours, lit straight from the camera. No shadow, no road, no glow outside the shape. Transparent background. No text, no letters, no watermark.
```
**`truck_icon.png` (512×512)**
```
A simple bold game HUD icon: the front of a cute cartoon food truck with a big burger sign, inside a round tomato-red badge with a cream border. Flat, very readable at small size. Transparent background outside the badge. No text, no watermark.
```

### D4. Props (drawn above or beside worms)

Tall props are cut into a **base** (drawn under worms) and a **top** (drawn over worms, goes see-through when a worm
is under it). Ask for the top first, then edit it to get the base.

**`prop_mushroom_top.png` (1024×1024)**
```
The cap of one giant cartoon toadstool mushroom seen from DIRECTLY ABOVE, centred, filling about 85% of the image: a big round glossy red cap with large soft white spots, the rim slightly curled. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker red, saturated colours, lit straight from the camera with a soft highlight on the top of the cap. No shadow, no ground. Transparent background. No text, no watermark.
```
**`prop_mushroom_base.png`** (edit of the cap)
```
Replace the cap with only the mushroom's thick round cream-white stem seen from directly above: a round disc about one third of the cap's width, at the exact centre, with a small frill ring. Everything else fully transparent. Same style and outline. No shadow.
```
**`prop_leaf_canopy.png` (1536×1536)**
```
Three overlapping giant broad green leaves seen from DIRECTLY ABOVE, fanning out from the centre like a canopy, filling about 90% of the image: glossy bright green with lighter veins and a few dew drops. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker green, saturated colours, lit straight from the camera. No shadow, no stem visible, no ground. Transparent background. No text, no watermark.
```
**`prop_rock.png` (1024×1024)**
```
One large smooth round boulder seen from DIRECTLY ABOVE, centred, filling about 80% of the image: soft grey stone with a few cracks, patches of bright moss on top and two small daisies growing at its edge. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker grey, saturated colours, lit straight from the camera with a soft highlight on the top. No shadow, no ground. Transparent background. No text, no watermark.
```
**`prop_log.png` (1536×768)**
```
One fallen mossy log seen from DIRECTLY ABOVE, lying horizontally, centred, filling about 90% of the width: rough brown bark, a round cut end with tree rings on the right, a cluster of small orange mushrooms and green moss on top. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker brown, saturated colours, lit straight from the camera. No shadow, no ground. Transparent background. No text, no watermark.
```
**`prop_flowers.png` (1024×1024)**
```
A round cluster of big cartoon flowers seen from DIRECTLY ABOVE, centred, filling about 80% of the image: five large flowers (pink, yellow and white petals) with leaves between them. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker shade of each colour, saturated colours, lit straight from the camera. No shadow, no ground. Transparent background. No text, no watermark.
```

### D5. Arena border

**`border_hedge.png` (2048×512)**
```
One straight horizontal strip of a thick trimmed garden hedge seen from DIRECTLY ABOVE, running across the ENTIRE image width and touching the left and right edges, cut off flat at both ends. Dense rounded clumps of dark and bright green leaves with a few small white flowers. The hedge fills the middle half of the image height; above and below it is fully transparent. The left edge continues seamlessly into the right edge. Smooth glossy 3D cartoon game render, premium mobile .io game style, thick soft outline in a darker green, saturated colours, lit straight from the camera. No shadow, no ground. Transparent background. No text, no watermark.
```

---

## E. Shop: mythic card frame

**`ui/frame_mythic.png` (1024×1365, portrait)**
```
An ornate empty card frame for a premium item in a mobile game shop, front view. A thick border of dark polished obsidian with molten gold edges, small glowing crimson and violet gems in the four corners and a crown-shaped gold ornament at the top centre. The inside of the frame is completely empty and fully transparent, and the border is no wider than 8% of the card width. Smooth glossy 3D cartoon game UI render, saturated colours, crisp detail. No text, no letters, no watermark. Transparent background outside the frame.
```

---

## A3. `tide_emperor`: Tide Emperor (mythic)

Asked 2026-12-07 from the user's Little Big Snake reference (gold leaf fins on dark ribbed plates, a crowned old king
head). Our own character: an old sea-emperor serpent. Coral-gold crown, beard of sea-foam curls, a wave crest instead
of a trident. Don't copy the reference face or crown.
Pattern `AAAB`: A = dark gunmetal fan-ribbed plate with gold leaf fins, B = the same plate with a gold wave crest and an
aquamarine gem. Material: metal (gold), with an aqua emission mask on the gem and the eyes. Effects: `arc_bolts` aqua,
`glow_trail` aqua.
These plates work for both the current strip build and the planned stamped renderer (each plate drawn as its own
rotated piece).

**1. Concept** (make 2–3, keep the best)
```
Concept art for a premium legendary skin in a top-down snake .io game: Tide Emperor, an ancient sea-emperor serpent. NOT a smooth tube: the body is a long chain of about 40 SHORT overlapping plates from head to tail, each plate only about half as long as the body is wide, like dragon scales. Every plate is dark gunmetal grey with a fan of deep raised ribs spreading from its centre like a scallop shell, fine engraved lines between the ribs, and a thin polished gold rim along its rounded edge. On the left and right side of EVERY plate a big curling polished-gold acanthus leaf fin sweeps backward toward the tail, so both edges of the body are a continuous row of overlapping golden leaves that fan open on the outside of every bend. Every fourth plate carries a gold wave-shaped crest holding a glowing aquamarine gem. The body tapers to a thin tail.
Head: ONE ROUND compact head of an old sea-emperor, as wide as it is long and only a little wider than the body: a short coral-and-gold crown with rounded points and one aquamarine gem at the front, thick white eyebrows, a full beard of curling white sea-foam that stays inside the round head outline, two fierce glowing aqua eyes, a stern closed mouth. No long snout or chin.
Around the snake, aqua lightning and an aqua light trail behind the tail show the effect it makes while sprinting. Seen from directly above in an S-curve on a warm brown hexagon-tile ground, round head facing down, no legs or arms. Mood: majestic, ancient, rich, expensive.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

**2. Segment A → `segment.png` (1024×1024)** (same chat, concept attached)
```
Using the attached concept's design: ONE single plate of the snake's body, seen from directly above, centred, alone on a transparent background. The plate's solid part is 62% of the image width and 55% of the image height. Its TOP edge is rounded like a scale and trimmed with a thin polished gold rim (this edge shows on top of the plate behind it). The BOTTOM 45% of the plate will be hidden under the next plate, so keep that lower part plain dark gunmetal and put every striking detail in the UPPER half.
Upper half details: dark gunmetal grey metal with a fan of 7 deep raised ribs spreading upward from the centre like a scallop shell, fine engraved lines between the ribs, a soft metallic sheen on each rib.
On the left and right edges, one big curling polished-gold acanthus leaf fin each, attached at the upper half of the plate and sweeping outward and slightly UP (toward the tail), with 3 or 4 pointed lobes, a raised central vein and a deep gold-orange inner shade. The two fins reach out to about 90% of the image width in total. Both sides are mirror images.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

**3. Segment B → `segment_b.png`** (edit of segment A)
```
Same plate, same size, shape, position, outline, gold leaf fins and lighting. Only change: over the ribs in the UPPER half of the plate, add one bold polished gold wave-shaped crest (three curling wave tips), about 45% of the plate's width, holding a round glowing aquamarine gem at its centre, bright pale-aqua in its middle. Keep everything else identical. Transparent background.
```

**4. Head → `head_master.png` (1024×1024)** (same chat, concept attached)
```
Using the attached concept's design: head of Tide Emperor, an old sea-emperor. A SHORT coral-and-gold crown with rounded points sits across the TOP of the head, with one glowing aquamarine gem at its front centre. Below it, thick white eyebrows and two fierce glowing aqua eyes with dark pupils. A full beard and moustache of curling white sea-foam fills the lower half, with soft blue-grey shading between the curls; a small stern closed mouth shows between moustache and beard. Skin in the small visible areas is warm tan.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the crown is at the top, the face and beard are in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout, chin or beard hanging below the disc, no neck, no body. Crown points may stick out a little at the left, right and top edges but never below the disc. Both eyes open, pupils looking straight down (forward). Mouth closed.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

**5. Extra → `v_no_crown.png`** (edit of the head)
```
Remove only the crown on top of the head; fill the area with white sea-foam hair curls, or make it transparent where it was outside the head. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the head.
```

**6. Face edits:** the 8 prompts at the end of `PROMPTS_10_new_skins.md` (v_no_face, v_no_pupils, v_eyes_closed,
v_eyes_happy, v_eyes_angry, v_eyes_wide, v_eyes_x, v_mouth_open), each made from the original head.
