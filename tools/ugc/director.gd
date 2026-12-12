extends SceneTree
## Ad / UGC recorder: plays a staged round on its own and Godot's movie writer saves it frame by frame.
## Run through tools/ugc/record.sh (it sets the resolution, fps and output file). Env:
##   SCENE  = growth | hunt | coil | creatures | king   (what the round shows, see SCENES below)
##   LOOK   = skin id for the player (101 Raja Bagh, 115 Kaiju Gajraj, 110 Agni Phoenix, 122 Oni Shogun ...)
##   FLOOR  = floor key (optional, e.g. LAVA, LAGOON)
##   SECS   = length override in seconds
##   EVENTS = path of a JSON log of what happened when (kills, perks, catches), for the editor
## Uses WormSim.debug_director (player never dies and shows no shield; "lure" stops bots dodging its body).
## The player still plays by the rules on camera: every steer goes through _safe_aim, which turns away from any worm
## body ahead, so it never slides over another worm (immortality is only a safety net, it should never show).

const SCENES := {
	"growth": 26.0,     # tiny worm eats a x10 feast with a magnet and turns giant, then hunts
	"hunt": 26.0,       # mid-size worm cuts in front of worms one after another: kill streak
	"coil": 24.0,       # giant worm circles, trapped worms crash into it and burst into food
	"creatures": 26.0,  # chases the Piggy, the Slime and the Loot Crab for coins
	"king": 24.0,       # huge worm with the crown sweeping through a crowd
}

var scene := "hunt"
var secs := 24.0
var t := 0.0          # seconds since the round started moving (fixed 1/60 steps under --write-movie)
var clock := 0.0      # seconds since the recording started
var play: Node
var started := false
var events: Array = []
var _last_kills := 0
var _last_mass := 0.0
var _target := -1
var _wander := 0.0
var _fed := false
var _dt := 1.0 / 60.0


func _initialize() -> void:
	scene = OS.get_environment("SCENE") if OS.get_environment("SCENE") != "" else "hunt"
	secs = float(OS.get_environment("SECS")) if OS.get_environment("SECS") != "" else SCENES.get(scene, 24.0)
	var g = root.get_node_or_null("Game")
	# record.sh points user:// at work/ugc/.userdata, so this throwaway save never touches the real one.
	var look := int(OS.get_environment("LOOK")) if OS.get_environment("LOOK") != "" else 101
	g.set_str("owned_looks", str(look))
	g.look_id = look
	var fl := OS.get_environment("FLOOR")
	if fl != "":
		g.set_bool("owns_bg_" + fl, true)
	g.set_str("arena_background", fl if fl != "" else "CLASSIC")
	var res := OS.get_environment("RES").split("x")
	if res.size() == 2:
		DisplayServer.window_set_size(Vector2i(int(res[0]), int(res[1])))
	g.mode = 0
	change_scene_to_file("res://app/play.tscn")


func _process(d: float) -> bool:
	clock += d
	_dt = d
	if play == null:
		play = current_scene if current_scene and current_scene.get("sim") != null else null
		if play == null:
			return false
		play.world_height = 0
		if OS.get_environment("HUD") != "full":
			play.overlay.ad_clean = true
			play.gear.visible = false
			play.worm_layer.show_names = false  # name tags draw huge in portrait
		play._fit_world()
		play.countdown = 0.4
	if play.countdown > 0.0:
		return false
	var sim = play.sim
	if not started:
		started = true
		_setup(sim)
	t += d
	_log_feed(sim)
	_direct(sim)
	_check_overlap(sim)
	if t >= secs:
		print("TAKE %s: %d overlap frames" % ["CLEAN" if overlaps == 0 else "NOT CLEAN", overlaps])
		_save_events()
		return true
	return false


func _setup(sim) -> void:
	match scene:
		"growth":
			sim.debug_director(true, false)
			sim.debug_resize(0.5)
		"hunt":
			sim.debug_director(true, true)
			sim.debug_resize(7.0)
			sim.debug_gather(7, 1300.0)
		"coil":
			sim.debug_director(true, true)
			sim.debug_resize(45.0)
			sim.debug_gather(14, 1000.0)
		"creatures":
			sim.debug_director(true, false)
			sim.debug_resize(9.0)
			sim.give_perk(Perk.TURBO, 999.0)
			sim.give_perk(Perk.AGILITY, 999.0)
			for kind in [CreaturePainter.PIGGY, CreaturePainter.SLIME, CreaturePainter.CRAB]:
				sim.debug_creature(kind)
		"king":
			sim.debug_director(true, true)
			sim.debug_resize(70.0)
			sim.debug_gather(14, 1100.0)
	_mark("start", {"scene": scene})


