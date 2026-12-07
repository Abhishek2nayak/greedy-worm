# Tide Emperor: skin asset job (for an image-generation agent)

Generate every image below, **one step at a time, in order**, and save each file at the given path. This is the
whole job: when every step is done, `art/skins/tide_emperor/source/` holds all 13 files and nothing else is needed
from you.

## Rules for the whole job

1. Do the steps in order. Several steps attach an earlier image; that image must exist first.
2. **New image** = generate from the prompt with the listed file attached as reference.
   **Edit** = edit the attached image with the prompt; do not redraw it from scratch.
3. Every face edit (steps 6–13) starts from the ORIGINAL `head_master.png`, never from the previous edit.
4. Every file: PNG, 1024×1024, real transparent background (alpha), no checkerboard pattern painted in, no text,
   no watermark, no shadow or glow outside the shape.
5. Use each prompt exactly as written. If a result fails its check, generate it again (up to 3 tries) and keep
   the best; write a note in `art/skins/tide_emperor/source/NOTES.md` if a check still fails.
6. Do not create or change any other file in the repository. Building the skin into the game is done separately
   (`tools/skin_build.py`) and is not part of this job.

## What the skin is

Tide Emperor, an ancient sea-emperor serpent, our own original character (do not copy any existing game's skin).
The body is made of one repeated plate (`segment.png`) with an accent plate (`segment_b.png`) every 4th place.
The game stacks the plates with overlap, so each plate's lower 45% is hidden under the next one. The head is a round
disc drawn on top of the body's front end; the face edits let the game swap eyes and mouth for moods.

## Steps

### Step 1: `concept.png`

- **Type:** new image
- **Attach:** nothing
- **Save as:** `art/skins/tide_emperor/source/concept.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** about 40 short overlapping plates (not a smooth tube), gold leaf fins on both sides of every plate, every 4th plate has a gold wave crest with an aqua gem, ROUND short head with crown and white foam beard. Make 3 versions, save the best as concept.png and the others as concept_alt1.png, concept_alt2.png.

```
Concept art for a premium legendary skin in a top-down snake .io game: Tide Emperor, an ancient sea-emperor serpent. NOT a smooth tube: the body is a long chain of about 40 SHORT overlapping plates from head to tail, each plate only about half as long as the body is wide, like dragon scales. Every plate is dark gunmetal grey with a fan of deep raised ribs spreading from its centre like a scallop shell, fine engraved lines between the ribs, and a thin polished gold rim along its rounded edge. On the left and right side of EVERY plate a big curling polished-gold acanthus leaf fin sweeps backward toward the tail, so both edges of the body are a continuous row of overlapping golden leaves that fan open on the outside of every bend. Every fourth plate carries a gold wave-shaped crest holding a glowing aquamarine gem. The body tapers to a thin tail.
Head: ONE ROUND compact head of an old sea-emperor, as wide as it is long and only a little wider than the body: a short coral-and-gold crown with rounded points and one aquamarine gem at the front, thick white eyebrows, a full beard of curling white sea-foam that stays inside the round head outline, two fierce glowing aqua eyes, a stern closed mouth. No long snout or chin.
Around the snake, aqua lightning and an aqua light trail behind the tail show the effect it makes while sprinting. Seen from directly above in an S-curve on a warm brown hexagon-tile ground, round head facing down, no legs or arms. Mood: majestic, ancient, rich, expensive.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour. Thick clean outline in a darker shade of the local colour, never pure black. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

### Step 2: `segment.png`

- **Type:** new image
- **Attach:** concept.png
- **Save as:** `art/skins/tide_emperor/source/segment.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** ONE plate only, centred, transparent around it. Rounded top edge with gold rim. Details in the upper half, lower 45% plain. Two gold leaf fins, mirror images, together about 90% of the image width. No shadow, no glow outside the shape. If it looks blurry, ask: "Same image at higher detail: sharper ribs and leaf veins, crisper highlights, nothing else changed."

```
Using the attached concept's design: ONE single plate of the snake's body, seen from directly above, centred, alone on a transparent background. The plate's solid part is 62% of the image width and 55% of the image height. Its TOP edge is rounded like a scale and trimmed with a thin polished gold rim (this edge shows on top of the plate behind it). The BOTTOM 45% of the plate will be hidden under the next plate, so keep that lower part plain dark gunmetal and put every striking detail in the UPPER half.
Upper half details: dark gunmetal grey metal with a fan of 7 deep raised ribs spreading upward from the centre like a scallop shell, fine engraved lines between the ribs, a soft metallic sheen on each rib.
On the left and right edges, one big curling polished-gold acanthus leaf fin each, attached at the upper half of the plate and sweeping outward and slightly UP (toward the tail), with 3 or 4 pointed lobes, a raised central vein and a deep gold-orange inner shade. The two fins reach out to about 90% of the image width in total. Both sides are mirror images.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

### Step 3: `segment_b.png`

- **Type:** edit
- **Attach:** segment.png
- **Save as:** `art/skins/tide_emperor/source/segment_b.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** identical to segment.png (same size, position, fins, outline) except the gold wave crest with the aqua gem in the upper half.

```
Same plate, same size, shape, position, outline, gold leaf fins and lighting. Only change: over the ribs in the UPPER half of the plate, add one bold polished gold wave-shaped crest (three curling wave tips), about 45% of the plate's width, holding a round glowing aquamarine gem at its centre, bright pale-aqua in its middle. Keep everything else identical. Transparent background.
```

### Step 4: `head_master.png`

- **Type:** new image
- **Attach:** concept.png
- **Save as:** `art/skins/tide_emperor/source/head_master.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** ONE round disc about 78% of the image width, as wide as tall, head pointing DOWN (crown at top, face and beard at bottom). Nothing hangs below the disc. Eyes open, pupils looking down, mouth closed.

```
Using the attached concept's design: head of Tide Emperor, an old sea-emperor. A SHORT coral-and-gold crown with rounded points sits across the TOP of the head, with one glowing aquamarine gem at its front centre. Below it, thick white eyebrows and two fierce glowing aqua eyes with dark pupils. A full beard and moustache of curling white sea-foam fills the lower half, with soft blue-grey shading between the curls; a small stern closed mouth shows between moustache and beard. Skin in the small visible areas is warm tan.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the crown is at the top, the face and beard are in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout, chin or beard hanging below the disc, no neck, no body. Crown points may stick out a little at the left, right and top edges but never below the disc. Both eyes open, pupils looking straight down (forward). Mouth closed.
Premium top-down snake .io game skin art, high-end mobile game quality: glossy 3D-rendered cartoon, jewel-like and intricate. Two levels of detail: one bold shape and one strong colour pair readable from far away, plus many small crisp details up close (individual scales, rivets, ridges, gems), each with its own small glossy highlight. Dark rich base colour with one complementary accent colour; glowing parts only INSIDE the shape (gems, veins, cores, lights). Thick clean outline in a darker shade of the local colour, never pure black. Lit straight from the camera: highlights on the centre of every scale and down the centre line, equally darker toward the left and right edges. No cast shadow, no drop shadow, no glow, sparks or particles outside the shape. Transparent background. Not pixel art, not photorealistic, not flat vector. No text, no watermark.
```

### Step 5: `v_no_crown.png`

- **Type:** edit
- **Attach:** head_master.png
- **Save as:** `art/skins/tide_emperor/source/v_no_crown.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the crown is gone; head size and position unchanged.

```
Remove only the crown on top of the head; fill the area with white sea-foam hair curls, or make it transparent where it was outside the head. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the head.
```

### Step 6: `v_no_face.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_no_face.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Remove the eyes and the mouth completely; fill those areas with the same surface around them. Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 7: `v_no_pupils.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_no_pupils.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Remove only the pupils; the eyes keep their colour but have no pupils. Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 8: `v_eyes_closed.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_eyes_closed.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Change only the eyes: closed, as curved lines. Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 9: `v_eyes_happy.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_eyes_happy.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Change only the eyes: closed in happy upward arcs (^ ^). Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 10: `v_eyes_angry.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_eyes_angry.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Change only the eyes: narrowed and furious, with thick angry eyebrows slanting down toward the middle. Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 11: `v_eyes_wide.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_eyes_wide.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Change only the eyes: wide open in shock, with tiny pupils. Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 12: `v_eyes_x.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_eyes_x.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Change only the eyes: replace them with cartoon X marks (knocked out). Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

### Step 13: `v_mouth_open.png`

- **Type:** edit
- **Attach:** head_master.png (the ORIGINAL, never the previous edit)
- **Save as:** `art/skins/tide_emperor/source/v_mouth_open.png` (PNG, 1024×1024, transparent background)
- **Check before moving on:** only the named part changed; head size, position and colours identical to head_master.png.

```
Change only the mouth: wide open, showing the inside of the mouth. Do not move or resize the eyes or the head. Keep everything else exactly identical: same size, position, pose, colours, decorations and background. Do not redraw the head.
```

## Done when

All 13 files exist in `art/skins/tide_emperor/source/`:
`concept.png`, `segment.png`, `segment_b.png`, `head_master.png`, `v_no_crown.png`, `v_no_face.png`, `v_no_pupils.png`, `v_eyes_closed.png`, `v_eyes_happy.png`, `v_eyes_angry.png`, `v_eyes_wide.png`, `v_eyes_x.png`, `v_mouth_open.png`.
