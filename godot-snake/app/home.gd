extends Control
## The lobby: the carnival backdrop, the player's card, wallet, the menu stack (Skins, Themes, Shop, Challenges,
## Watch Ads), personal bests, Daily Spin and a big PLAY that opens the mode picker. Port of HomeActivity.kt and
## activity_home.xml; the popups live in ui/home/. Back from here leaves the app.

const SKINS := "res://app/skins.tscn"
const SHOP := "res://app/shop.tscn"
const SPIN := "res://app/spin.tscn"
const PLAY := "res://app/play.tscn"
## Tabs of the Skins screen (SkinsActivity.TAB_*), passed through the "skins_tab" meta on Game.
const TAB_EXPLORE := 0
const TAB_MINE := 1
const TAB_BACKGROUNDS := 4
const BLUR_SHADER := """
shader_type canvas_item;
uniform sampler2D screen : hint_screen_texture, repeat_disable, filter_linear_mipmap;
void fragment() { COLOR = vec4(textureLod(screen, SCREEN_UV, 3.0).rgb, 1.0); }
"""

var _lobby: HomePct
var _avatar: HomeAvatar
var _name: LineEdit
var _level: Label
var _xp: HomeBar
var _coins: Label
var _best_score: Label
var _best_kills: Label
var _takedowns: Label
var _ad_chip: HomeButton
var _daily_chip: HomeButton
var _spin: HomeSpin
var _modes: HomeModeSheet
var _popup: HomePopup
var _toast: Label
var _toast_tween: Tween
var _busy := false


func _ready() -> void:
	_build_backdrop()
	_lobby = HomePct.new()
	_lobby.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_lobby.mouse_filter = Control.MOUSE_FILTER_PASS
	add_child(_lobby)
	_build_profile()
	_build_wallet()
	_build_menu()
	_build_stats()
	_build_spin_and_play()
	_build_toast()
	refresh()
	Game.play_music("home")
	Game.set_banner(not Game.no_ads)


func _notification(what: int) -> void:
	match what:
		NOTIFICATION_APPLICATION_FOCUS_IN:
			if is_inside_tree():
				refresh()
		NOTIFICATION_WM_GO_BACK_REQUEST:
			_back()
		NOTIFICATION_WM_CLOSE_REQUEST:
			if _name:
				Game.nickname = _name.text


func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		_back()


# Back closes whatever is open on top first, then leaves the app.
func _back() -> void:
	if _popup and is_instance_valid(_popup):
		_popup.close()
	elif _modes:
		_close_modes()
	else:
		Game.nickname = _name.text
		get_tree().quit()


# --- Layout --------------------------------------------------------------------------------------------------------

func _build_backdrop() -> void:
	var art := TextureRect.new()
	art.texture = load("res://assets/res/lobby_skins.webp")
	art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	art.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	art.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	art.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(art)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.25)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dim.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(dim)
	# Dark edges behind the left and right columns keep the text readable over the busy art.
	for side in 2:
		var shade := _Shade.new("home_shade_left" if side == 0 else "home_shade_right")
		shade.set_anchor(SIDE_LEFT, 0.0 if side == 0 else 0.6)
		shade.set_anchor(SIDE_RIGHT, 0.4 if side == 0 else 1.0)
		shade.set_anchor(SIDE_BOTTOM, 1.0)
		shade.offset_left = 0
		shade.offset_right = 0
		shade.offset_bottom = 0
		add_child(shade)


func _build_profile() -> void:
	var dp := UI.dp()
	var row := UI.hbox(10.0)
	row.alignment = BoxContainer.ALIGNMENT_BEGIN
	_avatar = HomeAvatar.new()
	_avatar.custom_minimum_size = Vector2.ONE * 62.0 * dp
	_avatar.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	_avatar.pressed.connect(_open_skins.bind(TAB_MINE))
	row.add_child(_avatar)

	var col := UI.vbox(6.0)
	col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var box := DPanel.new("name_box").padding(10, 0, 4, 0)
	box.custom_minimum_size.y = 32.0 * dp
	box.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	var line := UI.hbox(4.0)
	_name = LineEdit.new()
	_name.text = Game.nickname
	_name.placeholder_text = "Player"
	_name.max_length = 16
	_name.alignment = HORIZONTAL_ALIGNMENT_LEFT
	_name.add_theme_font_override("font", Fonts.heavy())
	_name.add_theme_font_size_override("font_size", roundi(20.0 * dp))
	_name.add_theme_color_override("font_color", UI.TEXT_MAIN)
	_name.add_theme_color_override("font_placeholder_color", UI.TEXT_SOFT)
	_name.add_theme_color_override("caret_color", UI.SUN)
	_name.add_theme_color_override("selection_color", Color(UI.SUN, 0.4))
	for style in ["normal", "focus", "read_only"]:
		_name.add_theme_stylebox_override(style, StyleBoxEmpty.new())
	_name.text_changed.connect(func(_t: String) -> void: _fit_name())
	_name.text_submitted.connect(func(t: String) -> void:
		Game.nickname = t
		_name.release_focus())
	_name.focus_exited.connect(func() -> void: Game.nickname = _name.text)
	line.add_child(_name)
	var pencil := DButton.new("ic_pencil", "", 14.0, 26.0, 26.0)
	pencil.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	pencil.pressed.connect(_edit_name)
	line.add_child(pencil)
	box.add_child(line)
	col.add_child(box)

	var stats := UI.hbox(6.0)
	stats.custom_minimum_size.y = 22.0 * dp
	var pill := DPanel.new("pill_level").padding(9, 0, 9, 0)
	_level = UI.label("", 12.0, Color8(0x5A, 0x1E, 0x00), true)
	pill.add_child(_level)
	stats.add_child(pill)
	_xp = HomeBar.new("bar_xp", 16.0)
	_xp.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_xp.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	stats.add_child(_xp)
	col.add_child(stats)
	row.add_child(col)
	_lobby.place(row, 1, 3, 30, 19)
	_fit_name()