func _direct(sim) -> void:
	var me: PackedFloat32Array = sim.snake_state(0)
	if me.size() == 0 or me[0] < 0.5:
		return
	var head := Vector2(me[1], me[2])
	var pad = play.pad
	var aim := me[3]
	var sprint := false
	var every := func(period: float) -> bool: return int((t - _dt) / period) != int(t / period)
	match scene:
		"growth":
			if t > 2.0 and not _fed:
				_fed = true
				sim.give_perk(Perk.MAGNET, 30.0)
				sim.give_perk(Perk.FEAST10, 14.0)
			if t > 2.0 and t < 14.0 and every.call(1.5):
				sim.debug_resize(1.22)
			if t > 15.0 and every.call(5.0):
				sim.debug_director(true, true)
				sim.debug_gather(5, 800.0)
			if t > 15.0:
				var hit = _hunt(sim, head, me)
				aim = hit[0]
				sprint = hit[1]
			else:
				aim = _food_aim(sim, head, aim)
		"hunt", "king":
			if scene == "king" and t < 6.0 and every.call(0.5) and sim.player_rank() > 1:
				sim.debug_resize(1.35)  # grow until the crown is ours
			if every.call(6.0):
				sim.debug_gather(7 if scene == "hunt" else 12, 1300.0 if scene == "hunt" else 1500.0)
			var hit = _hunt(sim, head, me)
			aim = hit[0]
			sprint = hit[1] or scene == "king"
		"coil":
			if every.call(3.5):
				sim.debug_gather(12, 1000.0)
			# A steady circle; the radius follows from speed and turn rate.
			aim = me[3] + 0.9
			sprint = fmod(t, 6.0) < 3.5
		"creatures":
			if every.call(4.0) and sim.creatures(0.0).size() == 0:
				sim.debug_creature([CreaturePainter.PIGGY, CreaturePainter.CRAB][int(t / 4.0) % 2])
			if every.call(4.0):
				sim.debug_resize(1.06)  # sprinting costs length; keep the worm about the same size
			var c: PackedFloat32Array = sim.creatures(0.0)
			var best := -1
			var best_d := 1.0e9
			for k in c.size() / 12:
				var p := Vector2(c[k * 12 + 1], c[k * 12 + 2])
				var dd := head.distance_to(p)
				if dd < best_d:
					best_d = dd
					best = k
			if best >= 0:
				var o := best * 12
				var p := Vector2(c[o + 1], c[o + 2]) + Vector2.from_angle(c[o + 3]) * minf(best_d * 0.35, 180.0)
				aim = (p - head).angle()
				sprint = best_d < 450.0
			else:
				aim = _food_aim(sim, head, aim)
	if OS.get_environment("NODODGE") == "":
		var safe := _safe_aim(sim, head, me, aim, sprint)
		aim = safe[0]
		sprint = sprint and safe[1]  # never sprint into trouble
	pad.angle = aim
	pad.has_angle = true
	pad.sprinting = sprint


## The steer closest to `want` whose path is clear of every other worm's body. Each candidate is played forward for
## ~1.1 s the way the worm really moves (turning toward it at its own turn rate, at its speed), because a big worm
## can't turn on the spot; wider turns either side are tried until one stays clear. Returns [angle, clear].
func _safe_aim(sim, head: Vector2, me: PackedFloat32Array, want: float, sprint: bool) -> Array:
	var my_r: float = me[7]
	var speed := 470.0 if sprint else 215.0
	var horizon := 1.1
	var reach := speed * horizon + my_r * 3.0
	var turn_rate := 5.4 / (0.7 + 0.3 * me[6])
	# Body points that could matter (other worms' heads count too), with their radius.
	var pts := PackedVector2Array()
	var rads := PackedFloat32Array()
	for i in range(1, sim.snake_count()):
		var s: PackedFloat32Array = sim.snake_state(i)
		if s.size() == 0 or s[0] < 0.5:
			continue
		if head.distance_to(Vector2(s[1], s[2])) > reach + s[8] * s[7] * 1.2 + 400.0:
			continue
		var b: PackedFloat32Array = sim.snake_body(i)
		for k in b.size() / 2:
			var p := Vector2(b[k * 2], b[k * 2 + 1])
			if head.distance_to(p) < reach + s[7] + my_r:
				pts.append(p)
				rads.append(s[7])
	if pts.is_empty():
		return [want, true]
	var best := want
	var best_room := -1.0e9
	var dt := 0.06
	for step in 17:
		var turn := 0.0 if step == 0 else 0.25 * ((step + 1) / 2) * (1.0 if step % 2 == 1 else -1.0)
		var target := want + turn
		var pos := head
		var h: float = me[3]
		var room := 1.0e9
		var tt := 0.0
		while tt < horizon and room > -50.0:
			h = rotate_toward(h, target, turn_rate * dt)
			pos += Vector2.from_angle(h) * speed * dt
			tt += dt
			# Near-term contact matters most: demand more room early, less at the far end of the plan.
			var need := my_r * (1.6 - 0.6 * tt / horizon)
			for k in pts.size():
				room = minf(room, pos.distance_to(pts[k]) - rads[k] - need)
		if room > 0.0:
			return [target, step == 0]
		if room > best_room:
			best_room = room
			best = target
	return [best, false]


