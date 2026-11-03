package com.greedyworm.snakebattle.sim

enum class Treat(
    val title: String,
    val blurb: String,
    val worth: Float,
    val perk: Perk?,
    val perkSeconds: Float,
    val coins: Int,
    val roll: Int
) {
    MEAT("Meat", "Meat! Big growth", 30f, null, 0f, 0, 4),
    FISH("Fish", "Fish! Sharper turns for 6s", 12f, Perk.AGILITY, 6f, 0, 4),
    CHILI("Chili", "Chili! Speed burst for 4s", 6f, Perk.TURBO, 4f, 0, 3),
    HONEY("Honey", "Honey! Sticky magnet for 6s", 8f, Perk.MAGNET, 6f, 0, 3),
    EGG("Golden Egg", "Golden Egg! +5 coins", 8f, null, 0f, 5, 2),
    SAMOSA("Hot Samosa", "Hot Samosa! Speed burst for 5s", 8f, Perk.TURBO, 5f, 0, 1),
    LOLLIPOP("Rainbow Lollipop", "Rainbow Lollipop! x5 growth for 6s", 4f, Perk.FEAST5, 6f, 0, 2),
    KULFI("Kulfi", "Kulfi! Cool head, wider view for 10s", 6f, Perk.EAGLE_EYE, 10f, 0, 2),
    // Grants a random perk, chosen when it is eaten.
    MYSTERY("Mystery Box", "Mystery Box!", 5f, null, 0f, 0, 2),
    JALEBI("Golden Jalebi", "Golden Jalebi! Huge growth", 60f, null, 0f, 0, 2),
    MUSHROOM("Magic Mushroom", "Magic Mushroom! Radar for 10s", 6f, Perk.RADAR, 10f, 0, 2),
    MAGNET("Magnet Candy", "Magnet Candy! Pulls food for 8s", 6f, Perk.MAGNET, 8f, 0, 2),
    STAR_FRUIT("Star Fruit", "Star Fruit! Shield for 4s", 6f, Perk.SHIELD, 4f, 0, 2),
    MANGO("Mango", "Mango! +3 coins", 10f, null, 0f, 3, 3),
    // Bursts into a ring of food around whoever eats it.
    CHILI_BOMB("Chili Bomb", "Chili Bomb! Food everywhere", 4f, null, 0f, 0, 1);

    companion object {
        val ALL: Array<Treat> = values()
        private val rollTotal = ALL.sumOf { it.roll }

        fun random(rng: kotlin.random.Random): Treat {
            var pick = rng.nextInt(rollTotal)
            for (t in ALL) {
                if (pick < t.roll) return t
                pick -= t.roll
            }
            return MEAT
        }
    }
}
