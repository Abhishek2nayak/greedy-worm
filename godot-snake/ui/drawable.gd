class_name Drawable
extends RefCounted
## Draws the Kotlin app's drawables (converted by tools/convert_drawables.py) at any size, the way Android composes
## them: shapes with rounded corners, gradient or solid fills and strokes, layer-list insets, selectors, vectors
## stretched to their view and 9-patches. `dp` is screen pixels per Android dp.

static var _specs := {}
static var _tex := {}


static func specs() -> Dictionary:
	if _specs.is_empty():
		var f := FileAccess.open("res://assets/ui/drawables.json", FileAccess.READ)
		_specs = JSON.parse_string(f.get_as_text())
	return _specs


static func has(name: String) -> bool:
	return specs().has(name)


## state: "default", "pressed", "disabled" or "selected". progress fills <clip> layers (progress bars).
static func draw(c: CanvasItem, name: String, rect: Rect2, dp: float, state := "default", progress := 1.0, tint := Color.WHITE) -> void:
	var layers: Array = specs().get(name, [])
	for layer: Dictionary in layers:
		_layer(c, layer, rect, dp, state, progress, tint)


static func _layer(c: CanvasItem, layer: Dictionary, rect: Rect2, dp: float, state: String, progress: float, tint: Color) -> void:
	match layer.type:
		"shape":
			_shape(c, layer, rect, dp, tint)
		"box":
			_layer(c, layer.child, _place(layer.box, rect, dp), dp, state, progress, tint)
		"clip":
			var r := rect
			r.size.x *= clampf(progress, 0.0, 1.0)
			if r.size.x > 0.5:
				_layer(c, layer.child, r, dp, state, progress, tint)
		"selector":
			var pick: Array = layer.get(state, layer.get("default", []))
			if pick == null or pick.is_empty():
				pick = layer.get("default", [])
			for inner: Dictionary in pick:
				_layer(c, inner, rect, dp, state, progress, tint)
		"vector":
			var t := _texture(layer.svg)
			var col := tint
			if layer.has("tint"):
				col = _color(layer.tint) * tint
			if t:
				c.draw_texture_rect(t, rect, false, col)
		"ninepatch":
			var t := _texture(layer.png)
			if t == null:
				return
			var sb := StyleBoxTexture.new()
			sb.texture = t
			var m: Array = layer.margins
			sb.texture_margin_left = m[0]
			sb.texture_margin_top = m[1]
			sb.texture_margin_right = m[2]
			sb.texture_margin_bottom = m[3]
			sb.modulate_color = tint
			var k := dp / float(layer.density)
			c.draw_set_transform(rect.position, 0.0, Vector2(k, k))
			c.draw_style_box(sb, Rect2(Vector2.ZERO, rect.size / k))
			c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)


static func _texture(path: String) -> Texture2D:
	if not _tex.has(path):
		_tex[path] = load(path) if ResourceLoader.exists(path) else null
	return _tex[path]


static func _place(box: Dictionary, rect: Rect2, dp: float) -> Rect2:
	var ins: Array = box.get("inset", [0, 0, 0, 0])
	var r := Rect2(rect.position + Vector2(ins[0], ins[1]) * dp, rect.size - Vector2(ins[0] + ins[2], ins[1] + ins[3]) * dp)
	if box.has("size"):
		var size := Vector2(box.size[0], box.size[1]) * dp
		var g: String = box.get("gravity", "center")
		var pos := r.position + (r.size - size) * 0.5
		if g.contains("start") or g.contains("left"):
			pos.x = r.position.x
		elif g.contains("end") or g.contains("right"):
			pos.x = r.end.x - size.x
		if g.contains("top"):
			pos.y = r.position.y
		elif g.contains("bottom"):
			pos.y = r.end.y - size.y
		r = Rect2(pos, size)
	return r


static func _color(v: Array) -> Color:
	return Color(v[0], v[1], v[2], v[3])


## Gradient colour at a point given as fractions (fx, fy) across the shape.
static func _grad(g: Dictionary, fx: float, fy: float) -> Color:
	var t := 0.0
	if g.type == "radial":
		var d := Vector2(fx - g.cx, fy - g.cy).length()
		t = clampf(d / 0.5, 0.0, 1.0)
	else:
		var a := int(g.angle) % 360
		match a:
			0: t = fx
			45: t = (fx + (1.0 - fy)) * 0.5
			90: t = 1.0 - fy
			135: t = ((1.0 - fx) + (1.0 - fy)) * 0.5
			180: t = 1.0 - fx
			225: t = ((1.0 - fx) + fy) * 0.5
			270: t = fy
			315: t = (fx + fy) * 0.5
	var s := _color(g.start)
	var e := _color(g.end)
	if g.has("center"):
		var m := _color(g.center)
		return s.lerp(m, t * 2.0) if t < 0.5 else m.lerp(e, (t - 0.5) * 2.0)
	return s.lerp(e, t)


## Half-width extent of a rounded rect (or oval) at height y: returns [x_left, x_right].
static func _span(r: Rect2, radii: Array, oval: bool, y: float) -> Vector2:
	if oval:
		var cy := r.position.y + r.size.y * 0.5
		var ry := r.size.y * 0.5
		var k := clampf((y - cy) / maxf(ry, 0.001), -1.0, 1.0)
		var hw := r.size.x * 0.5 * sqrt(maxf(0.0, 1.0 - k * k))
		var cx := r.position.x + r.size.x * 0.5
		return Vector2(cx - hw, cx + hw)
	var top := r.position.y
	var bottom := r.end.y
	var left := r.position.x
	var right := r.end.x
	var lx := left
	var rx := right
	var tl: float = radii[0]
	var tr: float = radii[1]
	var br: float = radii[2]
	var bl: float = radii[3]
	if y < top + tl:
		var dy := top + tl - y
		lx = left + tl - sqrt(maxf(0.0, tl * tl - dy * dy))
	elif y > bottom - bl:
		var dy := y - (bottom - bl)
		lx = left + bl - sqrt(maxf(0.0, bl * bl - dy * dy))
	if y < top + tr:
		var dy := top + tr - y
		rx = right - tr + sqrt(maxf(0.0, tr * tr - dy * dy))
	elif y > bottom - br:
		var dy := y - (bottom - br)
		rx = right - br + sqrt(maxf(0.0, br * br - dy * dy))
	return Vector2(lx, rx)


