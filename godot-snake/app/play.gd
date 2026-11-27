extends Control
## A round: the fixed 60 Hz loop, touch steering, the world drawn layer by layer, the HUD, and the pause, revive and
## summary cards. Port of stage/ArenaSurface.kt and PlayActivity.kt.

const COUNTDOWN := 3.5
const FALL_HOLD := 0.8
const REVIVE_SECONDS := 6
const SNAKE_SLOTS := 48
const GHOST_SLOTS := 8
const BLANK := Color8(0x1C, 0x10, 0x33)
## Debug rows in the pause menu (renderer A/B, perf stats). Turn off before release.
const DEV_TOOLS := true
const BENCH_PHASE := 20.0
## The world (floor, pellets, worms) renders into an offscreen viewport at most this many pixels tall, then is scaled
## up to the screen; the HUD stays at full resolution. Budget phones can't fill 2400×1080 every frame.
const WORLD_HEIGHT := 720

var sim := WormSim.new()
var view := WormView.new()
var pad := SteerPad.new()
var overlay := Overlay.new()
var popups := Popups.new()
var pellets := PelletPainter.new()
var painter := SnakePainter.new()
var floor_painter: FloorPainter

var world := Node2D.new()
var floor_layer := Node2D.new()
var tile_layer := Node2D.new()
var rim_layer := Node2D.new()
var ember_layer := Node2D.new()
var pellet_layer := Node2D.new()
var ghost_root := Node2D.new()
var snake_root := Node2D.new()
var popup_layer := Node2D.new()
var hud_layer := CanvasLayer.new()
var hud := Control.new()
var gear: DButton
var cards := Control.new()

var ghost_slots: Array[SnakeSlot] = []
var snake_slots: Array[SnakeSlot] = []
var _looks := {}
var _frame := Overlay.Frame.new()
var _heads := {}

var mode := 0
var stock := PackedInt32Array([2, 2, 2])
var countdown := 0.0
var after_fall := 0.0
var reported := false
var paused := false
var _acc := 0.0
var _last_beep := -1
var _best := 0
var _banked := 0
var _revived := false
var _summary := {}
var _revive_left := 0.0
var _revive_card: ReviveCard
var _player := PackedFloat32Array()
var worm_layer: WormLayer
var world_vp := SubViewport.new()
var world_view := TextureRect.new()
var pellet_world := Node2D.new()
var pellet_halos := Node2D.new()
var pellet_items := Node2D.new()
var perf: PerfHud
## How far between the last two sim steps this frame is drawn (0..1).
var _alpha := 0.0
var _v2_active := false
var _bench_t := -1.0


func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	Engine.max_fps = 60
	floor_painter = FloorPainter.new(Game.floor_key)
	world_vp.disable_3d = true
	world_vp.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	world_vp.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
	add_child(world_vp)
	world_vp.add_child(world)
	world_view.texture = world_vp.get_texture()
	world_view.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	world_view.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	world_view.stretch_mode = TextureRect.STRETCH_SCALE
	world_view.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR
	world_view.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(world_view)
	tile_layer.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	tile_layer.material = floor_painter.material
	tile_layer.draw.connect(func() -> void: floor_painter.draw_tile(tile_layer, view))
	rim_layer.draw.connect(func() -> void:
		floor_painter.draw_rim(rim_layer, view)
		overlay.zone_world(rim_layer, _frame, view))
	var add := CanvasItemMaterial.new()
	add.blend_mode = CanvasItemMaterial.BLEND_MODE_ADD
	ember_layer.material = add
	ember_layer.draw.connect(func() -> void: floor_painter.draw_particles(ember_layer, view, Time.get_ticks_msec() / 1000.0))
	for layer in [floor_layer, tile_layer, rim_layer, ember_layer, pellet_layer, ghost_root, snake_root, popup_layer]:
		world.add_child(layer)
	# Resting pellets: drawn natively in world space (halos, then items), under the flights layer.
	world.add_child(pellet_world)
	world.move_child(pellet_world, pellet_layer.get_index())
	pellet_world.add_child(pellet_halos)
	pellet_world.add_child(pellet_items)
	pellets.setup_native(sim, pellet_halos.get_canvas_item(), pellet_items.get_canvas_item())
	worm_layer = WormLayer.new(sim, _look)
	worm_layer.player_skin = Game.skin_v2
	world.add_child(worm_layer)
	world.add_child(worm_layer.tags)
	world.move_child(popup_layer, -1)
	floor_layer.draw.connect(_draw_floor)
	pellet_layer.draw.connect(func() -> void: pellets.draw(pellet_layer, sim, view, _heads))
	popup_layer.draw.connect(_draw_popups)
	for i in GHOST_SLOTS:
		var s := SnakeSlot.new(painter)
		ghost_slots.append(s)
		ghost_root.add_child(s)
	for i in SNAKE_SLOTS:
		var s := SnakeSlot.new(painter)
		snake_slots.append(s)
		snake_root.add_child(s)
	add_child(hud_layer)
	hud.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.draw.connect(_draw_hud)
	hud_layer.add_child(hud)
	gear = DButton.new("btn_red", "", 19.0, 48.0, 48.0)
	gear.icon = Drawable._texture("res://assets/ui/vec/ic_carnival_gear.svg")
	gear.icon_dp = 24.0
	gear.icon_left_dp = 12.0
	gear.pressed.connect(show_pause)
	hud_layer.add_child(gear)
	perf = PerfHud.new()
	RenderingServer.viewport_set_measure_render_time(get_viewport().get_viewport_rid(), true)
	perf.visible = Game.perf_hud or Game.bench
	perf.logging = Game.bench
	hud_layer.add_child(perf)
	cards.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	cards.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud_layer.add_child(cards)
	Game.play_music("game")
	Game.set_banner(false)
	mode = Game.mode
	begin_round()


