class_name SnakeArt
extends RefCounted
## Code-drawn worms from screen samples, head first: disc bodies for worms, glossy tubes for snakes, markings, heads
## and crests. Port of paint/SnakeArt.kt. idx[k] is the body segment sample k came from.

const SIDES := [-1.0, 1.0]
const LIGHT_X := -0.6
const LIGHT_Y := -0.8
const CHUNK := 10
const TUBE_RUN := 5
const DISC_STEP := 0.35
const MIN_DISC_PX := 1.5
const SWELL := 0.07
const SWELL_K := 0.55
const SWELL_SPEED := 6.0
const TAPER_END := 0.8
const TAPER_SEGS := 2.0
const RIM := 70.0
const BLACK := Color(0, 0, 0)
const WHITE := Color(1, 1, 1)

static var quality := 1


static func body(c: CanvasItem, look: Look, total: int, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, glow: float, time: float) -> void:
	if n < 2:
		return
	underlay(c, look, total, n, xs, ys, rs, glow, idx)
	if not look.is_snake_head() and not look.tube:
		_discs(c, look, total, n, xs, ys, rs, idx, time)
		return
	var hi := n - 1
	while hi >= 1:
		var lo := maxi(1, hi - TUBE_RUN + 1)
		_tube(c, look, total, n, xs, ys, rs, idx, hi, lo, hi < n - 1 and hi > lo)
		hi = lo - 1


static func _tube(c: CanvasItem, look: Look, total: int, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, hi: int, lo: int, butt: bool) -> void:
	var worm := not look.is_snake_head()
	var rim := 0.4 if worm else 0.55
	var edge := 0.12 if worm else 0.22
	_pass(c, look, total, xs, ys, rs, idx, hi, lo, butt, 1.0, 0.0, rim)
	_pass(c, look, total, xs, ys, rs, idx, hi, lo, butt, 0.9, 0.0, edge)
	if rs[0] < 3.0:
		_pass(c, look, total, xs, ys, rs, idx, hi, lo, butt, 0.7, 0.0, 0.0)
		return
	_pass(c, look, total, xs, ys, rs, idx, hi, lo, butt, 0.68, 0.12, 0.0)
	if look.marks != Look.Marks.NONE and not (worm and look.marks == Look.Marks.SCALES):
		_marks(c, look, total, n, xs, ys, rs, idx, hi, lo)
	if quality < 3:
		_gloss(c, xs, ys, rs, hi, lo, 0.36, 0.3, Color(1, 1, 1, 0x47 / 255.0))
		_gloss(c, xs, ys, rs, hi, lo, 0.12, 0.44, Color(1, 1, 1, 0x9E / 255.0))


static func _gloss(c: CanvasItem, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array, hi: int, lo: int,
		width: float, shift: float, color: Color) -> void:
	var r := rs[(hi + lo - 1) / 2]
	c.draw_polyline(_trace(xs, ys, hi, lo, r * shift), color, r * 2.0 * width)


## A worm is a stack of round discs laid tail first, a fixed fraction of a radius apart, each leaving a crescent of rim.
static func _discs(c: CanvasItem, look: Look, total: int, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, time: float) -> void:
	var detail := rs[0] >= 3.0
	var marked := detail and look.marks != Look.Marks.NONE and look.marks != Look.Marks.SCALES
	var left := 0.0
	var tex := Art.disc()
	for k in range(n - 1, 0, -1):
		var dx := xs[k - 1] - xs[k]
		var dy := ys[k - 1] - ys[k]
		var l := sqrt(dx * dx + dy * dy)
		if l > 1e-3:
			var step := maxf(MIN_DISC_PX, rs[k] * DISC_STEP)
			var d := 0.0 if k == n - 1 else step - left
			while d <= l:
				var t := d / l
				var seg := idx[k] + (idx[k - 1] - idx[k]) * t
				var r := (rs[k] + (rs[k - 1] - rs[k]) * t) * _swell(seg, total, time)
				var base := _colour(look, int(seg), total)
				var x := xs[k] + dx * t
				var y := ys[k] + dy * t
				c.draw_texture_rect(tex, Rect2(x - r, y - r, r * 2.0, r * 2.0), false, Look.mix(base, BLACK, 0.15))
				var ri := r * 0.93
				c.draw_texture_rect(tex, Rect2(x - ri, y - ri, ri * 2.0, ri * 2.0), false, base)
				if detail and quality < 3:
					var rl := r * 0.28
					var lx := x + LIGHT_X * r * 0.36
					var ly := y + LIGHT_Y * r * 0.36
					c.draw_texture_rect(tex, Rect2(lx - rl, ly - rl, rl * 2.0, rl * 2.0), false, Look.mix(base, WHITE, 0.4))
				d += step
			left = l - (d - step)
		if marked:
			_marks(c, look, total, n, xs, ys, rs, idx, k, k)


