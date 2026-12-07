class_name CreaturePainter
extends RefCounted
## Treasure creatures (v16): Piggy Vault, Crystal Slime (and its bits), Loot Crab. The sim moves them; this draws them
## in world units on a node that carries the camera transform, plus a pop when one is caught.
##
## Art: res://creatures/<id>/<variant>.png (master, v_scared, ...), drawn upright and facing down like the worm heads,
## the creature filling ~70% of the square image (art/PROMPTS_creatures.md). Until a creature's art exists it is drawn
## with simple placeholder shapes, so the mechanic can be played now.

const STRIDE := 12 ## WormSim.creatures(): kind, x, y, heading, radius, scared, hits, hide, hurt, phase, speed, life
enum { PIGGY, SLIME, SLIME_BIT, CRAB, TRUCK }
const IDS := ["piggy_vault", "crystal_slime", "crystal_slime", "loot_crab", "food_truck"]
const TITLE := ["Piggy Vault", "Crystal Slime", "Slime Bit", "Loot Crab", "Food Truck"]
const VARIANTS := ["master", "v_scared", "v_crack1", "v_crack2", "v_hit", "v_hide", "v_open"]
## Minimap / placeholder colours.
const TINT := [Color8(0xFF, 0xC8, 0x2E), Color8(0x3D, 0xE8, 0xE0), Color8(0x3D, 0xE8, 0xE0), Color8(0xFF, 0x7A, 0x2E),
	Color8(0xFF, 0x4A, 0x3A)]
## The Food Truck's art is a trimmed top-down picture facing right; its length is this many radii.
const TRUCK_LENGTH := 2.6
## Image size / creature diameter (the creature fills about 70% of its image).
const ART_FILL := 0.7
const POP_LIFE := 0.55

var _tex := {} ## id -> {variant: Texture2D}
var _pops: Array = [] ## [kind, x, y, age]


func _init() -> void:
	for id: String in IDS:
		if _tex.has(id):
			continue
		var pack := {}
		for v: String in VARIANTS:
			var path := "res://creatures/%s/%s.png" % [id, v]
			if ResourceLoader.exists(path):
				pack[v] = load(path)
		_tex[id] = pack


func caught(kind: int, x: float, y: float) -> void:
	_pops.append([kind, x, y, 0.0])


func tick(dt: float) -> void:
	for p: Array in _pops:
		p[3] += dt
	_pops = _pops.filter(func(p: Array) -> bool: return p[3] < POP_LIFE)


func clear() -> void:
	_pops.clear()


func draw(c: CanvasItem, data: PackedFloat32Array) -> void:
	for k in data.size() / STRIDE:
		var o := k * STRIDE
		_creature(c, int(data[o]), data[o + 1], data[o + 2], data[o + 3], data[o + 4], data[o + 5], int(data[o + 6]),
			data[o + 7], data[o + 8], data[o + 9], data[o + 10], data[o + 11])
	for p: Array in _pops:
		_pop(c, p[0], p[1], p[2], p[3])
	c.draw_set_transform(Vector2.ZERO)


