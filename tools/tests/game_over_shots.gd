extends SceneTree
## Saves screenshots of the game-over and revive cards, in several situations, at a few moments of their animation.
## Run: GREEDY_WORM_SAVE=/tmp/x.cfg OUT=/tmp/go godot --path godot-snake --resolution 1920x1080 -s res://../tools/tests/game_over_shots.gd
## Writes $OUT_<case>_<seconds>.png. SIZE=2376x1080 tests a wide phone.

const MOMENTS := [0.2, 1.0, 3.0]

var _play: Control
var _cases: Array[Dictionary] = []
var _case := 0
var _t := 0.0
var _moment := 0
var _wait := 0
var _game: Node
var _fake_android: GDScript


func _initialize() -> void:
	var win := OS.get_environment("SIZE").split("x")
	if win.size() == 2:
		DisplayServer.window_set_size(Vector2i(int(win[0]), int(win[1])))
	# A stand-in for the Android plugin so the Power button and the ad revive show up. It answers adReady and keeps Game's data in memory, so it is
	# plugged in just while a card is built (the test save stays untouched either way).
	_fake_android = GDScript.new()
	_fake_android.source_code = "extends RefCounted\nvar d := {}\nfunc adReady(_k): return true\n" \
		+ "func getInt(k, v): return d.get(k, v)\nfunc getBool(k, v): return d.get(k, v)\nfunc getString(k, v): return d.get(k, v)\n" \
		+ "func putInt(k, v): d[k] = v\nfunc putBool(k, v): d[k] = v\nfunc putString(k, v): d[k] = v\n" \
		+ "func has(k): return d.has(k)\nfunc getStringSet(_k): return PackedStringArray()\n"
	_fake_android.reload()
	# Autoloads aren't visible to a script that runs as the main loop, so reach Game through the tree.
	_game = root.get_node("Game")
	_play = load("res://app/play.tscn").instantiate()
	root.add_child(_play)
	# The live round would end by itself and overwrite the fake summaries; only the cards are under test.
	_play.paused = true
	_play.reported = true
	var base := {"length": 4200, "is_best": false, "rank": 7, "field": 12, "takedowns": 3, "coins": 85, "snacks": 412,
		"seconds": 134, "caught_by": "Cobra King", "mode": Arena.Mode.CLASSIC, "finished": false, "won": false,
		"lost_to_zone": false, "lost_to_red": false, "bosses": 0}
	_cases = [
		{"name": "normal", "s": base},
		{"name": "best2", "s": base.merged({"is_best": true, "rank": 2, "length": 123456, "coins": 640, "caught_by": ""}, true)},
		{"name": "zone_win", "s": base.merged({"mode": Arena.Mode.ZONE_ROYALE, "won": true, "finished": true, "rank": 1, "field": 30,
			"takedowns": 11, "length": 98000, "coins": 2200, "seconds": 400}, true), "direct": [200, 100]},
		{"name": "rush", "s": base.merged({"mode": Arena.Mode.TIME_RUSH, "finished": true, "rank": 12, "field": 20}, true)},
		{"name": "revive", "s": base, "revive": true},
	]


func _process(delta: float) -> bool:
	_wait += 1
	if _wait < 30:
		return false
	var c := _cases[_case]
	if _t == 0.0:
		_play.cards.get_children().map(func(n: Node) -> void: n.free())
		_play._summary = c.s
		_game.android = _fake_android.new()
		_game.coins = 1234
		if c.get("revive", false):
			_play._offer_revive(c.s)
		elif c.has("direct"):
			# Straight onto the card, to see every chip at once whatever today's daily state is.
			_play.cards.add_child(load("res://ui/game_over/game_over_card.gd").new(c.s, c.direct[0], c.direct[1]))
		else:
			_play.show_summary()
		_game.android = null
	_t += delta
	if _moment < MOMENTS.size() and _t >= MOMENTS[_moment]:
		root.get_texture().get_image().save_png("%s_%s_%.1f.png" % [OS.get_environment("OUT"), c.name, MOMENTS[_moment]])
		_moment += 1
	if _moment >= MOMENTS.size():
		_case += 1
		_t = 0.0
		_moment = 0
		return _case >= _cases.size()
	return false
