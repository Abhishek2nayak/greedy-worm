class_name TiffinRig
extends RefCounted
## Tiffin Titan, the first rigged skin: a steel tiffin worm whose face reacts like a Rive state machine.
## Every part comes from app/reference/outputs/tiffin_titan/rive_ready, all head parts on one 512 px canvas, so they
## line up with one shared transform. Moods (WormMotion.Mood): idle with blinks and roaming pupils, chomping with the
## lid hopping, boosting with angry brows, a rattling lid and steam, scared with wide eyes, a sweat drop and alert
## lines, and knocked out with X eyes while the lid flies off.

const ID := 46
const DIR := "res://assets/skins/tiffin_titan/"
const CANVAS := 512.0
## The head's round container: centre and radius on the canvas.
const HEAD_C := Vector2(165, 256)
const HEAD_R := 150.0
const HEAD_FIT := 0.9
const LID_C := Vector2(126, 247)
const PUPIL_REACH := 9.0
const STEAM_AT := Vector2(77, 124)
const SWEAT_AT := Vector2(282, 152)
const ALERT_AT := Vector2(335, 170)
## Rows of body_strip.png that span the worm's width.
const STRIP_CORE_TOP := 12.0
const STRIP_CORE_BOTTOM := 340.0
const TAIL_CORE_X := 0.8
const TAIL_CORE_R := 0.302
static var GLOW := PackedColorArray([Color(0.1, 0.9, 0.88), Color(1.0, 0.55, 0.15), Color(1.0, 0.25, 0.3)])

static var _tex := {}


static func tex(name: String) -> Texture2D:
	if not _tex.has(name):
		_tex[name] = Art.load_path(DIR + name + ".png")
	return _tex[name]


static func is_rigged(look: Look) -> bool:
	return look != null and look.id == ID and look.kitbash.is_empty()


# --- Body --------------------------------------------------------------------------------------------------------

## The bending tier strip, then the tail cap over its end.
static func body(c: CanvasItem, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array,
		_idx: PackedInt32Array, _time: float, _sprint: float) -> void:
	_strip(c, n, xs, ys, rs)
	# The cap goes on last so its rounded end closes the strip's cut edge.
	var last := n - 1
	var tail := tex("tail")
	var tw := float(tail.get_width())
	var away := _away_angle(n, xs, ys, rs)
	Art.place(c, tail, TAIL_CORE_X * tw, tail.get_height() * 0.5, rs[last] / (TAIL_CORE_R * tw), away + PI, xs[last], ys[last])


## The body as one mesh bent along the worm: the baked tier strip (tools/build_tiffin_strip.py) repeats along it, so
## turns bend the steel instead of opening gaps, and gulps widen it smoothly. Laid tail to head so where the worm
## crosses itself the part nearer the head is on top.
static func _strip(c: CanvasItem, n: int, xs: PackedFloat32Array, ys: PackedFloat32Array, rs: PackedFloat32Array) -> void:
	var bmp := tex("body_strip")
	if bmp == null or n < 2:
		return
	var th := float(bmp.get_height())
	var core := STRIP_CORE_BOTTOM - STRIP_CORE_TOP
	var mid := (STRIP_CORE_TOP + STRIP_CORE_BOTTOM) * 0.5
	# One texture period on screen, from the unswollen radius so the steel never swims during a gulp.
	var period := float(bmp.get_width()) * 2.0 * rs[0] / core
	var last := n - 1
	var along := 0.0
	var points := PackedVector2Array()
	var uvs := PackedVector2Array()
	points.resize(n * 2)
	uvs.resize(n * 2)
	for k in n:
		if k > 0:
			along += Vector2(xs[k] - xs[k - 1], ys[k] - ys[k - 1]).length()
		# Direction from a wide window, so single kinks in the samples don't twist the strip.
		var a := maxi(k - 2, 0)
		var b := mini(k + 2, last)
		var fx := xs[a] - xs[b]
		var fy := ys[a] - ys[b]
		var l := sqrt(fx * fx + fy * fy)
		if l > 1e-4:
			fx /= l
			fy /= l
		else:
			fx = 1.0
			fy = 0.0
		var s := 2.0 * rs[k] / core
		var nx := -fy
		var ny := fx
		var o := (last - k) * 2
		points[o] = Vector2(xs[k] - nx * mid * s, ys[k] - ny * mid * s)
		points[o + 1] = Vector2(xs[k] + nx * (th - mid) * s, ys[k] + ny * (th - mid) * s)
		# u grows towards the head (the art's head is at its right), measured from the head so it rides the body.
		var u := -along / period
		uvs[o] = Vector2(u, 0.0)
		uvs[o + 1] = Vector2(u, 1.0)
	var indices := PackedInt32Array()
	indices.resize(last * 6)
	for q in last:
		var i := q * 2
		var w := q * 6
		indices[w] = i; indices[w + 1] = i + 2; indices[w + 2] = i + 1
		indices[w + 3] = i + 1; indices[w + 4] = i + 2; indices[w + 5] = i + 3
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


# --- Head --------------------------------------------------------------------------------------------------------

