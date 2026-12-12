class_name WormFace
extends RefCounted
## Cartoon faces for round-headed worms, drawn in the head's frame (+x forward, y across). Port of paint/WormFace.kt.

const INK := Color8(0x1B, 0x12, 0x26)
const SIDES := [-1.0, 1.0]


static func draw(c: CanvasItem, face: int, base: Color, r: float, gaze: float, time: float, seed: int, sprint: float) -> void:
	var line := r * 0.075
	var cycle := fmod(time * 0.4 + (seed % 23) * 0.173, 1.0)
	var chomp := sin(cycle / 0.12 * PI) if cycle < 0.12 else 0.0
	var angry := sprint > 0.25
	var blink := not angry and fmod(time * 0.23 + (seed % 13) * 0.29 + 0.5, 1.0) < 0.035
	var gx := cos(gaze) * r * 0.1
	var gy := sin(gaze) * r * 0.1
	_mouth(c, face, r, -1.0 if angry else chomp, line)
	for side: float in SIDES:
		var big := 1.0
		if face == Look.Face.GOOGLY:
			big = 1.25 if side > 0 else 0.8
		var ex := r * 0.18
		var ey := r * 0.4 * side
		var er := r * 0.3 * big
		if blink:
			_closed(c, ex, ey, er, line)
		elif face == Look.Face.TALL:
			_pill(c, ex, ey, er, gx, gy, line)
		else:
			_eye(c, face, ex, ey, er, gx, gy, time, seed, line)
		if face == Look.Face.SLEEPY and not blink:
			_lid(c, base, ex, ey, er, 0.42 if angry else 0.55, line)
		if face == Look.Face.GLASSES:
			c.draw_arc(Vector2(ex, ey), er * 1.22, 0, TAU, 24, INK, line * 1.15)
		_brow(c, face, ex, ey, er, side, angry, line)
	if face == Look.Face.GLASSES:
		Art.line(c, r * 0.18, -r * 0.4 + r * 0.36, r * 0.18, r * 0.4 - r * 0.36, INK, line)


static func _eye(c: CanvasItem, face: int, ex: float, ey: float, er: float, gx: float, gy: float, time: float, seed: int, line: float) -> void:
	Art.circle(c, ex, ey, er, Color.WHITE)
	c.draw_arc(Vector2(ex, ey), er, 0, TAU, 24, INK, line)
	var pr := er * (0.62 if face == Look.Face.SPARKLE else 0.5)
	var px := ex + gx
	var py := ey + gy
	Art.circle(c, px, py, pr, INK)
	if face == Look.Face.SPARKLE:
		var s := pr * (0.55 + 0.15 * sin(time * 6.0 + seed))
		_star(c, px - pr * 0.15, py - pr * 0.15, s)
	else:
		Art.circle(c, px - pr * 0.35, py - pr * 0.35, pr * 0.3, Color.WHITE)


static func _pill(c: CanvasItem, ex: float, ey: float, er: float, gx: float, gy: float, line: float) -> void:
	var o := Rect2(ex - er * 1.25, ey - er * 0.78, er * 2.25, er * 1.56)
	Art.oval(c, o, Color.WHITE)
	Art.oval_stroke(c, o, INK, line)
	Art.oval(c, Rect2(ex + gx - er * 0.55, ey + gy - er * 0.38, er, er * 0.76), INK)
	Art.circle(c, ex + gx - er * 0.25, ey + gy - er * 0.15, er * 0.13, Color.WHITE)


static func _closed(c: CanvasItem, ex: float, ey: float, er: float, line: float) -> void:
	Art.arc(c, Rect2(ex - er * 0.7, ey - er, er * 1.4, er * 2.0), 120.0, 120.0, INK, line)


static func _lid(c: CanvasItem, base: Color, ex: float, ey: float, er: float, cover: float, line: float) -> void:
	var edge := ex - er + er * 2.0 * cover
	# The skin-coloured part of the circle behind `edge` (Kotlin clips a filled circle to that rect).
	var pts := PackedVector2Array()
	var rr := er + line * 0.5
	var lim := clampf((edge - ex) / rr, -1.0, 1.0)
	var a0 := acos(lim)
	var steps := 16
	for i in steps + 1:
		var a := a0 + (TAU - 2.0 * a0) * i / steps
		pts.append(Vector2(ex + cos(a) * rr, ey + sin(a) * rr))
	Art.polygon(c, pts, base)
	var half := sqrt(maxf(0.0, er * er - (edge - ex) * (edge - ex)))
	Art.line(c, edge, ey - half, edge, ey + half, INK, line)
	c.draw_arc(Vector2(ex, ey), er, 0, TAU, 24, INK, line)


