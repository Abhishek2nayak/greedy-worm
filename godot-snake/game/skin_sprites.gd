class_name SkinSprites
extends RefCounted
## Painted skins: a head, repeating body pieces (or one tube tile) and a tail laid along the worm.
## Port of paint/SkinSprites.kt; the fitted numbers are measured on the art by tools/prep_reference_skins.py.

const HEAD_FIT := 1.1
const TUBE_COLS := 16


class Spec:
	var head: String
	var bodies: Array
	var tail: String
	var card: String
	var body_core := 0.86
	var head_neck_x := 0.195
	var head_length := 4.4
	var head_back := 0.7
	var piece_gap := 1.2
	var tail_core_x := 0.767
	var tail_core_r := 0.169
	var tube_top := 0.0
	var tube_bottom := 0.0
	var tube_start := 0.0
	var glow: PackedColorArray


class PieceSet:
	var spec: Spec
	var head: Texture2D
	var bodies: Array[Texture2D] = []
	var tail: Texture2D


static var _specs := {}
static var _loaded := {}


static func _glow(vals: Array) -> PackedColorArray:
	var out := PackedColorArray()
	for v in vals:
		out.append(Look.c(v))
	return out


static func _pixel(head: String, body: String, tail: String, card: String, neck_x: float, neck_length: float, skull: float,
		tail_x: float, tail_r: float, glow: Array) -> Spec:
	var s := Spec.new()
	s.head = head; s.bodies = [body]; s.tail = tail; s.card = card; s.body_core = 0.962
	s.head_neck_x = neck_x; s.head_length = neck_length * HEAD_FIT / skull; s.head_back = 0.0; s.piece_gap = 0.9
	s.tail_core_x = tail_x; s.tail_core_r = tail_r; s.glow = _glow(glow)
	return s


static func _fitted(name: String, neck_x: float, length: float, tail_x: float, tail_r: float, glow: Array,
		tube_top := 0.0, tube_bottom := 0.0, tube_start := 0.0) -> Spec:
	var s := Spec.new()
	s.head = "head_" + name; s.bodies = ["body_" + name]; s.tail = "tail_" + name; s.card = "card_" + name
	s.body_core = 0.962; s.head_neck_x = neck_x; s.head_length = length; s.head_back = 0.0; s.piece_gap = 0.9
	s.tail_core_x = tail_x; s.tail_core_r = tail_r; s.tube_top = tube_top; s.tube_bottom = tube_bottom
	s.tube_start = tube_start; s.glow = _glow(glow)
	return s


