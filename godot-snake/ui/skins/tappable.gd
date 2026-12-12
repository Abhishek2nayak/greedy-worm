class_name SkinsTappable
extends Control
## A touch target that still lets a ScrollContainer behind it scroll: it never accepts the press, and only counts as a
## tap when the finger came up near where it went down (a drag beyond ~10 dp is a scroll, not a tap).

signal tapped

var held := false
var click_sound := true
var _press_at := Vector2.ZERO


func _init() -> void:
	mouse_filter = Control.MOUSE_FILTER_PASS
	focus_mode = Control.FOCUS_NONE


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed:
			held = true
			_press_at = event.global_position
			queue_redraw()
		elif held:
			held = false
			queue_redraw()
			if event.global_position.distance_to(_press_at) < 10.0 * UI.dp() and Rect2(Vector2.ZERO, size).has_point(event.position):
				if click_sound:
					Game.click()
				tapped.emit()
	elif event is InputEventMouseMotion and held and event.global_position.distance_to(_press_at) >= 10.0 * UI.dp():
		held = false
		queue_redraw()


func _notification(what: int) -> void:
	if what == NOTIFICATION_MOUSE_EXIT and held:
		held = false
		queue_redraw()
