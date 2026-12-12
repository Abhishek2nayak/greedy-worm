class_name Fonts
extends RefCounted
## The game's type: Space Grotesk (the font the Kotlin build showed on the test phone). "heavy" stands in for
## Android's sans-serif-black, "medium" for sans-serif-medium.

static var _heavy: FontFile
static var _medium: FontFile
static var _regular: FontFile


static func heavy() -> FontFile:
	if _heavy == null:
		_heavy = load("res://assets/fonts/SpaceGrotesk-Bold.ttf")
	return _heavy


static func medium() -> FontFile:
	if _medium == null:
		_medium = load("res://assets/fonts/SpaceGrotesk-Medium.ttf")
	return _medium


static func regular() -> FontFile:
	if _regular == null:
		_regular = load("res://assets/fonts/SpaceGrotesk-Regular.ttf")
	return _regular


## Android drawText: x is left/centre/right by `align` (-1, 0, 1), y the baseline.
static func text(c: CanvasItem, font: Font, s: String, x: float, y: float, size: float, color: Color, align := -1) -> void:
	var px := maxi(1, roundi(size))
	var w := font.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var left := x if align < 0 else (x - w * 0.5 if align == 0 else x - w)
	c.draw_string(font, Vector2(left, y), s, HORIZONTAL_ALIGNMENT_LEFT, -1, px, color)


static func outline(c: CanvasItem, font: Font, s: String, x: float, y: float, size: float, width: float, color: Color, align := -1) -> void:
	var px := maxi(1, roundi(size))
	var w := font.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var left := x if align < 0 else (x - w * 0.5 if align == 0 else x - w)
	c.draw_string_outline(font, Vector2(left, y), s, HORIZONTAL_ALIGNMENT_LEFT, -1, px, maxi(1, roundi(width)), color)


static func width(font: Font, s: String, size: float) -> float:
	return font.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, maxi(1, roundi(size))).x
