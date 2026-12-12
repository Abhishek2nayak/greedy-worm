# UGC ऐड वीडियो: रिकॉर्ड, एडिट, पोस्ट

30 दिन का पूरा प्लान: [30_DIN_PLAN.md](30_DIN_PLAN.md)

---

## 1. रॉ गेमप्ले क्लिप (तैयार हैं)

मैंने कंप्यूटर पर ही गेम चलाकर "सेट किए हुए" राउंड रिकॉर्ड किए हैं: असली गेम इंजन, असली bots, असली skins।
बस राउंड ऐसा सेट किया है कि अच्छे पल आएँ (kill streak, बड़ा सांप, crown) और तुम्हारा सांप न मरे।

फ़ोल्डर: `/home/abhishek-nayak/Desktop/greedy-worm/work/ugc/raw/`

| फ़ाइल | क्या दिखता है | Skin |
|---|---|---|
| `hunt_101.mp4` | 10 takedowns, "TRIPLE TAKEDOWN!", "UNSTOPPABLE!" | Raja Bagh |
| `coil_115.mp4` | बड़ा सांप गोल घेरा बनाता है, फँसे सांप टकराते हैं, "TRIPLE TAKEDOWN!" | Kaiju Gajraj |
| `growth_110.mp4` | length 120 से 2 लाख+, x10 Feast, #1 + crown, फिर kills | Agni Phoenix |
| `creatures_122.mp4` | Crystal Slime, 2 Loot Crab, 2 Piggy Vault पकड़े, coins की बारिश | Oni Shogun |
| `king_120.mp4` | #1 + crown वाला विशाल सांप भीड़ में, 31 takedowns | Aara Pishach |

हर वीडियो के साथ एक `.json` है जिसमें लिखा है **किस सेकंड पर क्या हुआ** (kill, perk, creature caught, grew)।
एडिट करते समय यही टाइमस्टैम्प काम आते हैं।

सब क्लिप: 1080×1920 (9:16), 60 fps, गेम की आवाज़ के साथ।

### नए क्लिप ख़ुद रिकॉर्ड करना (1 कमांड)

```bash
cd ~/Desktop/greedy-worm
tools/ugc/record.sh hunt 101          # scene, skin id
tools/ugc/record.sh coil 118          # Nau-Poonch skin के साथ coil
RES=1920x1080 HUD=full tools/ugc/record.sh hunt 101    # लैंडस्केप + पूरा HUD (Play Store promo video, YouTube)
FLOOR=LAVA tools/ugc/record.sh growth 110             # लावा वाला floor
SECS=40 tools/ugc/record.sh king 101                  # लंबा क्लिप
```

- Scenes: `growth`, `hunt`, `coil`, `creatures`, `king`
- Skin ids: 101 Raja Bagh, 102 Llama, 103 Cat, 104 Bulldog, 105 Robo, 106 Panda, 108 Gummy, 110 Agni Phoenix,
  113 Vetaal, 114 Chhaya Asur, 115 Kaiju Gajraj, 116 Zanjeer Raja, 117 Saand Yoddha, 118 Nau-Poonch,
  119 Mahakaay Daitya, 120 Aara Pishach, 121 Yamdoot Lekhak, 122 Oni Shogun
- हर राउंड अलग होता है (random seed), इसलिए एक ही scene 2–3 बार रिकॉर्ड करके सबसे अच्छा लो।
- एक 25 सेकंड का क्लिप बनने में ~3 मिनट लगते हैं (हर फ़्रेम पूरी क्वालिटी में बनता है, इसलिए वीडियो में lag नहीं होता)।
- आउटपुट: `work/ugc/raw/<scene>_<skin>.mp4` और `.json`
- तुम्हारा असली save इससे नहीं बदलता (रिकॉर्डर अलग save `work/ugc/.userdata` इस्तेमाल करता है)।

कोड: `tools/ugc/director.gd` (राउंड कैसे खेला जाए) और `tools/ugc/record.sh`।

---

### तैयार ऐड (पहला ड्राफ़्ट, अभी पोस्ट कर सकते हो)

