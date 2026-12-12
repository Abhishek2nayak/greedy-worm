class_name PelletPainter
extends RefCounted
## Food, coins, flasks and treats, plus pellets flying into the mouth that ate them. Port of paint/PelletPainter.kt.

const FLIGHT_TIME := 0.14
const STRIDE := 8

var foods: Array[Texture2D] = []
var flasks: Array[Texture2D] = []
var treats: Array[Texture2D] = []
var coin: Texture2D
var halo_tex: Texture2D

## Flights: [active, x, y, who, morsel, art, worth, t] in parallel arrays.
var _f_active: Array[bool] = []
var _f := PackedFloat32Array()
var _next := 0
var _buckets := {}
var native := false


func _init() -> void:
	for n in Art.FOODS:
		foods.append(Art.tex(n))
	for n in Perk.FLASK_ART:
		flasks.append(Art.tex(n))
	for n in Treat.ART:
		treats.append(Art.tex(n))
	coin = Art.tex("coin")
	halo_tex = Art.tex("drop_glow")
	_f_active.resize(96)
	_f_active.fill(false)
	_f.resize(96 * 7)


## v15: food that fits the arena. Each floor keeps only the foods whose colours suit it (warm fruit and sweets on
## lava, cool and fresh ones in the lagoon), repeated to fill all 20 art slots so the sim's art indices still work.
const THEME_FOODS := {
	"LAVA": ["food_00", "food_01", "food_02", "food_03", "food_05", "food_06", "food_07", "food_09", "food_15"],
	"LAGOON": ["food_12", "food_16", "food_17", "food_10", "food_11", "food_13", "food_14", "food_04", "food_08", "food_gummy_bear"],
	# Wild Garden: berries and seeds, and insects (GARDEN_CRITTERS says which slots walk, hop or fly). Exactly 20, so
	# every art index keeps its own food.
	"GARDEN": ["gfood_berry_red", "gfood_berry_blue", "gfood_seed", "gfood_berry_red", "gfood_ladybug", "gfood_berry_blue",
		"gfood_seed", "gfood_caterpillar", "gfood_berry_red", "gfood_cricket", "gfood_seed", "gfood_berry_blue",
		"gfood_firefly", "gfood_ladybug", "gfood_berry_red", "gfood_seed", "gfood_berry_blue", "gfood_caterpillar",
		"gfood_cricket", "gfood_beetle_gold"],
}


## Garden critters, per THEME_FOODS["GARDEN"] slot: how the food moves (0 still, 1 crawl, 2 hop away, 3 flutter,
## 4 run away), how much more it is worth, and how often it is kept when picked (the golden beetle is rare).
const CRITTERS := {
	"GARDEN": {
		"ladybug": [1, 2.0, 1.0], "caterpillar": [1, 2.5, 1.0], "cricket": [2, 3.0, 1.0],
		"firefly": [3, 3.0, 1.0], "beetle_gold": [4, 12.0, 0.2],
	},
}


## [moves, worth, keep] for WormSim.set_critters (empty arrays on floors without critters).
static func critters(floor_key: String) -> Array:
	floor_key = FloorPainter.FOOD_FROM.get(floor_key, floor_key)
	var moves := PackedInt32Array()
	var worth := PackedFloat32Array()
	var keep := PackedFloat32Array()
	if CRITTERS.has(floor_key):
		var table: Dictionary = CRITTERS[floor_key]
		for n: String in THEME_FOODS[floor_key]:
			var row: Array = table.get(n.trim_prefix("gfood_"), [0, 1.0, 1.0])
			moves.append(row[0])
			worth.append(row[1])
			keep.append(row[2])
	return [moves, worth, keep]


func theme(floor_key: String) -> void:
	floor_key = FloorPainter.FOOD_FROM.get(floor_key, floor_key)
	var names: Array = THEME_FOODS.get(floor_key, Art.FOODS)
	foods.clear()
	for k in Art.FOODS.size():
		foods.append(Art.tex(names[k % names.size()]))


func launch(x: float, y: float, who: int, morsel: int, art: int, worth: float) -> void:
	var i := _next
	_next = (_next + 1) % 96
	_f_active[i] = true
	var o := i * 7
	_f[o] = x; _f[o + 1] = y; _f[o + 2] = who; _f[o + 3] = morsel; _f[o + 4] = art; _f[o + 5] = worth; _f[o + 6] = 0.0


func tick(dt: float) -> void:
	for i in 96:
		if _f_active[i]:
			_f[i * 7 + 6] += dt
			if _f[i * 7 + 6] >= FLIGHT_TIME:
				_f_active[i] = false


func clear() -> void:
	_f_active.fill(false)


static func size_of(kind: int, worth: float) -> float:
	match kind:
		Pantry.FOOD: return 46.0 + 6.0 * log(worth + 1.0)
		Pantry.DROP: return minf(104.0, 48.0 + 11.0 * log(worth + 1.0))
		Pantry.COIN: return 72.0
		Pantry.FLASK: return 88.0
		_: return 78.0


