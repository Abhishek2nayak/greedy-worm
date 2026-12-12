class_name SkinTab
extends SkinsTappable
## A rail or filter tab (Kotlin Kit.tabFace): the chosen one is raised solid gold with dark type, the rest dim glass.

var text := "":
	set(v):
		text = v
		queue_redraw()
var icon: Texture2D
var active := false:
	set(v):
		active = v
		queue_redraw()
## True for the left rail (icon and text left-aligned); filter tabs centre their label.
var rail := false
var sp := 14.0


func _init(label := "", sp_ := 14.0, height_dp := 38.0, rail_ := false) -> void:
	super()
	text = label
	sp = sp_
	rail = rail_
	custom_minimum_size.y = height_dp * UI.dp()


func _draw() -> void:
	var d := UI.dp()
	var r := Rect2(Vector2.ZERO, size)
	var lift := 1.0 * d if held else 0.0
	var lip := 3.0 * d
	var face := r
	if active:
		SkinsKit.box(self, r, Color8(0xB8, 0x6A, 0x0C), 12.0)
		face = Rect2(0, lift, size.x, size.y - lip)
		SkinsKit.box(self, face, Color8(0xFF, 0xCF, 0x42), 12.0, Color8(0xFF, 0xF4, 0xC2), 2.0)
	else:
		face.position.y += lift
		SkinsKit.box(self, face, Color8(0x24, 0x1A, 0x2C, 0xD9), 12.0, Color(1, 1, 1, 0.25), 1.0)
	var col := SkinsKit.ACTIVE_INK if active else Color(UI.TEXT_MAIN, 0.9)
	var x := 8.0 * d
	if icon:
		var s := face.size.y * 0.6
		draw_texture_rect(icon, Rect2(x, face.position.y + (face.size.y - s) * 0.5, s, s), false)
		x += s + 6.0 * d
	var tr := Rect2(x if rail else 4.0 * d, face.position.y, size.x - (x if rail else 4.0 * d) - 6.0 * d, face.size.y)
	SkinsKit.text(self, text, tr, sp, col, HORIZONTAL_ALIGNMENT_LEFT if rail else HORIZONTAL_ALIGNMENT_CENTER, not active, 9.0)