फ़ोल्डर: `/home/abhishek-nayak/Desktop/greedy-worm/work/ugc/ads/`

| फ़ाइल | लंबाई | Hook |
|---|---|---|
| `ad1_growth.mp4` | 15s | "10 सेकंड में ये हो गया" |
| `ad2_trap.mp4` | 13s | "POV: तुमने सांपों को फँसा दिया" |
| `ad3_killstreak.mp4` | 17s | "इसने सोचा बच जाएगा" + KILL काउंटर |
| `ad4_lootcrab.mp4` | 16s | "ये केकड़ा फ्री coins देता है" |
| `ad5_king.mp4` | 19s | "Rank #1 बनने के बाद ऐसा दिखता है" |

इनमें गेम की आवाज़ है, voiceover नहीं। Shorts/Reels पर ऐसे ही पोस्ट कर सकते हो। पेड ऐड के लिए
अपनी आवाज़ जोड़ना बेहतर रहेगा (सेक्शन 4 का प्रॉम्प्ट)।

---

## 2. UGC के 3 फ़ॉर्मेट (आसान से मुश्किल)

**A. सिर्फ़ गेमप्ले + टेक्स्ट + आवाज़ (चेहरा नहीं)** — सबसे आसान, रोज़ के Shorts/Reels के लिए।
ऊपर बड़ा hook टेक्स्ट, नीचे गेमप्ले, पीछे तुम्हारी हिंदी आवाज़ या ट्रेंडिंग साउंड।

**B. Reaction (चेहरा + गेमप्ले)** — पेड ऐड में सबसे अच्छा चलता है।
फ़ोन के फ्रंट कैमरे से सिर्फ़ अपना चेहरा/रिएक्शन रिकॉर्ड करो (10–15 सेकंड, "भाई देखो ये क्या हुआ 😳")।
एडिट में ऊपर 40% तुम्हारा चेहरा, नीचे 60% गेमप्ले। या green screen: तुम सामने, पीछे गेमप्ले।

**C. "हाथ में फ़ोन" लुक** — सबसे असली दिखता है।
क्लिप फ़ोन पर फुल-स्क्रीन चलाओ, दूसरे फ़ोन से ऊपर से रिकॉर्ड करो, अंगूठे स्क्रीन पर हिलते दिखें।
अच्छी रोशनी, स्क्रीन ब्राइटनेस फुल, कमरे में अंधेरा कम।

चेहरा दिखाने में झिझक हो तो A से शुरू करो। हफ़्ते 2 से B/C ज़रूर आज़माओ।

---

## 3. 7 ऐड स्क्रिप्ट (हर एक 15–25 सेकंड)

नियम: **पहले 2 सेकंड में सबसे अच्छा पल या सवाल।** लोग 1 सेकंड में स्क्रॉल कर देते हैं।
हर ऐड के अंत में 2 सेकंड का end card: लोगो + "Worm Clash — Play Store पर FREE"।

### Ad 1: "छोटे से विशाल" (growth_110)
- **Hook (0–2s):** टेक्स्ट "10 सेकंड में ये हो गया 😳" + सबसे बड़ा वाला फ़्रेम (crown वाला) पहले फ़्लैश
- **Body:** क्लिप शुरू से, x10 Feast आने पर ज़ूम + "x10 FEAST!" टेक्स्ट, length काउंटर पर ज़ूम
- **Payoff:** #1 + crown, "UNSTOPPABLE!"
- **VO:** "भाई ये x10 वाली बोतल मिली और फिर... देखो ये length! सीधा नंबर 1।"

### Ad 2: "जाल में फँसाया" (coil_115)
- **Hook:** "POV: तुमने 4 सांपों को एक साथ फँसा दिया 🐍"
- **Body:** घेरा बनता दिखे, टकराने वाले पल पर slow-motion (0.5x) + shake
- **Payoff:** "DOUBLE TAKEDOWN" पर freeze 0.3s, फिर food खाते हुए
- **VO:** "गोल घूमते रहो... और ये गया! दो एक साथ!"

