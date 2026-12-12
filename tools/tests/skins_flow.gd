extends SceneTree
## Drives the Skins screen headlessly: opens a skin, buys and equips it, buys a glow and a floor and saves a Studio worm.
## (Drag scrolling needs a real pointer; synthetic events do not scroll a ScrollContainer, so that was checked by hand.) Run with GREEDY_WORM_SAVE pointing at a throwaway save with plenty of coins:
##   GREEDY_WORM_SAVE=/tmp/x.cfg godot --headless --path godot-snake -s res://../tools/tests/skins_flow.gd

var _fails := 0


func _check(ok: bool, what: String) -> void:
	print(("ok   " if ok else "FAIL ") + what)
	if not ok:
		_fails += 1


func _initialize() -> void:
	root.size = Vector2i(1920, 1080)
	var scene: Control = load("res://app/skins.tscn").instantiate()
	root.add_child(scene)
	await process_frame
	await process_frame
	var game := root.get_node("Game")
	var start: int = game.coins
	# Buy an unowned skin through the detail panel.
	var target := 0
	for look: Look in Look.shop():
		if look.price > 0 and not game.owns(look):
			target = look.id
			break
	_check(target != 0, "found an unowned skin")
	scene._browse(target)
	_check(scene._detail.visible, "detail opens")
	scene._act(Look.by_id(target))
	_check(game.owns(Look.by_id(target)) and game.look_id == target, "buy equips the skin")
	_check(game.coins == start - Look.by_id(target).price, "buy spends its price")
	# Not enough coins sends you to the Free tab.
	game.coins = 1
	var other := 0
	for look: Look in Look.shop():
		if look.price > 1 and not game.owns(look):
			other = look.id
			break
	scene._browse(other)
	scene._act(Look.by_id(other))
	_check(scene._tab == scene.TAB_FREE and not scene._detail.visible, "short on coins opens Free")
	game.coins = 100000
	# Glow and floor.
	scene._pick(scene.TAB_GLOW)
	scene._glows.selected = Aura.FROST
	scene._glows._act()
	_check(game.aura == Aura.FROST, "glow equips")
	scene._pick(scene.TAB_BACKGROUNDS)
	scene._floors.selected = scene._floors._keys.find("LAVA")
	scene._floors._act()
	_check(game.floor_key == "LAVA", "floor equips")
	# Studio: change a part, save.
	scene._pick(scene.TAB_CUSTOMIZE)
	scene._studio._pick_part(target, 0)
	scene._studio._pick_hue(200)
	scene._studio._save()
	_check(game.kitbash() == [target, 32, 32, 200] and game.look_id == Look.CUSTOM_ID, "studio saves " + str(game.kitbash()))
	# Unsaved changes are dropped on leaving.
	scene._studio._pick_hue(10)
	scene._pick(scene.TAB_EXPLORE)
	_check(Look.custom.kitbash[3] == 200, "studio revert restores the saved hue")
	quit(_fails)
