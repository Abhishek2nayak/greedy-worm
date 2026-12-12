class_name ShopCatalog
extends RefCounted
## Everything sold for real money; a copy of store/Catalog.kt (ids must match the Play Console products).
## `art` is a name in assets/res, `looks` are Look ids granted with the product.

## Real-money sales on or off. Off: the Shop shows only its FREE tab (gift, coins for an ad, daily spin) and no ₹
## price appears anywhere. Turn on once the products exist in Play Console (Monetize → Products, same ids).
const REAL_MONEY := false

const COINS := [
	{id = "coins_1000", title = "1,000", art = "coin", price = "₹19", coins = 1000, bonus = 0, tag = ""},
	{id = "coins_2800", title = "2,800", art = "coin", price = "₹49", coins = 2800, bonus = 10, tag = ""},
	{id = "coins_6000", title = "6,000", art = "pic_coins", price = "₹99", coins = 6000, bonus = 15, tag = "POPULAR"},
	{id = "coins_13000", title = "13,000", art = "pic_coins", price = "₹199", coins = 13000, bonus = 24, tag = ""},
	{id = "coins_35000", title = "35,000", art = "pic_chest", price = "₹499", coins = 35000, bonus = 33, tag = ""},
	{id = "coins_75000", title = "75,000", art = "pic_chest", price = "₹999", coins = 75000, bonus = 43, tag = "BEST VALUE"},
]

const OFFERS := [
	{id = "starter_pack", title = "Starter Pack", art = "pic_gift", price = "₹29", coins = 2500, looks = [108], remove_ads = false},
	{id = "no_ads", title = "No Ads", art = "icon_check", price = "₹149", coins = 0, looks = [], remove_ads = true},
	{id = "legend_bundle", title = "Legend Bundle", art = "icon_crown", price = "₹249", coins = 5000, looks = [101, 105, 110], remove_ads = false},
]


static func by_id(id: String) -> Dictionary:
	for p: Dictionary in COINS + OFFERS:
		if p.id == id:
			return p
	return {}
