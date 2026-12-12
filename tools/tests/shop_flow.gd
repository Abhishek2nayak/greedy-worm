extends SceneTree
## Drives the shop's desktop purchase path and the spin's claim path against the save in GREEDY_WORM_SAVE.

func _initialize() -> void:
	var shop: Control = load("res://app/shop.tscn").instantiate()
	root.add_child(shop)
	await process_frame
	var game := root.get_node("Game")
	var before: int = game.coins
	shop._buy("coins_2800")
	assert(game.coins == before + 2800, "coin pack granted")
	shop._buy("starter_pack")
	assert(game.coins == before + 5300, "starter coins granted")
	assert(32 in game._owned(), "starter skin granted")
	assert(shop._listing["starter_pack"].owned, "starter shown as owned")
	var again: int = game.coins
	shop._buy("starter_pack")
	assert(game.coins == again, "owned offer is not bought twice")
	shop._buy("no_ads")
	assert(game.no_ads, "no ads set")
	var ads: int = game.ad_coins_watched_today
	shop._watch_ad()
	assert(game.ad_coins_watched_today == ads + 1, "ad recorded")
	print("shop flow ok, coins=", game.coins)
	quit()