static func _radii(spec: Dictionary, r: Rect2, dp: float) -> Array:
	var cr: Array = spec.get("corners", [0, 0, 0, 0])
	var lim := minf(r.size.x, r.size.y) * 0.5
	return [minf(cr[0] * dp, lim), minf(cr[1] * dp, lim), minf(cr[2] * dp, lim), minf(cr[3] * dp, lim)]


static func _shape(c: CanvasItem, spec: Dictionary, rect: Rect2, dp: float, tint: Color) -> void:
	if rect.size.x <= 0.5 or rect.size.y <= 0.5:
		return
	var oval: bool = spec.shape == "oval"
	var radii := _radii(spec, rect, dp)
	var has_fill := spec.has("solid") or spec.has("gradient")
	if has_fill:
		_fill(c, spec, rect, radii, oval, tint)
	if spec.has("stroke") and spec.stroke.width > 0.0:
		var w: float = maxf(1.0, spec.stroke.width * dp)
		var inner := rect.grow(-w * 0.5)
		var ir := _radii(spec, inner, dp)
		for i in 4:
			ir[i] = maxf(0.0, radii[i] - w * 0.5)
		var pts := outline(inner, ir, oval)
		pts.append(pts[0])
		c.draw_polyline(pts, _color(spec.stroke.color) * tint, w, true)


## Extra gradient rows laid through each corner band.
const CORNER_ROWS := 10


## Rows of vertices across the shape so gradients (and their centre stop) come out right at any size.
static func _fill(c: CanvasItem, spec: Dictionary, rect: Rect2, radii: Array, oval: bool, tint: Color) -> void:
	var solid := spec.has("solid")
	var col := _color(spec.solid) * tint if solid else Color.WHITE
	if solid and not oval and radii == [0.0, 0.0, 0.0, 0.0]:
		c.draw_rect(rect, col)
		return
	if solid:
		c.draw_colored_polygon(outline(rect, radii, oval), col)
		return
	var g: Dictionary = spec.gradient
	var rows := 24
	var cols := 6
	var pts := PackedVector2Array()
	var cols_c := PackedColorArray()
	var idx := PackedInt32Array()
	var ys := PackedFloat32Array()
	for i in rows + 1:
		ys.append(rect.position.y + rect.size.y * i / rows)
	# Dense rows through the corner bands, so each round corner is many short steps instead of one straight wedge.
	if not oval:
		var top_r := maxf(radii[0], radii[1])
		var bottom_r := maxf(radii[2], radii[3])
		for i in range(1, CORNER_ROWS):
			var f := float(i) / CORNER_ROWS
			ys.append(rect.position.y + top_r * f * f)
			ys.append(rect.end.y - bottom_r * f * f)
	else:
		for i in range(1, CORNER_ROWS):
			var f := float(i) / CORNER_ROWS
			ys.append(rect.position.y + rect.size.y * 0.25 * f * f)
			ys.append(rect.end.y - rect.size.y * 0.25 * f * f)
	ys.sort()
	rows = ys.size() - 1
	for y_i in ys.size():
		var y := ys[y_i]
		var sp := _span(rect, radii, oval, y)
		for j in cols + 1:
			var x := lerpf(sp.x, sp.y, float(j) / cols)
			pts.append(Vector2(x, y))
			cols_c.append(_grad(g, (x - rect.position.x) / rect.size.x, (y - rect.position.y) / rect.size.y) * tint)
	for i in rows:
		for j in cols:
			var a := i * (cols + 1) + j
			var b := a + cols + 1
			idx.append_array([a, a + 1, b, a + 1, b + 1, b])
	RenderingServer.canvas_item_add_triangle_array(c.get_canvas_item(), idx, pts, cols_c)


## The shape's outline as a polygon (clockwise from the top-left corner's end).
static func outline(r: Rect2, radii: Array, oval: bool) -> PackedVector2Array:
	var pts := PackedVector2Array()
	if oval:
		var n := 48
		var ctr := r.get_center()
		for i in n:
			var a := TAU * i / n
			pts.append(ctr + Vector2(cos(a) * r.size.x * 0.5, sin(a) * r.size.y * 0.5))
		return pts
	var corners := [
		[Vector2(r.position.x + radii[0], r.position.y + radii[0]), radii[0], PI, 1.5 * PI],
		[Vector2(r.end.x - radii[1], r.position.y + radii[1]), radii[1], 1.5 * PI, TAU],
		[Vector2(r.end.x - radii[2], r.end.y - radii[2]), radii[2], 0.0, 0.5 * PI],
		[Vector2(r.position.x + radii[3], r.end.y - radii[3]), radii[3], 0.5 * PI, PI],
	]
	for cn: Array in corners:
		var rr: float = cn[1]
		if rr <= 0.5:
			pts.append(cn[0])
			continue
		var steps := clampi(int(rr / 2.0), 4, 16)
		for i in steps + 1:
			var a: float = lerpf(cn[2], cn[3], float(i) / steps)
			pts.append(cn[0] + Vector2(cos(a), sin(a)) * rr)
	return pts
