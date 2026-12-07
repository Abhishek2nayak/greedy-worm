class_name Overlay
extends RefCounted
## The in-round HUD and the zone circles on the floor. Port of paint/Overlay.kt; sizes are in 720-high UI units (u).

const WALL_MAP := Color(0.45, 0.85, 0.35, 0.75)
const WHITE := Color(1, 1, 1)
const SOFT := Color(1, 1, 1, 0xB3 / 255.0)
const SUN := Color8(0xFF, 0xC8, 0x3D)
const ZONE_RED := Color8(0xFF, 0x3B, 0x3B)
const CARD := Color8(0x1C, 0x10, 0x33, 0xB3)
const ALARM_SECONDS := 3.0
const FLASH_SECONDS := 0.6
const NOTE_SECONDS := 2.6
const BANNER_SECONDS := 1.8
const STREAK_WINDOW := 5.0
const NOTES_TOP := 180.0
const BANNER_AT := 0.45
const SHELF := [Perk.MAGNET, Perk.TURBO, Perk.EAGLE_EYE]

var badges: Array[Texture2D] = []
var coin_art: Texture2D
var ring_art: Texture2D
var knob_art: Texture2D
var sprint_art: Texture2D
var inset_left := 0.0
var inset_right := 0.0
var button_x := PackedFloat32Array([0, 0, 0])
var button_y := 0.0
var button_r := 0.0

var notes: Array[String] = ["", "", ""]
var note_time := PackedFloat32Array([0, 0, 0])
var banner := ""
var banner_time := 0.0
var streak := 0
var last_takedown := -100.0
var clock := 0.0
var alarm := 0.0
var flash := 0.0


## Maze walls for the minimap (Maze.walls; empty on open maps).
var walls := PackedFloat32Array()


func _init() -> void:
	for n in Perk.BADGE_ART:
		badges.append(Art.tex(n))
	coin_art = Art.tex("coin")
	ring_art = Art.tex("ui_ring")
	knob_art = Art.tex("ui_dot")
	sprint_art = Art.tex("ui_boost_chevrons")


func note(msg: String) -> void:
	for i in range(notes.size() - 1, 0, -1):
		notes[i] = notes[i - 1]
		note_time[i] = note_time[i - 1]
	notes[0] = msg
	note_time[0] = NOTE_SECONDS


func takedown(victim: String) -> void:
	streak = streak + 1 if clock - last_takedown < STREAK_WINDOW else 1
	last_takedown = clock
	note("You took down %s!" % victim)
	var call := ""
	match streak:
		1: call = ""
		2: call = "DOUBLE TAKEDOWN!"
		3: call = "TRIPLE TAKEDOWN!"
		_: call = "UNSTOPPABLE!"
	if call != "":
		banner = call
		banner_time = BANNER_SECONDS


func red_blast() -> void:
	flash = FLASH_SECONDS


func boss(name: String) -> void:
	banner = "BOSS INCOMING!"
	banner_time = BANNER_SECONDS * 1.5
	note("%s is hunting you! Take it down for +100 coins" % name)


func boss_down() -> void:
	banner = "BOSS DOWN! +100"
	banner_time = BANNER_SECONDS * 1.5


func zone_alarm() -> void:
	alarm = ALARM_SECONDS
	note("The zone is closing! Get inside the safe circle")


func reset() -> void:
	alarm = 0.0
	flash = 0.0
	for i in notes.size():
		notes[i] = ""
		note_time[i] = 0.0
	banner = ""
	banner_time = 0.0
	streak = 0
	last_takedown = -100.0


func tick(dt: float) -> void:
	clock += dt
	for i in note_time.size():
		if note_time[i] > 0.0:
			note_time[i] -= dt
	if banner_time > 0.0:
		banner_time -= dt
	if alarm > 0.0:
		alarm -= dt
	if flash > 0.0:
		flash -= dt


## Everything the HUD reads from the round, gathered once per frame by the play screen.
class Frame:
	var player_alive := false
	var hx := 0.0
	var hy := 0.0
	var radius := 0.0
	var mass := 0.0
	var coins := 0
	var perks := PackedFloat32Array()
	var rank := 1
	var field := 1
	var top: Array = []        ## [name, mass, is_player]
	var leader := Vector2(-1, -1)
	var leader_is_player := false
	var radar: Array = []      ## [x, y, radius, color]
	var mega := Vector2(-1, -1)
	var boss := Vector2(-1, -1)
	var mode := 0
	var time_left := 0.0
	var zone := PackedFloat32Array()
	var red := PackedFloat32Array()
	var survivors := 0
	var creatures := PackedFloat32Array() ## WormSim.creatures() rows (CreaturePainter.STRIDE)
	var trail := PackedVector2Array() ## the player's body in world units, head first, thinned (minimap)


