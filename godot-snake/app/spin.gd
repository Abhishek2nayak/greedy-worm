extends Control
## The Daily Spin: one free spin a day on a wheel of coin rewards. Port of SpinActivity.kt.
## Game.claim_spin() decides and pays the prize up front (so quitting mid-spin can't lose it); this screen only
## performs the show: the wheel eases out for about four seconds, ticking over each peg, then a reward card pops.
##
## Test hooks: GREEDY_SPIN_RESET=1 makes today's spin available again; GREEDY_SPIN_AUTO=1 presses the button itself.

const HOME := "res://app/home.tscn"
const SPIN_SECONDS := 4.2
const TURNS := 5
const INK_SHADOW := 2.5

var _wheel: SpinWheel
var _pill: CoinPill
var _action: DButton
var _status: Label
var _gift: TextureRect
var _popup: Control
var _spin_tween: Tween
var _pulse_tween: Tween
var _spinning := false
var _last_peg := 0
var _tick_left := 1.0


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	if OS.get_environment("GREEDY_SPIN_RESET") == "1":
		Game.set_int("spin_day", 0)
		Game.acknowledge_spin()
	Game.play_music("home")
	Game.set_banner(false)
	_build()
	_wheel.angle = SpinWheel.landing_angle(Game.last_spin_index)
	_pill.snap(Game.coins)
	_refresh()
	if Game.spin_pending:
		# Left mid-spin last time: the prize was already paid, so show the wheel where it landed and its card.
		_wheel.highlight = Game.last_spin_index
		_show_reward(false)
	if OS.get_environment("GREEDY_SPIN_AUTO") == "1":
		get_tree().create_timer(0.6).timeout.connect(_spin_or_claim)


func _process(delta: float) -> void:
	_tick_left -= delta
	if _tick_left <= 0.0:
		_tick_left = 1.0
		if not _spinning:
			_refresh()


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_back()


func _unhandled_key_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		_back()


func _back() -> void:
	# The wheel's prize is already in the profile; leaving just closes the card.
	if Game.spin_pending and not _spinning:
		Game.acknowledge_spin()
	get_tree().change_scene_to_file(HOME)


# --- Layout ----------------------------------------------------------------------------------------------------

func _build() -> void:
	var bg := TextureRect.new()
	bg.texture = load("res://assets/res/carnival_backdrop.png")
	bg.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	bg.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bg)

	var margin := MarginContainer.new()
	margin.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	margin.add_theme_constant_override("margin_left", roundi(20 * UI.dp()))
	margin.add_theme_constant_override("margin_right", roundi(20 * UI.dp()))
	margin.add_theme_constant_override("margin_top", roundi(10 * UI.dp()))
	margin.add_theme_constant_override("margin_bottom", roundi(12 * UI.dp()))
	add_child(margin)
	var col := UI.vbox(10)
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	margin.add_child(col)
	col.add_child(_header())

	var content := DPanel.new("panel_modal")
	content.padding(16, 10, 16, 10)
	content.size_flags_vertical = Control.SIZE_EXPAND_FILL
	col.add_child(content)
	var row := UI.hbox(16)
	content.add_child(row)
	_wheel = SpinWheel.new()
	_wheel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_wheel.size_flags_stretch_ratio = 1.1
	row.add_child(_wheel)

	var side := DPanel.new("row_glass")
	side.padding(16, 12, 16, 12)
	side.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(side)
	var sc := UI.vbox(0)
	sc.alignment = BoxContainer.ALIGNMENT_BEGIN
	side.add_child(sc)
	sc.add_child(_ink("YOUR DAILY GIFT", 24.0))
	var sub := _ink("One free spin every day", 14.0)
	sc.add_child(sub)
	_gift = TextureRect.new()
	_gift.texture = load("res://assets/res/pic_gift.webp")
	_gift.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_gift.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_gift.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_gift.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var gift_pad := MarginContainer.new()
	gift_pad.size_flags_vertical = Control.SIZE_EXPAND_FILL
	gift_pad.add_theme_constant_override("margin_top", roundi(10 * UI.dp()))
	gift_pad.add_theme_constant_override("margin_bottom", roundi(10 * UI.dp()))
	gift_pad.add_child(_gift)
	sc.add_child(gift_pad)
	_action = DButton.new("btn_green", "FREE SPIN", 22.0, 58.0)
	_action.shadow_color = UI.INK
	_action.shadow_dy = INK_SHADOW
	_action.pressed.connect(_spin_or_claim)
	_action.resized.connect(func() -> void: _action.pivot_offset = _action.size * 0.5)
	sc.add_child(_action)
	_status = _ink("", 14.0)
	_status.custom_minimum_size.y = 35 * UI.dp()
	sc.add_child(_status)


