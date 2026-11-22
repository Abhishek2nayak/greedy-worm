extends SceneTree
## Headless benchmark of the native sim: start a Classic round, time 600 steps.

func _initialize() -> void:
	var w := WormSim.new()
	var t0 := Time.get_ticks_usec()
	w.start("Bench", 32, 0, 0, 12345, true, 0.0)
	var t1 := Time.get_ticks_usec()
	print("start+warmup %.0f ms, snakes %d" % [(t1 - t0) / 1000.0, w.snake_count()])
	var worst := 0
	for i in 600:
		var s := Time.get_ticks_usec()
		w.set_player_input(float(i) * 0.01, true, false)
		w.step(1.0 / 60.0, false)
		worst = maxi(worst, Time.get_ticks_usec() - s)
	var t2 := Time.get_ticks_usec()
	var st := w.snake_state(0)
	print("600 steps avg %.3f ms, worst %.2f ms; alive %d rank %d player alive %d mass %.1f" % [(t2 - t1) / 600000.0, worst / 1000.0, w.survivors(), w.player_rank(), st[0], st[5]])
	quit()