## Ad recording (tools/ugc/director.gd): only the score card and the notes / takedown banners.
var ad_clean := false


func draw(c: CanvasItem, f: Frame, v: WormView, pad: SteerPad, stock: PackedInt32Array, countdown: float) -> void:
	var u := v.ui
	_edge_warning(c, f, v)
	_zone_warning(c, f, v, u)
	_red_warning(c, f, v, u)
	_truck_pointer(c, f, v, u)
	_score_card(c, f, v, u)
	if not ad_clean:
		_top_five(c, f, v, u)
		_minimap(c, f, u)
		_mode_card(c, f, u)
		_perk_row(c, f, v, u)
		_shelf_buttons(c, v, u, stock)
	_notes_and_banner(c, v, u)
	if not ad_clean:
		_controls(c, pad)
	if countdown > 0.0:
		_countdown_text(c, v, u, countdown)


func _round_rect(c: CanvasItem, r: Rect2, radius: float, color: Color, filled := true, width := 1.0) -> void:
	var sb := StyleBoxFlat.new()
	sb.set_corner_radius_all(int(radius))
	sb.corner_detail = 6
	sb.anti_aliasing = true
	if filled:
		sb.bg_color = color
	else:
		sb.draw_center = false
		sb.border_color = color
		sb.set_border_width_all(maxi(1, roundi(width)))
	c.draw_style_box(sb, r)


func _card(c: CanvasItem, l: float, t: float, r: float, b: float, u: float) -> void:
	var rect := Rect2(l, t, r - l, b - t)
	_round_rect(c, rect, 18.0 * u, CARD)
	_round_rect(c, rect, 18.0 * u, Color(1, 1, 1, 0x40 / 255.0), false, 1.5 * u)


func _score_card(c: CanvasItem, f: Frame, v: WormView, u: float) -> void:
	var l := v.screen_w / 2.0 - 110.0 * u
	var t := 12.0 * u
	_card(c, l, t, l + 220.0 * u, t + 84.0 * u, u)
	Fonts.text(c, Fonts.medium(), "LENGTH", l + 16.0 * u, t + 26.0 * u, 13.0 * u, SOFT)
	Fonts.text(c, Fonts.heavy(), Score.full(f.mass), l + 16.0 * u, t + 66.0 * u, 34.0 * u, SUN)
	var chip_y := t + 96.0 * u
	var rank_text := "#%d of %d" % [f.rank, f.field]
	var coin_text := str(f.coins)
	var total := _chip_width(rank_text, false, u) + 8.0 * u + _chip_width(coin_text, true, u)
	var start := v.screen_w / 2.0 - total / 2.0
	var w1 := _chip(c, start, chip_y, rank_text, null, u)
	_chip(c, start + w1 + 8.0 * u, chip_y, coin_text, coin_art, u)


func _chip_width(label: String, icon: bool, u: float) -> float:
	return Fonts.width(Fonts.medium(), label, 15.0 * u) + (24.0 * u if icon else 0.0) + 26.0 * u


func _chip(c: CanvasItem, l: float, t: float, label: String, icon: Texture2D, u: float) -> float:
	var icon_w := 24.0 * u if icon else 0.0
	var w := Fonts.width(Fonts.medium(), label, 15.0 * u) + icon_w + 26.0 * u
	var h := 32.0 * u
	_round_rect(c, Rect2(l, t, w, h), h / 2.0, Color8(0x1C, 0x10, 0x33, 0x99))
	if icon:
		var cx := l + 13.0 * u + 10.0 * u
		var cy := t + h / 2.0
		var half := 11.0 * u / Art.ITEM_FILL
		c.draw_texture_rect(icon, Rect2(cx - half, cy - half, half * 2.0, half * 2.0), false)
	Fonts.text(c, Fonts.medium(), label, l + 13.0 * u + icon_w, t + h / 2.0 + 5.5 * u, 15.0 * u, WHITE)
	return w


func _top_five(c: CanvasItem, f: Frame, v: WormView, u: float) -> void:
	var w := 230.0 * u
	var r := v.screen_w - inset_right - 18.0 * u
	var l := r - w
	var t := 16.0 * u
	var rows := mini(5, f.top.size())
	var in_top := f.rank <= 5
	var h := (44.0 + rows * 25.0 + (0.0 if in_top else 30.0)) * u
	_card(c, l, t, r, t + h, u)
	_crown_icon(c, l + 24.0 * u, t + 22.0 * u, 10.0 * u)
	Fonts.text(c, Fonts.heavy(), "TOP 5", l + 40.0 * u, t + 28.0 * u, 15.0 * u, SUN)
	var y := t + 54.0 * u
	for i in rows:
		var e: Array = f.top[i]
		_row(c, l, r, y, i + 1, "You" if e[2] else e[0], e[1], e[2], u)
		y += 25.0 * u
	if not in_top:
		c.draw_line(Vector2(l + 14.0 * u, y - 14.0 * u), Vector2(r - 14.0 * u, y - 14.0 * u), Color(1, 1, 1, 0x33 / 255.0), 1.0 * u)
		_row(c, l, r, y + 4.0 * u, f.rank, "You", f.mass, true, u)