static func specs() -> Dictionary:
	if not _specs.is_empty():
		return _specs
	var fire := Spec.new()
	fire.head = "head_fire_dragon"; fire.bodies = ["body_fire_dragon_1", "body_fire_dragon_2"]; fire.tail = "tail_fire_dragon"
	fire.card = "card_fire_dragon"; fire.glow = _glow([0xFFFF5A1F, 0xFFFFB13D, 0xFFE0281E])
	_specs[10] = fire
	var doom := Spec.new()
	doom.head = "head_doomsday"; doom.bodies = ["body_doomsday_1", "body_doomsday_2"]; doom.tail = "tail_doomsday"
	doom.card = "skin_doomsday_card"; doom.body_core = 0.89; doom.head_neck_x = 0.117; doom.head_length = 4.3 * HEAD_FIT / 1.44
	doom.head_back = 1.4; doom.piece_gap = 0.9; doom.tail_core_x = 0.734; doom.tail_core_r = 0.203
	doom.glow = _glow([0xFFFF2A1A, 0xFFFF7B2E, 0xFFB3120A])
	_specs[19] = doom
	_specs[9] = _pixel("head_galaxy", "body_galaxy", "tail_galaxy", "card_galaxy", 0.021, 2.967, 1.292, 0.766, 0.23,
		[0xFFB04DFF, 0xFFFF4FD8, 0xFF5B5BFF, 0xFF3DE8FF])
	_specs[25] = _pixel("head_bijli", "body_bijli", "tail_bijli", "card_bijli", 0.023, 2.911, 1.272, 0.76, 0.236,
		[0xFF3DE0FF, 0xFF1E7BFF, 0xFFB8F4FF])
	_specs[29] = _pixel("head_baby", "body_baby", "tail_baby", "card_baby", 0.021, 3.226, 1.31, 0.765, 0.231,
		[0xFF7CC8FF, 0xFFFFB3D1, 0xFFFFFFFF])
	_specs[30] = _pixel("head_surya", "body_surya", "tail_surya", "card_surya", 0.02, 3.639, 1.44, 0.831, 0.165,
		[0xFFFFC21F, 0xFFFF7A1A, 0xFFFFE680])
	_specs[31] = _fitted("cherry_racer", 0.304263, 2.72904, 0.572848, 0.318709, [0xFFFF3F60, 0xFFFFE8BC])
	_specs[32] = _fitted("doodle_blue", 0.333624, 2.59119, 0.664751, 0.369732, [0xFF27BCEE, 0xFFD4F8FF])
	_specs[33] = _fitted("doodle_orange", 0.377897, 2.25396, 0.613074, 0.340989, [0xFFFF6A1A, 0xFFFFE4AB])
	_specs[34] = _fitted("geometric", 0.28918, 2.67135, 0.685149, 0.380198, [0xFF15DDE8, 0xFF6230D9, 0xFFFF729D])
	_specs[35] = _fitted("orange_crab", 0.3424, 2.32558, 0.603839, 0.335951, [0xFFFF831F, 0xFFFFDA73])
	_specs[36] = _fitted("pink_python", 0.250718, 2.53418, 0.637868, 0.354779, [0xFFFF4F9F, 0xFFFFD4E5])
	_specs[37] = _fitted("retro_lcd", 0.277228, 1.82085, 0.729958, 0.405063, [0xFFCEC146, 0xFF9C9439])
	_specs[38] = _fitted("sharkbite", 0.281256, 2.64256, 0.676413, 0.376218, [0xFF85C5E8, 0xFF387BB7])
	_specs[39] = _fitted("soldier_armor", 0.330621, 2.29083, 0.685149, 0.381188, [0xFFACA773, 0xFFFFBB39])
	_specs[40] = _fitted("magma_titan", 0.233061, 2.47841, 0.690583, 0.383408, [0xFFFF6A1A, 0xFFFFB13D, 0xFFE0281E])
	_specs[41] = _fitted("frost_wyrm", 0.499523, 3.79978, 0.508489, 0.282683, [0xFF7FE8FF, 0xFFFFFFFF, 0xFF3D9BFF])
	_specs[42] = _fitted("piranha_commander", 0.411638, 3.67165, 0.787611, 0.438053, [0xFFFF2A35, 0xFFFFC23D, 0xFF8A0F1A], 0.088235, 0.911765)
	_specs[43] = _fitted("astro_mech", 0.483, 4.66154, 0.890294, 0.365686, [0xFF3DE8FF, 0xFFFFFFFF, 0xFF1E9BFF], 0.0775, 0.9275, -0.114154)
	_specs[44] = _fitted("jungle_python", 0.341794, 2.44251, 0.817863, 0.454466, [0xFF6B7D3A, 0xFFD4B86A, 0xFF3A2A1A], 0.0, 0.998145)
	_specs[45] = _fitted("sapphire_scale", 0.67834, 2.61356, 0.818966, 0.454741, [0xFF2E86F0, 0xFF8FD2FF, 0xFF1B3FC8], 0.0, 1.0)
	_specs[47] = _fitted("kitsune", 0.231, 3.810, 0.635742, 0.313965, [0xFFE82040, 0xFFF5B0C0, 0xFFFFFFFF], 0.199219, 0.800781)
	_specs[48] = _fitted("van_devta", 0.306, 4.063, 0.582520, 0.301758, [0xFF3DE8C8, 0xFF1A5AFF, 0xFF90FFE0], 0.199219, 0.799805)
	_specs[49] = _fitted("shaitan", 0.207, 4.038, 0.626465, 0.321289, [0xFFE040FF, 0xFFFF1A80, 0xFF6020A0], 0.199219, 0.800781)
	_specs[50] = _fitted("penguin", 0.223, 4.163, 0.582520, 0.301758, [0xFF80D0FF, 0xFFFFFFFF, 0xFFE03030], 0.200195, 0.800781)
	_specs[51] = _fitted("cutting_chai", 0.218, 3.678, 0.558594, 0.303223, [0xFFD48A30, 0xFFF0C870, 0xFF8B5A10], 0.199219, 0.800781)
	_specs[52] = _fitted("sone_ka_ajgar", 0.208, 3.951, 0.568848, 0.300781, [0xFFF0B020, 0xFFE02020, 0xFF10B050], 0.199219, 0.800781)
	return _specs


