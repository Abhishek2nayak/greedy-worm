class_name HomeModeSheet
extends HomePct
## The mode picker over a dimmed, blurred lobby: Classic / Time Rush / Zone Royale cards on the left, PLAY and
## PLAY WITH POWER on the right. Port of the modeSheet in activity_home.xml and openModes/pickMode/showMode in
## HomeActivity.kt. Choosing a card stores the mode in Game.mode; the buttons only emit what the player asked for.

signal play
signal power_play
signal closed

const TITLES := ["Classic", "Time Rush", "Zone Royale"]
const ART := ["mode_classic", "mode_rush", "mode_royale"]
const CARD_Y := [17.0, 43.0, 69.0]

var _cards: Array[_ModeCard] = []


func _init() -> void:
	# Modal: the native ad banner hides while this is shown (Game.track_modal).
	tree_entered.connect(func() -> void: Game.track_modal(self))
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.5)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dim.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(dim)

	var title := UI.label("SELECT MODE", 22.0, Color.WHITE, true, HORIZONTAL_ALIGNMENT_LEFT)
	UI.shadow(title, Color(0, 0, 0, 0.9), 2.0, 3.0)
	place(title, 4, 4, 33, 10)
	for i in TITLES.size():
		var card := _ModeCard.new(TITLES[i], load("res://assets/res/%s.png" % ART[i]))
		card.pressed.connect(_pick.bind(i))
		_cards.append(card)
		place(card, 4, CARD_Y[i], 31, 22)

	var close := DButton.new("btn_close_round", "✕", 20.0, 0.0)
	close.custom_minimum_size = Vector2.ZERO
	close.shadow_color = Color(0, 0, 0, 0.6)
	close.shadow_dy = 1.5
	close.pressed.connect(closed.emit)
	place(close, 93, 4, 5, 11)

	var go := HomeButton.new("arcade_green", "PLAY", 26.0, load("res://assets/res/icon_play_tri.webp"), 0.5)
	go.shadow_color = Color(0, 0, 0, 0.7)
	go.shadow_dy = 2.5
	go.pressed.connect(play.emit)
	place(go, 70, 42, 26, 15)
	var power := HomeButton.new("arcade_yellow", "POWER PLAY", 21.0, load("res://assets/res/bottle_speedup.webp"), 0.62)
	power.text_color = Color8(0x14, 0x14, 0x14)
	power.shadow_color = Color8(0xFF, 0xF6, 0xC0, 0x66)
	power.shadow_dy = 1.5
	power.pressed.connect(power_play.emit)
	place(power, 70, 60, 26, 13)
	place(_ad_tab(), 70, 71.5, 26, 7)
	_pick(clampi(Game.mode, 0, 2))


## The small "Watch Ad" tab under POWER PLAY: tells the player the power-up costs an ad.
func _ad_tab() -> Control:
	var tab := DButton.new("power_ad_tab", "Watch Ad", 14.0, 0.0)
	tab.custom_minimum_size = Vector2.ZERO
	tab.text_color = Color8(0xFF, 0xE7, 0xA3)
	tab.icon = load("res://assets/res/icon_watch_ad.webp")
	tab.icon_dp = 24.0
	tab.icon_left_dp = 10.0
	tab.text_offset_dp = 14.0
	tab.pressed.connect(power_play.emit)
	return tab


func _pick(i: int) -> void:
	Game.mode = i
	for k in _cards.size():
		_cards[k].choose(k == i)


## One sticker card: art cropped to fill, a caption fading up from the bottom, a ring (white when chosen) and a
## "SELECTED" pill. The art is clipped to the rounded corners so the ring always follows them.
class _ModeCard extends Control:
	signal pressed

	const RADIUS_DP := 18.0
	var _ring := Control.new()
	var _pill := DButton.new("pill_level", "✓ SELECTED", 11.0, 24.0)
	var _chosen := false

	func _init(title: String, art: Texture2D) -> void:
		mouse_filter = Control.MOUSE_FILTER_STOP
		var clip := Control.new()
		clip.clip_children = CanvasItem.CLIP_CHILDREN_ONLY
		clip.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		clip.mouse_filter = Control.MOUSE_FILTER_IGNORE
		clip.draw.connect(func() -> void:
			var sb := StyleBoxFlat.new()
			sb.set_corner_radius_all(roundi(RADIUS_DP * UI.dp()))
			clip.draw_style_box(sb, Rect2(Vector2.ZERO, clip.size)))
		add_child(clip)
		var img := TextureRect.new()
		img.texture = art
		img.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		img.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		img.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		img.mouse_filter = Control.MOUSE_FILTER_IGNORE
		clip.add_child(img)
		var caption := DPanel.new("card_caption").padding(14, 10, 0, 8)
		caption.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_WIDE)
		caption.grow_vertical = Control.GROW_DIRECTION_BEGIN
		caption.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var name_label := UI.label(title, 19.0, Color.WHITE, true, HORIZONTAL_ALIGNMENT_LEFT)
		UI.shadow(name_label, Color(0, 0, 0, 0.9), 2.0, 3.0)
		caption.add_child(name_label)
		clip.add_child(caption)
		_ring.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		_ring.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_ring.draw.connect(_draw_ring)
		add_child(_ring)
		_pill.text_color = Color8(0x4A, 0x1A, 0x00)
		_pill.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_pill.custom_minimum_size.x = 100.0 * UI.dp()
		_pill.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
		_pill.grow_horizontal = Control.GROW_DIRECTION_BEGIN
		_pill.offset_top = 8.0 * UI.dp()
		_pill.offset_right = -10.0 * UI.dp()
		add_child(_pill)

	func _gui_input(event: InputEvent) -> void:
		if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
			if not event.pressed and Rect2(Vector2.ZERO, size).has_point(event.position):
				Game.click()
				pressed.emit()
			accept_event()

	func _draw_ring() -> void:
		var sb := StyleBoxFlat.new()
		sb.draw_center = false
		sb.set_corner_radius_all(roundi(RADIUS_DP * UI.dp()))
		sb.set_border_width_all(roundi((4.0 if _chosen else 1.5) * UI.dp()))
		sb.border_color = UI.SUN if _chosen else Color(1, 1, 1, 0.35)
		_ring.draw_style_box(sb, Rect2(Vector2.ZERO, _ring.size))

	## The chosen card lifts a little and shows its ring in sun yellow.
	func choose(on: bool) -> void:
		_chosen = on
		_pill.visible = on
		_ring.queue_redraw()
		pivot_offset = size * 0.5
		var tw := create_tween().set_parallel()
		tw.tween_property(self, "scale", Vector2.ONE * (1.03 if on else 1.0), 0.15)
		tw.tween_property(self, "modulate:a", 1.0 if on else 0.8, 0.15)
