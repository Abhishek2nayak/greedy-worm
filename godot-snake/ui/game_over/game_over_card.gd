class_name GameOverCard
extends ResultFrame
## The round summary: a rank medal, the final length counting up, a NEW BEST stamp, the cause of death, four stat tiles
## and the buttons. The reward logic stays in play.gd; this only shows what it is given.

signal again
signal home
signal power

const COUNT_START := 0.35
const COUNT_TIME := 1.0

var _s: Dictionary
var _bonus: int
var _daily: int
var _medal: RankMedal
var _length_label: Label
var _worm_box: Control
var _stamp: DPanel
var _cause: Control
var _tiles: Array[StatTile] = []
var _targets: Array[int] = []
var _chips: Array[Control] = []
var _again_btn: DButton
var _ticks := 0


func _init(s: Dictionary, bonus: int, daily: int) -> void:
	super(_title_for(s), 540.0)
	_s = s
	_bonus = bonus
	_daily = daily
	_build_hero()
	_build_cause()
	_build_tiles()
	_build_buttons()


static func _title_for(s: Dictionary) -> String:
	if s.mode == Arena.Mode.ZONE_ROYALE and s.won:
		return "LAST WORM STANDING"
	if s.finished:
		return "TIME'S UP!"
	if s.mode == Arena.Mode.TIME_RUSH:
		return "TIME RUSH"
	if s.mode == Arena.Mode.ZONE_ROYALE:
		return "ZONE ROYALE"
	return "ROUND OVER"


func _celebrates() -> bool:
	return _s.is_best or _s.rank <= 3


func _build_hero() -> void:
	var hero := UI.hbox(10.0)
	hero.alignment = BoxContainer.ALIGNMENT_CENTER
	body.add_child(hero)
	_medal = RankMedal.new(_s.rank, _s.field)
	hero.add_child(_medal)
	var mid := UI.vbox(2.0)
	mid.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	hero.add_child(mid)
	var num := UI.hbox(6.0)
	num.alignment = BoxContainer.ALIGNMENT_CENTER
	num.add_child(icon("icon_ruler", 32.0))
	# The widest the count gets is its final text; pick the biggest size that fits beside the medal and worm.
	var px := 50.0
	while px > 28.0 and Fonts.heavy().get_string_size(Score.full(float(_s.length)), HORIZONTAL_ALIGNMENT_LEFT, -1, roundi(px * UI.dp())).x > 235.0 * UI.dp():
		px -= 2.0
	_length_label = UI.label("0", px, UI.SUN, true)
	UI.outline(_length_label, UI.INK, 5.0)
	num.add_child(_length_label)
	mid.add_child(num)
	if _s.is_best:
		_stamp = DPanel.new("ribbon_new").padding(12, 3, 12, 3)
		_stamp.add_child(UI.label("NEW BEST!", 17.0, Color.WHITE, true))
		var slot := CenterContainer.new()
		slot.custom_minimum_size.y = 32.0 * UI.dp()
		slot.add_child(_stamp)
		mid.add_child(slot)
	# The worm looks in from the right edge, turned to face the number.
	_worm_box = Control.new()
	_worm_box.custom_minimum_size = Vector2(100, 90) * UI.dp()
	_worm_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var worm := WormPreview.new()
	worm.accessory = Game.accessory
	worm.look = Look.by_id(Game.look_id)
	worm.segments = 14
	worm.speed = 1.8 if _celebrates() else 1.0
	worm.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	worm.resized.connect(func() -> void: worm.pivot_offset = worm.size * 0.5)
	worm.scale.x = -1.0
	_worm_box.add_child(worm)
	hero.add_child(_worm_box)


func _build_cause() -> void:
	var rows := UI.vbox(6.0)
	body.add_child(rows)
	var row := UI.hbox(8.0)
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	var name_ := "icon_skull"
	var text := ""
	if _s.won:
		name_ = "icon_crown"
		text = "You finished #%d" % _s.rank
	elif _s.finished:
		name_ = "icon_flag"
		text = "You finished #%d" % _s.rank
	elif _s.lost_to_zone:
		name_ = "icon_redzone"
		text = "Caught outside the zone"
	elif _s.lost_to_red:
		name_ = "icon_redzone"
		text = "Caught in the Red Zone"
	elif _s.get("lost_to_wall", false):
		text = "Crashed into a hedge"
	elif _s.caught_by != "":
		text = "Caught by %s" % _s.caught_by
	else:
		text = "Crashed into the edge"
	row.add_child(icon(name_, 28.0))
	row.add_child(UI.label(text, 18.0, UI.TEXT_MAIN, true))
	_cause = row
	rows.add_child(row)
	if _bonus > 0 or _daily > 0:
		var chips := UI.hbox(10.0)
		chips.alignment = BoxContainer.ALIGNMENT_CENTER
		if _bonus > 0:
			_chips.append(Chip.new("pic_coins", "+%d bonus" % _bonus, Color8(0x2E, 0x9E, 0x45)))
		if _daily > 0:
			_chips.append(Chip.new("icon_streak", "Daily +%d" % _daily, Color8(0xE0, 0x6A, 0x1A)))
		for c in _chips:
			chips.add_child(c)
		rows.add_child(chips)
	body.add_child(UI.spacer(8.0))


