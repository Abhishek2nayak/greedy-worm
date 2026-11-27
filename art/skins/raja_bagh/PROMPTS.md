# Raja Bagh (King + Tiger): image prompts

Legendary skin. Follows `godot-snake/docs/SKIN_STANDARD.md`. Every prompt repeats the same STYLE block, because image
tools don't remember earlier prompts.

**Order:** 1 body → 2 master head → 3 head variants (each an EDIT of the master head image) → 4 card (attach the
body and head as references). Save every output as PNG with a transparent background, named as listed.
I make the mask (gold shine / gem glow) myself from the body.

STYLE block (already included below):
> Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of
> the local colour, never pure black. Saturated colours. Lit straight from the camera: a soft highlight runs down the
> middle, gently darker toward the edges, the same on both sides. No cast shadow, no drop shadow, no glow, sparkles or
> light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.

---

## 1. Body strip → `body.png` (generate 1536×1024) — v2, 2026-11-27

v1 came out lit from the top (top half 16.5% brighter than the bottom). v2 pins the light to the centre line. If you
can, attach your first `body.png` as a reference so the design stays the same.

```
Keep the exact same design as the attached reference (golden-orange tiger fur, black brush stripes, thin gold chain with ruby beads on the centre line, one ornate gold medallion with a ruby in the middle) but fix the LIGHTING.
Top-down view, looking straight down at one straight horizontal section of a snake body. It runs across the ENTIRE image width, touching the left and right edges, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred vertically and its thickness is exactly one third of the image height; above and below it is fully transparent.
LIGHTING (most important): lit from directly above, exactly like a cylinder lit by a camera flash. The brightest highlight is a soft line exactly on the horizontal centre line of the band. The band gets gradually darker toward the top edge AND toward the bottom edge by exactly the same amount. The top half and the bottom half must be mirror images in brightness. No light from the top, the left or any side. No shadow under the band.
8 evenly spaced black tiger stripes wrap across the body from the top edge to the bottom edge. The gold chain runs exactly along the centre line. The pattern tiles seamlessly: the left edge continues exactly into the right edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. No glow, sparkles or light rays outside the band. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

## 2. Master head → `head_master.png` (generate 1024×1024)

```
Top-down view of the head of a royal tiger-king snake, looking straight down from above, facing RIGHT. The head is one round disc centred in the image, its diameter about 78% of the image width, as long as it is wide. NO snout, NO muzzle sticking out, no neck.
Golden-orange tiger fur with black tiger stripes sweeping back from the front, soft white fur patches on the front cheeks. Two small rounded tiger ears with black backs and white tufts: one on the top edge and one on the bottom edge of the disc, slightly toward the back (left). On the back half of the head (left of centre) sits a small golden royal crown seen from directly above: a ring of five gold points with one ruby and two emeralds.
Face near the front (right side): two large almond-shaped amber tiger eyes, mirrored above and below the horizontal centre line, open, with black vertical slit pupils looking forward (to the right). A closed mouth on the front edge with a small confident smile and two tiny white fangs.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera: a soft highlight in the middle, gently darker toward the edges. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

## 3. Head variants: EDIT the master head image (do not generate new heads)

Upload `head_master.png` and use the tool's edit mode for each line. Every edit ends with:
**"Keep everything else exactly identical: same size, position, pose, colours, crown, ears and background."**

| Save as | Edit prompt |
|---|---|
| `v_no_face.png` | Remove the eyes and the mouth completely; fill those areas with the same striped tiger fur. |
| `v_no_pupils.png` | Remove only the black slit pupils; the eyes show plain amber iris. |
| `v_eyes_closed.png` | Change only the eyes: gently closed, as curved dark lines with a soft lash. |
| `v_eyes_happy.png` | Change only the eyes: closed in happy upward arcs (^ ^). |
| `v_eyes_angry.png` | Change only the eyes: narrowed and fierce, with thick black angry eyebrows slanting down toward the front. |
| `v_eyes_wide.png` | Change only the eyes: wide open in fright, round eyes with tiny pupils. |
| `v_eyes_x.png` | Change only the eyes: replace them with cartoon X marks (knocked out). |
| `v_mouth_open.png` | Change only the mouth at the front edge: open it in a roar, showing four white fangs and a pink tongue. Do NOT move or resize the eyes, ears, crown or head; do NOT redraw the stripes. |
| `v_no_crown.png` | Remove only the crown; fill with the same striped tiger fur. |

(The crown becomes a moving extra: it hops when eating and flies off on death.)

## 4. Card → `card.png` (generate 1024×1024, attach `body.png` + `head_master.png`)

```
Using the attached head and body designs exactly, show the whole Raja Bagh snake from directly above in a gentle S-curve, centred, head at the upper right facing right, the body about 6 head-widths long, ending in a smooth tapered tail tip with a black stripe at the end. Same colours, stripes, gold chain, medallions and crown as the references. Happy confident face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline, never pure black. Lit straight from the camera. No cast shadow, no glow outside the shape. Transparent background. No text, no watermark.
```

---

## Things to check yourself before sending

- Body: the band touches both side edges, has no rounded ends, and its stripes are not one-sided.
- Head: round, with no snout; the eyes are on the right half; no shadow under it.
- Variants: put each one over the master and flip between them. Only the face part may change; if the head moved or
  grew, redo that edit.