# The name field is as wide as its text between 60dp and 170dp, like the Kotlin EditText.
func _fit_name() -> void:
	var dp := UI.dp()
	var w := Fonts.heavy().get_string_size(_name.text if _name.text != "" else _name.placeholder_text, HORIZONTAL_ALIGNMENT_LEFT, -1, roundi(20.0 * dp)).x
	_name.custom_minimum_size.x = clampf(w + 6.0 * dp, 60.0 * dp, 170.0 * dp)


func _build_wallet() -> void:
	var dp := UI.dp()
	var row := UI.hbox(10.0)
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var glass := DPanel.new("lobby_glass").padding(5, 0, 5, 0)
	glass.custom_minimum_size = Vector2(160.0 if get_viewport_rect().size.x / dp >= 800.0 else 130.0, 46.0) * dp
	var line := UI.hbox(0.0)
	line.add_child(_texture("coin", 36.0))
	_coins = UI.label("", 20.0, UI.TEXT_MAIN, true)
	_coins.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	UI.shadow(_coins, Color8(0x40, 0x0D, 0x16, 0xCC), 2.0, 1.0)
	line.add_child(UI.spacer(0, 8))
	line.add_child(_coins)
	line.add_child(UI.spacer(0, 8))
	var plus := DButton.new("btn_round_green", "+", 22.0, 38.0, 34.0)
	plus.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	plus.pressed.connect(_go.bind(SHOP))
	line.add_child(plus)
	glass.add_child(line)
	row.add_child(glass)
	var gear := DButton.new("lobby_glass", "", 14.0, 52.0, 52.0)
	gear.icon = load("res://assets/res/icon_settings.webp")
	gear.icon_dp = 42.0
	gear.icon_left_dp = 5.0
	gear.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	gear.pressed.connect(_open_settings)
	row.add_child(gear)
	_lobby.pin_top_right(row, 14.0, 12.0)


func _build_menu() -> void:
	var items := [
		["arcade_purple", "Skins", "icon_tshirt", 37.0, _open_skins.bind(TAB_EXPLORE)],
		["arcade_teal", "Themes", "icon_themes", 47.5, _open_skins.bind(TAB_BACKGROUNDS)],
		["arcade_gold", "Shop", "pic_chest", 58.0, _go.bind(SHOP)],
		["arcade_rose", "Challenges", "icon_streak", 68.5, _open_daily],
	]
	for it in items:
		var b := _menu_button(it[0], it[1], it[2])
		b.pressed.connect(it[4])
		_lobby.place(b, 38, it[3], 24, 9.5)
		if it[1] == "Challenges":
			_daily_chip = b
	_ad_chip = _menu_button("arcade_yellow", "Watch Ads", "icon_watch_ad")
	_ad_chip.text_color = Color8(0x5A, 0x2A, 0x00)
	_ad_chip.shadow_color = Color8(0xFF, 0xF6, 0xC0, 0x80)
	_ad_chip.shadow_dy = 1.5
	_ad_chip.pressed.connect(_watch_ad_for_coins)
	_lobby.place(_ad_chip, 38, 79, 24, 9.5)
	var logo := _texture("carnival_logo", 0.0)
	_lobby.place(logo, 35, 6, 30, 25)


func _menu_button(drawable: String, label: String, icon_name: String) -> HomeButton:
	var b := HomeButton.new(drawable, label, 19.0, load("res://assets/res/%s.webp" % icon_name))
	b.shadow_color = Color(0, 0, 0, 0.7)
	b.shadow_dy = 2.5
	return b