func begin_round() -> void:
	_clear_cards()
	_summary = {}
	_banked = 0
	_revived = false
	_best = Game.best_length
	var look := Game.look_id
	var custom_snout := Look.custom.snout if look == Look.CUSTOM_ID else 0.0
	sim.start(Game.display_name(), look, mode, Game.aura, Time.get_ticks_usec(), true, custom_snout)
	_looks.clear()
	_last_beep = -1
	pellets.clear()
	painter.clear_ghosts()
	painter.motion.clear()
	overlay.reset()
	pad.reset()
	if Game.power_play:
		stock = PackedInt32Array([5, 5, 5])
		for p in Perk.COUNT:
			sim.give_perk(p, Perk.SECONDS[p])
		Game.power_play = false
	else:
		stock = PackedInt32Array([2, 2, 2])
	countdown = COUNTDOWN
	after_fall = 0.0
	reported = false
	paused = false
	_acc = 0.0
	_player = sim.snake_state(0)
	popups.reset(_player[18], _player[19])
	view.resize(size.x, size.y)
	view.reset(_player[1], _player[2], _player[6], false, true)


func _look(i: int, rev: int) -> Look:
	var cached: Array = _looks.get(i, [])
	if not cached.is_empty() and cached[0] == rev:
		return cached[1]
	var raw := sim.snake_look(i)
	var look: Look
	if raw[0] >= 0:
		look = Look.by_id(raw[0])
	else:
		var opts := {"band": raw[4], "marks": raw[5]}
		look = Look.make(-1, "", [raw[1] & 0xFFFFFFFF, raw[2] & 0xFFFFFFFF], raw[3], opts)
	_looks[i] = [rev, look]
	return look


# --- Loop --------------------------------------------------------------------------------------------------------

func _process(delta: float) -> void:
	view.resize(size.x, size.y)
	_fit_world()
	pad.ui = view.ui
	var dt := minf(delta, 0.25)
	var t0 := Time.get_ticks_usec()
	if not paused:
		_acc += dt
		var n := 0
		while _acc >= Tune.STEP and n < 5:
			_tick(Tune.STEP)
			_acc -= Tune.STEP
			n += 1
		if _acc > Tune.STEP * 5:
			_acc = 0.0
	else:
		_acc = 0.0
	perf.sim_us = Time.get_ticks_usec() - t0
	_alpha = clampf(_acc / Tune.STEP, 0.0, 1.0)
	_follow(dt)
	if Game.bench:
		_bench(dt)
	if _revive_left > 0.0 and cards.get_child_count() > 0:
		_revive_left -= delta
		if _revive_card:
			_revive_card.set_left(_revive_left)
		if _revive_left <= 0.0 and not Game.ad_busy:
			show_summary()
	var r0 := Time.get_ticks_usec()
	_render()
	perf.render_us = Time.get_ticks_usec() - r0
	perf.renderer = "v2" if Game.renderer_v2 else "v1"
	perf.sample()


