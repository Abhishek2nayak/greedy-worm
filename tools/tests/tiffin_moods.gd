extends SceneTree
## Renders Tiffin Titan's head in every mood plus a short body, saves the frame to $OUT and quits.
## Run: godot --path godot-snake -s res://../tools/tests/tiffin_moods.gd (with OUT=/path/moods.png)

var _t := 0.0
var _canvas: Node2D


func _initialize() -> void:
	root.size = Vector2i(1500, 700)
	var bg := ColorRect.new()
	bg.color = Color8(0x94, 0x64, 0x3C)
	bg.size = Vector2(1500, 700)
	root.add_child(bg)
	_canvas = Node2D.new()
	_canvas.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	root.add_child(_canvas)
	_canvas.draw.connect(_paint)


func _process(delta: float) -> bool:
	_t += delta
	_canvas.queue_redraw()
	if _t > 1.2:
		var img := root.get_texture().get_image()
		img.save_png(OS.get_environment("OUT"))
		return true
	return false


func _paint() -> void:
	var r := 70.0
	for m in 5:
		var st := WormMotion.State.new()
		st.weight = PackedFloat32Array([0, 0, 0, 0, 0])
		st.weight[m] = 1.0
		st.time = 0.31 + m * 0.07
		st.mood_age = 1.0
		if m == WormMotion.Mood.EAT:
			st.hop = 0.8
		var x := 150.0 + m * 290.0
		TiffinRig.head(_canvas, x, 180.0, r, 0.0, 0.3, st.time, st, 0.15 if m == WormMotion.Mood.DEAD else -1.0)
	# A worm with a tight U-turn and a gulp halfway down, the hardest cases for a skin.
	var n := 90
	var xs := PackedFloat32Array()
	var ys := PackedFloat32Array()
	var rs := PackedFloat32Array()
	var idx := PackedInt32Array()
	var rr := 34.0
	var step := Tune.spacing(rr) * 0.5
	var p := Vector2(1300, 430)
	var ang := PI
	for k in n:
		xs.append(p.x); ys.append(p.y); rs.append(rr); idx.append(k)
		if k > 25 and k < 60:
			ang += PI / 34.0
		p += Vector2(cos(ang), sin(ang)) * step
	var st := WormMotion.State.new()
	st.gulps = PackedFloat32Array([45.0, 0.24])
	WormMotion.swell(st, n, rs, idx)
	TiffinRig.body(_canvas, n, xs, ys, rs, idx, 0.4, 0.0)
	TiffinRig.head(_canvas, xs[0], ys[0], rr, atan2(ys[0] - ys[1], xs[0] - xs[1]), 0.0, 0.0, null)
