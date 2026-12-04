# Worm Clash: Snake Battle — 30 दिन का प्लान (30 Nov – 29 Dec 2026)

हर हफ़्ते दो ट्रैक साथ चलते हैं: **गेम सुधारना** (सुबह) और **प्रमोशन** (शाम)।
रोज़ ~1 घंटा प्रमोशन ज़रूरी है, बाकी समय गेम पर।

UGC वीडियो कैसे बनें, रिकॉर्ड कैसे हों, एडिट प्रॉम्प्ट: [UGC_ADS.md](UGC_ADS.md)

---

## सबसे पहले: नंबर जिन्हें रोज़ देखना है

बिना नापे प्रमोशन पर पैसा लगाना बेकार है। Play Console → Statistics में ये रोज़ नोट करो
(एक Google Sheet बना लो: तारीख, इंस्टॉल, अनइंस्टॉल, D1, रेटिंग, ऐड पर खर्च):

| नंबर | मतलब | लक्ष्य |
|---|---|---|
| D1 retention | पहले दिन खेलने वाले में से कितने अगले दिन लौटे | 30%+ (35% अच्छा) |
| D7 retention | 7वें दिन कितने लौटे | 8–12% |
| Session length | एक बार में कितनी देर खेला | 6+ मिनट |
| Crash-free users | Play Console → Android vitals | 99.5%+ |
| Store conversion | स्टोर पेज देखने वालों में से कितनों ने इंस्टॉल किया | 25–35% |
| CPI | एक इंस्टॉल का ऐड खर्च | अपने डैशबोर्ड से देखो, D1 के साथ मिलाकर |

नियम: **D1 30% से नीचे हो तो पेड ऐड पर बड़ा पैसा मत लगाओ।** पहले गेम ठीक करो, फिर स्केल करो।

---

## हफ़्ता 1 (30 Nov – 6 Dec): स्थिर करो और नापना शुरू करो

### गेम
- [ ] v15 (2.0.4) फ़ोन पर 5–6 राउंड खेलकर टेस्ट करो (food कम, bots 25% कम तेज़, Red Zone cut)। जो खटके, लिखो।
- [ ] v16 creatures (Piggy, Slime, Loot Crab) की असली आर्ट: प्रॉम्प्ट `art/PROMPTS_creatures.md` में हैं,
      PNG `godot-snake/creatures/<id>/<variant>.png` में डालो। Placeholder आकार ऐड में नहीं दिखने चाहिए।
- [ ] Analytics जोड़ो (Firebase Analytics + Crashlytics, दोनों फ्री)। ये इवेंट भेजो:
      `round_start`, `round_end` (length, rank, kills, death_cause, seconds), `skin_equip`, `ad_watched` (कहाँ),
      `revive_used`, `tutorial_done`। इसके बिना पता नहीं चलेगा लोग कहाँ छोड़ते हैं।
- [ ] पहला राउंड (FTUE): नया खिलाड़ी पहले राउंड में 60 सेकंड से पहले न मरे। पहले राउंड में bots नरम रखो।
- [ ] 2.0.5 रिलीज़: ऊपर का सब + creatures। Closed testing में 2 दिन, फिर production।

### प्रमोशन
- [ ] UGC रॉ क्लिप तैयार हैं (मैंने रिकॉर्ड कर दिए): `work/ugc/raw/`। इनसे पहले 3 ऐड एडिट करो (UGC_ADS.md)।
- [ ] चैनल बनाओ/सेट करो: YouTube चैनल "Worm Clash", Instagram पेज, (Moj / Josh ऑप्शनल)।
      बायो में Play Store लिंक। एक ही नाम और आइकन हर जगह।
- [ ] ASO (स्टोर पेज):
  - Title (30 अक्षर): `Worm Clash: Snake Battle .io` या `Worm Clash: Snake io Battle`
  - Short description (80): `Eat, grow & trap other snakes! Become the biggest worm in the arena 🐍👑`
  - Full description में ये शब्द नैचुरल तरीके से 3–4 बार: snake game, worm game, snake io, offline snake game,
    slither, worm battle, snake.io
  - **Promo video:** लैंडस्केप 16:9 YouTube वीडियो (30 सेकंड) Play listing में डालो, इससे conversion बढ़ता है।
    लैंडस्केप क्लिप: `RES=1920x1080 HUD=full tools/ugc/record.sh hunt 101`
  - स्क्रीनशॉट: पहले 2 स्क्रीनशॉट पर बड़ा टेक्स्ट ("TRAP THEM ALL!", "BECOME THE KING")।
- [ ] रोज़ 1 Short + 1 Reel पोस्ट करना शुरू (हफ़्ते के 7 क्लिप UGC_ADS.md में हैं)।

---

## हफ़्ता 2 (7 – 13 Dec): लोगों को वापस लाओ (Retention)

### गेम
- [ ] Daily missions (3 रोज़): "5 worms को takedown करो", "10,000 length बनाओ", "Loot Crab पकड़ो"। इनाम: coins।
- [ ] Login streak: 7 दिन का कैलेंडर, 7वें दिन एक skin (या skin piece)।
- [ ] Push notifications (Firebase Cloud Messaging): शाम 7–9 बजे, दिन में 1 से ज़्यादा नहीं।
      "Loot Crab is out! 🦀 Catch it before others do" जैसे।
- [ ] Analytics देखो: लोग सबसे ज़्यादा कहाँ मरते हैं (death_cause), पहला राउंड कितने सेकंड का है।
      अगर पहले 2 मिनट में ज़्यादा लोग छोड़ रहे हैं तो bots और नरम करो।