## Sizes the world viewport to the screen's shape, capped at WORLD_HEIGHT real pixels, and scales the world into it.
## The world keeps drawing in screen units, so nothing else changes.
func _fit_world() -> void:
	var px_h := float(DisplayServer.window_get_size().y)
	var vis := get_viewport().get_visible_rect().size
	var px_per_unit := px_h / maxf(vis.y, 1.0)
	var vp_h := minf(px_h, WORLD_HEIGHT) if WORLD_HEIGHT > 0 else px_h
	var k := vp_h / maxf(size.y * px_per_unit, 1.0) * px_per_unit
	var want := Vector2i(ceili(size.x * k), ceili(size.y * k))
	if world_vp.size != want:
		world_vp.size = want
	world.scale = Vector2(k, k)
	# World pixels per screen unit: the native renderer picks detail and LOD from real pixels.
	sim.set_pixel_scale(k)


## The camera follows the head as drawn: interpolated for renderer v2, the last sim step for the old painter.
func _follow(dt: float) -> void:
	if _player.size() == 0:
		return
	var alive := _player[0] > 0.5
	var h := Vector2(_player[1], _player[2])
	if alive:
		h = sim.interp_head(0, _alpha if Game.renderer_v2 else 1.0)
	view.update(h.x, h.y, _player[6], _eagle(), alive, dt)


## Bench mode: after the countdown the player is shielded, grown and steers in a slow circle; the old painter runs
## for BENCH_PHASE seconds, then renderer v2, each logging PERF lines; then the game quits.
func _bench(dt: float) -> void:
	if countdown > 0.0:
		return
	if _bench_t < 0.0:
		_bench_t = 0.0
		sim.give_perk(Perk.SHIELD, 999.0)
		sim.debug_resize(60.0)
		Game.renderer_v2 = false
		# Uncapped, so frame time shows the real cost instead of the vsync wait.
		DisplayServer.window_set_vsync_mode(DisplayServer.VSYNC_DISABLED)
		Engine.max_fps = 0
		print("BENCH start (v1 then v2, %d s each)" % int(BENCH_PHASE))
	var before := _bench_t
	_bench_t += dt
	# Same crowd for both renderers: about 30 bots pulled round the player every 5 s.
	if int(before / 5.0) != int(_bench_t / 5.0) or before == 0.0:
		sim.debug_gather(30, 700.0)
	if _bench_t >= BENCH_PHASE and not Game.renderer_v2:
		Game.renderer_v2 = true
	if _bench_t >= BENCH_PHASE * 2.0:
		print("BENCH done")
		Game.bench = false
		get_tree().quit()


func _tick(dt: float) -> void:
	_player = sim.snake_state(0)
	if countdown > 0.0:
		countdown -= dt
		return
	if _player[0] > 0.5:
		if Game.bench:
			sim.set_player_input(maxf(_bench_t, 0.0) * 0.35, true, false)
		else:
			sim.set_player_input(pad.angle, pad.has_angle, pad.sprinting)
	sim.step(dt, false)
	_player = sim.snake_state(0)
	_react()
	if sim.over() and not reported:
		reported = true
		Game.play(Game.Cue.MEGA, 0.8)
		_report()
	if mode == Arena.Mode.TIME_RUSH and not sim.over():
		var left := int(sim.time_left())
		if left < 10 and left != _last_beep:
			_last_beep = left
			Game.play(Game.Cue.TAP, 0.9)
			if left == 9:
				overlay.note("10 seconds left! Grab everything!")
		if _last_beep < 0 and left == 60:
			_last_beep = 60
			overlay.note("1 minute left!")
	popups.track(_player[18], _player[19], dt)
	pellets.tick(dt)
	painter.tick_ghosts(dt)
	overlay.tick(dt)
	if _player[0] < 0.5:
		after_fall += dt
		if not reported and after_fall > FALL_HOLD:
			reported = true
			_report()


func _eagle() -> bool:
	var perks := sim.snake_perks(0)
	return perks.size() > Perk.EAGLE_EYE and perks[Perk.EAGLE_EYE] > 0.0