## Steers to cross just in front of the nearest smaller worm's head, so it runs into the body.
func _hunt(sim, head: Vector2, me: PackedFloat32Array) -> Array:
	var best := -1
	var best_d := 1.0e9
	for i in range(1, sim.snake_count()):
		var s: PackedFloat32Array = sim.snake_state(i)
		if s.size() == 0 or s[0] < 0.5:
			continue
		var dd := head.distance_to(Vector2(s[1], s[2]))
		if i == _target and dd < 1600.0:
			dd *= 0.6  # stick with the one already chased
		if dd < best_d:
			best_d = dd
			best = i
	if best < 0:
		return [_food_aim(sim, head, me[3]), false]
	_target = best
	var s: PackedFloat32Array = sim.snake_state(best)
	var their := Vector2(s[1], s[2])
	var dist := head.distance_to(their)
	var lead := clampf(dist * 0.55, 120.0, 520.0) + me[7] * 2.0
	var cut := their + Vector2.from_angle(s[3]) * lead
	return [(cut - head).angle(), dist < 1100.0]


## Heads for the richest food nearby (worth over distance, ahead of the head counts more).
func _food_aim(sim, head: Vector2, heading: float) -> float:
	var r := 700.0
	var p: PackedFloat32Array = sim.pellets_in(head.x - r, head.y - r, head.x + r, head.y + r)
	var pull := Vector2.from_angle(heading) * 0.5
	for k in p.size() / 8:
		var v := Vector2(p[k * 8], p[k * 8 + 1]) - head
		var dd := maxf(v.length(), 40.0)
		pull += v / dd * (p[k * 8 + 4] / dd) * 60.0
	_wander += _dt
	pull += Vector2.from_angle(heading + sin(_wander * 0.7) * 0.8) * 0.3
	return pull.angle()


func _log_feed(sim) -> void:
	var me: PackedFloat32Array = sim.snake_state(0)
	if me.size() == 0:
		return
	var kills := int(me[15])
	if kills > _last_kills:
		for k in kills - _last_kills:
			_mark("kill", {"total": _last_kills + k + 1})
		_last_kills = kills
	var f: PackedFloat32Array = sim.feed()
	for k in f.size() / 9:
		var beat := int(f[k * 9])
		if beat == Feed.Beat.CREATURE_CAUGHT and int(f[k * 9 + 1]) == 0:
			_mark("creature_caught", {"kind": CreaturePainter.TITLE[int(f[k * 9 + 6])]})
		elif beat == Feed.Beat.PERK and int(f[k * 9 + 1]) == 0:
			_mark("perk", {"perk": Perk.TITLE[int(f[k * 9 + 8])]})
	# Size milestones: every doubling of mass.
	if _last_mass <= 0.0:
		_last_mass = me[5]
	elif me[5] >= _last_mass * 2.0:
		_last_mass = me[5]
		_mark("grew", {"length": int(me[8]), "mass": int(me[5])})


func _mark(kind: String, extra: Dictionary) -> void:
	var e := {"t": snappedf(clock, 0.01), "event": kind}
	e.merge(extra)
	events.append(e)
	print("EVENT %.2f %s %s" % [clock, kind, JSON.stringify(extra)])


func _save_events() -> void:
	var path := OS.get_environment("EVENTS")
	if path == "":
		return
	var f := FileAccess.open(path, FileAccess.WRITE)
	f.store_string(JSON.stringify({"scene": scene, "seconds": snappedf(clock, 0.01), "overlap_frames": overlaps, "events": events}, "  "))


## Counts frames where the player's head is inside another worm's body: a crash the rules would not allow, so a take
## with any is not usable (record.sh says so). Each new contact is also logged as an "overlap" event.
var overlaps := 0
var _touching := false
func _check_overlap(sim) -> void:
	var me: PackedFloat32Array = sim.snake_state(0)
	if me.size() == 0 or me[0] < 0.5:
		return
	var head := Vector2(me[1], me[2])
	for i in range(1, sim.snake_count()):
		var s: PackedFloat32Array = sim.snake_state(i)
		if s.size() == 0 or s[0] < 0.5 or head.distance_to(Vector2(s[1], s[2])) > s[8] * s[7] * 1.2 + 300.0:
			continue
		var b: PackedFloat32Array = sim.snake_body(i)
		for k in range(1, b.size() / 2):
			if head.distance_to(Vector2(b[k * 2], b[k * 2 + 1])) < (me[7] + s[7]) * 0.8:
				overlaps += 1
				if not _touching:
					_mark("overlap", {"worm": i})
				_touching = true
				return
	_touching = false
