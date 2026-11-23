class_name SnakeSlot
extends Node2D
## One worm on screen this frame: three canvas layers (glow added as light, the body, sparks added as light) filled by
## SnakePainter from the samples prepared in it. Keeps Kotlin's order: glow under the body, sparks over it.

var glow_layer := Node2D.new()
var body_layer := Node2D.new()
var spark_layer := Node2D.new()
var painter: SnakePainter

var look: Look
var total := 0
var n := 0
var xs := PackedFloat32Array()
var ys := PackedFloat32Array()
var rs := PackedFloat32Array()
var idx := PackedInt32Array()
var sprint_glow := 0.0
var heading := 0.0
var aim := 0.0
var time := 0.0
var seed := 0
var shine := PackedColorArray()
var show_sparks := false
var pieces: SkinSprites.PieceSet
var plain := true
## Tiffin Titan and later rigged skins: drawn by their rig with a face that reacts.
var rigged := false
var motion: WormMotion.State
## Seconds since this worm fell, for ghosts; -1 while alive.
var dead_for := -1.0
## Extras drawn over the body in screen space.
var bubble := false
var bubble_left := 0.0
var bubble_shielded := false
var name_text := ""
var crowned := false
var head_screen := Vector2.ZERO
var head_r := 0.0


func _init(p: SnakePainter) -> void:
	painter = p
	var add := CanvasItemMaterial.new()
	add.blend_mode = CanvasItemMaterial.BLEND_MODE_ADD
	glow_layer.material = add
	spark_layer.material = add
	# Rigged bodies repeat their strip texture along the worm.
	body_layer.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	add_child(glow_layer)
	add_child(body_layer)
	add_child(spark_layer)
	glow_layer.draw.connect(func() -> void: painter.draw_glow(glow_layer, self))
	body_layer.draw.connect(func() -> void: painter.draw_body(body_layer, self))
	spark_layer.draw.connect(func() -> void: painter.draw_sparks(spark_layer, self))
	xs.resize(Tune.MAX_SEGMENTS + 1)
	ys.resize(Tune.MAX_SEGMENTS + 1)
	rs.resize(Tune.MAX_SEGMENTS + 1)
	idx.resize(Tune.MAX_SEGMENTS + 1)


func redraw() -> void:
	glow_layer.queue_redraw()
	body_layer.queue_redraw()
	spark_layer.queue_redraw()