func _row(c: CanvasItem, l: float, r: float, y: float, rank: int, name: String, mass: float, mine: bool, u: float) -> void:
	var font := Fonts.heavy() if mine else Fonts.medium()
	var col := SUN if mine else WHITE
	Fonts.text(c, font, str(rank), l + 16.0 * u, y, 14.0 * u, col)
	var shown := name.substr(0, 13) + "…" if name.length() > 14 else name
	Fonts.text(c, font, shown, l + 44.0 * u, y, 14.0 * u, col)
	Fonts.text(c, font, Score.short(mass), r - 16.0 * u, y, 14.0 * u, col, 1)


func _crown_icon(c: CanvasItem, x: float, y: float, s: float) -> void:
	Art.crown(c, x, y, s * 1.25)


func _minimap(c: CanvasItem, f: Frame, u: float) -> void:
	var r := 74.0 * u
	var cx := inset_left + 22.0 * u + r
	var cy := 18.0 * u + r
	Art.circle(c, cx, cy, r, CARD)
	c.draw_arc(Vector2(cx, cy), r, 0, TAU, 64, Color8(0xFF, 0x6B, 0x5A, 0x66), 2.0 * u)
	var k := r / Tune.ARENA_RADIUS
	for i in range(0, walls.size() - 4, 5):
		var wa := Vector2(cx + (walls[i] - Tune.CENTER) * k, cy + (walls[i + 1] - Tune.CENTER) * k)
		var wb := Vector2(cx + (walls[i + 2] - Tune.CENTER) * k, cy + (walls[i + 3] - Tune.CENTER) * k)
		if wa == wb:
			Art.circle(c, wa.x, wa.y, 1.6 * u, WALL_MAP)
		else:
			c.draw_line(wa, wb, WALL_MAP, 1.6 * u)
	for e: Array in f.radar:
		Art.circle(c, cx + (e[0] - Tune.CENTER) * k, cy + (e[1] - Tune.CENTER) * k, maxf(1.5 * u, e[2] * k * 6.0), e[3])
	if f.leader.x >= 0.0 and not f.leader_is_player:
		_crown_icon(c, cx + (f.leader.x - Tune.CENTER) * k, cy + (f.leader.y - Tune.CENTER) * k, 6.0 * u)
	if f.mega.x >= 0.0:
		var pulse := 4.0 * u + 2.0 * u * sin(clock * 6.0)
		Art.circle(c, cx + (f.mega.x - Tune.CENTER) * k, cy + (f.mega.y - Tune.CENTER) * k, pulse, Perk.TINT[Perk.FEAST10])
	var red := f.red
	if red.size() > 0 and red[0] != 0.0:
		var col := Color8(0xFF, 0x2D, 0x2D, 0xAA) if red[0] == 2.0 else Color8(0xFF, 0x2D, 0x2D, 0x66)
		Art.circle(c, cx + (red[1] - Tune.CENTER) * k, cy + (red[2] - Tune.CENTER) * k, maxf(6.0 * u, red[3] * k), col)
	# Treasure creatures: pulsing dots in their colour (the Loot Crab bigger, with a white ring).
	for j in f.creatures.size() / CreaturePainter.STRIDE:
		var o := j * CreaturePainter.STRIDE
		var kind := int(f.creatures[o])
		var cp := Vector2(cx + (f.creatures[o + 1] - Tune.CENTER) * k, cy + (f.creatures[o + 2] - Tune.CENTER) * k)
		var big := kind == CreaturePainter.CRAB
		big = big or kind == CreaturePainter.TRUCK
		var cr := (4.5 if big else (2.0 if kind == CreaturePainter.SLIME_BIT else 3.2)) * u + 1.2 * u * sin(clock * 7.0 + j)
		Art.circle(c, cp.x, cp.y, cr, CreaturePainter.TINT[kind])
		if big:
			c.draw_arc(cp, cr + 1.5 * u, 0, TAU, 20, WHITE, 1.5 * u)
	if f.boss.x >= 0.0:
		var pulse := 4.0 * u + 1.5 * u * sin(clock * 8.0)
		var bp := Vector2(cx + (f.boss.x - Tune.CENTER) * k, cy + (f.boss.y - Tune.CENTER) * k)
		Art.circle(c, bp.x, bp.y, pulse, Color8(0xFF, 0x2D, 0x2D))
		c.draw_arc(bp, pulse, 0, TAU, 24, WHITE, 1.5 * u)
	if f.mode == Arena.Mode.ZONE_ROYALE and f.zone.size() >= 10:
		var z := f.zone
		if z[6] == 0.0 and z[9] == 0.0:
			c.draw_arc(Vector2(cx + (z[3] - Tune.CENTER) * k, cy + (z[4] - Tune.CENTER) * k), maxf(1.5 * u, z[5] * k), 0, TAU, 48,
				Color(1, 1, 1, 0xCC / 255.0), 1.5 * u)
		c.draw_arc(Vector2(cx + (z[0] - Tune.CENTER) * k, cy + (z[1] - Tune.CENTER) * k), maxf(1.5 * u, minf(z[2], Tune.ARENA_RADIUS) * k),
			0, TAU, 64, ZONE_RED, 2.5 * u)
	var px := cx + (f.hx - Tune.CENTER) * k
	var py := cy + (f.hy - Tune.CENTER) * k
	# The player's body shape in the marker's colour (one polyline of <= 40 points: free to draw). It is drawn at
	# least 3 px wide so it reads on the small map; on a small worm it stays short, under the marker.
	if f.player_alive and f.trail.size() >= 2:
		var line := PackedVector2Array()
		line.resize(f.trail.size())
		for j in f.trail.size():
			line[j] = Vector2(cx + (f.trail[j].x - Tune.CENTER) * k, cy + (f.trail[j].y - Tune.CENTER) * k)
		var w := clampf(f.radius * k * 2.0, 3.0 * u, 7.0 * u)
		c.draw_polyline(line, Color(0, 0, 0, 0.5), w + 2.0 * u, true)
		c.draw_polyline(line, SUN, w, true)
	Art.circle(c, px, py, 4.5 * u, WHITE)
	c.draw_arc(Vector2(px, py), 7.5 * u, 0, TAU, 24, SUN, 2.0 * u)