static func _swell(seg: float, total: int, time: float) -> float:
	var wave := 1.0 + SWELL * sin(seg * SWELL_K - time * SWELL_SPEED)
	var tip := clampf((total - 1 - seg) / TAPER_SEGS, 0.0, 1.0)
	return wave * (TAPER_END + (1.0 - TAPER_END) * tip)


## The run's centre line, each sample nudged toward the light across the body.
static func _trace(xs: PackedFloat32Array, ys: PackedFloat32Array, hi: int, lo: int, amount: float) -> PackedVector2Array:
	var pts := PackedVector2Array()
	var o := _side(xs, ys, hi, amount)
	pts.append(Vector2(xs[hi], ys[hi]) + o)
	for k in range(hi - 1, lo - 2, -1):
		o = _side(xs, ys, maxi(k, lo), amount)
		pts.append(Vector2(xs[k], ys[k]) + o)
	return pts


static func _pass(c: CanvasItem, look: Look, total: int, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array,
		idx: PackedInt32Array, hi: int, lo: int, butt: bool, width: float, shift: float, dark: float) -> void:
	if look.pattern != Look.Pattern.BANDS and not look.tube:
		for k in range(hi, lo - 1, -1):
			_shifted(c, xs, ys, k, rs[k], width, shift, _shade(look, idx[k], total, dark), not (k == hi and butt))
		return
	var mid := (hi + lo - 1) / 2
	var r := rs[mid]
	var pts := _trace(xs, ys, hi, lo, r * shift)
	var col := _shade(look, idx[mid], total, dark)
	c.draw_polyline(pts, col, r * 2.0 * width)
	if not butt:
		Art.circle(c, pts[0].x, pts[0].y, r * width, col)
	Art.circle(c, pts[pts.size() - 1].x, pts[pts.size() - 1].y, r * width, col)
	for k in range(hi, lo - 1, -1):
		_shifted(c, xs, ys, k, rs[k], width, shift, _shade(look, idx[k], total, dark), false)


static func _shade(look: Look, i: int, total: int, dark: float) -> Color:
	var base := _colour(look, i, total)
	return Look.mix(base, BLACK, dark) if dark > 0.0 else base


static func _colour(look: Look, i: int, total: int) -> Color:
	if look.pattern != Look.Pattern.BANDS or look.band < 2:
		return look.color_at(i, total)
	var here := look.color_at(i, total)
	if i % look.band == 0 and i > 0:
		return Look.mix(here, look.color_at(i - 1, total), 0.35)
	if i % look.band == look.band - 1:
		return Look.mix(here, look.color_at(i + 1, total), 0.35)
	return here


static func _shifted(c: CanvasItem, xs: PackedFloat32Array, ys: PackedFloat32Array, k: int, r: float, width: float, shift: float,
		color: Color, round_caps: bool) -> void:
	var o := _side(xs, ys, k, r * shift)
	Art.line(c, xs[k] + o.x, ys[k] + o.y, xs[k - 1] + o.x, ys[k - 1] + o.y, color, r * 2.0 * width, round_caps)


static func _side(xs: PackedFloat32Array, ys: PackedFloat32Array, k: int, amount: float) -> Vector2:
	var lx := LIGHT_X * amount
	var ly := LIGHT_Y * amount
	var tx := xs[k - 1] - xs[k]
	var ty := ys[k - 1] - ys[k]
	var d := sqrt(tx * tx + ty * ty)
	if d < 1e-3:
		return Vector2(lx, ly)
	tx /= d
	ty /= d
	var along := lx * tx + ly * ty
	return Vector2(lx - along * tx, ly - along * ty)


## A thin soft rim of light in the worm's own colours; sprinting adds a wider, fainter halo.
static func underlay(c: CanvasItem, look: Look, total: int, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, glow: float, idx: PackedInt32Array) -> void:
	if glow > 0.02:
		_aura(c, look, total, n, xs, ys, rs, idx, 1.45, 55.0 * glow)
	_aura(c, look, total, n, xs, ys, rs, idx, 1.16, RIM)


