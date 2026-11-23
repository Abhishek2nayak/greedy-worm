class_name CardPanel
extends MarginContainer
## A container with a sticker-card background (Kit.card): put a VBox or HBox inside it.

var base: Color
var radius_dp := 20.0
var lip_dp := 6.0
var ring := UI.SUN
var ring_dp := 3.0


func _init(face_: Color = Color.WHITE, radius_dp_ := 20.0, lip_dp_ := 6.0) -> void:
	base = face_
	radius_dp = radius_dp_
	lip_dp = lip_dp_
	padding(10, 10, 10, 10)


## Content padding in dp; the lip is added under the bottom one so content stays on the face.
func padding(l: float, t: float, r: float, b: float) -> CardPanel:
	var dp := UI.dp()
	add_theme_constant_override("margin_left", roundi(l * dp))
	add_theme_constant_override("margin_top", roundi(t * dp))
	add_theme_constant_override("margin_right", roundi(r * dp))
	add_theme_constant_override("margin_bottom", roundi((b + lip_dp) * dp))
	return self


func _draw() -> void:
	var dp := UI.dp()
	Sticker.card(self, Rect2(Vector2.ZERO, size), radius_dp * dp, lip_dp * dp, base, ring, ring_dp * dp)
