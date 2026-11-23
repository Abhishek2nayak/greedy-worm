class_name SkinCard
extends SkinsTappable
## One skin in the collection (Kotlin SkinCard): its painted card art (or the live worm when it has none) on a dark
## stage, a rarity tag, the name over a caption, and a footer with its price, OWNED or EQUIPPED.

var look: Look
var title := ""
var owned := false
var equipped := false
var selected := false
var _art: Texture2D
var _preview: WormPreview
var _over: Control
var _backdrop: Texture2D


func _init(look_: Look, title_ := "") -> void:
	super()
	look = look_
	title = title_ if title_ != "" else look_.title
	_art = SkinsKit.card_texture(look_)
	_backdrop = SkinsKit.stage_texture(Color8(0x3A, 0x29, 0x50), SkinsKit.CARD_FACE)
	clip_contents = true


func _ready() -> void:
	if _art == null:
		_preview = WormPreview.new()
		_preview.look = look
		add_child(_preview)
		# Only a visible card animates; a hidden page's worms would cost frames for nothing.
		visibility_changed.connect(func() -> void: _preview.set_process(is_visible_in_tree()))
	_over = Control.new()
	_over.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_over.draw.connect(_draw_over)
	add_child(_over)
	_over.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	resized.connect(_layout)
	_layout()


func show_state(owned_: bool, equipped_: bool, selected_: bool) -> void:
	owned = owned_
	equipped = equipped_
	selected = selected_
	queue_redraw()
	if _over:
		_over.queue_redraw()


## The worm's painter for the custom card follows the Studio, so the owner swaps the look in.
func set_look(l: Look) -> void:
	look = l
	if _preview:
		_preview.look = l


func _stage() -> Rect2:
	var d := UI.dp()
	return Rect2(Vector2(2, 2) * d, Vector2(size.x - 4.0 * d, size.y - 36.0 * d))


func _layout() -> void:
	if _preview:
		_preview.position = _stage().position
		_preview.size = _stage().size
	queue_redraw()
	if _over:
		_over.queue_redraw()


func _draw() -> void:
	var d := UI.dp()
	var ring := SkinsKit.SUN if selected else (Color8(0x4F, 0xD1, 0x6E) if equipped else Color8(0x63, 0x51, 0x63))
	var lift := 1.5 * d if held else 0.0
	SkinsKit.box(self, Rect2(0, lift, size.x, size.y - lift), SkinsKit.CARD_FACE, 8.0, ring, 3.0 if selected or equipped else 2.0)
	var st := _stage()
	st.position.y += lift
	draw_texture_rect(_backdrop, st, false)
	if _art:
		var pad := 6.0 * d
		var w := st.size.x - pad * 2.0
		var h := w * _art.get_height() / _art.get_width()
		if h > st.size.y - 30.0 * d:
			h = st.size.y - 30.0 * d
			w = h * _art.get_width() / _art.get_height()
		draw_texture_rect(_art, Rect2(st.position.x + (st.size.x - w) * 0.5, st.position.y + (st.size.y - 20.0 * d - h) * 0.5, w, h), false)


func _draw_over() -> void:
	var d := UI.dp()
	var st := _stage()
	# Caption over the art's foot.
	var cap := Rect2(st.position.x, st.end.y - 34.0 * d, st.size.x, 34.0 * d)
	Drawable.draw(_over, "card_caption", cap, d)
	SkinsKit.text(_over, title, Rect2(cap.position.x + 8.0 * d, cap.position.y + 6.0 * d, cap.size.x - 14.0 * d, cap.size.y - 8.0 * d), 15.0, UI.TEXT_MAIN, HORIZONTAL_ALIGNMENT_LEFT, true, 9.0)
	if look.id != Look.CUSTOM_ID:
		var tag := SkinsKit.rarity_name(look)
		var tw := Fonts.heavy().get_string_size(tag, HORIZONTAL_ALIGNMENT_LEFT, -1, roundi(10.0 * d)).x + 14.0 * d
		var pr := Rect2(st.position.x + 6.0 * d, st.position.y + 6.0 * d, tw, 17.0 * d)
		SkinsKit.pill(_over, pr, SkinsKit.rarity_color(look))
		SkinsKit.text(_over, tag, pr, 10.0, UI.TEXT_MAIN, HORIZONTAL_ALIGNMENT_CENTER, false)
	# Footer: green when worn, dim when owned, gold when for sale.
	var foot := Rect2(6.0 * d, size.y - 33.0 * d, size.x - 12.0 * d, 30.0 * d)
	if equipped:
		Drawable.draw(_over, "arcade_green", foot, d)
		SkinsKit.check(_over, Vector2(foot.position.x + foot.size.x * 0.5 - 38.0 * d, foot.get_center().y), 9.0 * d, UI.TEXT_MAIN, 2.5 * d)
		SkinsKit.text(_over, "EQUIPPED", Rect2(foot.position.x + 18.0 * d, foot.position.y, foot.size.x, foot.size.y), 13.0, UI.TEXT_MAIN, HORIZONTAL_ALIGNMENT_CENTER, true)
	elif owned:
		Drawable.draw(_over, "lobby_glass", foot, d)
		SkinsKit.text(_over, "OWNED", foot, 13.0, SkinsKit.DIM_TEXT, HORIZONTAL_ALIGNMENT_CENTER, false)
	elif look.price == 0:
		Drawable.draw(_over, "arcade_yellow", foot, d)
		SkinsKit.text(_over, "FREE", foot, 13.0, SkinsKit.ACTIVE_INK, HORIZONTAL_ALIGNMENT_CENTER, false)
	else:
		Drawable.draw(_over, "arcade_yellow", foot, d)
		SkinsKit.price(_over, look.price, foot, 13.0, SkinsKit.ACTIVE_INK)
	if equipped:
		var b := Rect2(size.x - 26.0 * d, 3.0 * d, 22.0 * d, 22.0 * d)
		SkinsKit.box(_over, b, Color8(0x48, 0x71, 0x39), 11.0, UI.INK, 2.0)
		SkinsKit.check(_over, b.get_center(), 10.0 * d, UI.TEXT_MAIN, 2.0 * d)
