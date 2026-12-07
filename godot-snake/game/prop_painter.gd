class_name PropPainter
extends RefCounted
## Biome decorations (roadmap 3.6): rocks, logs, flowers, mushrooms and leaf canopies scattered over the floor.
## Decoration only: worms pass over the low props and under the tall ones, nothing blocks or kills.
##
## Placement comes from a hash of a world grid, so nothing is stored and every round has the same garden. Low props
## and every prop's soft shadow draw under the food and worms (draw_low); the tall tops (mushroom caps, canopies) draw
## over the worms (draw_high), lifted a little toward the screen edges for a sense of height, and turn see-through
## while the player is under them. Other worms can hide under a canopy.

## One prop at most per CELL square, with CHANCE. Sizes in world units (a starting worm is about 34 wide).
const CELL := 620.0
const CHANCE := 0.55
## Kinds: [art, world diameter, tall top art ("" = low prop), weight].
const KINDS := [
	["prop_rock", 150.0, "", 3],
	["prop_flowers", 140.0, "", 4],
	["prop_log", 200.0, "", 2],
	["prop_mushroom_base", 70.0, "prop_mushroom_top", 2],
	["", 0.0, "prop_leaf_canopy", 2],
]
const TOP_SIZE := {"prop_mushroom_top": 210.0, "prop_leaf_canopy": 280.0}
## How far a tall top leans away from the screen centre, as a share of its distance from it (fake height).
const LEAN := 0.035
const SEE_THROUGH := 0.32
const SHADOW := Color(0.02, 0.05, 0.0, 0.42)

var _tex := {}
var _weight_total := 0
## Prop key -> eased alpha of its top.
var _fade := {}
var _visible: Array = [] ## [key, kind, x, y, angle, scale] for this frame


func _init(dir: String) -> void:
	for k: Array in KINDS:
		for n: String in [k[0], k[2]]:
			if n != "" and not _tex.has(n):
				_tex[n] = Art.load_path("res://assets/biomes/%s/%s.png" % [dir, n])
		_weight_total += k[3]


## Which props are near the screen this frame, and the see-through easing of the tops.
func prepare(v: WormView, dt: float) -> void:
	_visible.clear()
	var pad := 300.0
	var c0 := floori(((0.0 - v.screen_w * 0.5) / v.scale + v.cx - pad) / CELL)
	var c1 := floori(((v.screen_w * 0.5) / v.scale + v.cx + pad) / CELL)
	var r0 := floori(((0.0 - v.screen_h * 0.5) / v.scale + v.cy - pad) / CELL)
	var r1 := floori(((v.screen_h * 0.5) / v.scale + v.cy + pad) / CELL)
	if (c1 - c0 + 1) * (r1 - r0 + 1) > 900:
		return # zoomed far out (death cam): skip
	var limit := Tune.ARENA_RADIUS - 500.0
	for row in range(r0, r1 + 1):
		for col in range(c0, c1 + 1):
			var h := _h(col, row, 1)
			if h > CHANCE:
				continue
			var x := (col + 0.15 + 0.7 * _h(col, row, 2)) * CELL
			var y := (row + 0.15 + 0.7 * _h(col, row, 3)) * CELL
			if Vector2(x - Tune.CENTER, y - Tune.CENTER).length() > limit:
				continue
			var pick := int(_h(col, row, 4) * _weight_total)
			var kind := 0
			while pick >= KINDS[kind][3]:
				pick -= KINDS[kind][3]
				kind += 1
			var angle := _h(col, row, 5) * TAU
			var scale := 0.85 + 0.35 * _h(col, row, 6)
			var key := col * 100003 + row
			_visible.append([key, kind, x, y, angle, scale])
			var top: String = KINDS[kind][2]
			if top != "":
				var under: bool = Vector2(v.cx - x, v.cy - y).length() < float(TOP_SIZE[top]) * scale * 0.5
				var a: float = _fade.get(key, 1.0)
				_fade[key] = move_toward(a, SEE_THROUGH if under else 1.0, dt * 3.0)
	if _fade.size() > 300:
		_fade.clear()


## Shadows and low props: under the food and the worms.
func draw_low(c: CanvasItem, v: WormView) -> void:
	var blob := Art.blob()
	for p: Array in _visible:
		var k: Array = KINDS[p[1]]
		var x := v.sx(p[2])
		var y := v.sy(p[3])
		var s: float = p[5] * v.scale
		var top: String = k[2]
		# A soft shadow, lower right; a tall top throws a bigger one further off.
		var d: float = (float(TOP_SIZE[top]) if top != "" else float(k[1])) * s
		var off := Vector2(0.10, 0.16) * d * (1.6 if top != "" else 1.0)
		c.draw_texture_rect(blob, Rect2(x + off.x - d * 0.55, y + off.y - d * 0.5, d * 1.1, d * 1.0), false, SHADOW)
		if k[0] != "":
			_sprite(c, _tex[k[0]], x, y, k[1] * s, p[4], 1.0)


## Tall tops: over the worms.
func draw_high(c: CanvasItem, v: WormView) -> void:
	var mid := Vector2(v.screen_w, v.screen_h) * 0.5
	for p: Array in _visible:
		var top: String = KINDS[p[1]][2]
		if top == "":
			continue
		var at := Vector2(v.sx(p[2]), v.sy(p[3]))
		at += (at - mid) * LEAN
		_sprite(c, _tex[top], at.x, at.y, TOP_SIZE[top] * p[5] * v.scale, p[4], _fade.get(p[0], 1.0))


## A well-mixed 0..1 hash of a grid cell and a salt (neighbouring cells must not look alike).
static func _h(col: int, row: int, salt: int) -> float:
	var n := (col * 73856093) ^ (row * 19349663) ^ (salt * 83492791)
	n = (n ^ (n >> 15)) * 0x2C1B3C6D
	n = (n ^ (n >> 12)) * 0x297A2D39
	n = n ^ (n >> 15)
	return float(n & 0xFFFFFF) / float(0xFFFFFF)


func _sprite(c: CanvasItem, t: Texture2D, x: float, y: float, size: float, angle: float, alpha: float) -> void:
	if t == null or size < 2.0:
		return
	var w := size
	var h := size * t.get_height() / float(t.get_width())
	if t.get_height() > t.get_width():
		h = size
		w = size * t.get_width() / float(t.get_height())
	c.draw_set_transform(Vector2(x, y), angle)
	c.draw_texture_rect(t, Rect2(-w * 0.5, -h * 0.5, w, h), false, Color(1, 1, 1, alpha))
	c.draw_set_transform(Vector2.ZERO)