static func _aura(c: CanvasItem, look: Look, total: int, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, k: float, alpha: float) -> void:
	var start := 0
	while start < n - 1:
		var end := mini(n - 1, start + CHUNK)
		var tint := Look.mix(look.color_at(idx[(start + end) / 2], total), WHITE, 0.35)
		var col := Art.with_alpha(tint, alpha)
		var pts := PackedVector2Array()
		for j in range(start, end + 1):
			pts.append(Vector2(xs[j], ys[j]))
		var w := rs[(start + end) / 2] * 2.0 * k
		c.draw_polyline(pts, col, w)
		if start == 0:
			Art.circle(c, pts[0].x, pts[0].y, w * 0.5, col)
		if end == n - 1:
			Art.circle(c, pts[pts.size() - 1].x, pts[pts.size() - 1].y, w * 0.5, col)
		start = end


static func _marks(c: CanvasItem, look: Look, total: int, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array,
		rs: PackedFloat32Array, idx: PackedInt32Array, hi: int, lo: int) -> void:
	var every := 2
	match look.marks:
		Look.Marks.NONE: return
		Look.Marks.DIAMONDS: every = 4
		Look.Marks.STRIPES: every = 3
		Look.Marks.STARS: every = 3
	for k in range(mini(hi, n - 2), maxi(lo, 1) - 1, -1):
		if idx[k] / every == idx[k + 1] / every:
			continue
		var dx := xs[k - 1] - xs[k + 1]
		var dy := ys[k - 1] - ys[k + 1]
		var d := sqrt(dx * dx + dy * dy)
		if d < 1e-3:
			continue
		dx /= d
		dy /= d
		var nx := -dy
		var ny := dx
		var x := xs[k]
		var y := ys[k]
		var r := rs[k]
		var base := look.color_at(idx[k], total)
		var i := idx[k]
		match look.marks:
			Look.Marks.SCALES:
				var col := Look.mix(base, BLACK, 0.4)
				col.a = 0x70 / 255.0
				for side: float in SIDES:
					var cx := x + nx * r * 0.48 * side
					var cy := y + ny * r * 0.48 * side
					Art.line(c, cx - dx * r * 0.22 + nx * r * 0.2, cy - dy * r * 0.22 + ny * r * 0.2, cx + dx * r * 0.08, cy + dy * r * 0.08, col, r * 0.08)
					Art.line(c, cx - dx * r * 0.22 - nx * r * 0.2, cy - dy * r * 0.22 - ny * r * 0.2, cx + dx * r * 0.08, cy + dy * r * 0.08, col, r * 0.08)
			Look.Marks.DIAMONDS:
				Art.polygon(c, _diamond(x, y, dx, dy, nx, ny, r * 0.8, r * 0.62), look.accent)
				Art.polygon(c, _diamond(x, y, dx, dy, nx, ny, r * 0.38, r * 0.28), Look.mix(base, WHITE, 0.35))
			Look.Marks.STRIPES:
				var even := (i / every) % 2 == 0
				var reach := 0.86 if even else 0.62
				var pts := PackedVector2Array([
					Vector2(x + nx * r * reach - dx * r * 0.3, y + ny * r * reach - dy * r * 0.3),
					Vector2(x + dx * r * 0.12, y + dy * r * 0.12),
					Vector2(x - nx * r * reach - dx * r * 0.3, y - ny * r * reach - dy * r * 0.3)])
				Art.stroke(c, pts, look.accent, r * (0.26 if even else 0.18))
			Look.Marks.SPOTS:
				var h := Tune.ihash(i)
				var side := (h % 100) / 100.0 - 0.5
				var size := r * (0.2 + (h / 100 % 10) * 0.017)
				Art.circle(c, x + nx * r * side, y + ny * r * side, size, look.accent)
			Look.Marks.SPINES:
				Art.polygon(c, PackedVector2Array([
					Vector2(x + dx * r * 0.32 + nx * r * 0.24, y + dy * r * 0.32 + ny * r * 0.24),
					Vector2(x - dx * r * 0.55, y - dy * r * 0.55),
					Vector2(x + dx * r * 0.32 - nx * r * 0.24, y + dy * r * 0.32 - ny * r * 0.24)]), look.accent)
				var col := Look.mix(base, BLACK, 0.35)
				for side: float in SIDES:
					var cx := x + nx * r * 0.62 * side
					var cy := y + ny * r * 0.62 * side
					Art.line(c, cx + dx * r * 0.15, cy + dy * r * 0.15, cx - dx * r * 0.15 - nx * r * 0.12 * side, cy - dy * r * 0.15 - ny * r * 0.12 * side, col, r * 0.09)
			Look.Marks.STARS:
				var h := Tune.ihash(i)
				var side := (h % 100) / 100.0 * 1.2 - 0.6
				var s := r * (0.1 + (h / 100 % 10) * 0.012)
				var sx := x + nx * r * side
				var sy := y + ny * r * side
				Art.line(c, sx - s, sy, sx + s, sy, look.accent, s * 0.45)
				Art.line(c, sx, sy - s, sx, sy + s, look.accent, s * 0.45)