func _react() -> void:
	var f := sim.feed()
	var labels := sim.feed_labels()
	var n := f.size() / 9
	for k in n:
		var o := k * 9
		var beat := int(f[o])
		var who := int(f[o + 1])
		var x := f[o + 3]
		var y := f[o + 4]
		match beat:
			Feed.Beat.ATE:
				if view.visible(x, y, 200.0):
					pellets.launch(x, y, who, int(f[o + 5]), int(f[o + 6]), f[o + 7])
				if who == 0 and (int(f[o + 5]) == Pantry.FOOD or int(f[o + 5]) == Pantry.DROP):
					Game.munch(0.35)
			Feed.Beat.COIN:
				Game.play(Game.Cue.COIN, 0.6)
			Feed.Beat.PERK:
				var perk := int(f[o + 8])
				if perk == Perk.FEAST10:
					Game.play(Game.Cue.MEGA, 0.85)
					overlay.note("x10 FEAST! Everything counts ten times")
				elif perk == Perk.SHIELD:
					Game.play(Game.Cue.ARRIVE, 0.7)
					overlay.note("SHIELD UP! Untouchable for %ds" % int(Perk.SECONDS[perk]))
			Feed.Beat.TREAT:
				var t := int(f[o + 6])
				Game.play(Game.Cue.COIN if Treat.COINS[t] > 0 else Game.Cue.TAP, 0.7)
				var surprise := int(f[o + 8])
				overlay.note("%s %s for %ds" % [Treat.BLURB[t], Perk.TITLE[surprise], int(Perk.SECONDS[surprise])] if surprise >= 0 else Treat.BLURB[t])
			Feed.Beat.PLAYER_KILL:
				Game.play(Game.Cue.TAKEDOWN, 0.8)
				overlay.takedown(labels[k])
				Game.haptic()
			Feed.Beat.PLAYER_FELL:
				Game.play(Game.Cue.FALL, 0.85)
				Game.haptic()
			Feed.Beat.MEGA_FLASK:
				overlay.note("x10 Feast spotted nearby! Check the map")
			Feed.Beat.RED_WARN:
				Game.play(Game.Cue.ARRIVE, 0.9)
				overlay.note("RED ZONE incoming! Stay out of the circle")
				Game.haptic()
			Feed.Beat.RED_ARMED:
				Game.play(Game.Cue.MEGA, 0.7)
				overlay.note("Red Zone armed! Bonus food inside... dare?")
			Feed.Beat.RED_BLAST:
				Game.play(Game.Cue.FALL, 0.9)
				overlay.red_blast()
				var caught := int(f[o + 7])
				if caught > 0 and _player[0] > 0.5:
					overlay.note("BOOM! 1 worm caught in the Red Zone" if caught == 1 else "BOOM! %d worms caught in the Red Zone" % caught)
				if view.visible(x, y, 1500.0):
					Game.haptic()
			Feed.Beat.BOSS_IN:
				Game.play(Game.Cue.MEGA, 0.9)
				overlay.boss(labels[k])
				Game.haptic()
			Feed.Beat.BOSS_DOWN:
				Game.play(Game.Cue.MEGA, 1.0)
				overlay.boss_down()
			Feed.Beat.ZONE_SHRINK:
				Game.play(Game.Cue.ARRIVE, 0.9)
				overlay.zone_alarm()
				Game.haptic()
			Feed.Beat.FELL:
				if view.visible(x, y, 1500.0):
					var st := sim.snake_state(who)
					if st.size() > 0:
						painter.fallen(_look(who, int(st[22])), sim.snake_body(who), int(st[8]), st[7], st[3], who)


# --- Drawing -----------------------------------------------------------------------------------------------------

func _render() -> void:
	view.frame()
	_heads.clear()
	var lead_ranking := sim.ranking()
	var lead := lead_ranking[0] if lead_ranking.size() > 0 else -1
	var boss := sim.boss_id()
	var boxes := sim.alive_boxes()
	for j in boxes.size() / 8:
		var o := j * 8
		_heads[int(boxes[o])] = Vector2(boxes[o + 1], boxes[o + 2])
	if Game.renderer_v2:
		if not _v2_active:
			_v2_active = true
			for s in snake_slots + ghost_slots:
				s.visible = false
		worm_layer.render(view, _alpha, lead, boss, get_process_delta_time())
		perf.worms = worm_layer.drawn()
		perf.native_us = sim.render_stats()[4]
	else:
		if _v2_active:
			_v2_active = false
			worm_layer.clear()
		perf.worms = _render_v1(boxes, lead, boss)
	var pt := Time.get_ticks_usec()
	pellet_world.transform = WormLayer.camera(view)
	sim.render_pellets(view.cx, view.cy, view.scale, view.screen_w, view.screen_h)
	perf.pellets_us = Time.get_ticks_usec() - pt
	_build_frame(lead_ranking, lead, boss)
	floor_painter.prepare(view)
	floor_layer.queue_redraw()
	tile_layer.queue_redraw()
	rim_layer.queue_redraw()
	if floor_painter.particles != "":
		ember_layer.queue_redraw()
	pellet_layer.queue_redraw()
	popup_layer.queue_redraw()
	hud.queue_redraw()
	_place_gear()


