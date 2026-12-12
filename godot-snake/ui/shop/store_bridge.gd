class_name StoreBridge
extends RefCounted
## The shop's view of Google Play Billing. On Android the WormAndroid plugin owns the purchase: it grants coins, skins
## and "no ads" straight into the shared SharedPreferences, so the shop only asks for prices and ownership and then
## re-reads Game.coins. On desktop there is no store, so a tap grants the product at once, like Kotlin debug builds.

const DESKTOP_OFFERS := "offers_desktop"


static func is_test() -> bool:
	return Game.android == null


## id -> {price: String, owned: bool}. Prices are Play's localized ones once it has answered, else the catalog's.
static func listing() -> Dictionary:
	var out := {}
	for p: Dictionary in ShopCatalog.COINS + ShopCatalog.OFFERS:
		out[p.id] = {price = p.price, owned = false}
	if Game.android:
		var parsed: Variant = JSON.parse_string(Game.android.products())
		if parsed is Array:
			for row: Dictionary in parsed:
				if out.has(row.id):
					out[row.id] = {price = str(row.price), owned = bool(row.owned)}
	else:
		for id in Game.get_str(DESKTOP_OFFERS, "").split(","):
			if out.has(id):
				out[id].owned = true
	return out


## Starts a purchase. Returns true when it was settled on the spot (desktop test grant); on Android the result arrives
## later through the shared prefs, so false means "ask again after the player returns".
static func buy(id: String) -> bool:
	Analytics.event("purchase_start", {"product": id})
	if Game.android:
		Game.android.buy(id)
		return false
	_grant_test(ShopCatalog.by_id(id))
	return true


static func _grant_test(p: Dictionary) -> void:
	Game.coins += int(p.coins)
	if p.get("remove_ads", false):
		Game.set_bool("no_ads", true)
	var looks := PackedStringArray()
	for part in Game.get_str("owned_looks", "").split(","):
		if part != "":
			looks.append(part)
	for id: int in p.get("looks", []):
		if not looks.has(str(id)):
			looks.append(str(id))
	Game.set_str("owned_looks", ",".join(looks))
	if p.has("looks"):
		var owned := Game.get_str(DESKTOP_OFFERS, "")
		Game.set_str(DESKTOP_OFFERS, p.id if owned == "" else owned + "," + p.id)
