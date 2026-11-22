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
		Pantry.DROP: return minf(84.0, 50.0 + 8.0 * log(worth + 1.0))
		Pantry.COIN: return 72.0
		Pantry.FLASK: return 88.0
		_: return 78.0


## `heads` maps snake index -> Vector2 head position for alive worms (for flights).
func draw(c: CanvasItem, sim: WormSim, v: WormView, heads: Dictionary) -> void:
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
		_item(c, v, kind, art, worth, x, y + bob * 3.0, grow, bob * 6.0, 1.0)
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
	if half > 4.0 and tilt != 0.0:
		c.draw_set_transform(Vector2(px, py), deg_to_rad(tilt), Vector2.ONE)
		c.draw_texture_rect(bmp, Rect2(-half, -half, half * 2.0, half * 2.0), false, mod)
		c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
	else:
		c.draw_texture_rect(bmp, Rect2(px - half, py - half, half * 2.0, half * 2.0), false, mod)