func _build_stats() -> void:
	var dp := UI.dp()
	var card := DPanel.new("stats_card").padding(14, 9, 14, 9)
	var col := UI.vbox(0.0)
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	col.add_child(UI.label("PERSONAL BESTS", 12.0, Color8(0xFF, 0xC8, 0x57), true, HORIZONTAL_ALIGNMENT_LEFT))
	var rule := ColorRect.new()
	rule.color = Color8(0xFF, 0xC8, 0x57, 0x40)
	rule.custom_minimum_size.y = maxf(1.0, dp)
	col.add_child(UI.spacer(6.0))
	col.add_child(rule)
	col.add_child(UI.spacer(2.0))
	var specs := [["icon_trophy", "Best score"], ["icon_skull", "Top kills"], ["icon_crown", "Takedowns"]]
	var values: Array[Label] = []
	for s in specs:
		var row := UI.hbox(0.0)
		row.size_flags_vertical = Control.SIZE_EXPAND_FILL
		row.add_child(_texture(s[0], 22.0))
		row.add_child(UI.spacer(0, 9))
		var name_label := UI.label(s[1], 14.0, Color8(0xFF, 0xF3, 0xEA, 0xD9), false, HORIZONTAL_ALIGNMENT_LEFT)
		name_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		row.add_child(name_label)
		var v := UI.label("", 16.0, Color8(0xFF, 0xE7, 0xA3), true, HORIZONTAL_ALIGNMENT_RIGHT)
		row.add_child(v)
		values.append(v)
		col.add_child(row)
	_best_score = values[0]
	_best_kills = values[1]
	_takedowns = values[2]
	card.add_child(col)
	_lobby.place(card, 1, 26, 28, 32)


func _build_spin_and_play() -> void:
	_spin = HomeSpin.new()
	_spin.pressed.connect(_go.bind(SPIN))
	_lobby.place(_spin, 77.5, 19, 20, 42)
	var play := HomeButton.new("arcade_green", "PLAY", 28.0, load("res://assets/res/icon_play_tri.webp"), 0.5)
	play.shadow_color = Color(0, 0, 0, 0.7)
	play.shadow_dy = 2.5
	play.pressed.connect(_open_modes)
	_lobby.place(play, 74, 67, 24, 16)
	_breathe(play)


# The main button keeps drawing the eye with a slow grow and shrink.
func _breathe(b: Control) -> void:
	b.resized.connect(func() -> void: b.pivot_offset = b.size * 0.5)
	var tw := b.create_tween().set_loops()
	tw.set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	tw.tween_property(b, "scale", Vector2.ONE * 1.04, 0.9)
	tw.tween_property(b, "scale", Vector2.ONE, 0.9)


func _build_toast() -> void:
	var dp := UI.dp()
	_toast = UI.label("", 16.0, UI.TEXT_MAIN, true)
	_toast.add_theme_stylebox_override("normal", _toast_style())
	_toast.modulate.a = 0.0
	_toast.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_toast)
	_toast.position = Vector2.ZERO
	_toast.set_anchors_and_offsets_preset(Control.PRESET_CENTER_BOTTOM)
	_toast.grow_horizontal = Control.GROW_DIRECTION_BOTH
	_toast.grow_vertical = Control.GROW_DIRECTION_BEGIN
	_toast.offset_bottom = -48.0 * dp


func _toast_style() -> StyleBoxFlat:
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color(0.07, 0.05, 0.09, 0.92)
	sb.set_corner_radius_all(roundi(18.0 * UI.dp()))
	sb.content_margin_left = 18.0 * UI.dp()
	sb.content_margin_right = 18.0 * UI.dp()
	sb.content_margin_top = 8.0 * UI.dp()
	sb.content_margin_bottom = 8.0 * UI.dp()
	return sb


func _texture(res: String, dp_size: float) -> TextureRect:
	var path := "res://assets/res/%s.png" % res
	if not ResourceLoader.exists(path):
		path = "res://assets/res/%s.webp" % res
	var t := TextureRect.new()
	t.texture = load(path)
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	t.mouse_filter = Control.MOUSE_FILTER_IGNORE
	if dp_size > 0.0:
		t.custom_minimum_size = Vector2.ONE * dp_size * UI.dp()
		t.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	return t


# --- State ---------------------------------------------------------------------------------------------------------