func _build_tiles() -> void:
	var row := UI.hbox(8.0)
	body.add_child(row)
	var secs: int = _s.seconds
	var time_text := func(n: int) -> String: return "%dm %ds" % [n / 60, n % 60] if n >= 60 else "%ds" % n
	var plain := func(n: int) -> String: return Score.indian(n)
	_tiles = [
		StatTile.new("pic_coins", "Coins", plain),
		StatTile.new("icon_skull", "Takedowns", plain),
		StatTile.new("icon_stopwatch", "Time alive", time_text),
		StatTile.new("food_jalebi", "Snacks", plain),
	]
	for t in _tiles:
		row.add_child(t)
	_targets = [_s.coins + _bonus, _s.takedowns, secs, _s.snacks]
	body.add_child(UI.spacer(12.0))


func _build_buttons() -> void:
	var row := UI.hbox(10.0)
	body.add_child(row)
	var home_btn := DButton.new("btn_dark", "HOME", 17.0, 56.0, 100.0)
	home_btn.shadow_color = UI.INK
	home_btn.shadow_dy = 2.0
	home_btn.pressed.connect(home.emit)
	row.add_child(home_btn)
	_again_btn = DButton.new("btn_green", "PLAY AGAIN", 24.0, 60.0)
	_again_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_again_btn.size_flags_stretch_ratio = 2.0
	_again_btn.shadow_color = UI.INK
	_again_btn.shadow_dy = 2.5
	_again_btn.icon = Art.tex("icon_play_tri")
	_again_btn.icon_dp = 24.0
	_again_btn.icon_left_dp = 16.0
	_again_btn.text_offset_dp = 14.0
	_again_btn.pressed.connect(again.emit)
	row.add_child(_again_btn)
	gate(home_btn)
	gate(_again_btn)
	if Game.ad_ready("power"):
		var p := DButton.new("btn_power", "POWER", 17.0, 56.0, 130.0)
		p.shadow_color = UI.INK
		p.shadow_dy = 2.0
		p.icon = Art.tex("icon_watch_ad")
		p.icon_dp = 26.0
		p.icon_left_dp = 10.0
		p.text_offset_dp = 14.0
		p.pressed.connect(power.emit)
		row.add_child(p)
		gate(p)


func _intro() -> void:
	pop(_medal, 0.2, 0.2, 0.5)
	later(0.55, _medal.sweep)
	if _celebrates() and _s.rank <= 3:
		later(2.6, _medal.sweep)
	pop(_worm_box, 0.3, 0.8, 0.4)
	pop(_cause, 0.75, 0.85, 0.3)
	for i in _tiles.size():
		pop(_tiles[i], 0.5 + i * 0.1, 0.5, 0.35)
		_tiles[i].count_to(_targets[i], 0.55 + i * 0.1, 0.8)
	for i in _chips.size():
		pop(_chips[i], 1.25 + i * 0.15, 0.3, 0.4)
	if _stamp:
		_stamp.pivot_offset = _stamp.size * 0.5
		_stamp.modulate.a = 0.0
	later(COUNT_START, _count_length)
	_pulse_play_again()


func _count_length() -> void:
	var total := float(_s.length)
	var tw := create_tween().set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	tw.tween_method(func(v: float) -> void: _show_length(v, total), 0.0, total, COUNT_TIME)
	tw.tween_callback(_length_landed)


## Updates the number and ticks a dozen times over the count, not on every frame.
func _show_length(v: float, total: float) -> void:
	_length_label.text = Score.full(v)
	var step := int(v / maxf(total, 1.0) * 12.0)
	if step > _ticks:
		_ticks = step
		Game.click()


func _length_landed() -> void:
	_length_label.text = Score.full(float(_s.length))
	_length_label.pivot_offset = _length_label.size * 0.5
	var tw := create_tween()
	tw.tween_property(_length_label, "scale", Vector2.ONE * 1.18, 0.1)
	tw.tween_property(_length_label, "scale", Vector2.ONE, 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if _stamp:
		_slam_stamp()
	if _celebrates():
		fx.burst(centre_of(_medal), 70, 0.3)
		Game.play(Game.Cue.COIN, 0.8)


## The NEW BEST stamp drops in large and tilted, hits with a shake.
func _slam_stamp() -> void:
	_stamp.pivot_offset = _stamp.size * 0.5
	_stamp.rotation = -0.14
	_stamp.scale = Vector2.ONE * 2.6
	var tw := create_tween().set_parallel()
	tw.tween_property(_stamp, "modulate:a", 1.0, 0.08)
	tw.tween_property(_stamp, "scale", Vector2.ONE, 0.18).set_trans(Tween.TRANS_EXPO).set_ease(Tween.EASE_IN)
	tw.chain().tween_callback(shake)
	Game.play(Game.Cue.MEGA, 0.7)


## PLAY AGAIN breathes once the card is live, drawing the eye to the obvious next tap.
func _pulse_play_again() -> void:
	_again_btn.resized.connect(func() -> void: _again_btn.pivot_offset = _again_btn.size * 0.5)
	var tw := create_tween().set_loops()
	tw.tween_interval(SETTLE + 0.4)
	tw.tween_property(_again_btn, "scale", Vector2.ONE * 1.05, 0.5).set_trans(Tween.TRANS_SINE)
	tw.tween_property(_again_btn, "scale", Vector2.ONE, 0.5).set_trans(Tween.TRANS_SINE)
