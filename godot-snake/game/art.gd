class_name Art
extends RefCounted
## Images and drawing helpers shared by the painters. Port of paint/Art.kt plus small primitives Android's Canvas had.

const ITEM_FILL := 0.88
const ICON_FILL := 0.94
const FOODS := ["food_00", "food_01", "food_02", "food_03", "food_04", "food_05", "food_06", "food_07", "food_08", "food_09",
	"food_10", "food_11", "food_12", "food_13", "food_14", "food_15", "food_16", "food_17", "food_jelly_bean", "food_gummy_bear"]

static var _cache := {}
static var _disc: Texture2D
static var _blob: Texture2D
static var _ring_tex: Texture2D


## A drawable from the Android res folder, by its resource name.
static func tex(name: String) -> Texture2D:
	if _cache.has(name):
		return _cache[name]
	var found: Texture2D = null
	for ext in [".webp", ".png", ".jpg"]:
		var path: String = "res://assets/res/" + name + ext
		if ResourceLoader.exists(path):
			found = load_path(path)
			break
	_cache[name] = found
	return found


static func load_path(path: String) -> Texture2D:
	return ResourceLoader.load(path) as Texture2D


## A white antialiased disc filling its texture, for draw_texture_rect tinted circles.
static func disc() -> Texture2D:
	if _disc == null:
		var n := 128
		var img := Image.create(n, n, true, Image.FORMAT_RGBA8)
		var h := n * 0.5
		for y in n:
			for x in n:
				var d := Vector2(x + 0.5 - h, y + 0.5 - h).length()
				img.set_pixel(x, y, Color(1, 1, 1, clampf(h - d, 0.0, 1.0)))
		img.generate_mipmaps()
		_disc = ImageTexture.create_from_image(img)
	return _disc


## Soft blob: brightest in the middle, gone by the edge (stops 1, 0.7, 0.3, 0 at 0, 0.3, 0.65, 1).
static func blob() -> Texture2D:
	if _blob == null:
		var n := 64
		var img := Image.create(n, n, true, Image.FORMAT_RGBA8)
		var h := n * 0.5
		for y in n:
			for x in n:
				var t := Vector2(x + 0.5 - h, y + 0.5 - h).length() / h
				var a := 0.0
				if t < 0.3:
					a = lerpf(1.0, 0.7, t / 0.3)
				elif t < 0.65:
					a = lerpf(0.7, 0.3, (t - 0.3) / 0.35)
				elif t < 1.0:
					a = lerpf(0.3, 0.0, (t - 0.65) / 0.35)
				img.set_pixel(x, y, Color(1, 1, 1, a))
		img.generate_mipmaps()
		_blob = ImageTexture.create_from_image(img)
	return _blob


## The King Worm crown (assets/res/icon_crown), `half` wide each side of (x, y), centred there.
static func crown(c: CanvasItem, x: float, y: float, half: float) -> void:
	var t := tex("icon_crown")
	if t == null:
		return
	c.draw_texture_rect(t, Rect2(x - half, y - half, half * 2.0, half * 2.0), false)


static func circle(c: CanvasItem, x: float, y: float, r: float, color: Color) -> void:
	if r <= 0.0:
		return
	c.draw_texture_rect(disc(), Rect2(x - r, y - r, r * 2.0, r * 2.0), false, color)


## A stroke of `width` along points with round caps, like a Paint with ROUND cap and join.
static func stroke(c: CanvasItem, pts: PackedVector2Array, color: Color, width: float, round_caps := true) -> void:
	if pts.size() < 2:
		if pts.size() == 1 and round_caps:
			circle(c, pts[0].x, pts[0].y, width * 0.5, color)
		return
	c.draw_polyline(pts, color, width)
	if round_caps:
		circle(c, pts[0].x, pts[0].y, width * 0.5, color)
		circle(c, pts[pts.size() - 1].x, pts[pts.size() - 1].y, width * 0.5, color)


static func line(c: CanvasItem, x0: float, y0: float, x1: float, y1: float, color: Color, width: float, round_caps := true) -> void:
	c.draw_line(Vector2(x0, y0), Vector2(x1, y1), color, width)
	if round_caps:
		circle(c, x0, y0, width * 0.5, color)
		circle(c, x1, y1, width * 0.5, color)


## Android drawBitmap(b, matrix) with the matrix translate(-ax,-ay) scale(s) rotate(angle) translate(x,y).
static func place(c: CanvasItem, image: Texture2D, ax: float, ay: float, scale: float, angle: float, x: float, y: float, modulate := Color.WHITE) -> void:
	c.draw_set_transform(Vector2(x, y), angle, Vector2(scale, scale))
	c.draw_texture(image, Vector2(-ax, -ay), modulate)
	c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)


static func argb(v: int) -> Color:
	return Color8((v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF, (v >> 24) & 0xFF)


static func with_alpha(col: Color, a255: float) -> Color:
	return Color(col.r, col.g, col.b, clampf(a255, 0.0, 255.0) / 255.0)


# --- Shapes Android's Path/RectF gave for free ---------------------------------------------------------------

## Points round an oval inside `r` from start_deg sweeping sweep_deg (Android drawArc angles: degrees, clockwise).
static func oval_points(r: Rect2, start_deg := 0.0, sweep_deg := 360.0, n := 24) -> PackedVector2Array:
	var out := PackedVector2Array()
	var c := r.get_center()
	var hx := r.size.x * 0.5
	var hy := r.size.y * 0.5
	for i in n + 1:
		var a := deg_to_rad(start_deg + sweep_deg * i / n)
		out.append(c + Vector2(cos(a) * hx, sin(a) * hy))
	return out


static func oval(c: CanvasItem, r: Rect2, color: Color) -> void:
	var pts := oval_points(r, 0.0, 360.0, 28)
	pts.remove_at(pts.size() - 1)
	c.draw_colored_polygon(pts, color)


static func oval_stroke(c: CanvasItem, r: Rect2, color: Color, width: float) -> void:
	c.draw_polyline(oval_points(r, 0.0, 360.0, 28), color, width)


static func arc(c: CanvasItem, r: Rect2, start_deg: float, sweep_deg: float, color: Color, width: float) -> void:
	stroke(c, oval_points(r, start_deg, sweep_deg, 14), color, width)


static func cubic(out: PackedVector2Array, p0: Vector2, p1: Vector2, p2: Vector2, p3: Vector2, n := 10) -> void:
	for i in range(1, n + 1):
		var t := float(i) / n
		var u := 1.0 - t
		out.append(p0 * u * u * u + p1 * 3.0 * u * u * t + p2 * 3.0 * u * t * t + p3 * t * t * t)


static func quad(out: PackedVector2Array, p0: Vector2, p1: Vector2, p2: Vector2, n := 8) -> void:
	for i in range(1, n + 1):
		var t := float(i) / n
		var u := 1.0 - t
		out.append(p0 * u * u + p1 * 2.0 * u * t + p2 * t * t)


static func polygon(c: CanvasItem, pts: PackedVector2Array, color: Color) -> void:
	if pts.size() >= 3:
		c.draw_colored_polygon(pts, color)


static func closed_stroke(c: CanvasItem, pts: PackedVector2Array, color: Color, width: float) -> void:
	if pts.size() < 2:
		return
	var loop := pts.duplicate()
	loop.append(pts[0])
	c.draw_polyline(loop, color, width)