### Ad 3: "Kill streak" (hunt_101)
- **Hook:** पहला kill सबसे पहले (टाइमस्टैम्प json में), टेक्स्ट "इसने सोचा बच जाएगा 💀"
- **Body:** हर kill पर hard cut + "ding" साउंड + काउंटर "1… 2… 3…"
- **Payoff:** "UNSTOPPABLE!" / "6 TAKEDOWNS"
- **VO:** "सामने से काटो, बस इतना ही करना है।"

### Ad 4: "फ्री coins वाला केकड़ा" (creatures_122)
- **Hook:** "ये केकड़ा फ्री coins देता है 🦀💰"
- **Body:** Piggy/Slime का पीछा, टकराते ही coins उड़ें, coin काउंटर पर ज़ूम
- **Payoff:** "Loot Crab हर राउंड में एक बार आता है, पकड़ पाओगे?"

### Ad 5: "राजा" (king_120)
- **Hook:** "Rank #1 बनने के बाद ऐसा दिखता है 👑"
- **Body:** विशाल सांप भीड़ में, छोटे सांप भागते हुए
- **Payoff:** crown पर ज़ूम, "तुम कितनी देर टिक पाओगे?"

### Ad 6: "Skins" (2–3 क्लिप मिलाकर)
- **Hook:** "कौन सा skin सबसे ख़तरनाक है? 1, 2 या 3?"
- **Body:** 3 अलग skins के 3-3 सेकंड (Raja Bagh, Kaiju Gajraj, Agni Phoenix), हर एक पर नंबर
- **Payoff:** "कमेंट में बताओ" (कमेंट बढ़ते हैं तो reach बढ़ती है)

### Ad 7: Reaction (फ़ॉर्मेट B) किसी भी क्लिप पर
- तुम्हारा चेहरा: पहले नॉर्मल, kill होते ही "ओओओ भाई!!" रिएक्शन
- अंत: "लिंक बायो में / Play Store पर Worm Clash सर्च करो"

---

## 4. एडिट कैसे करें

### तरीका 0: एक कमांड से तैयार ऐड (सबसे तेज़)
`tools/ugc/make_ad.py` रॉ क्लिप + उसकी json पढ़कर ख़ुद ऐड बनाता है: ऊपर hook टेक्स्ट, हर पल (kill / grew) के आसपास
कट, काउंटर, और अंत में लोगो वाला end card ("Worm Clash — Play Store पर FREE")।

```bash
cd ~/Desktop/greedy-worm
python3 tools/ugc/make_ad.py work/ugc/raw/hunt_101.mp4 --event kill --counter "KILL" \
    --hook "इसने सोचा बच जाएगा 💀" --out work/ugc/ads/ad3_killstreak.mp4
python3 tools/ugc/make_ad.py work/ugc/raw/growth_110.mp4 --event grew --pre 1.6 --post 0.6 \
    --hook "10 सेकंड में ये हो गया" --out work/ugc/ads/ad1_growth.mp4
python3 tools/ugc/make_ad.py work/ugc/raw/coil_115.mp4 --event none --from 1 --to 18 \
    --hook "POV: तुमने सांपों को फँसा दिया" --out work/ugc/ads/ad2_trap.mp4
```
- `--event`: kill | grew | creature_caught | perk | none (none = `--from`/`--to` वाला एक सीधा टुकड़ा)
- `--pre` / `--post`: हर पल से पहले/बाद कितने सेकंड रखें। `--max`: body की अधिकतम लंबाई (default 22s)
- Emoji वीडियो में नहीं बनते (फ़ॉन्ट में नहीं हैं), वे अपने आप हट जाते हैं। Emoji कैप्शन/टाइटल में डालो।

यह "पहला ड्राफ़्ट" है। आवाज़, म्यूज़िक, zoom/shake के लिए नीचे वाला Claude प्रॉम्प्ट या CapCut।