func _perk_row(c: CanvasItem, f: Frame, v: WormView, u: float) -> void:
	var n := 0
	for p in Perk.COUNT:
		if f.perks.size() > p and f.perks[p] > 0.0:
			n += 1
	if n == 0:
		return
	var gap := 64.0 * u
	var x := v.screen_w * 0.5 - (n - 1) * gap * 0.5
	var y := v.screen_h - 46.0 * u
	var r := 25.0 * u
	for p in Perk.COUNT:
		var left := f.perks[p]
		if left <= 0.0:
			continue
		Art.circle(c, x, y, r, Color8(0x1C, 0x10, 0x33, 0xCC))
		c.draw_arc(Vector2(x, y), r, 0, TAU, 40, Color(1, 1, 1, 0x33 / 255.0), 4.0 * u)
		c.draw_arc(Vector2(x, y), r, -PI / 2.0, -PI / 2.0 + TAU * (left / Perk.SECONDS[p]), 40, Perk.TINT[p], 4.0 * u)
		if badges[p]:
			_sprite(c, badges[p], x, y, r * 0.7, 1.0)
		Fonts.text(c, Fonts.heavy(), "%ds" % (int(left) + 1), x, y + r + 14.0 * u, 12.0 * u, WHITE, 0)
		x += gap


func _shelf_buttons(c: CanvasItem, v: WormView, u: float, stock: PackedInt32Array) -> void:
	button_r = 34.0 * u
	button_y = v.screen_h - 52.0 * u
	for i in 3:
		var x := v.screen_w - inset_right - 56.0 * u - (2 - i) * 84.0 * u
		button_x[i] = x
		var ready := stock[i] > 0
		Art.circle(c, x, button_y, button_r, Color8(0x40, 0x26, 0x77, 0xE6 if ready else 0x80))
		c.draw_arc(Vector2(x, button_y), button_r, 0, TAU, 48, SUN if ready else Color(1, 1, 1, 0x55 / 255.0), 2.5 * u)
		var b: Texture2D = badges[SHELF[i]]
		if b:
			_sprite(c, b, x, button_y, button_r * 0.62, 1.0 if ready else 110.0 / 255.0)
		var bx := x + button_r * 0.72
		var by := button_y - button_r * 0.72
		Art.circle(c, bx, by, 11.0 * u, Color8(0xFF, 0x4F, 0x7B) if ready else Color8(0x5A, 0x54, 0x70))
		Fonts.text(c, Fonts.heavy(), str(stock[i]), bx, by + 4.5 * u, 13.0 * u, WHITE, 0)


