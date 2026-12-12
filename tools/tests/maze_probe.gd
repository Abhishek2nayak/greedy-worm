extends SceneTree
## Maze walls check: godot --headless --path godot-snake -s res://../tools/tests/maze_probe.gd
## Runs 3 sim minutes with and without the Hedge Maze walls and reports bot deaths, how many happened at a wall, and
## whether any live head ever sat inside a wall (must be 0), plus food/coins inside walls (must be 0).

const MINUTES := 3.0


func _initialize() -> void:
	var maze: Variant = load("res://game/maze.gd")
	var walls: PackedFloat32Array = maze.walls("MAZE")
	print("walls: %d capsules" % (walls.size() / 5))
	for with_walls in [false, true]:
		var sim := WormSim.new()
		sim.set_walls(walls if with_walls else PackedFloat32Array())
		sim.start("probe", 0, 0, 0, 777, true, 0.0)
		var alive := {}
		var deaths := 0
		var at_wall := 0
		var inside := 0
		var causes := {}
		var steps := int(MINUTES * 60.0 * 30.0)
		for n in steps:
			sim.step(1.0 / 30.0, false)
			var fd := sim.feed()
			for j in fd.size() / 9:
				if int(fd[j * 9]) == 6 and int(fd[j * 9 + 1]) != 0:
					var g := _gap(walls, Vector2(fd[j * 9 + 3], fd[j * 9 + 4]))
					var why := "body" if int(fd[j * 9 + 2]) >= 0 else ("wall" if g < 120.0 else "edge")
					causes[why] = causes.get(why, 0) + 1
			for i in range(1, sim.snake_count()):
				var st := sim.snake_state(i)
				if st.size() == 0:
					continue
				var now := st[0] > 0.5
				var gap := _gap(walls, Vector2(st[1], st[2]))
				if now and gap < -st[7] * 0.5:
					inside += 1
				if alive.get(i, false) and not now:
					deaths += 1
					if gap < st[7] * 2.5:
						at_wall += 1
				alive[i] = now
		var food_in := 0
		var pel := sim.pellets_in(0, 0, 30000, 30000)
		for j in pel.size() / 8:
			if _gap(walls, Vector2(pel[j * 8], pel[j * 8 + 1])) < 0.0:
				food_in += 1
		print("%s: bot deaths %d in %.0f min, near a wall %d, heads inside walls %d, food inside walls %d of %d" %
			["MAZE" if with_walls else "OPEN", deaths, MINUTES, at_wall, inside, food_in, pel.size() / 8])
		print("   causes (feed): ", causes)
	quit()


func _gap(walls: PackedFloat32Array, p: Vector2) -> float:
	var best := 1e9
	for i in range(0, walls.size() - 4, 5):
		var a := Vector2(walls[i], walls[i + 1])
		var b := Vector2(walls[i + 2], walls[i + 3])
		var ab := b - a
		var t := 0.0 if ab.length_squared() < 1e-6 else clampf((p - a).dot(ab) / ab.length_squared(), 0.0, 1.0)
		best = minf(best, p.distance_to(a + ab * t) - walls[i + 4])
	return best