func _creature(c: CanvasItem, kind: int, x: float, y: float, heading: float, r: float, scared: float, hits: int,
		hide: float, hurt: float, phase: float, speed: float, life: float) -> void:
	if kind == TRUCK:
		_truck(c, x, y, heading, r, phase, life)
		return
	var moving := clampf(speed / 200.0, 0.0, 1.5)
	var rot := 0.0
	var sx := 1.0
	var sy := 1.0
	var lift := 0.0
	match kind:
		PIGGY:
			rot = sin(phase * 13.0) * 0.13 * moving
			lift = absf(sin(phase * 13.0)) * r * 0.08 * moving
		SLIME, SLIME_BIT:
			var s := sin(phase * 7.0)
			sx = 1.0 + 0.16 * s
			sy = 1.0 - 0.16 * s
			lift = maxf(0.0, s) * r * 0.25
		CRAB:
			rot = sin(phase * 16.0) * 0.07 * moving
	# Sprites face down and stay upright; they only mirror to look the way they run (the crab runs sideways anyway).
	if kind != CRAB and cos(heading) < -0.2:
		sx = -sx
	var a := 1.0
	if life < 5.0 and fmod(life, 0.4) < 0.15:
		a = 0.35 # blinks while about to get away
	# Soft ground shadow (the art has none baked in, like the worms).
	c.draw_set_transform(Vector2(x, y + r * 0.55), 0.0, Vector2(1.0, 0.45))
	Art.circle(c, 0.0, 0.0, r * 0.95, Color(0, 0, 0, 0.22 * a))
	c.draw_set_transform(Vector2(x, y - lift), rot, Vector2(sx, sy))
	var flash := Color(1, 1, 1, a) if hurt < 0.45 or fmod(hurt, 0.12) < 0.06 else Color(1.6, 1.6, 1.6, a)
	var tex := _pick(kind, scared, hits, hide, hurt)
	if tex:
		var half := r / ART_FILL
		c.draw_texture_rect(tex, Rect2(-half, -half, half * 2.0, half * 2.0), false, flash)
	else:
		_placeholder(c, kind, r, scared, hits, hide, phase, moving, flash)


## The truck turns with the road (its art faces right), bounces a little on the bumps and fades out as it leaves.
func _truck(c: CanvasItem, x: float, y: float, heading: float, r: float, phase: float, life: float) -> void:
	var tex: Texture2D = _tex[IDS[TRUCK]].get("master")
	var a := clampf(life / 1.5, 0.0, 1.0)
	var w := r * TRUCK_LENGTH
	var h := w * (tex.get_height() / float(tex.get_width()) if tex else 0.6)
	c.draw_set_transform(Vector2(x + r * 0.18, y + r * 0.3), heading, Vector2.ONE)
	c.draw_rect(Rect2(-w * 0.5, -h * 0.5, w, h), Color(0, 0, 0, 0.25 * a))
	var bounce := 1.0 + 0.025 * sin(phase * 17.0)
	c.draw_set_transform(Vector2(x, y), heading + sin(phase * 9.0) * 0.02, Vector2(bounce, bounce))
	if tex:
		c.draw_texture_rect(tex, Rect2(-w * 0.5, -h * 0.5, w, h), false, Color(1, 1, 1, a))
	else:
		c.draw_rect(Rect2(-w * 0.5, -h * 0.5, w, h), Color(TINT[TRUCK], a))
	c.draw_set_transform(Vector2.ZERO)


func _pick(kind: int, scared: float, hits: int, hide: float, hurt: float) -> Texture2D:
	var pack: Dictionary = _tex[IDS[kind]]
	if pack.is_empty():
		return null
	var want := "master"
	match kind:
		PIGGY:
			want = "v_crack2" if hits >= 2 else ("v_crack1" if hits == 1 else ("v_scared" if scared > 0.5 else "master"))
		SLIME, SLIME_BIT:
			want = "v_hit" if hurt > 0.0 else ("v_scared" if scared > 0.5 else "master")
		CRAB:
			want = "v_hide" if hide > 0.0 else ("v_scared" if scared > 0.5 or hurt > 0.0 else "master")
	return pack.get(want, pack.get("master"))