static func _diamond(x: float, y: float, dx: float, dy: float, nx: float, ny: float, along: float, across: float) -> PackedVector2Array:
	return PackedVector2Array([Vector2(x + dx * along, y + dy * along), Vector2(x + nx * across, y + ny * across),
		Vector2(x - dx * along, y - dy * along), Vector2(x - nx * across, y - ny * across)])


static func head(c: CanvasItem, look: Look, total: int, x: float, y: float, r: float, heading: float, aim: float, time: float,
		seed: int, glow := 0.0) -> void:
	var base := look.color_at(0, total)
	var edge := Look.mix(base, BLACK, 0.42)
	if r < 3.0:
		Art.circle(c, x, y, r * 1.1, base)
		return
	c.draw_set_transform(Vector2(x, y), heading, Vector2.ONE)
	match look.crest:
		Look.Crest.COBRA: _hood(c, look, base, edge, r)
		Look.Crest.DRAGON: _horns(c, look, edge, r)
		Look.Crest.TIGER: _ears(c, base, edge, r)
		Look.Crest.DOG: _dog_ears(c, look, r)
	var worm := not look.is_snake_head()
	if not worm:
		_tongue(c, r, time, seed)
	var lx := LIGHT_X * cos(heading) + LIGHT_Y * sin(heading)
	var ly := LIGHT_Y * cos(heading) - LIGHT_X * sin(heading)
	if worm:
		var hr := r * (1.0 + SWELL * sin(-time * SWELL_SPEED))
		Art.circle(c, 0, 0, hr, Look.mix(base, BLACK, 0.35))
		Art.circle(c, 0, 0, hr * 0.86, base)
		Art.circle(c, lx * hr * 0.36, ly * hr * 0.36, hr * 0.28, Look.mix(base, WHITE, 0.4))
		WormFace.draw(c, look.face_for(seed), base, r, aim - heading, time, seed, glow)
		c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
		return
	var skull := _skull(r)
	_layer(c, skull, Look.mix(base, BLACK, 0.55), 1.0, 0.0, 0.0, r, 0.0)
	_layer(c, skull, Look.mix(base, BLACK, 0.22), 0.9, 0.0, 0.0, r, 0.9)
	_layer(c, skull, base, 0.74, lx * 0.12, ly * 0.12, r, 0.68)
	_neck(c, Look.mix(base, WHITE, 0.28), 0.36, lx * 0.3, ly * 0.3, r)
	_neck(c, Look.mix(base, WHITE, 0.62), 0.12, lx * 0.44, ly * 0.44, r)
	Art.circle(c, r * 1.08, r * 0.2, r * 0.06, edge)
	Art.circle(c, r * 1.08, -r * 0.2, r * 0.06, edge)
	_eyes(c, look, r, aim - heading)
	c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)


static func _layer(c: CanvasItem, skull: PackedVector2Array, color: Color, scale: float, ox: float, oy: float, r: float, neck_width: float) -> void:
	var pts := PackedVector2Array()
	for p in skull:
		pts.append(p * scale + Vector2(ox * r, oy * r))
	Art.polygon(c, pts, color)
	if neck_width > 0.0:
		_neck(c, color, neck_width, ox, oy, r)


static func _neck(c: CanvasItem, color: Color, width: float, ox: float, oy: float, r: float) -> void:
	Art.line(c, -r * 1.3 + ox * r, oy * r, -r * 0.2 + ox * r, oy * r, color, r * 2.0 * width)


static func _skull(r: float) -> PackedVector2Array:
	var p := PackedVector2Array([Vector2(r * 1.35, 0)])
	Art.cubic(p, p[p.size() - 1], Vector2(r * 1.35, r * 0.55), Vector2(r * 0.65, r * 1.1), Vector2(0, r * 1.08))
	Art.cubic(p, p[p.size() - 1], Vector2(-r * 0.55, r * 1.05), Vector2(-r * 0.82, r * 0.6), Vector2(-r * 0.82, 0))
	Art.cubic(p, p[p.size() - 1], Vector2(-r * 0.82, -r * 0.6), Vector2(-r * 0.55, -r * 1.05), Vector2(0, -r * 1.08))
	Art.cubic(p, p[p.size() - 1], Vector2(r * 0.65, -r * 1.1), Vector2(r * 1.35, -r * 0.55), Vector2(r * 1.35, 0))
	p.remove_at(p.size() - 1)
	return p


