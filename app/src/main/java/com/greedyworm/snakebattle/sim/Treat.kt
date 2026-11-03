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
    EGG("Golden Egg", "Golden Egg! +5 coins", 8f, null, 0f, 5, 2);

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
