# Robo: image prompts (head FACING DOWN)

Follows `godot-snake/docs/SKIN_STANDARD.md`. New skins face **down**: head at the bottom of the image, like a portrait.
The build tool rotates it. Every prompt repeats the full style text, because image tools don't remember earlier
prompts.

**Order:** 1 body → 2 master head → 3 head variants (each an **edit of the master head image**, never a new
generation) → 4 card (attach body + head). PNG with a transparent background, named as listed, saved into
`art/skins/robo/source/`.

## 1. Body strip → `body.png` (generate 1024×1536, portrait)

```
Top-down view of one straight VERTICAL section of a snake body. It runs down the ENTIRE image height, touching the top edge and the bottom edge, cut off flat at both edges: no head, no tail, no rounded ends. The band is centred horizontally and its width is exactly one third of the image width; everything left and right of it is fully transparent.
Sleek sci-fi robot body made of glossy white armour plates with thin dark seams running across the body, every plate slightly rounded like a capsule segment, small dark-grey joints between plates. A glowing cyan energy line runs along the centre line. Exactly one hexagonal glowing cyan reactor core sits on the centre line in the middle of the image.
LIGHTING (most important): lit from directly above like a cylinder under a camera flash. The brightest highlight is a soft line exactly on the vertical centre line of the band; the band gets gradually darker toward the left edge AND the right edge by exactly the same amount. No light from one side, no shadow.
The pattern tiles seamlessly: the top edge continues exactly into the bottom edge.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

## 2. Master head → `head_master.png` (generate 1024×1024)

```
Head of a friendly futuristic robot: a round glossy white helmet dome with thin dark panel seams, a single short antenna with a glowing cyan ball tip sticking up from the back (top of the image), small round audio-port discs on the left and right edges. The lower half of the face is a smooth dark navy glass visor shaped like a wide rounded band; on the visor two big glowing cyan LED eyes (rounded rectangles) and a small glowing cyan LED smile line at the bottom.
Top-down game view of the head only, the head pointing DOWN toward the bottom of the image like a portrait: the back of the head is at the top, the face (eyes, nose, mouth) is in the lower half. The head is ONE ROUND DISC centred in the image, its diameter about 78% of the image width, as wide as it is tall. NO long snout or muzzle sticking out, no neck, no body. Ears or decorations may stick out a little at the left, right and top edges but never below the disc.
The eyes are open and look straight down (forward), the mouth is closed.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

## 3. Head variants: EDIT `head_master.png` (upload it, use edit mode)

Every edit prompt ends with: **"Keep everything else exactly identical: same size, position, pose, colours, fur or
plates, ears and background. Do not redraw the head."**

| Save as | Edit prompt |
|---|---|
| `v_no_face.png` | Remove the eyes and the mouth completely; fill those areas with the same surface around them (keep the nose if it has one). |
| `v_no_pupils.png` | Remove only the pupils; the eyes keep their whites/iris but have no pupils. |
| `v_eyes_closed.png` | Change only the eyes: gently closed, as curved lines with a soft lash. |
| `v_eyes_happy.png` | Change only the eyes: closed in happy upward arcs (^ ^). |
| `v_eyes_angry.png` | Change only the eyes: narrowed and fierce, with thick angry eyebrows slanting down toward the middle. |
| `v_eyes_wide.png` | Change only the eyes: wide open in fright, round eyes with tiny pupils. |
| `v_eyes_x.png` | Change only the eyes: replace them with cartoon X marks (knocked out). |
| `v_mouth_open.png` | Change only the mouth at the bottom: mouth wide open (eating), showing the inside of the mouth as a wide-open glowing LED oval. Do NOT move or resize the eyes, ears or head. |
| `v_no_antenna.png` | Remove only the antenna; fill with what is underneath. |

## 4. Card → `card.png` (generate 1536×1024, attach `body.png` + `head_master.png`)

```
Using the attached head and body designs exactly, show the whole Robo snake from directly above in a gentle S-curve, head at the upper right, body about 6 head-widths long, ending in a smooth rounded tapered tail. Same colours and patterns as the references, happy face.
Smooth glossy 3D cartoon game render, premium mobile snake .io game style. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera: a soft highlight runs down the middle, gently darker toward both edges by the same amount. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

## Check before sending

- Body: the band touches the top and bottom edges, no rounded ends, both side edges equally dark.
- Head: round, no snout, face in the lower half, nothing below the disc, no shadow.
- Variants: flip each one against the master. Only the eyes/mouth part may change; if the head moved or the
  pattern changed, redo that edit.
