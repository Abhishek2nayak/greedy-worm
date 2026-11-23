class_name StickerPanel
extends MarginContainer
## A container drawn as a Kit.card sticker (flat face, ink or gold outline, darker lip underneath), padded in dp.

var face: Color
var ring: Color
var radius_dp: float
var lip_dp: float
var ring_dp: float


func _init(face_: Color, radius_dp_ := 20.0, lip_dp_ := 6.0, ring_ := SkinsKit.SUN, ring_dp_ := 3.0, pad_dp := 12.0) -> void:
	face = face_
	ring = ring_
	radius_dp = radius_dp_
	lip_dp = lip_dp_
	ring_dp = ring_dp_
	for side in ["left", "top", "right", "bottom"]:
		add_theme_constant_override("margin_" + side, roundi(pad_dp * UI.dp()))
	add_theme_constant_override("margin_bottom", roundi((pad_dp + lip_dp) * UI.dp()))


func _draw() -> void:
	SkinsKit.sticker(self, Rect2(Vector2.ZERO, size), face, radius_dp, lip_dp, ring, ring_dp)
