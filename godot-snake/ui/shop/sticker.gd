class_name Sticker
extends RefCounted
## The shop's "sticker" look, ported from Kit.card()/tabFace(): a gradient face with a ring outline sitting on a darker
## lip. Drawn as vertex-coloured polygons so the gradient follows the rounded corners.

## Indian-rupee-free digit grouping, like Kotlin's "%,d".
static func group(n: int) -> String:
	var s := str(absi(n))
	var out := ""
	for i in s.length():
		if i > 0 and (s.length() - i) % 3 == 0:
			out += ","
		out += s[i]
	return ("-" if n < 0 else "") + out


static func shade(c: Color, f: float) -> Color:
	return Color(c.r * f, c.g * f, c.b * f, c.a)


## Outline of a rounded rectangle, clockwise from the top-left corner's end.
static func outline(rect: Rect2, radius: float, steps := 8) -> PackedVector2Array:
	var r := minf(radius, minf(rect.size.x, rect.size.y) * 0.5)
	var pts := PackedVector2Array()
	var corners := [
		[rect.position + Vector2(r, r), PI],
		[Vector2(rect.end.x - r, rect.position.y + r), PI * 1.5],
		[rect.end - Vector2(r, r), 0.0],
		[Vector2(rect.position.x + r, rect.end.y - r), PI * 0.5],
	]
	for c in corners:
		for i in steps + 1:
			var a: float = c[1] + (PI * 0.5) * i / steps
			pts.append(c[0] + Vector2(cos(a), sin(a)) * r)
	return pts


## A filled rounded rectangle blending `top` into `bottom`, with an optional ring.
static func face(c: CanvasItem, rect: Rect2, radius: float, top: Color, bottom: Color, ring := Color(0, 0, 0, 0), ring_w := 0.0) -> void:
	var pts := outline(rect, radius)
	var colors := PackedColorArray()
	for p in pts:
		colors.append(top.lerp(bottom, clampf((p.y - rect.position.y) / maxf(rect.size.y, 1.0), 0.0, 1.0)))
	c.draw_polygon(pts, colors)
	if ring.a > 0.0 and ring_w > 0.0:
		var loop := pts.duplicate()
		loop.append(pts[0])
		c.draw_polyline(loop, ring, ring_w, true)


## The card: darker lip underneath, face on top inset by `lip` at the bottom.
static func card(c: CanvasItem, rect: Rect2, radius: float, lip: float, base: Color, ring: Color, ring_w: float) -> void:
	face(c, rect, radius, shade(base, 0.55), shade(base, 0.55), ring, ring_w)
	face(c, Rect2(rect.position, rect.size - Vector2(0, lip)), radius, base, shade(base, 0.82), ring, ring_w)