### तरीका 1: Claude से एडिट (Claude Code, यही कंप्यूटर)
Claude Code खोलो (`~/Desktop/greedy-worm` फ़ोल्डर में) और नीचे वाला प्रॉम्प्ट पेस्ट करो।
Claude ffmpeg से वीडियो काटेगा, टेक्स्ट लगाएगा, end card बनाएगा।

```text
Edit a 9:16 vertical ad for my mobile game "Worm Clash: Snake Battle".

Source clip: work/ugc/raw/hunt_101.mp4 (1080x1920, 60 fps, with game audio)
Event timestamps: work/ugc/raw/hunt_101.json (read it; use the "kill" events for cuts)
Logo: art/branding/logo_source.png   Icon: art/branding/icon_source.png
Output: work/ugc/ads/ad3_killstreak_v1.mp4

Structure (total 18-22 s):
1. 0-2 s HOOK: open on the first kill moment (start 1 s before it). Big bold text at the top,
   white with thick black outline, centered, in the top 25% of the frame: "इसने सोचा बच जाएगा 💀"
   (use a font that supports Hindi, e.g. Noto Sans Devanagari Bold; emoji optional).
2. BODY: hard cuts between kills, each segment starts ~1.2 s before a kill and ends ~0.6 s after it.
   Show a kill counter "1", "2", "3"... in the top-right on each kill (pop-in scale animation).
   Brief 1.08x punch-in zoom for 0.25 s on each kill.
3. PAYOFF: the last kill / "UNSTOPPABLE!" moment, hold 1 s.
4. END CARD 2 s: dark background (#0E1A1C), logo centered, text "Worm Clash" and
   "Play Store पर FREE ▶" below it.
Audio: keep the game sounds at 100%; add no music unless I give a file. Fade audio out on the end card.
Keep 1080x1920, H.264, CRF 18, AAC 192k, 30 or 60 fps.
After rendering, extract 4 frames (hook, a kill, payoff, end card) and show them to me so we can check text
placement and safe areas (nothing important in the bottom 20% — Reels/Shorts UI covers it).
```

दूसरे ऐड के लिए बस ये बदलो: source clip, json में कौन सा इवेंट (kill / grew / creature_caught / perk),
hook टेक्स्ट, और output नाम। Ad 1–7 के hook ऊपर सेक्शन 3 में हैं।

**Voiceover जोड़ने का प्रॉम्प्ट:**
```text
Add my voiceover work/ugc/vo/ad3.m4a to work/ugc/ads/ad3_killstreak_v1.mp4.
Duck the game audio to 35% while I speak, keep it at 100% otherwise. Burn in Hindi captions from the
voiceover (transcribe it), 2-4 words at a time, bold white with black outline, middle of the screen
(around 60% height), word-by-word highlight in yellow. Save as ad3_killstreak_v1_vo.mp4.
```

**Reaction (फ़ॉर्मेट B) का प्रॉम्प्ट:**
```text
Make a reaction-style 9:16 ad: my face-cam video work/ugc/face/react1.mp4 in the top 40% (crop to fill,
centered on my face), gameplay work/ugc/raw/coil_115.mp4 in the bottom 60%, a thin white divider between.
Sync so my reaction lands on the first kill in coil_115.json. Use the audio from both (my voice on top).
Add the hook text "POV: तुमने 4 सांपों को फँसा दिया" over the divider for the first 2 s. End card as before.
```

### तरीका 2: CapCut (फ़ोन या PC, फ्री)
1. New project → क्लिप डालो → Canvas 9:16
2. पहले 2 सेकंड के लिए सबसे अच्छा पल शुरू में ले आओ (Split → drag)
3. Text → बड़ा, बोल्ड, सफ़ेद + काला outline, ऊपर 1/4 हिस्से में
4. Kill वाले पल पर: Effects → "Shake" या Zoom keyframe, Speed → Curve "Bullet"
5. Audio: गेम साउंड रखो + "ding"/"whoosh" sound effects; म्यूज़िक सिर्फ़ CapCut की commercial-safe लाइब्रेरी से
6. Auto captions (अगर आवाज़ डाली है)
7. Export: 1080p, 30/60 fps

