extends SceneTree
## Renderer v2 close-up: the player worm after a straight run, a hard U-turn and a coil, drawn by WormLayer and saved
## as one PNG per pose. Run windowed: OUT=/path/prefix godot --path godot-snake -s res://../tools/tests/v2_shapes.gd

var sim := WormSim.new()
var view := WormView.new()
var layer: WormLayer
var frame := 0
var pose := 0
const POSES := [["straight", 0.0, 0.0], ["uturn", PI, 0.0], ["coil", 0.0, 3.2]]
var out := OS.get_environment("OUT")
var root2d := Node2D.new()


func _look(i: int, _rev: int) -> Look:
	var raw := sim.snake_look(i)
	if raw[0] >= 0:
		return Look.by_id(raw[0])
	return Look.make(-1, "", [raw[1] & 0xFFFFFFFF, raw[2] & 0xFFFFFFFF], raw[3], {"band": raw[4], "marks": raw[5]})


func _initialize() -> void:
	if out == "":
		out = "/tmp/v2_shape"
	RenderingServer.set_default_clear_color(Color(0.12, 0.16, 0.2))
	root.add_child(root2d)
	layer = WormLayer.new(sim, _look)
	if OS.get_environment("SKIN") != "":
		layer.player_skin = OS.get_environment("SKIN")
	root2d.add_child(layer)
	root2d.add_child(layer.tags)
	_setup_pose()


func _setup_pose() -> void:
	sim.start("Test", 1, 0, 0, 4242, false, 0.0)
	sim.debug_resize(40.0)
	var st := sim.snake_state(0)
	var a := 0.0
	# Grow and run straight for 3 s, then the pose's manoeuvre.
	for i in 180:
		sim.set_player_input(a, true, false)
		sim.step(1.0 / 60.0, false)
	var turn: float = POSES[pose][1]
	var spin: float = POSES[pose][2]
	for i in 70:
		var aim := a + turn + spin * i / 70.0 * TAU / 3.2
		sim.set_player_input(aim, true, false)
		sim.step(1.0 / 60.0, false)


func _process(_d: float) -> bool:
	frame += 1
	var size := root.get_visible_rect().size
	view.resize(size.x, size.y)
	var st := sim.snake_state(0)
	view.cx = st[1]
	view.cy = st[2]
	view.span = st[7] * float(OS.get_environment("SPAN") if OS.get_environment("SPAN") != "" else "26")
	view.frame()
	layer.render(view, 1.0, -1, -1, 1.0 / 60.0)
	if frame % 4 == 0:
		var path := "%s_%s.png" % [out, POSES[pose][0]]
		root.get_texture().get_image().save_png(path)
		print("saved ", path)
		pose += 1
		if pose >= POSES.size():
			return true
		_setup_pose()
	return false