- [ ] Rating prompt: अच्छे राउंड के बाद (NEW BEST या #1) Google In-App Review API। हारने के बाद कभी नहीं।

### प्रमोशन
- [ ] छोटे क्रिएटर (5k–50k फ़ॉलोअर, Instagram/YouTube गेमिंग, हिंदी) को DM करो: 20 लोगों को मैसेज, 3–5 हाँ कहेंगे।
      ऑफ़र: ₹500–2,000 प्रति रील या फ्री coins/skin कोड। उन्हें ब्रीफ़ दो (UGC_ADS.md का "क्रिएटर ब्रीफ़")।
- [ ] **Google App Campaign** (Google Ads → App promotion → Installs) शुरू करो:
  - बजट: ₹500–1,000/दिन, देश: India, भाषा: Hindi + English
  - Assets: 5 टेक्स्ट लाइन, 3+ वीडियो (YouTube पर unlisted अपलोड: 9:16, 16:9, 1:1), 5 इमेज
  - पहले 7 दिन बजट या टारगेट मत बदलो (learning phase)
- [ ] Reddit पर एक पोस्ट: r/IndieDev या r/indiegames पर "मैंने यह गेम बनाया" वाली dev-story + GIF (हर subreddit के नियम पढ़कर)।

---

## हफ़्ता 3 (14 – 20 Dec): कमाई और शेयर करना

### गेम
- [ ] Rewarded ads की जगहें जाँचो: revive, coins x2 राउंड के बाद, daily spin। Interstitial हर 3 राउंड से ज़्यादा नहीं।
- [ ] Shop वापस चालू (real-money) अगर billing टेस्ट हो गया: एक सस्ता "Starter Pack" ₹49–79 (coins + 1 legendary skin)।
- [ ] **Share a kill:** राउंड के बाद "Share" बटन जो स्क्रीनशॉट/छोटा क्लिप + Play Store लिंक WhatsApp पर भेजे।
      हिंदुस्तान में WhatsApp शेयर सबसे सस्ता प्रमोशन है।
- [ ] Referral: दोस्त को कोड भेजो, दोनों को 500 coins।

### प्रमोशन
- [ ] Google App Campaign के नतीजे देखो: कौन सा वीडियो सबसे अच्छा चला ("Best" लेबल)। कमज़ोर वीडियो हटाकर
      उसी स्टाइल के 2 नए वीडियो डालो।
- [ ] D1 30%+ है तो बजट 20–30% बढ़ाओ (एक बार में ज़्यादा नहीं)।
- [ ] Meta (Instagram/Facebook) App Install campaign: ₹500/दिन टेस्ट, वही UGC वीडियो। 5 दिन चलाकर Google से तुलना करो।
- [ ] सबसे अच्छी Reel को ₹200–300 से "Boost" करके देखो।

---

## हफ़्ता 4 (21 – 29 Dec): क्रिसमस / न्यू ईयर इवेंट

### गेम
- [ ] Event update (2.1.0) 22 Dec तक लाइव:
  - 1–2 limited skins: "Santa Worm" / "Snowman Worm" (SKIN_STANDARD के हिसाब से, गोल छोटा सिर)
  - Snow floor theme, गिफ़्ट-बॉक्स food, Loot Crab की जगह "Gift Crab"
  - 31 Dec तक login करने पर फ्री event skin
- [ ] Play Console → **Promotional content (LiveOps)** में event डालो: यह स्टोर में फ्री में दिखता है।

### प्रमोशन
- [ ] Event के 3 ऐड: नया skin दिखाओ ("Free Santa skin, सिर्फ़ 31 Dec तक")। समय-सीमा वाले ऐड अच्छे चलते हैं।
- [ ] सबसे अच्छे 2 ऐड पर ज़्यादा बजट, बाकी बंद।
- [ ] 29 Dec: पूरे महीने का हिसाब: कुल इंस्टॉल, CPI, D1/D7, कौन सा चैनल सबसे सस्ता। अगले महीने का प्लान उसी पर।

---

## रोज़ का रूटीन (प्रमोशन, ~1 घंटा)

| समय | काम |
|---|---|
| 10 मिनट | Play Console + Ads डैशबोर्ड, Sheet में नंबर |
| 20 मिनट | 1 नया वीडियो एडिट/पोस्ट (Shorts + Reels, एक ही वीडियो दोनों पर) |
| 15 मिनट | कमेंट्स और Play Store reviews का जवाब (हर review का, ख़ासकर 1–3 स्टार) |
| 15 मिनट | क्रिएटर्स को DM / नए आइडिया नोट करना |

पोस्ट का समय: शाम 6–9 बजे (IST)। हैशटैग: `#snakegame #wormsgame #mobilegaming #snakeio #gaming #shorts`

## क्या नहीं करना
- ऐसा कुछ ऐड में न दिखाओ जो गेम में नहीं होता (Google/Meta ऐसे ऐड रिजेक्ट करते हैं और लोग अनइंस्टॉल करते हैं)।
  हमारे क्लिप असली गेम इंजन से हैं, बस राउंड सेट किया गया है। "मैं कभी नहीं मरता" जैसे दावे मत करो।
- नकली reviews या खरीदे हुए इंस्टॉल नहीं: Play Store अकाउंट बैन हो सकता है।
- एक साथ 5 चैनल पर पैसा मत लगाओ। पहले Google App Campaign, वह चल जाए तब Meta।
- TikTok भारत में बंद है, उसकी जगह YouTube Shorts और Instagram Reels।