static func has(id: int) -> bool:
	return specs().has(id)


## Painted skins the Studio can mix: the shipping list only.
static func painted() -> Array:
	var out := []
	for id in Look.READY:
		if specs().has(id):
			out.append(id)
	return out


static func card(id: int) -> Texture2D:
	return Art.tex(specs()[id].card) if specs().has(id) else null


static func part_names(id: int) -> Array:
	var s: Spec = specs().get(id)
	return [s.head, s.bodies[0], s.tail] if s else []


static func get_set(look: Look) -> PieceSet:
	if not look.kitbash.is_empty():
		return _kit(look.kitbash)
	return _load(look.id)


static func glow(look: Look) -> PackedColorArray:
	if not look.kitbash.is_empty():
		var s: Spec = specs().get(look.kitbash[1])
		if s == null:
			return PackedColorArray()
		var hue: int = look.kitbash[3]
		if hue < 0:
			return s.glow
		var out := PackedColorArray()
		for col in s.glow:
			out.append(Color.from_hsv(hue / 360.0, col.s, col.v, col.a))
		return out
	var spec: Spec = specs().get(look.id)
	return spec.glow if spec else PackedColorArray()


static func _load(id: int) -> PieceSet:
	if _loaded.has(id):
		return _loaded[id]
	var spec: Spec = specs().get(id)
	var set: PieceSet = null
	if spec:
		set = PieceSet.new()
		set.spec = spec
		set.head = Art.tex(spec.head)
		set.tail = Art.tex(spec.tail)
		for b in spec.bodies:
			set.bodies.append(Art.tex(b))
		if set.head == null or set.tail == null or set.bodies.has(null):
			set = null
	_loaded[id] = set
	return set


static var _kits := {}


## A Studio worm built from parts of three skins, repainted to the kit's hue (Recolor) when it has one.
static func _kit(k: Array) -> PieceSet:
	var key := str(k)
	if _kits.has(key):
		return _kits[key]
	var h := _load(k[0])
	var b := _load(k[1])
	var t := _load(k[2])
	if h == null or b == null or t == null:
		return null
	var spec := Spec.new()
	var hs: Spec = h.spec
	var bs: Spec = b.spec
	var ts: Spec = t.spec
	spec.head = hs.head; spec.bodies = bs.bodies; spec.tail = ts.tail; spec.card = bs.card; spec.body_core = bs.body_core
	spec.head_neck_x = hs.head_neck_x; spec.head_length = hs.head_length; spec.head_back = hs.head_back; spec.piece_gap = bs.piece_gap
	spec.tail_core_x = ts.tail_core_x; spec.tail_core_r = ts.tail_core_r; spec.tube_top = bs.tube_top; spec.tube_bottom = bs.tube_bottom
	spec.tube_start = bs.tube_start
	var set := PieceSet.new()
	set.spec = spec
	var hue: int = k[3]
	set.head = Recolor.copy(h.head, hue)
	set.tail = Recolor.copy(t.tail, hue)
	for tex in b.bodies:
		set.bodies.append(Recolor.copy(tex, hue))
	spec.glow = glow(Look.custom) if hue >= 0 else bs.glow
	while _kits.size() >= 3:
		_kits.erase(_kits.keys()[0])
	_kits[key] = set
	return set


## Laid tail first, so where the worm crosses itself the part nearer the head lies on top.
static func body(c: CanvasItem, set: PieceSet, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array, idx: PackedInt32Array) -> void:
	var spec := set.spec
	var last := n - 1
	var tail := set.tail
	var tail_scale := rs[last] / (spec.tail_core_r * tail.get_width())
	var away := _away_angle(n, xs, ys, rs)
	Art.place(c, tail, spec.tail_core_x * tail.get_width(), tail.get_height() * 0.5, tail_scale, away + PI, xs[last], ys[last])
	if spec.tube_bottom > 0.0:
		_tube(c, set, n, xs, ys, rs, idx)
		return
	var gap := spec.piece_gap / Tune.spacing(1.0)
	var j := ceili(idx[last] / gap) - 1
	for k in range(last, 0, -1):
		var a := idx[k]
		var b := idx[k - 1]
		var span := float(a - b)
		if span <= 0.0:
			continue
		var dx := xs[k - 1] - xs[k]
		var dy := ys[k - 1] - ys[k]
		var ahead := atan2(dy, dx)
		while j >= 0 and j * gap >= b:
			var t := (a - j * gap) / span
			var r := rs[k] + (rs[k - 1] - rs[k]) * t
			var bmp: Texture2D = set.bodies[j % set.bodies.size()]
			Art.place(c, bmp, bmp.get_width() * 0.5, bmp.get_height() * 0.5, r * 2.0 / (spec.body_core * bmp.get_width()), ahead,
				xs[k] + dx * t, ys[k] + dy * t)
			j -= 1