## Hands the pellet textures and the two world-space canvas items (halos below, items above) to the native renderer,
## which then draws every resting pellet; this painter keeps only the flights into mouths.
func setup_native(sim: WormSim, halo_item: RID, item_item: RID) -> void:
	native = true
	var rid := func(list: Array) -> Array[RID]:
		var out: Array[RID] = []
		for t: Texture2D in list:
			out.append(t.get_rid() if t else RID())
		return out
	sim.pellet_setup(rid.call(foods), rid.call(flasks), rid.call(treats), coin.get_rid() if coin else RID(),
		halo_tex.get_rid() if halo_tex else RID(), halo_item, item_item)


## `heads` maps snake index -> Vector2 head position for alive worms (for flights).
func draw(c: CanvasItem, sim: WormSim, v: WormView, heads: Dictionary) -> void:
	if native:
		_flights(c, v, heads)
		return
	var now := sim.clock()
	var pad := 160.0
	var data := sim.pellets_in(v.left - pad, v.top - pad, v.right + pad, v.bottom + pad)
	var n := data.size() / STRIDE
	for j in n:
		var o := j * STRIDE
		var x := data[o]
		var y := data[o + 1]
		var kind := int(data[o + 2])
		var art := int(data[o + 3])
		var worth := data[o + 4]
		var age := now - data[o + 5]
		var grow := minf(1.0, age / Tune.PELLET_GROW_IN)
		var left := data[o + 6] - now
		if left < 2.0:
			grow *= maxf(0.0, left / 2.0)
		var wob := data[o + 7]
		var bob := sin(now * 2.2 + wob)
		if kind == Pantry.DROP:
			_halo(c, v, x, y, size_of(kind, worth) * 1.5 * grow, now + wob)
		if kind == Pantry.FLASK and art == Perk.FEAST10:
			_halo(c, v, x, y, 250.0 * grow, now * 2.0)
		if kind == Pantry.TREAT:
			_halo(c, v, x, y, size_of(kind, 0.0) * 1.6 * grow, now + wob)
		# Items wait in per-texture buckets so the GPU gets one batch per texture, not one per pellet.
		var key := kind * 64 + art
		var b: PackedFloat32Array = _buckets.get(key, PackedFloat32Array())
		b.append_array([kind, art, worth, x, y + bob * 3.0, grow, bob * 6.0])
		_buckets[key] = b
	for key in _buckets:
		var b: PackedFloat32Array = _buckets[key]
		for q in range(0, b.size(), 7):
			_item(c, v, int(b[q]), int(b[q + 1]), b[q + 2], b[q + 3], b[q + 4], b[q + 5], b[q + 6], 1.0)
	_buckets.clear()
	_flights(c, v, heads)


func _flights(c: CanvasItem, v: WormView, heads: Dictionary) -> void:
	for i in 96:
		if not _f_active[i]:
			continue
		var o := i * 7
		var k := _f[o + 6] / FLIGHT_TIME
		var fx := _f[o]
		var fy := _f[o + 1]
		var target: Vector2 = heads.get(int(_f[o + 2]), Vector2(fx, fy))
		var x := fx + (target.x - fx) * k
		var y := fy + (target.y - fy) * k
		if v.visible(x, y, 80.0):
			_item(c, v, int(_f[o + 3]), int(_f[o + 4]), _f[o + 5], x, y, 1.0 - k * 0.6, 0.0, 1.0 - k)


func _halo(c: CanvasItem, v: WormView, x: float, y: float, size: float, phase: float) -> void:
	if halo_tex == null:
		return
	var s := size * 0.5 * (0.94 + 0.06 * sin(phase * 3.0)) * v.scale
	if s < 2.0:
		return
	c.draw_texture_rect(halo_tex, Rect2(v.sx(x) - s, v.sy(y) - s, s * 2.0, s * 2.0), false, Color(1, 1, 1, 200.0 / 255.0))


func _item(c: CanvasItem, v: WormView, kind: int, art: int, worth: float, x: float, y: float, grow: float, tilt: float, alpha: float) -> void:
	var bmp: Texture2D = null
	match kind:
		Pantry.FOOD, Pantry.DROP: bmp = foods[art] if art < foods.size() else null
		Pantry.COIN: bmp = coin
		Pantry.FLASK: bmp = flasks[art] if art < flasks.size() else null
		_: bmp = treats[art] if art < treats.size() else null
	var half := size_of(kind, worth) * 0.5 / Art.ITEM_FILL * grow * v.scale
	if half < 0.8:
		return
	var px := v.sx(x)
	var py := v.sy(y)
	if bmp == null:
		var col := Color8(0xFF, 0x8A, 0x65)
		if kind == Pantry.COIN:
			col = Color8(0xFF, 0xC8, 0x3D)
		elif kind == Pantry.FLASK:
			col = Perk.TINT[art]
		Art.circle(c, px, py, half * Art.ITEM_FILL, Color(col, alpha))
		return
	var mod := Color(1, 1, 1, alpha)
	# The wobble is a gentle squash instead of a turn: a turn needs a transform command, which splits the batch.
	var sq := 1.0 + tilt * 0.006
	c.draw_texture_rect(bmp, Rect2(px - half * sq, py - half / sq, half * 2.0 * sq, half * 2.0 / sq), false, mod)
