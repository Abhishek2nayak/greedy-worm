extends SceneTree
## Shows WormPreview for a few skins side by side, saves to $OUT and quits.

var _t := 0.0


func _initialize() -> void:
	root.size = Vector2i(1600, 400)
	var bg := ColorRect.new()
	bg.color = Color8(0x2A, 0x16, 0x40)
	bg.size = Vector2(1600, 400)
	root.add_child(bg)
	var ids := [46, 32, 44, 40]
	for i in ids.size():
		var p := WormPreview.new()
		p.position = Vector2(i * 400, 0)
		p.size = Vector2(400, 400)
		root.add_child(p)
		p.look = Look.by_id(ids[i])


func _process(delta: float) -> bool:
	_t += delta
	if _t > 1.0:
		root.get_texture().get_image().save_png(OS.get_environment("OUT"))
		return true
	return false
