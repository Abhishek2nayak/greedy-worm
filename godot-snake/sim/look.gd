class_name Look
extends RefCounted
## A worm's appearance. Port of sim/Look.kt (ids are stable save keys).

enum Pattern { BANDS, FADE }
enum Face { ROUND, SLEEPY, GOOGLY, GLASSES, SPARKLE, TALL, SMIRK }
enum Marks { NONE, SCALES, DIAMONDS, STRIPES, SPOTS, SPINES, STARS }
enum Crest { WORM, VIPER, COBRA, DRAGON, TIGER, DOG }
enum Rarity { COMMON, RARE, EPIC, LEGENDARY }
const RARITY_COLOR := [Color8(0x8A, 0x90, 0xA8), Color8(0x2E, 0x9B, 0xFF), Color8(0xB5, 0x4B, 0xFF), Color8(0xFF, 0xB2, 0x1F)]
const RARITY_NAME := ["COMMON", "RARE", "EPIC", "LEGENDARY"]
const FADE_STEPS := 8

var id := -1
var title := ""
var colors: PackedColorArray
var pattern := Pattern.FADE
var band := 3
var marks := Marks.SCALES
var crest := Crest.WORM
var accent: Color
var price := 0
var snout := 0.0
## Skins drawn as one smooth tube in Kotlin (they carry Parts or Vec). Kept as a flag since those parts aren't ported.
var tube := false
var face := -1
## Skin Studio worm: [head, body, tail, hue] or empty.
var kitbash: Array = []
## New-engine skin this entry stands for (SkinLibrary name), or "". Such entries exist so the Skins screen, shop and
## saves keep working on plain Look ids; their art comes from the skin, not from this Look.
var skin_name := ""
## "snake" or "worm", from the skin (Skins screen sections).
var category := "snake"
var rarity_fixed := -1
## A cheap first-buy skin (skin.yaml `starter: true`): tagged STARTER like the free ones.
var starter := false