func button_at(p: Vector2) -> int:
	for i in 3:
		var dx := p.x - button_x[i]
		var dy := p.y - button_y
		if dx * dx + dy * dy <= button_r * button_r * 1.3:
			return i
	return -1


func _notes_and_banner(c: CanvasItem, v: WormView, u: float) -> void:
	var y := NOTES_TOP * u
	for i in notes.size():
		var t := note_time[i]
		if t <= 0.0 or notes[i] == "":
			continue
		var alpha := minf(1.0, t / 0.4)
		var w := Fonts.width(Fonts.medium(), notes[i], 17.0 * u) + 36.0 * u
		_round_rect(c, Rect2(v.screen_w / 2.0 - w / 2.0, y - 24.0 * u, w, 34.0 * u), 17.0 * u, Color(CARD, CARD.a * alpha * 0.7))
		Fonts.text(c, Fonts.medium(), notes[i], v.screen_w / 2.0, y, 17.0 * u, Color(1, 1, 1, alpha), 0)
		y += 42.0 * u
	if banner_time > 0.0 and banner != "":
		var age := BANNER_SECONDS - banner_time
		var pop := minf(1.0, age / 0.18)
		var alpha := minf(1.0, banner_time / 0.5)
		var size := (40.0 + 14.0 * (1.0 - pop)) * u
		Fonts.text(c, Fonts.heavy(), banner, v.screen_w / 2.0 + 3.0 * u, v.screen_h * BANNER_AT + 4.0 * u, size, Color(Color8(0x5A, 0x1E, 0x00), alpha), 0)
		Fonts.text(c, Fonts.heavy(), banner, v.screen_w / 2.0, v.screen_h * BANNER_AT, size, Color(SUN, alpha), 0)


## Zone Royale's world washed red outside the circle, and the Red Zone event, drawn on the floor under the food.
func zone_world(c: CanvasItem, f: Frame, v: WormView) -> void:
	_red_world(c, f, v)
	if f.mode != Arena.Mode.ZONE_ROYALE or f.zone.size() < 10:
		return
	var z := f.zone
	var u := v.ui
	var cx := v.sx(z[0])
	var cy := v.sy(z[1])
	var r := maxf(0.5, minf(z[2], Tune.ARENA_RADIUS) * v.scale)
	_outside_wash(c, v, cx, cy, r, Color(0xE8 / 255.0, 0x28 / 255.0, 0x3C / 255.0, 0x59 / 255.0))
	if z[6] == 0.0 and z[9] == 0.0:
		_dashed_circle(c, v.sx(z[3]), v.sy(z[4]), maxf(0.5, z[5] * v.scale), Color(1, 1, 1, 0xB3 / 255.0), 4.0 * u, v)
	var pulse := 0.5 + 0.5 * sin(clock * 6.0)
	_big_circle(c, cx, cy, r, Color(1, 0x3B / 255.0, 0x3B / 255.0, (0x50 + 0x40 * pulse) / 255.0), 22.0 * u, v)
	_big_circle(c, cx, cy, r, ZONE_RED, 6.0 * u, v)


func _red_world(c: CanvasItem, f: Frame, v: WormView) -> void:
	var z := f.red
	if z.size() < 5:
		return
	var u := v.ui
	var cx := v.sx(z[1])
	var cy := v.sy(z[2])
	var r := z[3] * v.scale
	if flash > 0.0:
		var t := flash / FLASH_SECONDS
		Art.circle(c, cx, cy, r * (1.0 + 0.25 * (1.0 - t)), Color(1, 0xE0 / 255.0, 0xD0 / 255.0, t * 200.0 / 255.0))
	if z[0] == 0.0:
		return
	if cx + r < 0.0 or cx - r > v.screen_w or cy + r < 0.0 or cy - r > v.screen_h:
		return
	var armed := z[0] == 2.0
	var pulse := 0.5 + 0.5 * sin(clock * (12.0 if armed else 6.0))
	if not armed:
		_big_disc(c, cx, cy, r, Color(1, 0x30 / 255.0, 0x30 / 255.0, (0x30 + 0x30 * pulse) / 255.0), v)
		_dashed_circle(c, cx, cy, r, Color8(0xFF, 0x4D, 0x4D), 6.0 * u, v)
	else:
		_big_disc(c, cx, cy, r, Color(1, 0x1A / 255.0, 0x1A / 255.0, (0x40 + 0x30 * pulse) / 255.0), v)
		_big_circle(c, cx, cy, r, Color(1, 0x3B / 255.0, 0x3B / 255.0, (0x60 + 0x50 * pulse) / 255.0), 24.0 * u, v)
		_big_circle(c, cx, cy, r, ZONE_RED, 7.0 * u, v)
		var size := minf(r * 0.6, 150.0 * u)
		Fonts.text(c, Fonts.heavy(), str(ceili(z[4])), cx, cy + size * 0.35, size, Color(1, 1, 1, 0x66 / 255.0), 0)


