extends SceneTree
## Still render of a biome floor + wall + props: FLOOR=GARDEN OUT=/tmp/x.png X=<world offset> Y=<offset> ZOOM=<k>
var v
var fp
var pp
var n := 0

func _initialize() -> void:
	var key := OS.get_environment("FLOOR") if OS.get_environment("FLOOR") != "" else "GARDEN"
	var FP = load("res://game/floor_painter.gd")
	v = load("res://game/viewport.gd").new()
	fp = FP.new(key)
	pp = load("res://game/prop_painter.gd").new(FP.BORDERS[key])
	var size := root.get_visible_rect().size
	v.resize(size.x, size.y)
	v.reset(15000.0 + float(OS.get_environment("X")), 15000.0 + float(OS.get_environment("Y")), 1.0, false, true)
	if OS.get_environment("ZOOM") != "":
		v.span *= float(OS.get_environment("ZOOM"))
	v.frame()
	var layers := []
	for i in 4:
		var l := Node2D.new()
		l.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
		root.add_child(l)
		layers.append(l)
	layers[1].material = fp.material
	layers[0].draw.connect(func() -> void: fp.draw_back(layers[0], v))
	layers[1].draw.connect(func() -> void: fp.draw_tile(layers[1], v))
	layers[2].draw.connect(func() -> void:
		fp.draw_rim(layers[2], v)
		pp.draw_low(layers[2], v))
	layers[3].draw.connect(func() -> void: pp.draw_high(layers[3], v))
	fp.prepare(v)
	pp.prepare(v, 0.016)
	print("props on screen: ", pp._visible.size(), " scale ", v.scale)

func _process(_d: float) -> bool:
	n += 1
	if n == 5:
		root.get_texture().get_image().save_png(OS.get_environment("OUT"))
		return true
	return false
