extends SceneTree
## Renders one worm per material preset (game/fx/worm_*.gdshader) with a skin's art, as a contact sheet.
## OUT=/tmp/gallery.png SKIN=raja_bagh godot --path godot-snake -s res://../tools/tests/preset_gallery.gd

var sim := WormSim.new()
var items: Array[Node2D] = []
var frame := 0


func _initialize() -> void:
	RenderingServer.set_default_clear_color(Color(0.1, 0.12, 0.16))
	var skin: SkinDef = SkinLibrary.by_name(OS.get_environment("SKIN") if OS.get_environment("SKIN") != "" else "raja_bagh")
	for i in SkinLibrary.PRESETS.size():
		var n := Node2D.new()
		n.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
		n.material = SkinLibrary.make_material(SkinLibrary.PRESETS[i], {}, skin.mask if SkinLibrary.PRESETS[i] == "metal" else null)
		root.add_child(n)
		items.append(n)
		var label := Label.new()
		label.text = SkinLibrary.PRESETS[i]
		label.position = Vector2(20 + (i % 4) * 470, 20 + (i / 4) * 300)
		label.add_theme_font_size_override("font_size", 28)
		root.add_child(label)
	set_meta("skin", skin)


func _process(_d: float) -> bool:
	frame += 1
	var skin: SkinDef = get_meta("skin")
	for i in items.size():
		var ox := 60.0 + (i % 4) * 470.0
		var oy := 160.0 + (i / 4) * 300.0
		var r := 34.0
		var pts := PackedVector2Array()
		for k in 22:
			pts.append(Vector2(ox + 360.0 - k * r * 0.6 * 0.95, oy + sin(k * 0.35 + frame * 0.05) * 40.0))
		sim.render_preview(items[i].get_canvas_item(), pts, r, skin.body.get_rid(), skin.strip_widths, skin.face.get_rid(), skin.rects, frame / 60.0)
	if frame == 30:
		root.get_texture().get_image().save_png(OS.get_environment("OUT") if OS.get_environment("OUT") != "" else "/tmp/gallery.png")
		return true
	return false
