class_name SkinsKit
extends RefCounted
## Drawing helpers for the Skins screen: the Kotlin Kit's sticker look (flat face, ink outline, darker lip), text that
## shrinks to fit, the coin price and small icons, all in dp so they match the other screens.

const SUN := Color8(0xFF, 0xC2, 0x1F)
const ACTIVE_INK := Color8(0x3A, 0x1C, 0x00)
const CARD_FACE := Color8(0x30, 0x24, 0x37)
const GREEN := Color8(0x2F, 0xAE, 0x4E)
const GREEN_LIGHT := Color8(0x6B, 0xE5, 0x8A)
const GOLD_SOFT := Color8(0xFF, 0xD6, 0x6B)
const DIM_TEXT := Color(UI.TEXT_MAIN, 0.8)
const NO_COLOR := Color(0, 0, 0, 0)

static var _glow_tex: Dictionary = {}
static var _stage_tex: Dictionary = {}
static var _coin: Texture2D


static func shade(c: Color, k: float) -> Color:
	return Color(c.r * k, c.g * k, c.b * k, c.a)


static func coin() -> Texture2D:
	if _coin == null:
		_coin = Art.tex("coin")
	return _coin


## A rounded rectangle with an optional outline, drawn with a StyleBox so corners stay antialiased.
static func box(c: CanvasItem, r: Rect2, fill: Color, radius_dp: float, border := NO_COLOR, border_dp := 0.0) -> void:
	var sb := StyleBoxFlat.new()
	sb.bg_color = fill
	sb.set_corner_radius_all(roundi(radius_dp * UI.dp()))
	if border.a > 0.0 and border_dp > 0.0:
		sb.set_border_width_all(maxi(1, roundi(border_dp * UI.dp())))
		sb.border_color = border
	sb.anti_aliasing = true
	sb.draw(c.get_canvas_item(), r)


## The Kit.card sticker: a darker lip under a face with the same outline.
static func sticker(c: CanvasItem, r: Rect2, face: Color, radius_dp: float, lip_dp: float, ring: Color, ring_dp: float) -> void:
	var lip := lip_dp * UI.dp()
	box(c, r, shade(face, 0.55), radius_dp, ring, ring_dp)
	box(c, Rect2(r.position, Vector2(r.size.x, maxf(r.size.y - lip, 1.0))), face, radius_dp, ring, ring_dp)


## A pill with the ink outline (rarity tags, count badges); returns its rect so callers can draw text over it.
static func pill(c: CanvasItem, r: Rect2, color: Color) -> void:
	box(c, r, color, r.size.y / UI.dp() * 0.5, UI.INK, 2.0)


## Heavy text in `r`, shrunk (down to `min_sp`) until it fits the width, with the Kit's ink drop shadow.
static func text(c: CanvasItem, s: String, r: Rect2, sp: float, color := UI.TEXT_MAIN, align := HORIZONTAL_ALIGNMENT_CENTER,
		shadow := true, min_sp := 8.0) -> void:
	var font := Fonts.heavy()
	var d := UI.dp()
	var px := roundi(sp * d)
	var floor_px := roundi(min_sp * d)
	while px > floor_px and font.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x > r.size.x:
		px -= 1
	var w := font.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var x := r.position.x
	if align == HORIZONTAL_ALIGNMENT_CENTER:
		x += (r.size.x - w) * 0.5
	elif align == HORIZONTAL_ALIGNMENT_RIGHT:
		x += r.size.x - w
	var y := r.position.y + (r.size.y + font.get_ascent(px) - font.get_descent(px)) * 0.5
	if shadow:
		c.draw_string(font, Vector2(x, y + 2.0 * d), s, HORIZONTAL_ALIGNMENT_LEFT, -1, px, UI.INK)
	c.draw_string(font, Vector2(x, y), s, HORIZONTAL_ALIGNMENT_LEFT, -1, px, color)


