class_name DragScroll
extends ScrollContainer
## A horizontal scroller you can swipe even when the swipe starts on a button. `swiped` says whether the press that is
## ending moved far enough to be a swipe, so tap handlers can ignore it.

const SLOP_DP := 8.0

var swiped := false
var _origin := Vector2.ZERO
var _tracking := false
var _start_scroll := 0


func _ready() -> void:
	vertical_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_SHOW_NEVER


func _input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed and get_global_rect().has_point(event.position):
			_tracking = true
			swiped = false
			_origin = event.position
			_start_scroll = scroll_horizontal
		elif not event.pressed:
			_tracking = false
	elif event is InputEventMouseMotion and _tracking:
		var dx: float = event.position.x - _origin.x
		if absf(dx) > SLOP_DP * UI.dp():
			swiped = true
		if swiped:
			scroll_horizontal = _start_scroll - int(dx)
