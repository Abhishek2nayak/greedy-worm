class_name Popups
extends RefCounted
## Floating "+N" for food eaten and "-N" for length burned sprinting, rising from the player's head. Port of paint/Popups.kt.

const MAX := 12
const LIFE := 0.9
const RISE := 46.0
const GAIN_EVERY := 0.2
const SPEND_EVERY := 0.45
const GAIN := Color8(0x8C, 0xFF, 0x5A)
const SPEND := Color8(0xFF, 0x6B, 0x6B)
const OUTLINE := Color8(0x1C, 0x10, 0x33, 0xCC)

var label: Array[String] = []
var age := PackedFloat32Array()
var gain: Array[bool] = []
var _next := 0
var _eaten_seen := 0.0
var _spent_seen := 0.0
var _gain_pts := 0.0
var _spend_pts := 0.0
var _gain_clock := 0.0
var _spend_clock := 0.0


func _init() -> void:
	label.resize(MAX)
	label.fill("")
	age.resize(MAX)
	age.fill(LIFE)
	gain.resize(MAX)
	gain.fill(false)


func reset(eaten: float, spent: float) -> void:
	age.fill(LIFE)
	_eaten_seen = eaten
	_spent_seen = spent
	_gain_pts = 0.0
	_spend_pts = 0.0


func track(eaten: float, spent: float, dt: float) -> void:
	if eaten < _eaten_seen or spent < _spent_seen:
		reset(eaten, spent)
	_gain_pts += (eaten - _eaten_seen) * Score.SCALE
	_spend_pts += (spent - _spent_seen) * Score.SCALE
	_eaten_seen = eaten
	_spent_seen = spent
	_gain_clock += dt
	_spend_clock += dt
	if _gain_clock >= GAIN_EVERY and _gain_pts >= 1.0:
		var n := int(_gain_pts)
		_add("+" + Score.indian(n), true)
		_gain_pts -= n
		_gain_clock = 0.0
	if _spend_clock >= SPEND_EVERY and _spend_pts >= 1.0:
		var n := int(_spend_pts)
		_add("-" + Score.indian(n), false)
		_spend_pts -= n
		_spend_clock = 0.0
	for i in MAX:
		if age[i] < LIFE:
			age[i] += dt


func _add(text: String, up: bool) -> void:
	label[_next] = text
	gain[_next] = up
	age[_next] = 0.0
	_next = (_next + 1) % MAX


func draw(c: CanvasItem, alive: bool, hx: float, hy: float, radius: float, v: WormView) -> void:
	if not alive:
		return
	var u := v.ui
	var x0 := v.sx(hx)
	var y0 := v.sy(hy) - radius * v.scale - 10.0 * u
	var font := Fonts.heavy()
	for i in MAX:
		var t := age[i]
		if t >= LIFE:
			continue
		var k := t / LIFE
		var pop := 0.7 + 0.3 * (t / 0.12) if t < 0.12 else 1.0
		var alpha := 1.0 if k < 0.6 else 1.0 - (k - 0.6) / 0.4
		var size := (22.0 if gain[i] else 19.0) * u * pop
		var col: Color = GAIN if gain[i] else SPEND
		var x := x0 + (-18.0 if gain[i] else 22.0) * u
		var y := y0 - k * RISE * u
		Fonts.outline(c, font, label[i], x, y, size, 4.0 * u, Color(OUTLINE, OUTLINE.a * alpha), 0)
		Fonts.text(c, font, label[i], x, y, size, Color(col, alpha), 0)
