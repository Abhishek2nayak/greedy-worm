extends Control
## The first screen: the logo pops in, a worm crawls along the loading line to 100% over 2.5 s and Home opens after
## 3 s, or on a tap.
## Port of SplashActivity.kt / activity_splash.xml.

const HOME := "res://app/home.tscn"
const BG := Color8(0x07, 0x05, 0x0D)
const SHOW_SECONDS := 3.0
const FILL_SECONDS := 2.5

var _bar: WormLoader
var _leaving := false


func _ready() -> void:
	var dp := UI.dp()
	var bg := ColorRect.new()
	bg.color = BG
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bg)

	# The logo sits 20dp above centre (layout_marginBottom 40dp); the bar and tagline sit 70dp below it (60dp in Kotlin,
	# nudged down so the bar clears the logo's soft shadow).
	var logo_tex: Texture2D = load("res://assets/res/carnival_logo.png")
	var logo := TextureRect.new()
	logo.texture = logo_tex
	logo.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	logo.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	logo.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var lw := 280.0 * dp
	logo.custom_minimum_size = Vector2(lw, lw * logo_tex.get_height() / logo_tex.get_width())
	logo.size = logo.custom_minimum_size
	add_child(logo)

	var col := UI.vbox(6.0)
	col.custom_minimum_size.x = 260.0 * dp
	_bar = WormLoader.new()
	col.add_child(_bar)
	col.add_child(UI.label("Slither. Snack. Survive.", 13.0, Color(UI.TEXT_MAIN, 0.6)))
	add_child(col)

	var credit := UI.label("abhishekTECH", 16.0, UI.TEXT_MAIN, true)
	add_child(credit)

	var place := func() -> void:
		var c := size * 0.5
		logo.position = Vector2(c.x - logo.size.x * 0.5, c.y - 40.0 * dp - logo.size.y * 0.5)
		col.size = Vector2(260.0 * dp, col.get_combined_minimum_size().y)
		col.position = Vector2(c.x - col.size.x * 0.5, c.y + 95.0 * dp - col.size.y * 0.5)
		credit.size = credit.get_combined_minimum_size()
		credit.position = Vector2(c.x - credit.size.x * 0.5, size.y - 32.0 * dp - credit.size.y)
		logo.pivot_offset = logo.size * 0.5
	resized.connect(place)
	place.call()

	logo.modulate.a = 0.0
	logo.scale = Vector2(0.8, 0.8)
	var pop := create_tween().set_parallel()
	pop.tween_property(logo, "modulate:a", 1.0, 0.5)
	pop.tween_property(logo, "scale", Vector2.ONE, 0.5)
	var fill := create_tween().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	fill.tween_property(_bar, "progress", 1.0, FILL_SECONDS).from(0.0)
	get_tree().create_timer(SHOW_SECONDS).timeout.connect(_go_home)
	Game.set_banner(false)


# Tap anywhere to skip.
func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.pressed:
		_go_home()


func _go_home() -> void:
	if _leaving or not is_inside_tree():
		return
	_leaving = true
	get_tree().change_scene_to_file("res://app/play.tscn" if Game.bench else HOME)