## "(coin) 1,500" centred in `r`.
static func price(c: CanvasItem, amount: int, r: Rect2, sp: float, color: Color, shadow := false) -> void:
	var d := UI.dp()
	var s := group_digits(amount)
	var font := Fonts.heavy()
	var px := roundi(sp * d)
	var icon := sp * 1.15 * d
	var w := icon + 4.0 * d + font.get_string_size(s, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
	var x := r.position.x + (r.size.x - w) * 0.5
	c.draw_texture_rect(coin(), Rect2(x, r.position.y + (r.size.y - icon) * 0.5, icon, icon), false)
	text(c, s, Rect2(x + icon + 4.0 * d, r.position.y, r.size.x, r.size.y), sp, color, HORIZONTAL_ALIGNMENT_LEFT, shadow)


static func group_digits(n: int) -> String:
	var s := str(absi(n))
	var out := ""
	for i in s.length():
		if i > 0 and (s.length() - i) % 3 == 0:
			out += ","
		out += s[i]
	return ("-" if n < 0 else "") + out


## A tick mark centred on `p`.
static func check(c: CanvasItem, p: Vector2, size: float, color: Color, width: float) -> void:
	var pts := PackedVector2Array([p + Vector2(-0.5, 0.0) * size, p + Vector2(-0.15, 0.4) * size, p + Vector2(0.5, -0.4) * size])
	c.draw_polyline(pts, color, width, true)


## A cross centred on `p`.
static func cross(c: CanvasItem, p: Vector2, size: float, color: Color, width: float) -> void:
	c.draw_line(p + Vector2(-1, -1) * size * 0.5, p + Vector2(1, 1) * size * 0.5, color, width, true)
	c.draw_line(p + Vector2(1, -1) * size * 0.5, p + Vector2(-1, 1) * size * 0.5, color, width, true)


## A soft round light (alpha fading to nothing) in `color`, for the glow swatches.
static func glow_texture(color: Color) -> Texture2D:
	if _glow_tex.has(color):
		return _glow_tex[color]
	var g := Gradient.new()
	g.set_color(0, color)
	g.set_color(1, Color(color, 0.0))
	var t := GradientTexture2D.new()
	t.gradient = g
	t.fill = GradientTexture2D.FILL_RADIAL
	t.fill_from = Vector2(0.5, 0.5)
	t.fill_to = Vector2(1.0, 0.5)
	t.width = 128
	t.height = 128
	_glow_tex[color] = t
	return t


## A radial backdrop for worm stages: `centre` fading to `edge` (so the corners blend into a box of that colour).
static func stage_texture(centre: Color, edge: Color) -> Texture2D:
	# Kept: a fresh GradientTexture2D draws white until the renderer has built it, so one made per redraw never shows.
	var key := [centre, edge]
	if _stage_tex.has(key):
		return _stage_tex[key]
	var g := Gradient.new()
	g.set_color(0, centre)
	g.set_color(1, edge)
	var t := GradientTexture2D.new()
	t.gradient = g
	t.fill = GradientTexture2D.FILL_RADIAL
	t.fill_from = Vector2(0.5, 0.5)
	t.fill_to = Vector2(1.0, 0.5)
	t.width = 256
	t.height = 256
	_stage_tex[key] = t
	return t


## The picture shown for a skin on a card: its painted card art, or null when it has none (a WormPreview then draws it).
const EXTRA_CARDS := {46: "res://assets/skins/tiffin_titan/card.png"}


static func card_texture(look: Look) -> Texture2D:
	if look.skin_name != "":
		var sk := SkinLibrary.by_name(look.skin_name)
		return sk.card if sk else null
	return null


static func rarity_name(look: Look) -> String:
	return "STARTER" if look.price == 0 else Look.RARITY_NAME[look.rarity()]


static func rarity_color(look: Look) -> Color:
	return GREEN if look.price == 0 else Look.RARITY_COLOR[look.rarity()]


## The big button under a picker (Kotlin BackgroundPage.styleAction): green to equip, gold to buy, dim once worn.
static func style_action(b: DButton, label: String, enabled: bool, buy: bool) -> void:
	b.text = label
	b.drawable = "lobby_glass" if not enabled else ("arcade_yellow" if buy else "arcade_green")
	b.text_color = ACTIVE_INK if buy and enabled else UI.TEXT_MAIN
	b.shadow_color = NO_COLOR if buy and enabled else UI.INK
	b.shadow_dy = 2.5
	b.modulate.a = 1.0 if enabled else 0.85
	b.click_sound = enabled
	b.queue_redraw()


## A vertical-only scroll area that drags by touch and shows no bar.
static func scroller(content: Control) -> ScrollContainer:
	var s := ScrollContainer.new()
	s.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	s.vertical_scroll_mode = ScrollContainer.SCROLL_MODE_SHOW_NEVER
	s.size_flags_vertical = Control.SIZE_EXPAND_FILL
	s.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	content.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	s.add_child(content)
	return s


## A transparent layer over `host` that runs `paint(layer)` after the host has drawn (a signal handler on the host's own
## `draw` would run before its `_draw`, underneath its face).
static func overlay(host: Control, paint: Callable) -> void:
	var layer := Control.new()
	layer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	layer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	layer.draw.connect(func() -> void: paint.call(layer))
	host.add_child(layer)
