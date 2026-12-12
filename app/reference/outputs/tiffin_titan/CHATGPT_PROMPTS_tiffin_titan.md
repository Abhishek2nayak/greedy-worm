# Tiffin Titan – ChatGPT image prompts (top-down, layered parts)

## How to use
1. Open ONE new ChatGPT chat for the whole skin, so every image stays consistent.
2. Attach both reference images: the in-game worm screenshot and the build-guide sheet.
3. Paste PROMPT 0 (the style lock) first. Then paste prompts 1 to 12, one per message.
4. If ChatGPT gives a white or checker background, reply: "Same image, real transparent background (alpha), nothing else changed."
5. Download each result as PNG and save it with the exact file name shown, in:
   `Documents\Greedyworm\tiffin_titan\raw\`
   Then tell Claude "raw ready". Claude will clean, align and size every part for Rive.

Don't worry about exact pixel sizes or position. Claude fixes those afterwards. What matters is the same style, a clean outline, a transparent background and one part per image.

---

## PROMPT 0 – Style lock (send first)
```
I'm making a skin called "Tiffin Titan" for a top-down mobile snake game (like Little Big Snake). Use the attached in-game screenshot as the exact style reference: the worm made of a stacked Indian steel tiffin box, polished chrome steel with teal, orange and red glossy enamel bands, small steel latches, thick dark navy outline (#1E1B2E), soft cel shading, one strong glossy highlight from the TOP-LEFT, bright cartoon "desi-pop" look.

Rules for every image I ask for in this chat:
- TOP-DOWN camera, exactly like the screenshot (we look down on the worm from above). The head faces RIGHT.
- ONE isolated part per image, centred, on a REAL TRANSPARENT background (PNG with alpha). No ground, no shadow on the ground, no text, no extra objects.
- Same outline thickness, same steel colours, same lighting (top-left) in every image.
- Square 1024x1024 canvas, the part filling about 70% of it.
Reply "ready" and wait for my first part.
```

## PROMPT 1 – `head_body.png` (head without lid and without face)
```
Part 1: the HEAD BODY only. Top-down view of the front tiffin container of the worm, facing right, exactly like the head in the screenshot, but with the LID REMOVED (we see the dark open rim on top) and with NO face (no eyes, no mouth, no blush). Keep the teal enamel band around the front side and the small steel latch on the upper-left. Round and compact shape, not long. Transparent background.
```

## PROMPT 2 – `lid.png`
```
Part 2: ONLY the round steel LID of the head, seen from directly above, with the folded steel carry handle on top, exactly like the lid in the screenshot. Same size the lid would have on the head. Transparent background, no head under it.
```

## PROMPT 3 – `eyes_open.png` + `pupils.png`
```
Part 3: the head's two big cartoon eyes as a pair, positioned like in the screenshot (front eye bigger, back eye slightly smaller). Draw ONLY the white eyeballs with their dark outlines – NO pupils. Transparent background.
```
Then in the next message:
```
Part 3b: ONLY the two black pupils with their white shine dots, sized and spaced to fit exactly inside the eyes from Part 3. Transparent background.
```

## PROMPT 4 – `eyes_closed.png` (blink)
```
Part 4: the same pair of eyes, CLOSED for a blink – two thick curved dark lines (lids shut) at the same positions and size as Part 3. Transparent background.
```

## PROMPT 5 – `eyes_happy.png` (eat)
```
Part 5: the same pair of eyes squeezed HAPPY while chomping food – upside-down U shapes ( ^ ^ ), same positions and scale as Part 3, matching the "Eat" preview in the sheet. Transparent background.
```

## PROMPT 6 – `eyes_angry.png` + `brows_angry.png` (boost)
```
Part 6: the same pair of eyes NARROWED and determined for speed boost (eyes about 70% height), like the "Boost" preview in the sheet. Eyes only, with pupils. Transparent background.
```
```
Part 6b: ONLY the two thick angry eyebrows that sit above the eyes from Part 6, slanted down toward the centre. Transparent background.
```

## PROMPT 7 – `eyes_wide.png` (danger)
```
Part 7: the same pair of eyes WIDE OPEN in fear (about 125% bigger) with small pupils, like the "Danger" preview in the sheet. Transparent background.
```

## PROMPT 8 – `eyes_x.png` (dead)
```
Part 8: the same pair of eyes as cartoon X X (knocked out), same positions and size as Part 3, like the "Dead" preview in the sheet. Transparent background.
```

## PROMPT 9 – face extras (each one a separate image)
```
Part 9a – blush.png: ONLY the small pink rosy cheek blush that sits under the front eye. Transparent background.
Part 9b – mouth_smile.png: ONLY a small happy cartoon smile for this face. Transparent background.
Part 9c – mouth_open.png: ONLY a small open "O" mouth (worried/chomping). Transparent background.
```
(Send 9a, 9b and 9c as three separate messages.)

## PROMPT 10 – effects (each one a separate image)
```
Part 10a – steam_puff.png: ONE white cartoon steam puff cloud with the same dark outline. Transparent background.
Part 10b – sweat_drop.png: ONE light-blue cartoon sweat drop with outline. Transparent background.
Part 10c – alert_lines.png: the three short yellow "!" burst lines seen next to the head in the screenshot. Transparent background.
```

## PROMPT 11 – body segments (each one a separate image)
```
Part 11a – segment_teal.png: ONE body segment, top-down, exactly like the segments in the screenshot: a short chrome steel cylinder ring with a glossy TEAL enamel band and one small steel latch, worm running left to right (the band runs top to bottom). Perfectly symmetric left/right edges so segments can overlap in a chain. Transparent background.
Part 11b – segment_orange.png: identical shape, size and lighting to 11a, but the band is ORANGE.
Part 11c – segment_red.png: identical shape, size and lighting to 11a, but the band is RED.
Part 11d – segment_shine.png: ONLY the soft white glossy highlight streak that sits on a segment (top-left light), on its own, so I can animate it sweeping across. Transparent background.
```

## PROMPT 12 – `tail.png`
```
Part 12: the TAIL end of the worm, top-down, exactly like the screenshot: a short stubby rounded steel end with a glossy RED enamel cap, pointing LEFT, open/flat end on the right side where it joins the body (same width as a body segment). Short and round, not a needle. Transparent background.
```

## Optional – `card.png`
```
Final: shop card art, 1024x1024. The whole Tiffin Titan worm curving in an S shape, top-down, head facing right with happy eyes and the lid slightly popped, glowing food orbs nearby, on the same jungle-dirt background as the screenshot. Same style.
```
(Or just reuse the in-game screenshot itself as the card art.)
