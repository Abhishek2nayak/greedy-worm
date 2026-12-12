class_name SteerPad
extends RefCounted
## First finger steers from wherever it lands, a second finger sprints. Port of stage/SteerPad.kt.

const RING := 92.0
const KNOB := 30.0
const DEAD := 8.0

var ui := 1.0
var pad := Vector2.ZERO
var sprint_at := Vector2.ZERO
var steering := false
var sprinting := false
var angle := 0.0
var has_angle := false
var _steer_id := -1
var _sprint_id := -1
var _touches := {}

var ring_radius: float:
	get: return RING * ui
var knob_radius: float:
	get: return KNOB * ui


func touch(index: int, pos: Vector2, pressed: bool) -> void:
	if pressed:
		_touches[index] = pos
		if _steer_id == -1:
			_grab(index, pos)
		elif _sprint_id == -1:
			_sprint_id = index
			sprinting = true
			sprint_at = pos
		return
	_touches.erase(index)
	if index == _steer_id:
		_steer_id = -1
		steering = false
		if _sprint_id != -1:
			var heir := _sprint_id
			_sprint_id = -1
			sprinting = false
			if _touches.has(heir):
				_grab(heir, _touches[heir])
	elif index == _sprint_id:
		_sprint_id = -1
		sprinting = false
	if _touches.is_empty():
		let_go()


func drag(index: int, pos: Vector2) -> void:
	_touches[index] = pos
	if index == _steer_id:
		_drag(pos)
	elif index == _sprint_id:
		sprint_at = pos


func _grab(id: int, pos: Vector2) -> void:
	_steer_id = id
	steering = true
	pad = pos


func _drag(pos: Vector2) -> void:
	var d := pos - pad
	var l := d.length()
	var r := ring_radius
	if l > r:
		pad += d * ((l - r) / l)
		d = pos - pad
	if l > DEAD * ui:
		angle = d.angle()
		has_angle = true


func let_go() -> void:
	_steer_id = -1
	_sprint_id = -1
	steering = false
	sprinting = false
	_touches.clear()


func reset() -> void:
	let_go()
	has_angle = false


func knob() -> Vector2:
	return pad + Vector2.from_angle(angle) * ring_radius * 0.62 if has_angle else pad
