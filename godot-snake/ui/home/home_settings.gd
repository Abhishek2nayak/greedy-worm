class_name HomeSettings
extends HomePopup
## Sound and music switches, a Privacy button when the consent form is required, and DONE. Port of the settingsSheet
## in activity_home.xml and showSound/showSwitch in HomeActivity.kt.

func _init() -> void:
	super("⚙  SETTINGS", "ribbon_blue", 410.0)
	body.add_child(_row("🔊", "Sound", func() -> bool: return Game.sound_on, func(v: bool) -> void: Game.sound_on = v))
	body.add_child(UI.spacer(10.0))
	body.add_child(_row("🎵", "Music", func() -> bool: return Game.music_on, func(v: bool) -> void: Game.music_on = v))
	body.add_child(UI.spacer(16.0))
	var foot := UI.hbox()
	var left := Control.new()
	left.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	foot.add_child(left)
	var done := DButton.new("btn_green", "DONE", 24.0, 58.0, 170.0)
	done.shadow_color = Color8(0x0B, 0x4A, 0x12)
	done.shadow_dy = 2.0
	done.pressed.connect(close)
	foot.add_child(done)
	var right := Control.new()
	right.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	foot.add_child(right)
	# The consent-form button hides (but keeps its place) when no form is needed, so DONE stays centred.
	if Game.android and Game.android.privacyRequired():
		var priv := DButton.new("", "Privacy", 14.0, 36.0)
		priv.pressed.connect(func() -> void: Game.android.privacy())
		priv.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
		left.add_child(priv)
	body.add_child(foot)


# A glass row: emoji, label, and an ON/OFF switch (green with the knob right when on, grey with it left when off).
func _row(icon: String, title: String, getter: Callable, setter: Callable) -> Control:
	var row := DPanel.new("row_glass").padding(14, 0, 10, 0)
	row.custom_minimum_size.y = 60.0 * UI.dp()
	var h := UI.hbox()
	row.add_child(h)
	h.add_child(UI.label(icon, 26.0))
	var l := UI.label(title, 20.0, UI.INK, true, HORIZONTAL_ALIGNMENT_LEFT)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	h.add_child(UI.spacer(0, 14))
	h.add_child(l)
	var sw := DButton.new("switch_on", "ON", 15.0, 42.0, 96.0)
	sw.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var refresh := func() -> void:
		var on: bool = getter.call()
		sw.drawable = "switch_on" if on else "switch_off"
		sw.text = "ON" if on else "OFF"
		sw.text_offset_dp = -16.0 if on else 16.0
		sw.queue_redraw()
	refresh.call()
	sw.pressed.connect(func() -> void:
		setter.call(not getter.call())
		refresh.call())
	h.add_child(sw)
	return row