func _header() -> Control:
	var bar := Control.new()
	bar.custom_minimum_size.y = 52 * UI.dp()
	_pill = CoinPill.new()
	_pill.position = Vector2(0, 4 * UI.dp())
	bar.add_child(_pill)
	var ribbon := DButton.new("ribbon_pink", "DAILY SPIN", 26.0, 48.0, 280.0)
	ribbon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	ribbon.shadow_color = UI.INK
	ribbon.shadow_dy = INK_SHADOW
	ribbon.set_anchors_and_offsets_preset(Control.PRESET_CENTER_TOP)
	ribbon.offset_left = -140 * UI.dp()
	ribbon.offset_right = 140 * UI.dp()
	ribbon.offset_top = 2 * UI.dp()
	ribbon.offset_bottom = 50 * UI.dp()
	bar.add_child(ribbon)
	var close := DButton.new("btn_close", "✕", 24.0, 48.0, 48.0)
	close.shadow_color = UI.INK
	close.shadow_dy = INK_SHADOW
	close.set_anchors_and_offsets_preset(Control.PRESET_TOP_RIGHT)
	close.offset_left = -48 * UI.dp()
	close.offset_bottom = 48 * UI.dp()
	close.pressed.connect(_back)
	bar.add_child(close)
	return bar


func _ink(s: String, sp: float) -> Label:
	var l := UI.label(s, sp, UI.INK, true)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	return l


# --- State -----------------------------------------------------------------------------------------------------

func _refresh() -> void:
	if _spinning:
		return
	_pill.set_amount(Game.coins)
	var pending := Game.spin_pending
	_action.enabled = Game.can_spin or pending
	_wheel.spinning = false
	if pending:
		_action.text = "✓ GREAT!"
		_status.text = "You won %d coins!" % Game.SPIN_REWARDS[Game.last_spin_index]
	elif Game.can_spin:
		_action.text = "↻ FREE SPIN"
		_status.text = "Ready to spin!"
	else:
		_action.text = "COME BACK TOMORROW"
		var s := Game.next_spin_seconds()
		_status.text = "Next spin in %02d:%02d:%02d" % [s / 3600, s / 60 % 60, s % 60]
	_gift.texture = load("res://assets/res/%s.webp" % ("pic_gift" if Game.can_spin else "pic_gift_open"))
	_pulse(_action.enabled and not pending)


## A button that breathes while a free spin is waiting.
func _pulse(on: bool) -> void:
	if _pulse_tween:
		_pulse_tween.kill()
	_action.scale = Vector2.ONE
	if on:
		_pulse_tween = create_tween().set_loops()
		_pulse_tween.tween_property(_action, "scale", Vector2.ONE * 1.05, 0.55).set_trans(Tween.TRANS_SINE)
		_pulse_tween.tween_property(_action, "scale", Vector2.ONE, 0.55).set_trans(Tween.TRANS_SINE)


func _spin_or_claim() -> void:
	if _spinning:
		return
	if Game.spin_pending:
		Game.acknowledge_spin()
		_wheel.highlight = -1
		_refresh()
		return
	var index := Game.claim_spin()
	if index < 0:
		_refresh()
		return
	_spinning = true
	_wheel.spinning = true
	_wheel.highlight = -1
	_pulse(false)
	_action.enabled = false
	_action.text = "SPINNING…"
	_status.text = "Good luck!"
	var start := _wheel.angle
	# Several full turns, then exactly the angle that parks the prize under the pointer.
	var target := floorf(start / 360.0) * 360.0 + TURNS * 360.0 + SpinWheel.landing_angle(index)
	_last_peg = _peg(start)
	_spin_tween = create_tween()
	_spin_tween.tween_method(_turn, start, target, SPIN_SECONDS).set_trans(Tween.TRANS_QUINT).set_ease(Tween.EASE_OUT)
	_spin_tween.tween_callback(_landed)