## The old painter (Kotlin port), kept for A/B checks until Phase 6. Returns how many worms it drew.
func _render_v1(boxes: PackedFloat32Array, lead: int, boss: int) -> int:
	# Worms on screen, bots first and the player last so it is drawn on top.
	painter.motion.begin_frame()
	var used := 0
	var order := PackedInt32Array()
	var count := boxes.size() / 8
	for j in count:
		var o := j * 8
		var i := int(boxes[o])
		if i == 0:
			continue
		var pad_w := boxes[o + 3] * 2.0 + 40.0
		if boxes[o + 5] + pad_w < view.left or boxes[o + 4] - pad_w > view.right or boxes[o + 7] + pad_w < view.top or boxes[o + 6] - pad_w > view.bottom:
			continue
		order.append(i)
	order.append(0)
	for i in order:
		if used >= snake_slots.size():
			break
		var st := sim.snake_state(i)
		if st.size() == 0 or st[0] < 0.5:
			continue
		var slot := snake_slots[used]
		var look := _look(i, int(st[22]))
		var scared := TiffinRig.is_rigged(look) and _in_danger(i, st, boxes)
		var m := painter.motion.update(i, st[10], st[18], st[5], int(st[8]), st[7], st[9], scared)
		if not painter.prepare(slot, look, sim.snake_body(i), int(st[8]), st[7], view, st[9], st[3], st[4], st[10], i, int(st[14]), m):
			continue
		used += 1
		var sr := st[7] * view.scale
		slot.head_screen = Vector2(view.sx(st[1]), view.sy(st[2]))
		slot.head_r = sr
		slot.bubble = st[11] > 0.0 or st[12] > 0.0
		if slot.bubble:
			var perks := sim.snake_perks(i)
			slot.bubble_shielded = perks[Perk.SHIELD] > 0.0
			slot.bubble_left = st[12]
		var show_name := i != 0 and (i == lead or st[5] > 2000.0 or i == boss)
		slot.name_text = sim.snake_name(i) if show_name else ""
		slot.crowned = i == lead
		slot.visible = true
		slot.modulate = Color.WHITE
		snake_root.move_child(slot, used - 1)
		slot.redraw()
	for k in range(used, snake_slots.size()):
		snake_slots[k].visible = false
	var ghosts := painter.prepare_ghosts(ghost_slots, view)
	for k in range(ghosts, ghost_slots.size()):
		ghost_slots[k].visible = false
	return used


## True when worm `i` is about to run into another worm: a point a few radii ahead of its head lies inside the
## other's box and that worm's head is close. Only rigged faces ask, to look scared.
func _in_danger(i: int, st: PackedFloat32Array, boxes: PackedFloat32Array) -> bool:
	var r := st[7]
	var ax := st[1] + cos(st[3]) * r * 3.5
	var ay := st[2] + sin(st[3]) * r * 3.5
	var near := r * 16.0
	for j in boxes.size() / 8:
		var o := j * 8
		if int(boxes[o]) == i:
			continue
		var pad_w := boxes[o + 3]
		if ax < boxes[o + 4] - pad_w or ax > boxes[o + 5] + pad_w or ay < boxes[o + 6] - pad_w or ay > boxes[o + 7] + pad_w:
			continue
		if Vector2(boxes[o + 1] - st[1], boxes[o + 2] - st[2]).length() < near + boxes[o + 3] * 16.0:
			return true
	return false


