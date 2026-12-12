class_name CloseButton
extends DButton
## The round close button used by popups, sheets and panels: a glossy red candy disc with a white ring and a thick
## rounded cross, drawn in code so it stays crisp at any size. It squashes while held and springs back on release, so
## a tap feels like pressing a real button (the old one was the "✕" font glyph on a flat drawable).

const RED := Color8(0xFF, 0x4B, 0x5C)
const RED_DARK := Color8(0xC8, 0x1E, 0x35)
const RIM := Color8(0x6E, 0x0A, 0x1A)

var _k := 1.0
var _tween: Tween


func _init(size_dp := 44.0) -> void:
	super("", "", 20.0, size_dp, size_dp)


func _gui_input(event: InputEvent) -> void:
	var was := _down
	super(event)
	if _down != was:
		_squash(_down)


func _notification(what: int) -> void:
	var was := _down
	super(what)
	if was and not _down:
		_squash(false)


func _squash(down: bool) -> void:
	if _tween:
		_tween.kill()
	_tween = create_tween()
	if down:
		_tween.tween_method(_set_k, _k, 0.84, 0.07).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	else:
		_tween.tween_method(_set_k, _k, 1.0, 0.32).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)


func _set_k(k: float) -> void:
	_k = k
	queue_redraw()


func _draw() -> void:
	var dp := UI.dp()
	var c := size * 0.5
	var r := minf(size.x, size.y) * 0.5 - 2.0 * dp
	draw_set_transform(c, 0.0, Vector2(_k, _k))
	# Drop shadow (shrinks while pressed, so the button looks pushed down).
	draw_circle(Vector2(0, 3.0 * dp * _k), r, Color(0, 0, 0, 0.35))
	# Dark rim, white ring, red body darker at the bottom, glossy highlight on top.
	draw_circle(Vector2.ZERO, r, RIM)
	draw_circle(Vector2.ZERO, r * 0.9, Color.WHITE)
	draw_circle(Vector2.ZERO, r * 0.78, RED_DARK if not _down else RED_DARK.darkened(0.15))
	draw_circle(Vector2(0, -r * 0.07), r * 0.7, RED if not _down else RED.darkened(0.12))
	var gloss := PackedVector2Array()
	for i in 21:
		var a := lerpf(PI * 1.12, PI * 1.88, i / 20.0)
		gloss.append(Vector2(cos(a), sin(a)) * r * 0.58)
	draw_polyline(gloss, Color(1, 1, 1, 0.45), r * 0.12, true)
	# The cross: thick rounded strokes with a dark shadow under them.
	var arm := r * 0.34
	var w := r * 0.2
	for off: Vector2 in [Vector2(0, 1.6 * dp), Vector2.ZERO]:
		var col := Color(RIM, 0.75) if off != Vector2.ZERO else Color.WHITE
		for d: Vector2 in [Vector2(1, 1), Vector2(1, -1)]:
			var p0 := -d * arm + off
			var p1 := d * arm + off
			draw_line(p0, p1, col, w, true)
			draw_circle(p0, w * 0.5, col)
			draw_circle(p1, w * 0.5, col)
	draw_set_transform(Vector2.ZERO)