## Which peg (segment edge) the pointer is past at this angle; a change means a tick.
func _peg(a: float) -> int:
	return floori((a - 22.5) / 45.0)


func _turn(a: float) -> void:
	_wheel.angle = a
	var peg := _peg(a)
	if peg != _last_peg:
		_last_peg = peg
		_wheel.flick = 1.0
		Game.click()


func _landed() -> void:
	_spinning = false
	_wheel.highlight = Game.last_spin_index
	_wheel.spinning = false
	Game.play(Game.Cue.COIN)
	_pill.set_amount(Game.coins)
	_refresh()
	get_tree().create_timer(0.5).timeout.connect(_show_reward.bind(true))


# --- Reward card -----------------------------------------------------------------------------------------------

func _show_reward(burst: bool) -> void:
	if _popup != null:
		return
	var prize: int = Game.SPIN_REWARDS[Game.last_spin_index]
	_popup = UI.scrim()
	add_child(_popup)
	var panel := DPanel.new("card_glass", 22.0, 340.0)
	var col := UI.vbox()
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	panel.add_child(col)
	_popup.add_child(UI.center(panel))
	col.add_child(UI.label("YOU WON!", 28.0, UI.SUN, true))
	var art := TextureRect.new()
	art.texture = load("res://assets/res/pic_coins.webp")
	art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	art.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	art.custom_minimum_size = Vector2(0, 96) * UI.dp()
	col.add_child(art)
	var amount := UI.label("+%d" % prize, 56.0, UI.TEXT_MAIN, true)
	UI.outline(amount, UI.INK, 5.0)
	col.add_child(amount)
	col.add_child(UI.label("coins added to your wallet", 15.0, UI.TEXT_SOFT))
	col.add_child(UI.spacer(16.0))
	var ok := DButton.new("btn_green", "AWESOME!", 20.0, 52.0)
	ok.shadow_color = UI.INK
	ok.shadow_dy = INK_SHADOW
	ok.pressed.connect(_close_reward)
	col.add_child(ok)
	# Pop in from the middle, with a spray of coins when the wheel has just stopped.
	panel.pivot_offset = panel.get_combined_minimum_size() * 0.5
	panel.scale = Vector2.ONE * 0.5
	_popup.modulate.a = 0.0
	var t := create_tween().set_parallel(true)
	t.tween_property(_popup, "modulate:a", 1.0, 0.15)
	t.tween_property(panel, "scale", Vector2.ONE, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if burst:
		_coin_burst()


func _close_reward() -> void:
	Game.acknowledge_spin()
	_wheel.highlight = -1
	if _popup:
		_popup.queue_free()
		_popup = null
	_refresh()


## Coins fly out of the card's middle and fall off the bottom.
func _coin_burst() -> void:
	var tex: Texture2D = load("res://assets/res/coin.png")
	var origin := size * Vector2(0.5, 0.42)
	for i in 26:
		var coin := TextureRect.new()
		coin.texture = tex
		coin.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		coin.custom_minimum_size = Vector2.ONE * randf_range(16.0, 30.0) * UI.dp()
		coin.size = coin.custom_minimum_size
		coin.pivot_offset = coin.size * 0.5
		coin.mouse_filter = Control.MOUSE_FILTER_IGNORE
		coin.position = origin - coin.size * 0.5
		_popup.add_child(coin)
		var dir := Vector2.from_angle(randf_range(-PI * 0.95, -PI * 0.05)) * randf_range(180.0, 520.0) * UI.dp() * 0.5
		var peak := coin.position + dir
		var fall := peak + Vector2(dir.x * 0.4, size.y * 0.6)
		var tw := create_tween()
		tw.tween_property(coin, "position", peak, 0.45).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
		tw.parallel().tween_property(coin, "rotation", randf_range(-6.0, 6.0), 1.2)
		tw.tween_property(coin, "position", fall, 0.9).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
		tw.tween_callback(coin.queue_free)
