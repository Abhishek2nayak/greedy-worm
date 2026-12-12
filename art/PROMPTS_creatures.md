# Creatures – Piggy Vault, Crystal Slime, Loot Crab (ChatGPT prompts)

Round ke beech map par aane wale khazane wale creatures. Worms ke paas aane par ye bhaagte hain, aur pakadne par
coins aur khana girta hai. Sab designs original hain (kisi game ke creature ki copy nahi) aur poori duniya ke players
ke liye hain, isliye koi desi ya desh-specific cheez nahi.

## Workflow
1. Har creature ke liye **naya ChatGPT chat** kholo. Pehle **CONCEPT** prompt do, aur pasand aaye tabhi aage badho.
2. Usi chat mein concept attach karke **MASTER** banao. Phir master upload karke **EDIT mode** mein har variant banao.
3. PNG, 1024×1024, transparent background. White ya checker background aaye to ye bolo:
   `Same image, real transparent background (alpha), nothing else changed.`
4. Save karo: `art/creatures/<creature_id>/source/<file>.png`. Phir mujhe bolo "<creature_id> ready".

## Sab creatures ke rules (game ke saath match karne ke liye)
- **View:** upar se, steep angle par (lagbhag 60°), taaki creature ki peeth aur chehra dono dikhein. Chehra **neeche
  ki taraf** (facing DOWN), jaise hamare worm ke heads.
- **Size:** creature image ke beech mein, image ki chaudai ka lagbhag **70%**. Chaaron taraf khaali jagah, koi hissa
  kinare se kata hua nahi.
- **Legs aur pankh code se hilenge**, isliye pose seedha aur simple ho: sab pair dikhte hue, koi motion blur nahi.
- **Variants = sirf EDIT.** Master ko dobara mat banwao. Har edit prompt ke end mein ye line hai:
  **"Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the
  creature."**
- Variant ko master ke upar rakh ke flip karke check karo: sirf wahi hissa badla ho jo bola tha.

**Style block** (har CONCEPT aur MASTER prompt ke end mein pehle se juda hai):
> Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable
> shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated
> colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow,
> sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no
> watermark.

| # | creature_id | Naam | Kitni baar | Chaal | Inaam |
|---|---|---|---|---|---|
| 1 | `piggy_vault` | Piggy Vault | aam | ladkhadata hua bhaagta hai, 3 takkar mein tootta hai | har takkar par coins, aakhir mein coins ki baarish |
| 2 | `crystal_slime` | Crystal Slime | aam | uchhal ke chalta hai, pakadne par 3 chhote slime mein tootta hai | har tukde par coins |
| 3 | `loot_crab` | Loot Crab | legendary, round mein 1 baar | side mein chalta hai, darne par peti band karke ruk jata hai | round ka sabse bada inaam |

---

## 1. `piggy_vault` — Piggy Vault

**CONCEPT**
```
Concept art for a treasure creature in a top-down mobile .io game: a chunky little golden piggy bank that came alive. Shiny polished gold body with a coin slot on its back, a few gold coins peeking out of the slot, small stubby legs, curly tail, big round cheeky eyes, round pink snout, tiny ears. Cute but clearly valuable, like the best loot in the arena. Seen from above at a steep angle (about 60 degrees) so both its back with the coin slot and its face are visible, face towards the bottom of the image.
Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**MASTER → `master.png` (1024×1024)**
```
Using the attached concept's design: the golden piggy bank creature alone, centred in a square image and about 70% of the image width, with empty transparent space on every side and nothing cut off. Seen from above at a steep angle (about 60 degrees), face towards the bottom of the image. Standing pose with all four stubby legs visible, no motion blur. Cheeky confident expression.
Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**Variants: `master.png` upload karo → EDIT mode**

| Save as | Edit prompt |
|---|---|
| `v_scared.png` | Change only the eyes and mouth: wide open scared eyes with small pupils and a small open worried mouth, as if running away. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the creature. |
| `v_crack1.png` | Start from the scared face (wide eyes, worried mouth) and add two or three thin dark cracks on the gold body, with a few gold coins showing through one crack. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the creature. |
| `v_crack2.png` | Start from the scared face and add many big cracks all over the gold body, one small piece of the shell broken off with gold coins spilling out of the hole, and dizzy swirl eyes. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the creature. |

