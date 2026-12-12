class_name Treat
extends RefCounted
## Port of sim/Treat.kt. Treats are ints (the Kotlin ordinal).

enum { MEAT, FISH, CHILI, HONEY, EGG, SAMOSA, LOLLIPOP, KULFI, MYSTERY, JALEBI, MUSHROOM, MAGNET, STAR_FRUIT, MANGO, CHILI_BOMB }
const COUNT := 15
const TITLE := ["Meat", "Fish", "Chili", "Honey", "Golden Egg", "Hot Samosa", "Rainbow Lollipop", "Kulfi", "Mystery Box",
	"Golden Jalebi", "Magic Mushroom", "Magnet Candy", "Star Fruit", "Mango", "Chili Bomb"]
const BLURB := ["Meat! Big growth", "Fish! Sharper turns for 6s", "Chili! Speed burst for 4s", "Honey! Sticky magnet for 6s",
	"Golden Egg! +5 coins", "Hot Samosa! Speed burst for 5s", "Rainbow Lollipop! x5 growth for 6s",
	"Kulfi! Cool head, wider view for 10s", "Mystery Box!", "Golden Jalebi! Huge growth", "Magic Mushroom! Radar for 10s",
	"Magnet Candy! Pulls food for 8s", "Star Fruit! Shield for 4s", "Mango! +3 coins", "Chili Bomb! Food everywhere"]
const WORTH := [30.0, 12.0, 6.0, 8.0, 8.0, 8.0, 4.0, 6.0, 5.0, 60.0, 6.0, 6.0, 6.0, 10.0, 4.0]
## -1 for none.
const PERK := [-1, Perk.AGILITY, Perk.TURBO, Perk.MAGNET, -1, Perk.TURBO, Perk.FEAST5, Perk.EAGLE_EYE, -1, -1, Perk.RADAR,
	Perk.MAGNET, Perk.SHIELD, -1, -1]
const PERK_SECONDS := [0.0, 6.0, 4.0, 6.0, 0.0, 5.0, 6.0, 10.0, 0.0, 0.0, 10.0, 8.0, 4.0, 0.0, 0.0]
const COINS := [0, 0, 0, 0, 5, 0, 0, 0, 0, 0, 0, 0, 0, 3, 0]
const ROLL := [4, 4, 3, 3, 2, 1, 2, 2, 2, 2, 2, 2, 2, 3, 1]
const ROLL_TOTAL := 35
const ART := ["food_meat", "food_fish", "food_chili", "food_honey", "food_golden_egg", "food_samosa", "food_lollipop",
	"food_kulfi", "food_mystery_box", "food_jalebi", "food_mushroom", "food_magnet", "food_star_fruit", "food_mango", "food_chili_bomb"]


static func random(rng: RandomNumberGenerator) -> int:
	var pick := rng.randi() % ROLL_TOTAL
	for t in COUNT:
		if pick < ROLL[t]:
			return t
		pick -= ROLL[t]
	return MEAT