func _build_frame(ranking: PackedInt32Array, lead: int, boss: int) -> void:
	var f := _frame
	var p := _player
	f.player_alive = p[0] > 0.5
	f.hx = p[1]
	f.hy = p[2]
	f.radius = p[7]
	f.mass = p[5]
	f.coins = int(p[16])
	f.perks = sim.snake_perks(0)
	f.rank = sim.player_rank()
	f.field = ranking.size()
	f.mode = mode
	f.top.clear()
	for k in mini(5, ranking.size()):
		var i := ranking[k]
		var st := sim.snake_state(i)
		f.top.append([sim.snake_name(i), st[5], i == 0])
	f.leader = Vector2(-1, -1)
	f.leader_is_player = lead == 0
	if lead >= 0:
		var ls := sim.snake_state(lead)
		f.leader = Vector2(ls[1], ls[2])
	f.radar.clear()
	if f.perks.size() > Perk.RADAR and f.perks[Perk.RADAR] > 0.0:
		var boxes := sim.alive_boxes()
		for j in boxes.size() / 8:
			var i := int(boxes[j * 8])
			if i == 0:
				continue
			var st := sim.snake_state(i)
			f.radar.append([boxes[j * 8 + 1], boxes[j * 8 + 2], boxes[j * 8 + 3], _look(i, int(st[22])).colors[0]])
	var mega := sim.mega_flask()
	f.mega = sim.pellet_pos(mega) if mega >= 0 and sim.pellet_live(mega) else Vector2(-1, -1)
	f.boss = Vector2(-1, -1)
	if boss >= 0:
		var bs := sim.snake_state(boss)
		if bs.size() > 0 and bs[0] > 0.5:
			f.boss = Vector2(bs[1], bs[2])
	f.time_left = sim.time_left()
	f.zone = sim.zone()
	f.red = sim.red_zone()
	f.survivors = sim.survivors()
	if mode == Arena.Mode.ZONE_ROYALE:
		f.field = sim.snake_count()


func _draw_floor() -> void:
	floor_painter.draw_back(floor_layer, view)


func _draw_popups() -> void:
	popups.draw(popup_layer, _player[0] > 0.5, _player[1], _player[2], _player[7], view)


func _draw_hud() -> void:
	var t := Time.get_ticks_usec()
	overlay.draw(hud, _frame, view, pad, stock, countdown)
	perf.hud_us = Time.get_ticks_usec() - t


func _place_gear() -> void:
	var scale := size.y / 720.0
	var score_right := size.x / 2.0 + 110.0 * scale
	var board_left := size.x - 248.0 * scale
	var gs := gear.custom_minimum_size
	gear.size = gs
	gear.position = Vector2((score_right + board_left - gs.x) / 2.0, 10.0 * UI.dp())


# --- Input -------------------------------------------------------------------------------------------------------

func _gui_input(event: InputEvent) -> void:
	if paused:
		return
	if event is InputEventScreenTouch:
		if event.pressed:
			var b := overlay.button_at(event.position)
			if b >= 0:
				_use_perk(b)
				return
		pad.touch(event.index, event.position, event.pressed)
	elif event is InputEventScreenDrag:
		pad.drag(event.index, event.position)
	elif event is InputEventMouseButton and not DisplayServer.is_touchscreen_available():
		# Desktop testing: left button steers, right button sprints.
		if event.button_index == MOUSE_BUTTON_LEFT:
			if event.pressed and overlay.button_at(event.position) >= 0:
				_use_perk(overlay.button_at(event.position))
				return
			pad.touch(0, event.position, event.pressed)
		elif event.button_index == MOUSE_BUTTON_RIGHT:
			pad.touch(1, event.position, event.pressed)
	elif event is InputEventMouseMotion and not DisplayServer.is_touchscreen_available():
		pad.drag(0, event.position)


func _use_perk(i: int) -> void:
	if stock[i] <= 0 or _player[0] < 0.5 or countdown > 0.0:
		return
	stock[i] -= 1
	var perk: int = Overlay.SHELF[i]
	sim.give_perk(perk, Perk.SECONDS[perk])
	Game.play(Game.Cue.TAP, 0.6)


func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST:
		_back()
	elif what == NOTIFICATION_APPLICATION_PAUSED or what == NOTIFICATION_APPLICATION_FOCUS_OUT:
		if not paused:
			show_pause()
		Game.pause_music(true)
	elif what == NOTIFICATION_APPLICATION_RESUMED or what == NOTIFICATION_APPLICATION_FOCUS_IN:
		Game.pause_music(false)