---

## 2. `crystal_slime` — Crystal Slime

**CONCEPT**
```
Concept art for a treasure creature in a top-down mobile .io game: a round bouncy slime made of clear glossy jelly, cyan-turquoise in colour, with a big sparkling faceted gem crystal floating inside its body and a few small gold coins suspended in the jelly. Simple shape like a soft rounded dome, big shiny cute eyes and a small smile on the front, no arms and no legs. Seen from above at a steep angle (about 60 degrees) so both its top and its face are visible, face towards the bottom of the image.
Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**MASTER → `master.png` (1024×1024)**
```
Using the attached concept's design: the crystal slime alone, centred in a square image and about 70% of the image width, with empty transparent space on every side and nothing cut off. Seen from above at a steep angle (about 60 degrees), face towards the bottom of the image. Resting round shape, not squashed or stretched, no motion blur. Happy cute expression. The jelly is see-through enough that the gem and coins inside are clearly visible.
Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**Variants: `master.png` upload karo → EDIT mode**

Chhote 3 tukde isi image ko chhota karke code se banenge, unke liye alag image nahi chahiye. Squash aur uchhalna bhi code se hoga.

| Save as | Edit prompt |
|---|---|
| `v_scared.png` | Change only the eyes and mouth: wide open scared eyes with small pupils and a small open "oh no" mouth. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the creature. |
| `v_hit.png` | Change only the eyes and mouth: eyes squeezed shut in tight > < shapes and a wobbly open mouth, as if it was just bumped hard. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the creature. |

---

## 3. `loot_crab` — Loot Crab (legendary)

**CONCEPT**
```
Concept art for a legendary treasure creature in a top-down mobile .io game: a chunky crab whose shell is an ornate wooden treasure chest with gold metal corners and a gold lock plate. The lid is slightly open and gold coins and a couple of colourful gems peek out of the gap. Bright red-orange crab legs and two big chunky claws, eyes on short stalks poking up from the front of the chest, a proud funny expression. Rare, valuable, the jackpot of the arena. Seen from above at a steep angle (about 60 degrees) so both the top of the chest and its face are visible, face and claws towards the bottom of the image.
Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**MASTER → `master.png` (1024×1024)**
```
Using the attached concept's design: the treasure chest crab alone, centred in a square image and about 70% of the image width including legs and claws, with empty transparent space on every side and nothing cut off. Seen from above at a steep angle (about 60 degrees), face and claws towards the bottom of the image. Symmetrical standing pose, legs spread to the left and right, claws raised a little, lid slightly open with coins and gems peeking out. No motion blur.
Smooth glossy 3D cartoon game render, premium mobile .io game style. Chunky cute creature with bold readable shapes and few large details. Thick soft outline in a darker shade of the local colour, never pure black. Saturated colours. Lit straight from the camera with a soft highlight on top. No cast shadow, no drop shadow, no glow, sparkles or light rays outside the shape. Transparent background. Not pixel art, not photorealistic. No text, no watermark.
```

**Variants: `master.png` upload karo → EDIT mode**

| Save as | Edit prompt |
|---|---|
| `v_scared.png` | Change only the eyes and mouth: eyes wide open in panic with tiny pupils and a small open screaming mouth. Keep everything else exactly identical: same size, position, pose, colours and background. Do not redraw the creature. |
| `v_hide.png` | The lid is now shut tight with no coins or gems showing, the legs and claws are pulled in close under the chest, and only the eye stalks peek out with nervous eyes. Same chest size, position, colours and background. Do not redraw the chest. |
| `v_open.png` | The lid is thrown wide open with a big pile of gold coins and gems bursting out, and the crab has dizzy swirl eyes, as if it was just caught. Keep the same chest size, position, colours and background. Do not redraw the creature. |

---

## Check karne ke liye (bhejne se pehle)
- Background sach mein transparent ho (checker pattern image ka hissa na ho).
- Creature image ke beech mein ho, kinare se kata hua na ho, aur chehra neeche ki taraf ho.
- Bahar koi shadow ya glow na ho.
- Variant ko master ke upar rakh ke flip karo: size aur position bilkul same ho.
