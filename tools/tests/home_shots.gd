extends SceneTree
## Saves screenshots of Home and each of its popups.
## Run: GREEDY_WORM_SAVE=/tmp/x.cfg OUT=/tmp/home godot --path godot-snake --resolution 1920x1080 -s res://../tools/tests/home_shots.gd
## Writes $OUT_lobby.png, $OUT_modes.png, $OUT_daily.png and $OUT_settings.png.

var _home: Control
var _step := 0
var _wait := 0


func _initialize() -> void:
	# SIZE=1900x860 gives a 2.2:1 window, so keep_height lays Home out as on a wide phone.
	var win := OS.get_environment("SIZE").split("x")
	if win.size() == 2:
		DisplayServer.window_set_size(Vector2i(int(win[0]), int(win[1])))
	_home = load("res://app/home.tscn").instantiate()
	root.add_child(_home)


func _process(_delta: float) -> bool:
	_wait += 1
	if _wait < 45:
		return false
	_wait = 0
	var out := OS.get_environment("OUT")
	match _step:
		0:
			_save(out + "_lobby.png")
			_home._open_modes()
		1:
			_save(out + "_modes.png")
			_home._close_modes()
			_home._open_daily()
		2:
			_save(out + "_daily.png")
			_home._popup.close()
			_home._open_settings()
		3:
			_save(out + "_settings.png")
			return true
	_step += 1
	return false


func _save(path: String) -> void:
	root.get_texture().get_image().save_png(path)
