# New skins: ChatGPT prompts (round heads, bending bodies)

Six new skins. Each one needs **4 images**: head, body strip, tail, card.
The face (eyes, blink, happy, angry, scared, X X) is **shared by every skin** and drawn by the game, so heads have
NO eyes or mouth.

## How to use
1. One **new ChatGPT chat per skin**, so the style stays consistent inside one skin.
2. Send **PROMPT 0** (the rules) first, then the skin's 4 prompts one by one.
3. Transparent background on head, body and tail. If you get white or checker, reply:
   *"Same image, real transparent background (alpha), nothing else changed."*
4. Save as `app/reference/outputs/skins/<skin>/raw/` with the exact names: `head.png`, `body.png`, `tail.png`,
   `card.png`. Then tell Claude "<skin> ready".

The game fixes size and alignment afterwards. What matters: **round head, same width as the body, seamless body**.

---

## PROMPT 0: rules (send first in every skin's chat)
```
I'm making skins for a top-down mobile snake game, in the style of Little Big Snake / Worms Zone: bright, polished
cartoon, thick dark outline (#1E1B2E), soft cel shading, one glossy highlight from the TOP-LEFT.

Every snake has three parts that must fit together:
- HEAD: a ROUND, compact ball, seen from directly above, facing RIGHT. Like the round front end of a sausage. NO long
  snout, NO neck, NO eyes, NO mouth (the game adds the face on top). Keep the right-front half of the head plain and
  smooth, because the eyes go there. Decorations (ears, horns, crown...) stay small and close to the head.
- BODY: a long horizontal tube seen from above, running left to right, its width EXACTLY the same as the head's
  diameter. It must be SEAMLESS left-to-right: the left edge continues perfectly into the right edge, so it can repeat
  forever along a curving snake. The pattern repeats 2-3 times across the image.
- TAIL: a short, stubby, rounded end, pointing LEFT, its flat open end on the RIGHT with the same width as the body.
  Short and round, not a needle.

Rules for every image: straight top-down camera, the part centred on a REAL TRANSPARENT background (PNG with alpha),
no ground, no shadow, no text, no extra objects. Same outline, colours and lighting in every image of this chat.
Reply "ready" and wait.
```

## The 4 prompts (same for every skin: replace `<SKIN>` with the skin's description block below)
```
HEAD (1024x1024): the round head of this snake, top-down, facing right, filling about 60% of the canvas.
<SKIN>
```
```
BODY (1536x1024, landscape): the seamless body strip of the same snake, a horizontal tube across the whole width,
same width as the head's diameter, centred vertically. Left edge continues perfectly into the right edge.
<SKIN>
```
```
TAIL (1024x1024): the short rounded tail end of the same snake, pointing left, flat end on the right, same width as
the body.
<SKIN>
```
```
CARD (1024x1024): shop card art. The whole snake curving in an S shape, top-down, head facing right with big happy
cartoon eyes, on a soft glowing background in the skin's colours. Same style.
<SKIN>
```

---

## Skin description blocks

### 1. `kitsune` – Kitsune (nine-tail fox spirit), premium
```
Skin "Kitsune": a white fox-spirit snake. Soft white fur look, with bold crimson-red (#E8284A) swirl markings like a
festival fox mask. HEAD: two small pointed fox ears with red inner fur at the back of the head, a crimson crescent
moon mark on the forehead, red swirl marks on the cheeks. BODY: white fur segments with flowing crimson flame-swirl
patterns along the sides, a soft pink-red rim light. TAIL: a short bushy fox-tail tip, white with a red flame-shaped
end, fanned into three tiny fluffy points (still short and round overall).
```

### 2. `van_devta` – Van Devta (glowing forest spirit), premium
```
Skin "Van Devta": a glowing night forest guardian. Deep indigo-blue (#1B2A8C to #2E6BFF) translucent body full of
tiny white star speckles, with flowing dark-teal vine and leaf patterns curling along it, and a soft cyan inner glow.
HEAD: a small crown of glowing cyan leaves and tiny sprouting twigs on top of the head (short, close to the head,
not antlers), a few glowing dots. BODY: star-speckled indigo with dark vine swirls and small glowing leaves. TAIL:
round indigo end with a single glowing leaf at the tip.
```

### 3. `shaitan` – Shaitan (dark devil), premium / boss
```
Skin "Shaitan": a dark devil snake. Pitch-black body (#120C18) armoured with bone-white curved rib plates (#E8DCEB)
like a skeleton, glowing magenta-purple (#E040FB) cracks and energy between the bones. HEAD: a black skull-like
round head with two short curled bone horns pointing back, a jagged magenta crack across one side, purple glow.
BODY: black tube with bone rib plates wrapping over the top, magenta glow seeping between them, small bone spikes
along the spine. TAIL: round black end with a short bone spike tip and a magenta glow.
```

### 4. `penguin` – Frosty Penguin, free
```
Skin "Frosty Penguin": a cute chubby penguin snake. Glossy black-navy back (#1C2433) with a white belly band showing
on both sides, a little red-and-white knitted scarf. HEAD: round black head with a white face patch on the right-front
(where the eyes go), a tiny orange beak at the very front, small rosy cheeks. BODY: black back with white side bands,
and every few segments a red scarf stripe wrapped around. TAIL: round black end with two tiny orange webbed feet
tucked at the sides.
```

### 5. `cutting_chai` – Cutting Chai, free
```
Skin "Cutting Chai": a snake made of an Indian roadside chai glass and its steam. Warm amber-brown tea colour
(#C8782E) glass with a creamy foam top, clear glass ridges catching light. HEAD: the round top of a cutting-chai
glass with light-brown froth and a curl of white steam rising at the back. BODY: ribbed glass segments filled with
golden-brown tea, each ridge with a glossy glass highlight, little cardamom and ginger bits floating. TAIL: the round
bottom of the glass, thicker clear glass base with a last drop of tea.
```

### 6. `sone_ka_ajgar` – Sone ka Ajgar (golden python), legendary
```
Skin "Sone ka Ajgar": a royal golden python. Shining gold scales (#FFC83D to #B8860B) with deep red (#B3122E) and
emerald (#1E9E5A) jewels set along it, ornate Indian temple-style engraved patterns. HEAD: round golden head with a
small jewelled crown (three short points with a ruby in the middle) at the back of the head. BODY: overlapping gold
scales with a row of red and green gems along the spine and engraved filigree on the sides. TAIL: round golden end
with a single big ruby set in the tip.
```

---

## Ten skins in the game

| # | Skin | Price |
|---|---|---|
| 1 | Doodle Blue (starter) | Free |
| 2 | Doodle Orange | Free |
| 3 | Frosty Penguin | Free |
| 4 | Cutting Chai | Free |
| 5 | Tiffin Titan | 3500 (done) |
| 6 | Jungle Python | 2500 |
| 7 | Kitsune | 4000 |
| 8 | Van Devta | 4500 |
| 9 | Shaitan | 5000 |
| 10 | Sone ka Ajgar | 6000 |