## `m` may be null (previews); then the face idles on `time` alone.
static func head(c: CanvasItem, x: float, y: float, r: float, heading: float, aim: float, time: float,
		m: WormMotion.State, dead_for := -1.0) -> void:
	var w := PackedFloat32Array([1.0, 0.0, 0.0, 0.0, 0.0])
	var hop := 0.0
	var age := 1.0
	var blink := false
	var t := time
	if m != null:
		w = m.weight
		hop = m.hop
		age = m.mood_age
		blink = m.blinking()
		t = m.time
	var dead := dead_for >= 0.0
	if dead:
		w = PackedFloat32Array([0.0, 0.0, 0.0, 0.0, 1.0])
		age = dead_for
	# Squash and stretch: a pop when the mood changes, a chomp while eating, a slow breath otherwise.
	var pop := 0.09 * exp(-age * 9.0) * cos(age * 28.0)
	var chomp := hop * 0.07 * absf(sin(t * 22.0))
	var breath := 0.015 * sin(t * 3.1)
	var s := r * HEAD_FIT / HEAD_R
	var sx := s * (1.0 + pop + chomp + breath)
	var sy := s * (1.0 - pop * 0.6 + chomp * 0.5 + breath)
	var base := Transform2D(heading, Vector2(sx, sy), 0.0, Vector2(x, y)) * Transform2D(0.0, -HEAD_C)
	_draw(c, base, tex("head_body"), 1.0)
	_lid(c, base, w, hop, t, dead_for)
	var idle := w[WormMotion.Mood.IDLE]
	var eat := w[WormMotion.Mood.EAT]
	var boost := w[WormMotion.Mood.BOOST]
	var scared := w[WormMotion.Mood.DANGER]
	var ko := w[WormMotion.Mood.DEAD]
	_draw(c, base, tex("blush"), 1.0 - ko * 0.5)
	# Mouth: chomps open and shut while eating, gasps when scared.
	var open := scared + eat * (1.0 if sin(t * 22.0) > 0.0 else 0.0) + ko
	_draw(c, base, tex("mouth_open"), minf(open, 1.0))
	_draw(c, base, tex("mouth_smile"), maxf(0.0, 1.0 - open))
	# Eyes.
	if idle > 0.01:
		if blink:
			_draw(c, base, tex("eyes_closed"), idle)
		else:
			_draw(c, base, tex("eyes_open"), idle)
			var look := wrapf(aim - heading, -PI, PI)
			var roam := Vector2(cos(look), sin(look)) * PUPIL_REACH * minf(1.0, absf(look) * 2.0 + 0.4)
			roam += Vector2(sin(t * 0.7), cos(t * 0.9)) * 2.0
			_draw(c, base * Transform2D(0.0, roam), tex("pupils"), idle)
	_draw(c, base, tex("eyes_happy"), eat)
	_draw(c, base, tex("eyes_angry"), boost)
	if boost > 0.01:
		var furrow := Transform2D(0.0, Vector2(0.0, 3.0 * sin(t * 30.0)))
		_draw(c, base * furrow, tex("brows_angry"), boost)
	if scared > 0.01:
		var tremble := Transform2D(0.0, Vector2(sin(t * 47.0), cos(t * 53.0)) * 2.5)
		_draw(c, base * tremble, tex("eyes_wide"), scared)
	_draw(c, base, tex("eyes_x"), ko)
	_steam(c, base, boost, t)
	_fright(c, base, scared, t)


static func _lid(c: CanvasItem, base: Transform2D, w: PackedFloat32Array, hop: float, t: float, dead_for: float) -> void:
	var lid := tex("lid")
	if dead_for >= 0.0:
		# Knocked off: it flies back and spins away as the worm fades.
		var f := minf(dead_for / 0.5, 1.0)
		var off := Vector2(-260.0 * f, -140.0 * f + 200.0 * f * f)
		_draw(c, base * _about(LID_C, f * 5.0, 1.0 + f * 0.4, off), lid, 1.0 - f)
		return
	var boost := w[WormMotion.Mood.BOOST]
	var scared := w[WormMotion.Mood.DANGER]
	# Hops on every bite, rattles while boosting or scared.
	var lift := hop * absf(sin(t * 22.0))
	var rattle := sin(t * 38.0) * (0.07 * boost + 0.05 * scared)
	var k := 1.0 + lift * 0.12
	var shift := Vector2(-6.0, -10.0) * lift + Vector2(0.0, sin(t * 41.0) * 3.0 * boost)
	_draw(c, base * _about(LID_C, rattle, k, shift), lid, 1.0)


## Puffs leave the lid and drift back over the body while boosting.
static func _steam(c: CanvasItem, base: Transform2D, boost: float, t: float) -> void:
	if boost < 0.02:
		return
	var puff := tex("steam_puff")
	for p in 3:
		var ph := fposmod(t * 1.7 + p / 3.0, 1.0)
		var off := Vector2(-150.0 * ph, -40.0 * ph + sin(t * 6.0 + p) * 10.0)
		var a := boost * (1.0 - ph) * minf(1.0, ph * 6.0)
		_draw(c, base * _about(STEAM_AT, ph * 0.8, 0.7 + ph * 0.9, off), puff, a)


static func _fright(c: CanvasItem, base: Transform2D, scared: float, t: float) -> void:
	if scared < 0.02:
		return
	var slide := fposmod(t * 1.2, 1.0)
	_draw(c, base * Transform2D(0.0, Vector2(0.0, slide * 26.0)), tex("sweat_drop"), scared * (1.0 - slide * slide))
	var burst := 1.0 + 0.18 * absf(sin(t * 12.0))
	_draw(c, base * _about(ALERT_AT, 0.0, burst, Vector2.ZERO), tex("alert_lines"), scared)


## A transform that turns and scales a layer about `pivot` (canvas px), then shifts it.
static func _about(pivot: Vector2, angle: float, k: float, shift: Vector2) -> Transform2D:
	return Transform2D(angle, Vector2(k, k), 0.0, pivot + shift) * Transform2D(0.0, -pivot)


static func _draw(c: CanvasItem, m: Transform2D, image: Texture2D, alpha: float) -> void:
	if alpha <= 0.01 or image == null:
		return
	c.draw_set_transform_matrix(m)
	c.draw_texture(image, Vector2.ZERO, Color(1, 1, 1, minf(alpha, 1.0)))
	c.draw_set_transform_matrix(Transform2D.IDENTITY)