func _back() -> void:
	match _card_kind:
		"summary": _home()
		"revive": show_summary()
		"pause": hide_pause()
		_: show_pause()


func _unhandled_key_input(event: InputEvent) -> void:
	if not (event is InputEventKey and event.pressed):
		return
	if event.keycode == KEY_ESCAPE:
		_back()
	elif OS.is_debug_build():
		match event.keycode:
			KEY_EQUAL: sim.debug_resize(1.8)
			KEY_MINUS: sim.debug_resize(1.0 / 1.8)
			KEY_F: sim.debug_skip(20.0)


# --- Round over --------------------------------------------------------------------------------------------------

func _report() -> void:
	var p := sim.snake_state(0)
	var length := int(p[5])
	var alive := p[0] > 0.5
	var s := {
		"length": length,
		"is_best": length > _best,
		"rank": sim.place_at_death() if mode == Arena.Mode.ZONE_ROYALE and not alive else sim.player_rank(),
		"field": sim.snake_count() if mode == Arena.Mode.ZONE_ROYALE else sim.ranking().size() + 1,
		"takedowns": int(p[15]),
		"coins": int(p[16]),
		"snacks": int(p[17]),
		"seconds": int(p[10]),
		"caught_by": sim.killer_name(),
		"mode": mode,
		"finished": sim.over() and alive,
		"won": sim.won(),
		"lost_to_zone": sim.lost_to_zone(),
		"lost_to_red": sim.lost_to_red(),
		"bosses": sim.boss_kills(),
	}
	_round_over(s)


func _round_over(s: Dictionary) -> void:
	_summary = s
	Game.coins += s.coins - _banked
	_banked = s.coins
	var can_revive := Game.coins >= Tune.REVIVE_COST or Game.ad_ready("revive")
	if not s.finished and not _revived and s.length > 0 and can_revive:
		_offer_revive(s)
	else:
		show_summary()


var _card_kind := ""


func _clear_cards() -> void:
	for c in cards.get_children():
		c.queue_free()
	_card_kind = ""
	_revive_left = 0.0
	_revive_card = null


func _card(width_dp: float, pad_dp: float) -> VBoxContainer:
	var scrim := UI.scrim()
	cards.add_child(scrim)
	var panel := DPanel.new("card_glass", pad_dp, width_dp)
	var col := UI.vbox()
	col.alignment = BoxContainer.ALIGNMENT_BEGIN
	panel.add_child(col)
	scrim.add_child(UI.center(panel))
	return col


func _pill(drawable: String, text: String, height_dp := 52.0, color := UI.TEXT_MAIN) -> DButton:
	var b := DButton.new(drawable, text, 19.0, height_dp)
	b.text_color = color
	b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	return b


func _offer_revive(s: Dictionary) -> void:
	_clear_cards()
	_card_kind = "revive"
	var keep: float = s.length * Tune.REVIVE_KEEP
	_revive_card = ReviveCard.new(Score.full(keep), Game.coins, REVIVE_SECONDS,
		Game.coins >= Tune.REVIVE_COST, Game.ad_ready("revive"))
	_revive_card.revive_with_coins.connect(_revive_for_coins)
	_revive_card.revive_with_ad.connect(_revive_for_ad)
	_revive_card.declined.connect(show_summary)
	cards.add_child(_revive_card)
	_revive_left = REVIVE_SECONDS


func _revive_for_coins() -> void:
	if Game.coins < Tune.REVIVE_COST:
		show_summary()
		return
	Game.coins -= Tune.REVIVE_COST
	_come_back()


func _revive_for_ad() -> void:
	_revive_left = 0.0
	if await Game.watch_ad("revive"):
		_come_back()
	else:
		show_summary()


func _come_back() -> void:
	_revived = true
	_clear_cards()
	sim.revive_player()
	pad.reset()
	after_fall = 0.0
	reported = false
	_player = sim.snake_state(0)
	view.reset(_player[1], _player[2], _player[6], false, true)
	Game.play(Game.Cue.ARRIVE, 0.6)