static func _eyes(c: CanvasItem, look: Look, r: float, gaze: float) -> void:
	var gx := cos(gaze) * r * 0.07
	var gy := sin(gaze) * r * 0.07
	for side: float in SIDES:
		var ex := r * 0.38
		var ey := r * 0.6 * side
		if look.crest == Look.Crest.DOG:
			Art.circle(c, ex, ey, r * 0.32, WHITE)
			Art.circle(c, ex + gx, ey + gy, r * 0.22, Color8(0x3B, 0x24, 0x14))
			Art.circle(c, ex + gx - r * 0.06, ey + gy - r * 0.07, r * 0.07, WHITE)
			continue
		Art.circle(c, ex, ey, r * 0.36, Color8(0x14, 0x10, 0x1F))
		var iris := Color8(0xFF, 0xE0, 0x66)
		match look.crest:
			Look.Crest.DRAGON: iris = Color8(0xFF, 0xB0, 0x20)
			Look.Crest.TIGER: iris = Color8(0xC6, 0xF0, 0x62)
			Look.Crest.COBRA: iris = Color8(0xFF, 0x5A, 0x6E)
		Art.circle(c, ex, ey, r * 0.3, iris)
		Art.circle(c, ex + gx * 1.3, ey + gy * 1.3, r * 0.17, Color8(0x14, 0x10, 0x1F))
		Art.circle(c, ex + gx * 1.3 + r * 0.06, ey + gy * 1.3 - r * 0.07, r * 0.065, Color(1, 1, 1, 0xEE / 255.0))


static func _tongue(c: CanvasItem, r: float, time: float, seed: int) -> void:
	var cycle := fmod(time * 0.65 + (seed % 17) * 0.137, 1.0)
	if cycle > 0.22:
		return
	var out := sin(cycle / 0.22 * PI) * r * 0.85
	var col := Color8(0xE5, 0x30, 0x4F)
	var w := r * 0.09
	var tip := r * 1.25 + out
	Art.line(c, r * 1.1, 0, tip, 0, col, w)
	Art.line(c, tip, 0, tip + r * 0.28, r * 0.17, col, w)
	Art.line(c, tip, 0, tip + r * 0.28, -r * 0.17, col, w)


static func _hood(c: CanvasItem, look: Look, base: Color, edge: Color, r: float) -> void:
	var o := Rect2(-r * 1.9, -r * 1.75, r * 2.1, r * 3.5)
	Art.oval(c, o, edge)
	Art.oval(c, o.grow(-r * 0.14), base)
	for side: float in SIDES:
		Art.oval_stroke(c, Rect2(-r * 1.25, r * 0.75 * side - r * 0.32, r * 0.65, r * 0.64), look.accent, r * 0.12)


static func _horns(c: CanvasItem, look: Look, edge: Color, r: float) -> void:
	for side: float in SIDES:
		var p := PackedVector2Array([Vector2(-r * 0.2, r * 0.62 * side)])
		Art.quad(p, p[0], Vector2(-r * 1.0, r * 1.0 * side), Vector2(-r * 1.75, r * 1.3 * side))
		Art.quad(p, p[p.size() - 1], Vector2(-r * 1.0, r * 0.62 * side), Vector2(-r * 0.6, r * 0.2 * side))
		Art.polygon(c, p, look.accent)
		Art.closed_stroke(c, p, edge, r * 0.07)
	for side: float in SIDES:
		var p := PackedVector2Array([Vector2(r * 1.05, r * 0.32 * side)])
		Art.quad(p, p[0], Vector2(r * 1.5, r * 0.75 * side), Vector2(r * 1.25, r * 1.25 * side))
		Art.stroke(c, p, look.accent, r * 0.07)


static func _ears(c: CanvasItem, base: Color, edge: Color, r: float) -> void:
	for side: float in SIDES:
		Art.circle(c, -r * 0.3, r * 0.92 * side, r * 0.38, edge)
		Art.circle(c, -r * 0.3, r * 0.92 * side, r * 0.3, base)
		Art.circle(c, -r * 0.28, r * 0.9 * side, r * 0.15, Color8(0xF2, 0xA0, 0xA8))


static func _dog_ears(c: CanvasItem, look: Look, r: float) -> void:
	for side: float in SIDES:
		var pivot := Vector2(-r * 0.2, r * 0.85 * side)
		var pts := Art.oval_points(Rect2(-r * 0.75, r * 0.85 * side - r * 0.32, r, r * 0.64), 0.0, 360.0, 20)
		var rot := deg_to_rad(-18.0 * side)
		for i in pts.size():
			pts[i] = pivot + (pts[i] - pivot).rotated(rot)
		pts.remove_at(pts.size() - 1)
		Art.polygon(c, pts, look.accent)
