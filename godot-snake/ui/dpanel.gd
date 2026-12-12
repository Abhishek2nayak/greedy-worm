class_name DPanel
extends MarginContainer
## A container painted with one of the app's drawables, padded in dp (a LinearLayout with a background).

var drawable := ""
var tint := Color.WHITE


func _init(name_: String = "", pad_dp := 0.0, width_dp := 0.0) -> void:
	drawable = name_
	var p := roundi(pad_dp * UI.dp())
	for side in ["left", "top", "right", "bottom"]:
		add_theme_constant_override("margin_" + side, p)
	if width_dp > 0.0:
		custom_minimum_size.x = width_dp * UI.dp()


func padding(l: float, t: float, r: float, b: float) -> DPanel:
	add_theme_constant_override("margin_left", roundi(l * UI.dp()))
	add_theme_constant_override("margin_top", roundi(t * UI.dp()))
	add_theme_constant_override("margin_right", roundi(r * UI.dp()))
	add_theme_constant_override("margin_bottom", roundi(b * UI.dp()))
	return self


func _draw() -> void:
	if drawable != "":
		Drawable.draw(self, drawable, Rect2(Vector2.ZERO, size), UI.dp(), "default", 1.0, tint)
