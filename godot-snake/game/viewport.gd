class_name WormView
extends RefCounted
## The camera: world to screen. Port of stage/Viewport.kt (span = world height shown on screen).

const BASE_SPAN := 460.0
const UI_HEIGHT := 720.0

var cx := 0.0
var cy := 0.0
var span := BASE_SPAN
var scale := 1.0
var screen_w := 1.0
var screen_h := 1.0
var left := 0.0
var right := 0.0
var top := 0.0
var bottom := 0.0

var ui: float:
	get: return screen_h / UI_HEIGHT


func resize(w: float, h: float) -> void:
	screen_w = maxf(w, 1.0)
	screen_h = maxf(h, 1.0)


static func wanted(girth: float, eagle: bool, alive: bool) -> float:
	var v := BASE_SPAN * (1.0 + 0.4 * (girth - 1.0))
	if eagle:
		v *= 1.18
	if not alive:
		v *= 1.3
	return v


func reset(hx: float, hy: float, girth: float, eagle: bool, alive: bool) -> void:
	span = wanted(girth, eagle, alive) * 1.6
	cx = hx
	cy = hy
	frame()


func update(hx: float, hy: float, girth: float, eagle: bool, alive: bool, dt: float) -> void:
	span = Tune.ease(span, wanted(girth, eagle, alive), 1.8, dt)
	if alive:
		cx = Tune.ease(cx, hx, 14.0, dt)
		cy = Tune.ease(cy, hy, 14.0, dt)


func frame() -> void:
	scale = screen_h / span
	var hw := screen_w * 0.5 / scale
	var hh := screen_h * 0.5 / scale
	left = cx - hw
	right = cx + hw
	top = cy - hh
	bottom = cy + hh


func sx(wx: float) -> float:
	return (wx - cx) * scale + screen_w * 0.5


func sy(wy: float) -> float:
	return (wy - cy) * scale + screen_h * 0.5


func visible(wx: float, wy: float, pad: float) -> bool:
	return wx + pad >= left and wx - pad <= right and wy + pad >= top and wy - pad <= bottom
