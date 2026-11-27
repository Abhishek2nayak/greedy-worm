extends SceneTree
## Bench round screenshots: OUT=/tmp/r.png GREEDY_BENCH=1 godot --path godot-snake -s res://../tools/tests/round_shot.gd
## AURA=TOXIC equips a glow first, LOOK=102 a look. Saves OUT_<n>.png at a few moments of an auto-played round.

var t := 0.0
var shots := [6.0, 9.0, 12.0]


func _initialize() -> void:
	var g = root.get_node_or_null("Game")
	if OS.get_environment("LOOK") != "":
		g.look_id = int(OS.get_environment("LOOK"))
	if OS.get_environment("AURA") != "":
		g.set_bool("owns_aura_" + OS.get_environment("AURA"), true)
		g.set_str("aura", OS.get_environment("AURA"))
	change_scene_to_file(ProjectSettings.get_setting("application/run/main_scene"))


func _process(d: float) -> bool:
	t += d
	if not shots.is_empty() and t >= shots[0]:
		var out := OS.get_environment("OUT") if OS.get_environment("OUT") != "" else "/tmp/round.png"
		root.get_texture().get_image().save_png(out.replace(".png", "_%d.png" % (3 - shots.size())))
		shots.pop_front()
	return shots.is_empty()