func show_summary() -> void:
	if _summary.is_empty():
		return
	_clear_cards()
	_card_kind = "summary"
	var s := _summary
	Game.rounds += 1
	Game.best_kills = maxi(Game.best_kills, s.takedowns)
	Game.takedowns += s.takedowns
	Game.add_xp(Game.round_xp(s.length, s.takedowns))
	if s.length > Game.best_length:
		Game.best_length = s.length
	var bonus := _bonus_for(s)
	if bonus > 0:
		Game.coins += bonus
	var daily := Game.daily_record(s)
	if daily > 0:
		Game.coins += daily
	var card := GameOverCard.new(s, bonus, daily)
	card.again.connect(_again)
	card.home.connect(_home)
	card.power.connect(_power_again)
	cards.add_child(card)
	Game.play(Game.Cue.SUMMARY, 0.8)


func _bonus_for(s: Dictionary) -> int:
	match s.mode:
		Arena.Mode.TIME_RUSH:
			if not s.finished:
				return 0
			return 150 if s.rank == 1 else 75 if s.rank <= 3 else 40 if s.rank <= 10 else 15
		Arena.Mode.ZONE_ROYALE:
			return 200 if s.won else 80 if s.rank <= 3 else 40 if s.rank <= 10 else 0
	return 0


func _again() -> void:
	await Game.round_break()
	begin_round()


func _power_again() -> void:
	if await Game.watch_ad("power"):
		Game.power_play = true
		begin_round()


func _home() -> void:
	Engine.max_fps = 0
	get_tree().change_scene_to_file("res://app/home.tscn")


func show_pause() -> void:
	if _card_kind == "summary" or _card_kind == "revive" or _card_kind == "pause":
		return
	_clear_cards()
	_card_kind = "pause"
	paused = true
	pad.let_go()
	var col := _card(380.0, 18.0)
	col.add_child(UI.label("⚙ SETTINGS", 24.0, UI.SUN, true))
	col.add_child(UI.spacer(4.0))
	col.add_child(UI.label(Score.full(_player[5]), 15.0, UI.TEXT_SOFT))
	col.add_child(_setting_row("SOUND", func() -> bool: return Game.sound_on, func(v: bool) -> void: Game.sound_on = v))
	col.add_child(_setting_row("MUSIC", func() -> bool: return Game.music_on, func(v: bool) -> void: Game.music_on = v))
	if DEV_TOOLS:
		col.add_child(_setting_row("NEW RENDERER", func() -> bool: return Game.renderer_v2, func(v: bool) -> void: Game.renderer_v2 = v))
		col.add_child(_setting_row("PERF STATS", func() -> bool: return Game.perf_hud, func(v: bool) -> void:
			Game.perf_hud = v
			perf.visible = v))
	if Game.android and Game.android.privacyRequired():
		var priv := DButton.new("", "PRIVACY OPTIONS", 15.0, 36.0)
		priv.text_color = UI.CREAM
		priv.pressed.connect(func() -> void: Game.android.privacy())
		col.add_child(priv)
	col.add_child(UI.spacer(10.0))
	var resume := _pill("btn_green", "Keep going", 48.0, UI.CREAM)
	resume.pressed.connect(hide_pause)
	col.add_child(resume)
	col.add_child(UI.spacer(6.0))
	var leave := _pill("btn_red", "Leave round", 44.0)
	leave.pressed.connect(_home)
	col.add_child(leave)


func _setting_row(title: String, getter: Callable, setter: Callable) -> Control:
	var row := DPanel.new("row_glass").padding(14, 0, 10, 0)
	row.custom_minimum_size.y = 48.0 * UI.dp()
	var wrap := VBoxContainer.new()
	wrap.add_child(UI.spacer(8.0))
	wrap.add_child(row)
	var h := UI.hbox()
	row.add_child(h)
	var l := UI.label(title, 18.0, UI.INK, true, HORIZONTAL_ALIGNMENT_LEFT)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	h.add_child(UI.spacer(0, 14))
	h.add_child(l)
	var sw := DButton.new("switch_on", "ON", 15.0, 42.0, 96.0)
	sw.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	var refresh := func() -> void:
		var on: bool = getter.call()
		sw.drawable = "switch_on" if on else "switch_off"
		sw.text = "ON" if on else "OFF"
		sw.text_offset_dp = -16.0 if on else 16.0
		sw.queue_redraw()
	refresh.call()
	sw.pressed.connect(func() -> void:
		setter.call(not getter.call())
		refresh.call())
	h.add_child(sw)
	return wrap


func hide_pause() -> void:
	_clear_cards()
	paused = false