## Stand-in shapes until the art lands: enough to read which creature it is and how it feels.
func _placeholder(c: CanvasItem, kind: int, r: float, scared: float, hits: int, hide: float, phase: float, moving: float,
		tint: Color) -> void:
	var col: Color = TINT[kind] * tint
	match kind:
		PIGGY:
			for i in 4:
				var lx := (-0.5 if i % 2 == 0 else 0.5) * r
				var ly := (0.35 if i < 2 else 0.75) * r + sin(phase * 13.0 + i * PI) * r * 0.08 * moving
				Art.circle(c, lx, ly, r * 0.18, Color8(0xB0, 0x7A, 0x10) * tint)
			Art.circle(c, 0.0, 0.0, r, col)
			Art.circle(c, -r * 0.25, -r * 0.3, r * 0.35, Color(1, 1, 1, 0.35 * tint.a))
			c.draw_rect(Rect2(-r * 0.3, -r * 0.62, r * 0.6, r * 0.12), Color8(0x6B, 0x45, 0x00, int(255 * tint.a)))
			Art.circle(c, 0.0, r * 0.45, r * 0.3, Color8(0xFF, 0x9E, 0xB5) * tint)
			for i in hits:
				c.draw_line(Vector2(-r * 0.6 + i * r * 0.7, -r * 0.2), Vector2(-r * 0.3 + i * r * 0.7, r * 0.25), Color(0.25, 0.15, 0, tint.a), r * 0.07)
		SLIME, SLIME_BIT:
			Art.circle(c, 0.0, 0.0, r, Color(col, 0.75 * tint.a))
			var g := r * 0.4
			c.draw_colored_polygon(PackedVector2Array([Vector2(0, -g), Vector2(g * 0.7, 0), Vector2(0, g), Vector2(-g * 0.7, 0)]),
				Color8(0xE0, 0x5C, 0xFF, int(230 * tint.a)))
			Art.circle(c, -r * 0.35, -r * 0.4, r * 0.25, Color(1, 1, 1, 0.5 * tint.a))
		CRAB:
			if hide <= 0.0:
				for i in 6:
					var side := -1.0 if i < 3 else 1.0
					var row := float(i % 3)
					var wig := sin(phase * 16.0 + i) * r * 0.1 * moving
					c.draw_line(Vector2(side * r * 0.6, (row - 1.0) * r * 0.35), Vector2(side * r * 1.25, (row - 1.0) * r * 0.45 + wig),
						Color8(0xE8, 0x3A, 0x1E, int(255 * tint.a)), r * 0.12)
				Art.circle(c, -r * 0.75, r * 0.75, r * 0.3, Color8(0xE8, 0x3A, 0x1E) * tint)
				Art.circle(c, r * 0.75, r * 0.75, r * 0.3, Color8(0xE8, 0x3A, 0x1E) * tint)
			c.draw_rect(Rect2(-r * 0.75, -r * 0.6, r * 1.5, r * 1.2), Color8(0x8B, 0x55, 0x2B, int(255 * tint.a)))
			c.draw_rect(Rect2(-r * 0.75, -r * 0.6, r * 1.5, r * 1.2), Color8(0xFF, 0xC8, 0x2E, int(255 * tint.a)), false, r * 0.1)
			c.draw_rect(Rect2(-r * 0.15, -r * 0.15, r * 0.3, r * 0.3), Color8(0xFF, 0xC8, 0x2E, int(255 * tint.a)))
	# Eyes: calm, or wide when scared.
	var ey := r * (0.05 if kind != CRAB else 0.65)
	var er := r * (0.16 + 0.06 * scared)
	for side in [-1.0, 1.0]:
		Art.circle(c, side * r * 0.32, ey, er, Color(1, 1, 1, tint.a))
		Art.circle(c, side * r * 0.32, ey + er * 0.15, er * (0.55 - 0.25 * scared), Color(0.1, 0.05, 0.15, tint.a))


func _pop(c: CanvasItem, kind: int, x: float, y: float, age: float) -> void:
	var t := age / POP_LIFE
	var r := 70.0 + 260.0 * t
	c.draw_set_transform(Vector2.ZERO)
	c.draw_arc(Vector2(x, y), r, 0.0, TAU, 48, Color(TINT[kind], 0.8 * (1.0 - t)), 18.0 * (1.0 - t) + 2.0)
	var pack: Dictionary = _tex[IDS[kind]]
	var tex: Texture2D = pack.get("v_open" if kind == CRAB else "master") if not pack.is_empty() else null
	if tex:
		var half := (90.0 if kind == CRAB else 60.0) / ART_FILL * (1.0 + 0.6 * t)
		c.draw_texture_rect(tex, Rect2(x - half, y - half, half * 2.0, half * 2.0), false, Color(1, 1, 1, 1.0 - t))
