class_name HomePct
extends Control
## Places children by percentages of its own area (left, top, width, height), like the Kotlin LobbyLayout, inside the
## phone's safe area so nothing sits under a camera cut-out.

var _regions := {}
var _pinned := {}


## Adds `child` covering the given region, each value a percentage (0..100).
func place(child: Control, x: float, y: float, w: float, h: float) -> Control:
	_regions[child] = Rect2(x * 0.01, y * 0.01, w * 0.01, h * 0.01)
	add_child(child)
	_layout()
	return child


## Adds `child` at its own size, `right_dp` from the right edge and `top_dp` from the top.
func pin_top_right(child: Control, right_dp: float, top_dp: float) -> Control:
	_pinned[child] = Vector2(right_dp, top_dp)
	add_child(child)
	_layout()
	return child


func _notification(what: int) -> void:
	if what == NOTIFICATION_RESIZED:
		_layout()


func _layout() -> void:
	var inset := _safe_inset()
	var area := Rect2(inset.position, size - inset.position - inset.size)
	for child: Control in _regions:
		var r: Rect2 = _regions[child]
		child.position = area.position + area.size * r.position
		child.size = area.size * r.size
	for child: Control in _pinned:
		var gap: Vector2 = _pinned[child] * UI.dp()
		child.size = child.get_combined_minimum_size()
		child.position = Vector2(area.end.x - child.size.x - gap.x, area.position.y + gap.y)


## Left/top as `position` and right/bottom as `size`, in viewport pixels; zero on desktop.
func _safe_inset() -> Rect2:
	if not OS.has_feature("android"):
		return Rect2()
	var screen := Vector2(DisplayServer.screen_get_size())
	var safe := DisplayServer.get_display_safe_area()
	var k := size.y / maxf(screen.y, 1.0)
	return Rect2(Vector2(safe.position) * k, (screen - Vector2(safe.end)) * k)
