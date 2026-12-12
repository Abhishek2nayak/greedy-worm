class_name ReviveCard
extends ResultFrame
## The revive offer: a ring that drains over the countdown, what the player keeps, and the two ways to come back.
## play.gd owns the countdown and feeds it in through `set_left()`.

signal revive_with_coins
signal revive_with_ad
signal declined

var _ring: CountdownRing
var _choices: Array[DButton] = []
var _decline: DButton
var _keep: Control


## `keep_text` is the length the player comes back with, `coins` their balance and `seconds` the countdown's length.
func _init(keep_text: String, coins: int, seconds: int, can_pay: bool, can_watch: bool) -> void:
	super("KEEP GOING?", 470.0)
	var top := UI.hbox(16.0)
	top.alignment = BoxContainer.ALIGNMENT_CENTER
	body.add_child(top)
	_ring = CountdownRing.new(float(seconds))
	top.add_child(_ring)
	var col := UI.vbox(6.0)
	col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_keep = col
	top.add_child(col)
	col.add_child(UI.label("Keep your length!", 24.0, UI.SUN, true, HORIZONTAL_ALIGNMENT_LEFT))
	var len_row := UI.hbox(6.0)
	len_row.add_child(icon("icon_ruler", 32.0))
	len_row.add_child(UI.label(keep_text, 30.0, UI.TEXT_MAIN, true, HORIZONTAL_ALIGNMENT_LEFT))
	col.add_child(len_row)
	var bal := UI.hbox(6.0)
	bal.add_child(icon("pic_coins", 22.0))
	bal.add_child(UI.label("%s coins" % Score.indian(coins), 15.0, UI.TEXT_SOFT, false, HORIZONTAL_ALIGNMENT_LEFT))
	col.add_child(bal)
	body.add_child(UI.spacer(14.0))
	var row := UI.hbox(10.0)
	body.add_child(row)
	if can_pay:
		var b := _choice("btn_gold", "%d" % Tune.REVIVE_COST, "pic_coins", UI.CREAM)
		b.pressed.connect(revive_with_coins.emit)
		row.add_child(b)
	if can_watch:
		var b := _choice("btn_green", "WATCH AD", "icon_watch_ad", UI.TEXT_MAIN)
		b.pressed.connect(revive_with_ad.emit)
		row.add_child(b)
	_decline = DButton.new("", "No thanks", 16.0, 40.0)
	_decline.font = Fonts.medium()
	_decline.text_color = UI.TEXT_SOFT
	_decline.pressed.connect(declined.emit)
	gate(_decline)
	body.add_child(_decline)


func _choice(drawable: String, text: String, icon_name: String, color: Color) -> DButton:
	var b := DButton.new(drawable, text, 22.0, 60.0)
	b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	b.text_color = color
	b.shadow_color = UI.INK
	b.shadow_dy = 2.5
	b.icon = Art.tex(icon_name)
	b.icon_dp = 32.0
	b.icon_left_dp = 14.0
	b.text_offset_dp = 16.0
	gate(b)
	_choices.append(b)
	return b


func set_left(left: float) -> void:
	_ring.set_left(left)


func _intro() -> void:
	pop(_ring, 0.2, 0.3, 0.5)
	pop(_keep, 0.35, 0.9, 0.3)
	for i in _choices.size():
		pop(_choices[i], 0.45 + i * 0.1, 0.6, 0.35)


## A round countdown: the arc drains clockwise from the top and warms from gold to red as time runs out.
class CountdownRing extends Control:
	var _total: float
	var _left: float
	var _shown := -1
	var _punch := 0.0

	func _init(total: float) -> void:
		_total = total
		_left = total
		custom_minimum_size = Vector2(132, 132) * UI.dp()
		mouse_filter = Control.MOUSE_FILTER_IGNORE

	func set_left(left: float) -> void:
		_left = maxf(left, 0.0)
		var whole := ceili(_left)
		if whole != _shown:
			_shown = whole
			if whole <= 3 and whole > 0:
				Game.click()
			create_tween().tween_method(_set_punch, 1.0, 0.0, 0.35)
		queue_redraw()

	func _set_punch(v: float) -> void:
		_punch = v
		queue_redraw()

	func _draw() -> void:
		var dp := UI.dp()
		var c := size * 0.5
		var w := 12.0 * dp
		var r := minf(size.x, size.y) * 0.5 - w
		var urgency := clampf(1.0 - (_left - 1.0) / 3.0, 0.0, 1.0)
		var col := UI.SUN.lerp(Color8(0xFF, 0x4A, 0x5E), urgency)
		draw_circle(c, r + w * 0.5, Color8(0x2A, 0x05, 0x10, 0xD0))
		draw_arc(c, r, 0.0, TAU, 64, Color(1, 1, 1, 0.14), w, true)
		var sweep := TAU * clampf(_left / _total, 0.0, 1.0)
		if sweep > 0.01:
			draw_arc(c, r, -PI * 0.5, -PI * 0.5 + sweep, 64, col, w, true)
		var font := Fonts.heavy()
		var px := roundi(r * 1.15 * (1.0 + _punch * 0.3))
		var txt := str(maxi(_shown, 0))
		var tw := font.get_string_size(txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px).x
		var y := c.y + (font.get_ascent(px) - font.get_descent(px)) * 0.5
		draw_string(font, Vector2(c.x - tw * 0.5, y + 3.0 * dp), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, UI.INK)
		draw_string(font, Vector2(c.x - tw * 0.5, y), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, px, Color.WHITE.lerp(col, urgency))