func _big_disc(c: CanvasItem, cx: float, cy: float, r: float, color: Color, v: WormView) -> void:
	if r < 2000.0:
		Art.circle(c, cx, cy, r, color)
		return
	var corners := PackedVector2Array([Vector2(0, 0), Vector2(v.screen_w, 0), Vector2(v.screen_w, v.screen_h), Vector2(0, v.screen_h)])
	var circle := PackedVector2Array()
	for i in 256:
		var a := TAU * i / 256
		circle.append(Vector2(cx + cos(a) * r, cy + sin(a) * r))
	for poly: PackedVector2Array in Geometry2D.intersect_polygons(corners, circle):
		c.draw_colored_polygon(poly, color)


func _outside_wash(c: CanvasItem, v: WormView, cx: float, cy: float, r: float, color: Color) -> void:
	# Everything outside the circle as one wide ring reaching past the farthest screen corner.
	var far := 0.0
	for p in [Vector2(0, 0), Vector2(v.screen_w, 0), Vector2(0, v.screen_h), Vector2(v.screen_w, v.screen_h)]:
		far = maxf(far, (p - Vector2(cx, cy)).length())
	if far <= r:
		return
	var w := far - r + 4.0
	var ring_r := r + w * 0.5
	var diag := Vector2(v.screen_w, v.screen_h).length()
	if r < diag:
		c.draw_arc(Vector2(cx, cy), ring_r, 0, TAU, 256, color, w)
		return
	var mid := Vector2(v.screen_w * 0.5 - cx, v.screen_h * 0.5 - cy).angle()
	var half := minf(PI, diag / r * 1.2)
	c.draw_arc(Vector2(cx, cy), ring_r, mid - half, mid + half, 200, color, w)


func _big_circle(c: CanvasItem, cx: float, cy: float, r: float, color: Color, width: float, v: WormView) -> void:
	var to_screen := Vector2(v.screen_w * 0.5 - cx, v.screen_h * 0.5 - cy)
	var diag := Vector2(v.screen_w, v.screen_h).length()
	var half := PI if r < diag else minf(PI, (diag + width) / maxf(r, 1.0) * 1.2)
	c.draw_arc(Vector2(cx, cy), r, to_screen.angle() - half, to_screen.angle() + half, 160, color, width)


func _dashed_circle(c: CanvasItem, cx: float, cy: float, r: float, color: Color, width: float, v: WormView) -> void:
	# Android DashPathEffect(28, 22) in screen pixels.
	var circ := TAU * r
	if circ < 1.0:
		return
	var period := 50.0
	var count := int(circ / period)
	var diag := Vector2(v.screen_w, v.screen_h).length()
	var mid := Vector2(v.screen_w * 0.5 - cx, v.screen_h * 0.5 - cy).angle()
	var limit := PI if r < diag else minf(PI, diag / r * 1.2)
	for i in count:
		var a0 := TAU * i / count
		var da := wrapf(a0 - mid, -PI, PI)
		if absf(da) > limit:
			continue
		c.draw_arc(Vector2(cx, cy), r, a0, a0 + 28.0 / r, 6, color, width)


func _red_warning(c: CanvasItem, f: Frame, v: WormView, u: float) -> void:
	var z := f.red
	if not f.player_alive or z.size() < 5 or z[0] == 0.0:
		return
	if Vector2(f.hx - z[1], f.hy - z[2]).length_squared() >= z[3] * z[3]:
		return
	var armed := z[0] == 2.0
	var pulse := 0.6 + 0.4 * sin(clock * 10.0)
	_vignette(c, v, pulse * (190.0 if armed else 110.0), 0.45)
	var msg := "GET OUT! %d" % ceili(z[4]) if armed else "RED ZONE! GET OUT!"
	Fonts.text(c, Fonts.heavy(), msg, v.screen_w / 2.0 + 3.0 * u, v.screen_h * 0.3 + 3.0 * u, 34.0 * u, Color(0, 0, 0, 0xAA / 255.0), 0)
	Fonts.text(c, Fonts.heavy(), msg, v.screen_w / 2.0, v.screen_h * 0.3, 34.0 * u, Color8(0xFF, 0x5A, 0x5A), 0)
	_arrow(c, v, u, f.hx, f.hy, f.radius, atan2(f.hy - z[2], f.hx - z[1]), pulse)