static func c(argb: int) -> Color:
	return Color8((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF)


static func mix(a: Color, b: Color, t: float) -> Color:
	return Color(a.r + (b.r - a.r) * t, a.g + (b.g - a.g) * t, a.b + (b.b - a.b) * t, 1.0)


static func make(id_: int, title_: String, cols: Array, pattern_: int, opts := {}) -> Look:
	var l := Look.new()
	l.id = id_
	l.title = title_
	l.colors = PackedColorArray()
	for v in cols:
		l.colors.append(c(v))
	l.pattern = pattern_
	l.band = opts.get("band", 3)
	l.marks = opts.get("marks", Marks.SCALES)
	l.crest = opts.get("crest", Crest.WORM)
	l.accent = c(opts["accent"]) if opts.has("accent") else mix(l.colors[0], Color.BLACK, 0.55)
	l.price = opts.get("price", 0)
	l.snout = opts.get("snout", 0.0)
	l.tube = opts.get("tube", false)
	l.face = opts.get("face", -1)
	return l


func face_for(seed: int) -> int:
	return face if face >= 0 else posmod(seed * 7 + id * 3, 7)


func is_snake_head() -> bool:
	return crest == Crest.VIPER or crest == Crest.COBRA or crest == Crest.DRAGON


func rarity() -> int:
	if rarity_fixed >= 0:
		return rarity_fixed
	if price <= 600:
		return Rarity.COMMON
	if price <= 1200:
		return Rarity.RARE
	if price <= 2000:
		return Rarity.EPIC
	return Rarity.LEGENDARY


func color_at(i: int, count: int) -> Color:
	if pattern == Pattern.BANDS:
		return colors[(i / band) % colors.size()]
	var t := 0.0 if count <= 1 else float(i * FADE_STEPS / (count - 1)) / FADE_STEPS
	var pos := t * (colors.size() - 1)
	var k := mini(int(pos), colors.size() - 2)
	return mix(colors[k], colors[k + 1], pos - k)


const CUSTOM_ID := 100
const STARTER_ID := 32
const READY := [32, 46, 33, 31, 36, 40, 43, 0, 1, 47, 48, 49, 50, 51, 52]
const BOSS_LOOKS := [40, 43, 44, 45, 36]
const WILD := [0xFFFF6B6B, 0xFFFFA94D, 0xFFFFD43B, 0xFF8CE99A, 0xFF38D9A9, 0xFF4DABF7, 0xFF748FFC, 0xFFDA77F2,
	0xFFF783AC, 0xFFE9ECEF, 0xFF495057, 0xFF20C997]
const WILD_MARKS := [Marks.SCALES, Marks.SCALES, Marks.DIAMONDS, Marks.STRIPES, Marks.SPOTS, Marks.NONE]

static var _all: Array = []
static var custom: Look
static var _skin_looks := {}
## Ids from here up belong to new-engine skins (skin.yaml id); the sim treats them as the starter look.
const SKIN_ID_MIN := 101


static func all() -> Array:
	if _all.is_empty():
		_build()
	return _all


static func by_id(id_: int) -> Look:
	if id_ == CUSTOM_ID:
		all()
		return custom
	if id_ >= SKIN_ID_MIN:
		var sk: Look = skin_looks_by_id().get(id_)
		if sk:
			return sk
	var list := all()
	return list[id_] if id_ >= 0 and id_ < list.size() else list[0]


## What the Skins screen sells: the new-engine skins only (the old catalog is retired; bots still use it).
static func shop() -> Array:
	return skin_looks_by_id().values()


static func skin_looks_by_id() -> Dictionary:
	if _skin_looks.is_empty():
		for sk: SkinDef in SkinLibrary.all():
			var pal: Dictionary = sk.data.get("palette", {})
			var a := Color.html(str(pal.get("primary", "#ffffff")))
			var b := Color.html(str(pal.get("secondary", pal.get("primary", "#ffffff"))))
			var l := make(sk.id, sk.title, [a.to_argb32(), b.to_argb32()], Pattern.FADE, {"price": 0 if sk.data.get("free", false) else sk.price})
			l.skin_name = sk.name
			l.category = sk.category
			l.rarity_fixed = ["common", "rare", "epic", "legendary"].find(sk.rarity)
			l.starter = bool(sk.data.get("starter", false)) or l.price == 0
			_skin_looks[sk.id] = l
	return _skin_looks


static func wild(rng: RandomNumberGenerator) -> Look:
	if rng.randf() < 0.35:
		return by_id(READY[rng.randi() % READY.size()])
	var a: int = WILD[rng.randi() % WILD.size()]
	var b: int = WILD[rng.randi() % WILD.size()]
	if b == a:
		b = WILD[(WILD.find(a) + 3) % WILD.size()]
	var m: int = WILD_MARKS[rng.randi() % WILD_MARKS.size()]
	if rng.randi() % 2 == 0:
		return make(-1, "", [a, b], Pattern.BANDS, {"band": 2 + rng.randi() % 3, "marks": m})
	return make(-1, "", [a, b], Pattern.FADE, {"marks": m})


## The Studio worm, rebuilt whenever the player's kit changes.
static func set_custom(head: int, body: int, tail: int, hue: int) -> void:
	all()
	custom = make(CUSTOM_ID, "My Worm", [0xFFB54BFF, 0xFF1FA2FF], Pattern.FADE, {"marks": Marks.NONE, "tube": true})
	custom.kitbash = [head, body, tail, hue]
	custom.snout = by_id(head).snout


static func _build() -> void:
	var B := Pattern.BANDS
	var F := Pattern.FADE
	var L := [
		make(0, "Sunny Stripe", [0xFFFFC83D, 0xFFFF8A1F], B, {"band": 3, "face": Face.ROUND}),
		make(1, "Ocean Glow", [0xFF2EE6D6, 0xFF1FA2FF, 0xFF2547EB], F, {"face": Face.SPARKLE}),
		make(2, "Berry Blast", [0xFFB54BFF, 0xFFFF4FA3, 0xFFFFD1F0], B, {"band": 2, "face": Face.GOOGLY}),
		make(3, "Jungle Python", [0xFF8FB339, 0xFF5E7D1E], F, {"marks": Marks.DIAMONDS, "accent": 0xFF2E3B12, "price": 400, "face": Face.SLEEPY}),
		make(4, "Coral Snake", [0xFFE53935, 0xFF1A1A1A, 0xFFFFD54F, 0xFF1A1A1A], B, {"band": 2, "marks": Marks.NONE, "accent": 0xFF1A1A1A, "price": 600, "face": Face.SMIRK}),
		make(5, "Royal Tiger", [0xFFFF9A2E, 0xFFFF7A12], F, {"marks": Marks.STRIPES, "crest": Crest.TIGER, "accent": 0xFF1A1208, "price": 900}),
		make(6, "Good Boy", [0xFFE8C48A, 0xFFF6E7C8], F, {"marks": Marks.SPOTS, "crest": Crest.DOG, "accent": 0xFF6B3E1E, "price": 900}),
		make(7, "Snow Leopard", [0xFFEEF1F4, 0xFFC4CBD3], F, {"marks": Marks.SPOTS, "crest": Crest.TIGER, "accent": 0xFF4A4F57, "price": 1200}),
		make(8, "Midnight Cobra", [0xFF3A2A5C, 0xFF17121F], F, {"marks": Marks.SCALES, "crest": Crest.COBRA, "accent": 0xFFC08CFF, "price": 1500}),
		make(9, "Galaxy Naag", [0xFF4A1A8C, 0xFF2A0F5C, 0xFFB04DFF], F, {"marks": Marks.STARS, "accent": 0xFFFFFFFF, "price": 4000}),
		make(10, "Fire Dragon", [0xFFE0281E, 0xFFFF7A1A], F, {"marks": Marks.SPINES, "crest": Crest.DRAGON, "accent": 0xFFFFD43B, "price": 2500, "snout": 1.2}),
		make(11, "Frost Dragon", [0xFF4DD0E1, 0xFF1E5BD8], F, {"marks": Marks.SPINES, "crest": Crest.DRAGON, "accent": 0xFFE0F7FF, "price": 2500}),
		make(12, "Candy Cane", [0xFFE8283C, 0xFFFFF4F4], B, {"band": 2, "marks": Marks.NONE, "price": 300, "face": Face.TALL}),
		make(13, "Tiranga", [0xFFFF9933, 0xFFF7F7F2, 0xFF138808], B, {"band": 3, "marks": Marks.NONE, "price": 500, "face": Face.SPARKLE}),
		make(14, "Bumblebee", [0xFFFFC61A, 0xFF2A2A2A], B, {"band": 3, "marks": Marks.NONE, "price": 400, "face": Face.GLASSES}),
		make(15, "Ocean Wave", [0xFFFF8A1F, 0xFFF4F8FA, 0xFF22C6E8], B, {"band": 2, "marks": Marks.NONE, "price": 500, "face": Face.GOOGLY}),
		make(16, "Zebra", [0xFFF2F2F2, 0xFF222222], B, {"band": 2, "marks": Marks.NONE, "price": 600, "face": Face.SLEEPY}),
		make(17, "Watermelon", [0xFFE8344A, 0xFFE8344A, 0xFFE8344A, 0xFFE8344A, 0xFF1E7B34, 0xFF8BD45A], B, {"band": 2, "marks": Marks.SPOTS, "accent": 0xFF1A1A1A, "price": 700, "face": Face.ROUND}),
		make(18, "Rainbow", [0xFFE53935, 0xFFFF8F1F, 0xFFFFD43B, 0xFF4CC94C, 0xFF2EA8FF, 0xFF5B5BE8, 0xFFB04DE8], B, {"band": 3, "marks": Marks.NONE, "price": 1000, "face": Face.SPARKLE}),
		make(19, "Doomsday", [0xFF2E1414, 0xFF120808], F, {"marks": Marks.NONE, "accent": 0xFFFF2A1A, "price": 5000, "tube": true}),
		make(20, "Arrow Rush", [0xFF22E39A, 0xFF0A6F6A], F, {"marks": Marks.NONE, "accent": 0xFF3DFFB0, "price": 3500, "tube": true}),
		make(21, "Jugaad Auto", [0xFFFFC83D, 0xFF1E1E24], B, {"band": 3, "marks": Marks.NONE, "accent": 0xFFFFB21F, "price": 3500, "tube": true}),
		make(22, "Six Hitter", [0xFFF4F1E6, 0xFF1F3FA8], B, {"band": 3, "marks": Marks.NONE, "accent": 0xFF4FA3FF, "price": 3000, "tube": true}),
		make(23, "Trishul Tandav", [0xFF2D40A0, 0xFF121A4D], F, {"marks": Marks.NONE, "accent": 0xFFFFC83D, "price": 4000, "tube": true}),
		make(24, "Kaanta King", [0xFF4A8C2F, 0xFF2C5C1C], B, {"band": 3, "marks": Marks.NONE, "accent": 0xFF9CFF4A, "price": 3000, "tube": true}),
		make(25, "Bijli Bolt", [0xFF1E7BFF, 0xFF0B3FB0], F, {"marks": Marks.NONE, "accent": 0xFF3DE0FF, "price": 3500}),
		make(26, "Diwali Patakha", [0xFFE8283C, 0xFFFFB21F], B, {"band": 3, "marks": Marks.NONE, "accent": 0xFFFFCF3D, "price": 3000, "tube": true}),
		make(27, "Meow Meow", [0xFFFF7AC8, 0xFF7A5CFF], F, {"marks": Marks.NONE, "accent": 0xFFFFE0F2, "price": 2200, "tube": true}),
		make(28, "Alien Bhai", [0xFF3DD68C, 0xFF14532D], F, {"marks": Marks.NONE, "accent": 0xFFB8FF3D, "price": 2500, "tube": true}),
		make(29, "Baby Boy", [0xFF7CC0F2, 0xFF5AA6E6], F, {"marks": Marks.SPOTS, "accent": 0xFFFFFFFF, "price": 0}),
		make(30, "Surya Dev", [0xFFFFA21F, 0xFFFF6A12], F, {"marks": Marks.NONE, "accent": 0xFFFFE680, "price": 4500}),
		make(31, "Cherry Racer", [0xFFD90B30, 0xFFFFE8BC], B, {"marks": Marks.NONE, "accent": 0xFFFF3F60, "price": 2500, "snout": 0.9}),
		make(32, "Doodle Blue", [0xFF27BCEE, 0xFF75DCFF], F, {"marks": Marks.NONE, "accent": 0xFFFFFFFF, "price": 0, "snout": 0.73}),
		make(33, "Doodle Orange", [0xFFFF5815, 0xFFFF8B28], F, {"marks": Marks.NONE, "accent": 0xFFFFF0C8, "price": 0, "snout": 0.4}),
		make(34, "Geometric", [0xFF15DDE8, 0xFF6230D9, 0xFFFF729D], B, {"marks": Marks.DIAMONDS, "accent": 0xFF33EFFF, "price": 3500, "snout": 0.9}),
		make(35, "Orange Crab", [0xFFFF831F, 0xFFFFB64C], F, {"marks": Marks.SCALES, "accent": 0xFFFFDA73, "price": 2500, "snout": 0.53}),
		make(36, "Pink Python", [0xFFE9368B, 0xFFFFB5D2], F, {"marks": Marks.SPOTS, "accent": 0xFFFFD4E5, "price": 3000, "snout": 0.9}),
		make(37, "Retro LCD", [0xFF393510, 0xFF68601C], B, {"marks": Marks.NONE, "accent": 0xFFCEC146, "price": 2200, "snout": 0.32}),
		make(38, "Sharkbite", [0xFF214A78, 0xFF85C5E8], F, {"marks": Marks.NONE, "accent": 0xFFD9F3FF, "price": 3500, "snout": 0.9}),
		make(39, "Soldier Armor", [0xFF5B623B, 0xFFA6A06A], F, {"marks": Marks.SCALES, "accent": 0xFFFFBB39, "price": 3000, "snout": 0.53}),
		make(40, "Magma Titan", [0xFF3A2620, 0xFFFF7A1A], F, {"marks": Marks.NONE, "accent": 0xFFFFB13D, "price": 4000, "snout": 0.9}),
		make(41, "Frost Wyrm", [0xFF7FD8FF, 0xFFE6F8FF], F, {"marks": Marks.NONE, "accent": 0xFFFFFFFF, "price": 4000, "snout": 0.9}),
		make(42, "Piranha Commander", [0xFF4A5560, 0xFFD8262E], F, {"marks": Marks.NONE, "accent": 0xFFFFC23D, "price": 4000, "snout": 1.16}),
		make(43, "Astro Mech", [0xFFE8ECF2, 0xFF3DE8FF], F, {"marks": Marks.NONE, "accent": 0xFF3DE8FF, "price": 4000, "snout": 1.41}),
		make(44, "Jungle Python", [0xFF6B7D3A, 0xFFD4B86A], F, {"marks": Marks.DIAMONDS, "accent": 0xFFF0E8C8, "price": 2500, "snout": 0.61}),
		make(45, "Sapphire Scale", [0xFF1B3FC8, 0xFF2E86F0], F, {"marks": Marks.SCALES, "accent": 0xFF8FD2FF, "price": 3000}),
		make(46, "Tiffin Titan", [0xFF19C3C0, 0xFFE8731C, 0xFFE8283C], B, {"band": 2, "marks": Marks.NONE, "accent": 0xFFE6E8F0, "price": 3500}),
		make(47, "Kitsune", [0xFFF2E0E8, 0xFFE82040], F, {"marks": Marks.NONE, "accent": 0xFFE82040, "price": 3500}),
		make(48, "Van Devta", [0xFF1A5AFF, 0xFF3DE8C8], F, {"marks": Marks.NONE, "accent": 0xFF3DE8C8, "price": 4000}),
		make(49, "Shaitan", [0xFF2A1A30, 0xFFE040FF], F, {"marks": Marks.NONE, "accent": 0xFFE040FF, "price": 4500}),
		make(50, "Frosty Penguin", [0xFF2A3040, 0xFFE8E8F0], F, {"marks": Marks.NONE, "accent": 0xFF80D0FF, "price": 3000}),
		make(51, "Cutting Chai", [0xFFD48A30, 0xFFF0C870], F, {"marks": Marks.NONE, "accent": 0xFF8B5A10, "price": 3500}),
		make(52, "Sone Ka Ajgar", [0xFFF0B020, 0xFFFFD860], F, {"marks": Marks.NONE, "accent": 0xFFF0B020, "price": 5000}),
	]
	_all = L
	custom = make(CUSTOM_ID, "My Worm", [0xFFB54BFF, 0xFF1FA2FF], F, {"marks": Marks.NONE, "tube": true})