## Re-reads the profile into every widget (Kotlin onResume).
func refresh() -> void:
	_coins.text = _group(Game.coins)
	_avatar.look = Look.by_id(Game.look_id)
	_avatar.skin = SkinLibrary.by_name(Game.skin_v2)
	_avatar.aura = Game.aura
	_best_score.text = _group(Game.best_length)
	_best_kills.text = _group(Game.best_kills) if Game.has_best_kills else "—"
	_takedowns.text = _group(Game.takedowns)
	var lv: Array = Game.level_and_rest()
	var need := Game.xp_to_next(lv[0])
	_level.text = "Lv.%d" % lv[0]
	_xp.progress = float(lv[1]) / need
	_xp.text = "%s / %s" % [_group(lv[1]), _group(need)]
	_daily_chip.text = "Challenges ✓" if Game.daily_done() else "Challenges"
	_refresh_ad_chip()
	var ready := Game.can_spin or Game.spin_pending
	_spin.ready_to_spin = ready
	if ready:
		_spin.label = "DAILY SPIN"
	else:
		var mins := Game.next_spin_seconds() / 60
		_spin.label = "NEXT IN %dH %dM" % [mins / 60, mins % 60] if mins >= 60 else "NEXT IN %dM" % mins
	_spin.queue_redraw()


static func _group(n: int) -> String:
	var s := str(absi(n))
	var out := ""
	for i in s.length():
		if i > 0 and (s.length() - i) % 3 == 0:
			out += ","
		out += s[i]
	return ("-" if n < 0 else "") + out


func _refresh_ad_chip() -> void:
	_ad_chip.text = "Watch Ad +%d" % Game.AD_COIN_REWARD
	var can := Game.can_watch_ad_for_coins
	_ad_chip.enabled = can
	_ad_chip.modulate.a = 1.0 if can else 0.55


func _say(msg: String) -> void:
	_toast.text = msg
	if _toast_tween:
		_toast_tween.kill()
	_toast_tween = create_tween()
	_toast_tween.tween_property(_toast, "modulate:a", 1.0, 0.15)
	_toast_tween.tween_interval(1.8)
	_toast_tween.tween_property(_toast, "modulate:a", 0.0, 0.3)


# --- Actions -------------------------------------------------------------------------------------------------------

func _go(scene: String) -> void:
	Game.nickname = _name.text
	get_tree().change_scene_to_file(scene)


func _open_skins(tab: int) -> void:
	Game.set_meta("skins_tab", tab)
	_go(SKINS)


func _edit_name() -> void:
	_name.grab_focus()
	_name.caret_column = _name.text.length()
	if DisplayServer.has_feature(DisplayServer.FEATURE_VIRTUAL_KEYBOARD):
		DisplayServer.virtual_keyboard_show(_name.text)


func _open_settings() -> void:
	_show_popup(HomeSettings.new())


func _open_daily() -> void:
	var daily := HomeDaily.new()
	daily.play.connect(_open_modes)
	_show_popup(daily)


func _show_popup(p: HomePopup) -> void:
	if _popup and is_instance_valid(_popup):
		_popup.queue_free()
	_popup = p
	p.closed.connect(refresh)
	p.open(self)


# The lobby blurs and dims behind the mode sheet.
func _open_modes() -> void:
	if _modes:
		return
	var blur := ColorRect.new()
	var shader := Shader.new()
	shader.code = BLUR_SHADER
	blur.material = ShaderMaterial.new()
	(blur.material as ShaderMaterial).shader = shader
	blur.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	blur.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_modes = HomeModeSheet.new()
	_modes.add_child(blur)
	_modes.move_child(blur, 0)
	_modes.play.connect(_play)
	_modes.power_play.connect(_power_play)
	_modes.closed.connect(_close_modes)
	add_child(_modes)


func _close_modes() -> void:
	if _modes:
		_modes.queue_free()
		_modes = null
	refresh()


func _start_round() -> void:
	Game.nickname = _name.text
	get_tree().change_scene_to_file(PLAY)


func _play() -> void:
	Game.power_play = false
	_start_round()


# PLAY WITH POWER: watch a rewarded ad, then the round starts with a power-up.
func _power_play() -> void:
	if _busy:
		return
	if not Game.ad_ready("power"):
		_say("Ad not ready yet, try again")
		return
	_busy = true
	var earned: bool = await Game.watch_ad("power")
	_busy = false
	if not is_inside_tree():
		return
	if earned:
		Game.power_play = true
		_start_round()


# +50 coins for a rewarded ad, up to five a day (Game.watch_coin_ad pays them).
func _watch_ad_for_coins() -> void:
	if _busy or not Game.can_watch_ad_for_coins:
		return
	_busy = true
	var paid: bool = await Game.watch_coin_ad()
	_busy = false
	if not is_inside_tree():
		return
	_say("+%d coins!" % Game.AD_COIN_REWARD if paid else "Ad not ready yet, try again")
	refresh()


## A dark edge fading to nothing, drawn with one of the shade drawables.
class _Shade extends Control:
	var drawable := ""

	func _init(name_: String) -> void:
		drawable = name_
		mouse_filter = Control.MOUSE_FILTER_IGNORE

	func _draw() -> void:
		Drawable.draw(self, drawable, Rect2(Vector2.ZERO, size), UI.dp())