func _arrow(c: CanvasItem, v: WormView, u: float, hx: float, hy: float, radius: float, ang: float, pulse: float) -> void:
	var d := radius * v.scale * 2.2 + 70.0 * u
	c.draw_set_transform(Vector2(v.sx(hx) + cos(ang) * d, v.sy(hy) + sin(ang) * d), ang, Vector2.ONE)
	var s := 26.0 * u * (0.9 + 0.1 * pulse)
	var p := PackedVector2Array([Vector2(s, 0), Vector2(-s * 0.7, -s * 0.75), Vector2(-s * 0.3, 0), Vector2(-s * 0.7, s * 0.75)])
	Art.polygon(c, p, WHITE)
	Art.closed_stroke(c, p, ZONE_RED, 3.0 * u)
	c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)


## A yellow arrow by the player pointing at the Food Truck while it is off screen.
func _truck_pointer(c: CanvasItem, f: Frame, v: WormView, u: float) -> void:
	if not f.player_alive:
		return
	for j in f.creatures.size() / CreaturePainter.STRIDE:
		var o := j * CreaturePainter.STRIDE
		if int(f.creatures[o]) != CreaturePainter.TRUCK:
			continue
		var tx := f.creatures[o + 1]
		var ty := f.creatures[o + 2]
		if v.visible(tx, ty, 0.0):
			return
		var ang := atan2(ty - f.hy, tx - f.hx)
		var d := f.radius * v.scale * 2.2 + 70.0 * u
		c.draw_set_transform(Vector2(v.sx(f.hx) + cos(ang) * d, v.sy(f.hy) + sin(ang) * d), ang, Vector2.ONE)
		var s := 22.0 * u * (0.9 + 0.1 * sin(clock * 8.0))
		var p := PackedVector2Array([Vector2(s, 0), Vector2(-s * 0.7, -s * 0.75), Vector2(-s * 0.3, 0), Vector2(-s * 0.7, s * 0.75)])
		Art.polygon(c, p, Color8(0xFF, 0xD2, 0x3A))
		Art.closed_stroke(c, p, Color8(0x8A, 0x3A, 0x00), 3.0 * u)
		c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)
		return


func _zone_warning(c: CanvasItem, f: Frame, v: WormView, u: float) -> void:
	if f.mode != Arena.Mode.ZONE_ROYALE or not f.player_alive or f.zone.size() < 10:
		return
	var z := f.zone
	if Vector2(f.hx - z[0], f.hy - z[1]).length() - z[2] <= 0.0:
		return
	var pulse := 0.6 + 0.4 * sin(clock * 9.0)
	_vignette(c, v, pulse * 170.0, 0.45)
	Fonts.text(c, Fonts.heavy(), "GET INSIDE THE ZONE!", v.screen_w / 2.0 + 3.0 * u, v.screen_h * 0.3 + 3.0 * u, 30.0 * u, Color(0, 0, 0, 0xAA / 255.0), 0)
	Fonts.text(c, Fonts.heavy(), "GET INSIDE THE ZONE!", v.screen_w / 2.0, v.screen_h * 0.3, 30.0 * u, Color8(0xFF, 0x5A, 0x5A), 0)
	_arrow(c, v, u, f.hx, f.hy, f.radius, atan2(z[1] - f.hy, z[0] - f.hx), pulse)


## A red radial vignette from `inner` of the way out to the corners, at `alpha255` at the edge.
func _vignette(c: CanvasItem, v: WormView, alpha255: float, inner: float) -> void:
	var tex := _vignette_tex(inner)
	var radius := maxf(v.screen_w, v.screen_h) * 0.7
	var ctr := Vector2(v.screen_w / 2.0, v.screen_h / 2.0)
	# The gradient texture spans the radius; outside it is the solid edge colour.
	c.draw_texture_rect(tex, Rect2(ctr - Vector2(radius, radius), Vector2(radius, radius) * 2.0), false,
		Color(1, 0x2D / 255.0, 0x2D / 255.0, clampf(alpha255, 0.0, 255.0) / 255.0))


var _vig := {}


func _vignette_tex(inner: float) -> Texture2D:
	if _vig.has(inner):
		return _vig[inner]
	var g := Gradient.new()
	g.set_color(0, Color(1, 1, 1, 0))
	g.set_offset(0, inner)
	g.set_color(1, Color(1, 1, 1, 1))
	g.set_offset(1, 1.0)
	var t := GradientTexture2D.new()
	t.gradient = g
	t.fill = GradientTexture2D.FILL_RADIAL
	t.fill_from = Vector2(0.5, 0.5)
	t.fill_to = Vector2(1.0, 0.5)
	t.width = 256
	t.height = 256
	_vig[inner] = t
	return t