### आवाज़ (VO)
- अपनी आवाज़ सबसे असली लगती है: फ़ोन का voice recorder, शांत कमरा, मुँह से 1 हाथ दूर।
- या ElevenLabs (कनेक्टेड है) से हिंदी AI आवाज़: Claude से बोलो "Generate a Hindi voiceover for this script with an excited young male gamer voice"।

### म्यूज़िक / कॉपीराइट
- पेड ऐड में Bollywood गाने या किसी का गाना **नहीं** (ऐड रिजेक्ट या स्ट्राइक)।
- फ्री: YouTube Audio Library, CapCut commercial library, Pixabay Music।
- ऑर्गेनिक Reels में Instagram की trending audio इस्तेमाल कर सकते हो (ऐप के अंदर से ही जोड़ो)।

---

## 5. कहाँ इस्तेमाल करें

| जगह | फ़ॉर्मेट | लंबाई | नोट |
|---|---|---|---|
| YouTube Shorts | 9:16 | 15–30s | रोज़ 1। टाइटल में "snake game", "#shorts" |
| Instagram Reels | 9:16 | 15–30s | वही वीडियो। trending audio ऐप में जोड़ो |
| Google App Campaign | 9:16 + 16:9 + 1:1 | 15–30s | YouTube पर unlisted अपलोड करके लिंक डालो। सबसे ज़रूरी पेड चैनल |
| Meta App Install ads | 9:16 (और 1:1) | 15–20s | हफ़्ता 3 से |
| Play Store promo video | **16:9** | 30s | `RES=1920x1080 HUD=full` से रिकॉर्ड, YouTube पर public/unlisted |
| WhatsApp Status / ग्रुप | 9:16 | 15–30s | दोस्त, कॉलेज ग्रुप। "खेलकर बताओ कैसा है" |
| Moj / Josh / ShareChat | 9:16 | 15–30s | ऑप्शनल, हिंदी ऑडियंस |

1:1 और 16:9 वर्ज़न बनाने का प्रॉम्प्ट:
```text
From work/ugc/ads/ad3_killstreak_v1.mp4 make a 1:1 (1080x1080) and a 16:9 (1920x1080) version.
For 16:9, put the vertical video in the center and fill the sides with a blurred, darkened copy of it;
move the hook text so it sits fully inside the frame. Save as _1x1.mp4 and _16x9.mp4.
```

---

## 6. टेस्ट कैसे करें कौन सा ऐड अच्छा है

- एक ही गेमप्ले, 3 अलग hooks = 3 वीडियो। Google App Campaign में तीनों डालो, 5–7 दिन बाद देखो कौन "Best"।
- Shorts/Reels पर देखो: **3 सेकंड पर कितने लोग रुके** (retention graph)। 60%+ अच्छा hook है।
- जीतने वाले hook को बाकी क्लिप पर भी लगाओ।
- नाम ऐसे रखो: `ad3_killstreak_hookB_v2.mp4`, ताकि याद रहे क्या टेस्ट हुआ।

---

## 7. क्रिएटर ब्रीफ़ (इन्फ़्लुएंसर को भेजने के लिए)

```text
Hi! मैं एक indie developer हूँ, मेरा गेम "Worm Clash: Snake Battle" Play Store पर है।
एक 20–30 सेकंड की Reel/Short चाहिए:
- अपना असली रिएक्शन (चेहरा दिखे तो बेहतर), गेम खेलते हुए
- पहले 2 सेकंड में सबसे मज़ेदार पल (kill या बड़ा सांप)
- अंत में बोलें: "Play Store पर Worm Clash सर्च करो" + बायो/कैप्शन में लिंक
- कैप्शन में #WormClash
बदले में: ₹____ / फ्री coins कोड। वीडियो मैं अपने ऐड में भी इस्तेमाल कर सकूँ (30 दिन), यह ठीक है?
```
आख़िरी लाइन ज़रूरी है: क्रिएटर का वीडियो पेड ऐड में चलाने से पहले लिखित में अनुमति लो।
