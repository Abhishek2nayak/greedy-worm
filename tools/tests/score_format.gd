extends SceneTree
func _initialize() -> void:
	var bad := 0
	var cases := [[0, "0", "0"], [99.9, "999", "999"], [100, "1,000", "1,000"], [9999.9, "99,999", "99,999"],
		[10000, "100,000", "100K"], [32000, "320,000", "320K"], [99999.9, "999,999", "999K"], [100000, "1,000,000", "1M"],
		[150000, "1,500,000", "1.5M"], [999999.9, "9,999,999", "9.9M"], [1500000, "15,000,000", "15M"], [210000000, "2,100,000,000", "2.1B"]]
	for c in cases:
		var f := Score.full(c[0])
		var s := Score.short(c[0])
		var ok: bool = f == c[1] and s == c[2]
		if not ok: bad += 1
		print(("ok   " if ok else "FAIL "), c[0], " -> ", f, " / ", s)
	print("indian(-12345)=", Score.indian(-12345))
	quit(bad)