func _mode_card(c: CanvasItem, f: Frame, u: float) -> void:
	if f.mode == Arena.Mode.CLASSIC:
		return
	var l := inset_left + 22.0 * u
	var t := 182.0 * u
	var w := 148.0 * u
	var footer := ""
	var urgent := false
	var label := ""
	var value := ""
	if f.mode == Arena.Mode.TIME_RUSH:
		urgent = f.time_left < 10.0
		label = "TIME LEFT"
		value = _clock_text(f.time_left)
	else:
		var z := f.zone
		var shrinking := z[6] != 0.0
		var closed := z[9] != 0.0
		urgent = shrinking or alarm > 0.0
		label = "FINAL ZONE" if closed else ("ZONE CLOSING!" if shrinking else "ZONE SHRINKS IN")
		value = "LAST ONE WINS" if closed else _clock_text(z[7])
		footer = "%d ALIVE" % f.survivors
	var h := (64.0 if footer == "" else 86.0) * u
	var pop := 1.0 + 0.06 * sin(clock * 10.0) if urgent else 1.0
	var ctr := Vector2(l + w / 2.0, t + h / 2.0)
	c.draw_set_transform(ctr * (1.0 - pop), 0.0, Vector2(pop, pop))
	var rect := Rect2(l, t, w, h)
	_round_rect(c, rect, 18.0 * u, Color8(0xB3, 0x12, 0x3F, 0xE6) if urgent else CARD)
	_round_rect(c, rect, 18.0 * u, Color8(0xFF, 0x6B, 0x6B) if urgent else Color(1, 1, 1, 0x40 / 255.0), false, 1.5 * u)
	Fonts.text(c, Fonts.medium(), label, l + w / 2.0, t + 20.0 * u, 12.0 * u, SOFT, 0)
	Fonts.text(c, Fonts.heavy(), value, l + w / 2.0, t + 52.0 * u, (15.0 if value.length() > 6 else 26.0) * u, WHITE if urgent else SUN, 0)
	if footer != "":
		Fonts.text(c, Fonts.medium(), footer, l + w / 2.0, t + 76.0 * u, 13.0 * u, WHITE, 0)
	c.draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)


static func _clock_text(seconds: float) -> String:
	var s := maxi(0, ceili(seconds))
	return "%d:%02d" % [s / 60, s % 60]


func _edge_warning(c: CanvasItem, f: Frame, v: WormView) -> void:
	if not f.player_alive:
		return
	var gap := Tune.ARENA_RADIUS - Vector2(f.hx - Tune.CENTER, f.hy - Tune.CENTER).length()
	if gap > 700.0:
		return
	var k := 1.0 - maxf(0.0, gap) / 700.0
	_vignette(c, v, k * 150.0, 0.55)


func _controls(c: CanvasItem, pad: SteerPad) -> void:
	if pad.sprinting:
		Art.circle(c, pad.sprint_at.x, pad.sprint_at.y, pad.ring_radius * 0.8, Color(1, 0xC8 / 255.0, 0x3D / 255.0, 0x40 / 255.0))
		if ring_art:
			_sprite(c, ring_art, pad.sprint_at.x, pad.sprint_at.y, pad.ring_radius * 0.8, 1.0)
		if sprint_art:
			_sprite(c, sprint_art, pad.sprint_at.x, pad.sprint_at.y, pad.ring_radius * 0.45, 1.0)
	if not pad.steering:
		return
	if ring_art:
		_sprite(c, ring_art, pad.pad.x, pad.pad.y, pad.ring_radius, 200.0 / 255.0)
	else:
		c.draw_arc(pad.pad, pad.ring_radius, 0, TAU, 48, SUN, 4.0)
	var k := pad.knob()
	if knob_art:
		_sprite(c, knob_art, k.x, k.y, pad.knob_radius, 1.0)
	else:
		Art.circle(c, k.x, k.y, pad.knob_radius, SUN)


func _countdown_text(c: CanvasItem, v: WormView, u: float, t: float) -> void:
	var n := int(t) + 1
	var label := "GET READY" if n > 3 else str(n)
	var frac := t - int(t)
	var size := (46.0 if n > 3 else 96.0 + 30.0 * frac) * u
	Fonts.text(c, Fonts.heavy(), label, v.screen_w / 2.0 + 4.0 * u, v.screen_h * 0.42 + 5.0 * u, size, Color(0, 0, 0, 0x88 / 255.0), 0)
	Fonts.text(c, Fonts.heavy(), label, v.screen_w / 2.0, v.screen_h * 0.42, size, SUN, 0)


func _sprite(c: CanvasItem, b: Texture2D, x: float, y: float, half: float, alpha: float) -> void:
	var h := half / Art.ICON_FILL
	c.draw_texture_rect(b, Rect2(x - h, y - h, h * 2.0, h * 2.0), false, Color(1, 1, 1, alpha))
