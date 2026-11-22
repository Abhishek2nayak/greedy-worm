class_name UI
extends RefCounted
## Helpers for screens built like the Kotlin layouts: sizes in Android dp/sp, Space Grotesk text, drawable panels.

const INK := Color8(0x40, 0x0D, 0x16)
const SUN := Color8(0xFF, 0xC8, 0x3D)
const MINT := Color8(0x45, 0xD2, 0x5D)
const CREAM := Color8(0xFF, 0xF4, 0xDC)
const TEXT_MAIN := Color8(0xFF, 0xF1, 0xCF)
const TEXT_SOFT := Color8(0xE4, 0xC7, 0xA5)
const BERRY := Color8(0xB7, 0x2B, 0x39)
const TANGERINE := Color8(0xFF, 0x8A, 0x1F)

static var _dp := 0.0


## Screen pixels (in the stretched viewport) per Android dp: the phone's density, adjusted for Godot's stretch.
static func dp() -> float:
	if _dp > 0.0:
		return _dp
	var tree := Engine.get_main_loop() as SceneTree
	var vp_h := 1080.0
	if tree and tree.root:
		vp_h = tree.root.get_visible_rect().size.y
	if OS.has_feature("android"):
		var phys := float(DisplayServer.screen_get_size().y)
		phys = minf(phys, float(DisplayServer.screen_get_size().x))
		var density := DisplayServer.screen_get_dpi() / 160.0
		_dp = density * vp_h / maxf(phys, 1.0)
	else:
		_dp = 2.5 * vp_h / 1080.0
	return _dp


static func label(text: String, sp: float, color := TEXT_MAIN, heavy := false, align := HORIZONTAL_ALIGNMENT_CENTER) -> Label:
	var l := Label.new()
	l.text = text
	l.horizontal_alignment = align
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	var ls := LabelSettings.new()
	ls.font = Fonts.heavy() if heavy else Fonts.medium()
	ls.font_size = roundi(sp * dp())
	ls.font_color = color
	l.label_settings = ls
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return l


static func shadow(l: Label, color: Color, dy_dp: float, size_dp := 1.0) -> void:
	l.label_settings.shadow_color = color
	l.label_settings.shadow_offset = Vector2(0, dy_dp * dp())
	l.label_settings.shadow_size = roundi(size_dp * dp())


static func outline(l: Label, color: Color, width_dp: float) -> void:
	l.label_settings.outline_color = color
	l.label_settings.outline_size = roundi(width_dp * dp())


## A full-screen dimmer (the Kotlin cards' #CD21040B backdrop) holding a centred column.
static func scrim(color := Color8(0x21, 0x04, 0x0B, 0xCD)) -> ColorRect:
	var r := ColorRect.new()
	r.color = color
	r.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	r.mouse_filter = Control.MOUSE_FILTER_STOP
	return r


static func center(child: Control) -> CenterContainer:
	var cc := CenterContainer.new()
	cc.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	cc.add_child(child)
	return cc


static func vbox(sep_dp := 0.0) -> VBoxContainer:
	var b := VBoxContainer.new()
	b.add_theme_constant_override("separation", roundi(sep_dp * dp()))
	b.alignment = BoxContainer.ALIGNMENT_CENTER
	return b


static func hbox(sep_dp := 0.0) -> HBoxContainer:
	var b := HBoxContainer.new()
	b.add_theme_constant_override("separation", roundi(sep_dp * dp()))
	return b


static func spacer(h_dp: float, w_dp := 0.0) -> Control:
	var c := Control.new()
	c.custom_minimum_size = Vector2(w_dp, h_dp) * dp()
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return c