static func _brow(c: CanvasItem, face: int, ex: float, ey: float, er: float, side: float, angry: bool, line: float) -> void:
	var bx := ex - er * 1.45
	var out_y := ey + side * er * 0.7
	var in_y := ey - side * er * 0.55
	if angry:
		Art.line(c, bx - er * 0.25, out_y, bx + er * 0.45, in_y, INK, line)
	elif face == Look.Face.SLEEPY:
		Art.line(c, bx + er * 0.1, out_y, bx + er * 0.1, in_y, INK, line)
	elif face == Look.Face.GOOGLY and side > 0:
		Art.arc(c, Rect2(bx - er * 0.9, ey - er * 0.8, er, er * 1.6), 140.0, 80.0, INK, line)
	elif face == Look.Face.GLASSES:
		pass
	else:
		Art.arc(c, Rect2(bx - er * 0.35, ey - er * 0.7, er * 0.7, er * 1.4), 130.0, 100.0, INK, line)


static func _mouth(c: CanvasItem, face: int, r: float, open: float, line: float) -> void:
	var mx := r * 0.72
	if open < 0.0:
		var o := Rect2(mx - r * 0.12, -r * 0.3, r * 0.2, r * 0.6)
		c.draw_rect(o, Color.WHITE)
		c.draw_rect(o, INK, false, line)
		Art.line(c, mx - r * 0.02, -r * 0.28, mx - r * 0.02, r * 0.28, INK, line)
		for k in [-1, 0, 1]:
			Art.line(c, mx - r * 0.12, k * r * 0.12, mx + r * 0.08, k * r * 0.12, INK, line)
		return
	if open > 0.05:
		var o := Rect2(mx - r * 0.14, -r * 0.28, r * 0.1 * (0.6 + open) + r * 0.14, r * 0.56)
		var inset := r * 0.28 * (1.0 - open) * 0.6
		o = o.grow_individual(0, -inset, 0, -inset)
		Art.oval(c, o, Color8(0x4A, 0x12, 0x26))
		Art.circle(c, mx, 0.0, r * 0.1 * open, Color8(0xFF, 0x7F, 0xA0))
		Art.oval_stroke(c, o, INK, line)
		return
	match face:
		Look.Face.ROUND, Look.Face.TALL:
			_smile(c, mx, r, 0.26, line)
		Look.Face.SLEEPY:
			Art.line(c, mx, -r * 0.18, mx + r * 0.02, r * 0.14, INK, line)
		Look.Face.GOOGLY:
			_smile(c, mx, r, 0.22, line)
			var o := Rect2(mx + r * 0.02, r * 0.04, r * 0.22, r * 0.2)
			Art.oval(c, o, Color8(0xFF, 0x6F, 0x91))
			Art.oval_stroke(c, o, INK, line)
		Look.Face.GLASSES:
			_smile(c, mx, r, 0.22, line)
			for s: float in SIDES:
				var o := Rect2(Vector2(mx + r * 0.08, s * r * 0.01), Vector2(r * 0.14, s * r * 0.1)).abs()
				c.draw_rect(o, Color.WHITE)
				c.draw_rect(o, INK, false, line)
		Look.Face.SPARKLE:
			var pts := PackedVector2Array([Vector2(mx - r * 0.06, -r * 0.28)])
			Art.quad(pts, pts[0], Vector2(mx + r * 0.34, 0), Vector2(mx - r * 0.06, r * 0.28))
			Art.polygon(c, pts, Color8(0x4A, 0x12, 0x26))
			Art.closed_stroke(c, pts, INK, line)
		Look.Face.SMIRK:
			var pts := PackedVector2Array([Vector2(mx - r * 0.02, -r * 0.22)])
			Art.quad(pts, pts[0], Vector2(mx + r * 0.08, r * 0.02), Vector2(mx - r * 0.1, r * 0.24))
			Art.stroke(c, pts, INK, line)


static func _smile(c: CanvasItem, mx: float, r: float, half: float, line: float) -> void:
	var pts := PackedVector2Array([Vector2(mx - r * 0.06, -r * half)])
	Art.quad(pts, pts[0], Vector2(mx + r * 0.18, 0), Vector2(mx - r * 0.06, r * half))
	Art.stroke(c, pts, INK, line)


static func _star(c: CanvasItem, x: float, y: float, s: float) -> void:
	var ctr := Vector2(x, y)
	var pts := PackedVector2Array([Vector2(x, y - s)])
	Art.quad(pts, pts[pts.size() - 1], ctr, Vector2(x + s, y), 4)
	Art.quad(pts, pts[pts.size() - 1], ctr, Vector2(x, y + s), 4)
	Art.quad(pts, pts[pts.size() - 1], ctr, Vector2(x - s, y), 4)
	Art.quad(pts, pts[pts.size() - 1], ctr, Vector2(x, y - s), 4)
	pts.remove_at(pts.size() - 1)
	Art.polygon(c, pts, Color.WHITE)