static func _ahead(v: PackedFloat32Array, j: int, last: int) -> float:
	return v[maxi(j - 1, 0)] - v[mini(j + 1, last)]


static func _tube(c: CanvasItem, set: PieceSet, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array, idx: PackedInt32Array) -> void:
	var spec := set.spec
	var bmp: Texture2D = set.bodies[0]
	var tw := float(bmp.get_width())
	var th := float(bmp.get_height())
	var core := (spec.tube_bottom - spec.tube_top) * th
	var mid := (spec.tube_top + spec.tube_bottom) * 0.5 * th
	var per_idx := Tune.spacing(1.0) * core * 0.5
	var last := n - 1
	var end := (idx[last] - idx[0]) * per_idx
	var cols := TUBE_COLS
	var k := last - 1
	var first := spec.tube_start * tw
	if end <= first:
		return
	var points := PackedVector2Array()
	var uvs := PackedVector2Array()
	var indices := PackedInt32Array()
	var tile := ceili((end - first) / tw) - 1
	while tile >= 0:
		var start := first + tile * tw
		var base := points.size()
		for i in cols + 1:
			var f := clampf(start + tw - i * tw / cols, 0.0, end) / per_idx + idx[0]
			while k > 0 and idx[k] > f:
				k -= 1
			var span := float(idx[k + 1] - idx[k])
			var t := clampf((f - idx[k]) / span, 0.0, 1.0) if span > 0.0 else 0.0
			var x := xs[k] + (xs[k + 1] - xs[k]) * t
			var y := ys[k] + (ys[k + 1] - ys[k]) * t
			var r := rs[k] + (rs[k + 1] - rs[k]) * t
			var fx := _ahead(xs, k, last) * (1.0 - t) + _ahead(xs, k + 1, last) * t
			var fy := _ahead(ys, k, last) * (1.0 - t) + _ahead(ys, k + 1, last) * t
			var l := sqrt(fx * fx + fy * fy)
			if l > 1e-4:
				fx /= l
				fy /= l
			else:
				fx = 1.0
				fy = 0.0
			var s := 2.0 * r / core
			var nx := -fy
			var ny := fx
			points.append(Vector2(x - nx * mid * s, y - ny * mid * s))
			points.append(Vector2(x + nx * (th - mid) * s, y + ny * (th - mid) * s))
			var u := float(i) / cols
			uvs.append(Vector2(u, 0.0))
			uvs.append(Vector2(u, 1.0))
		for i in cols:
			var a := base + i * 2
			indices.append_array([a, a + 2, a + 1, a + 1, a + 2, a + 3])
		tile -= 1
	var colors := PackedColorArray()
	colors.resize(points.size())
	colors.fill(Color.WHITE)
	RenderingServer.canvas_item_add_triangle_array(c.get_canvas_item(), indices, points, colors, uvs,
		PackedInt32Array(), PackedFloat32Array(), bmp.get_rid())


static func _away_angle(n: int, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array) -> float:
	var last := n - 1
	var min_gap := rs[last] * 0.35
	var k := last - 1
	while k > 0 and Vector2(xs[last] - xs[k], ys[last] - ys[k]).length() < min_gap:
		k -= 1
	return atan2(ys[last] - ys[k], xs[last] - xs[k])


static func head(c: CanvasItem, set: PieceSet, x: float, y: float, r: float, heading: float) -> void:
	var spec := set.spec
	var bmp := set.head
	var scale := r * spec.head_length / bmp.get_width()
	var bx := x - cos(heading) * r * spec.head_back
	var by := y - sin(heading) * r * spec.head_back
	Art.place(c, bmp, spec.head_neck_x * bmp.get_width(), bmp.get_height() * 0.5, scale, heading, bx, by)
