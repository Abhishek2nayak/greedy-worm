class_name WormMotion
extends RefCounted
## Animation memory each worm keeps from frame to frame: the gulps sliding down its body after a meal and the mood
## its face shows (idle with blinks, chomping, boosting, scared). The sim knows none of this; it is drawing only.

enum Mood { IDLE, EAT, BOOST, DANGER, DEAD }

## A gulp is this many radii wide and starts this many radii per second, plus a share of the length so long worms
## still swallow within about two seconds.
const GULP_WIDTH := 2.4
const GULP_SPEED := 9.0
const GULP_LENGTH_RATE := 0.55
const GULP_MIN := 0.08
const GULP_MAX := 0.24
const GULPS := 4
const EAT_HOLD := 0.38
const MOOD_EASE := 14.0
const FORGET_FRAMES := 240


class State:
	var seen := 0
	var clock := -1.0
	var eaten := 0.0
	## Pairs of (position along the body in segments, extra girth as a share of the radius).
	var gulps := PackedFloat32Array()
	var eat_left := 0.0
	var blink_in := 2.0
	var blink_left := 0.0
	var mood := Mood.IDLE
	var mood_age := 1.0
	## How much each mood shows right now, eased so faces blend instead of snapping.
	var weight := PackedFloat32Array([1.0, 0.0, 0.0, 0.0, 0.0])
	var hop := 0.0
	var danger := false
	var time := 0.0

	func blinking() -> bool:
		return blink_left > 0.0


var _states := {}
var _frame := 0
var _rng := RandomNumberGenerator.new()


func begin_frame() -> void:
	_frame += 1
	if _frame % FORGET_FRAMES == 0:
		for id in _states.keys():
			if _frame - (_states[id] as State).seen > FORGET_FRAMES:
				_states.erase(id)


func clear() -> void:
	_states.clear()


## Brings worm `id` up to date. `clock` is its alive_for, so the step follows the sim even when frames drop.
func update(id: int, clock: float, eaten: float, mass: float, length: int, _radius: float, sprint_glow: float, danger: bool) -> State:
	var s: State = _states.get(id)
	if s == null:
		s = State.new()
		s.clock = clock
		s.eaten = eaten
		s.blink_in = _rng.randf_range(1.0, 4.0)
		_states[id] = s
	s.seen = _frame
	var dt := clock - s.clock
	if dt < 0.0 or dt > 0.5:
		# A new round or a revive: start over.
		dt = 0.0
		s.gulps.clear()
		s.eaten = eaten
	s.clock = clock
	s.time += dt
	var bite := eaten - s.eaten
	s.eaten = eaten
	if bite > 0.0:
		_swallow(s, bite, mass)
		s.eat_left = EAT_HOLD
		s.hop = 1.0
	_slide(s, dt, length)
	s.eat_left = maxf(0.0, s.eat_left - dt)
	s.hop = maxf(0.0, s.hop - dt * 4.0)
	s.danger = danger
	_blink(s, dt)
	var mood := Mood.IDLE
	if danger:
		mood = Mood.DANGER
	elif sprint_glow > 0.35:
		mood = Mood.BOOST
	elif s.eat_left > 0.0:
		mood = Mood.EAT
	_set_mood(s, mood, dt)
	return s


func _swallow(s: State, bite: float, mass: float) -> void:
	var amp := clampf(GULP_MIN + bite / maxf(mass, 1.0) * 8.0, GULP_MIN, GULP_MAX)
	# Bites close behind the head join the gulp already forming there.
	if s.gulps.size() >= 2 and s.gulps[s.gulps.size() - 2] < 1.5:
		var last := s.gulps.size() - 1
		s.gulps[last] = minf(GULP_MAX, maxf(s.gulps[last], amp) + amp * 0.25)
		return
	if s.gulps.size() >= GULPS * 2:
		s.gulps = s.gulps.slice(2)
	s.gulps.append(0.0)
	s.gulps.append(amp)


func _slide(s: State, dt: float, length: int) -> void:
	if s.gulps.is_empty() or dt <= 0.0:
		return
	var speed := GULP_SPEED / Tune.spacing(1.0) + length * GULP_LENGTH_RATE
	var keep := PackedFloat32Array()
	for k in range(0, s.gulps.size(), 2):
		var pos := s.gulps[k] + speed * dt
		var amp := s.gulps[k + 1] * (1.0 - 0.35 * dt)
		if pos < length + 3.0:
			keep.append(pos)
			keep.append(amp)
	s.gulps = keep


func _blink(s: State, dt: float) -> void:
	if s.blink_left > 0.0:
		s.blink_left -= dt
		return
	s.blink_in -= dt
	if s.blink_in <= 0.0:
		s.blink_left = 0.13
		# Now and then a double blink.
		s.blink_in = 0.25 if _rng.randf() < 0.2 else _rng.randf_range(1.8, 4.5)


func _set_mood(s: State, mood: int, dt: float) -> void:
	if mood != s.mood:
		s.mood = mood
		s.mood_age = 0.0
	else:
		s.mood_age += dt
	var blend := 1.0 - exp(-MOOD_EASE * dt) if dt > 0.0 else 0.0
	for m in s.weight.size():
		s.weight[m] = lerpf(s.weight[m], 1.0 if m == mood else 0.0, blend)


## Widens the sampled radii where gulps are passing. `idx` holds each sample's segment index.
static func swell(s: State, n: int, rs: PackedFloat32Array, idx: PackedInt32Array) -> void:
	if s == null or s.gulps.is_empty():
		return
	var w := GULP_WIDTH / Tune.spacing(1.0)
	var inv := 1.0 / (w * w)
	# The head itself keeps its size; it pops from `hop` instead.
	for k in range(1, n):
		var x := float(idx[k])
		var add := 0.0
		for g in range(0, s.gulps.size(), 2):
			var d := x - s.gulps[g]
			if absf(d) < w * 2.5:
				add += s.gulps[g + 1] * exp(-d * d * inv)
		if add > 0.0:
			rs[k] *= 1.0 + add
