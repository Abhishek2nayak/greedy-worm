package com.greedyworm.snakebattle.sim

enum class Perk(val title: String, val seconds: Float, val tint: Int, val roll: Int) {
    MAGNET("Magnet", 12f, 0xFFE8463C.toInt(), 5),
    FEAST5("x5 Feast", 8f, 0xFFF2B630.toInt(), 3),
    TURBO("Turbo", 6f, 0xFF4CC3F0.toInt(), 4),
    EAGLE_EYE("Eagle Eye", 15f, 0xFF7CD14A.toInt(), 4),
    RADAR("Radar", 20f, 0xFFB277E8.toInt(), 3),
    AGILITY("Agility", 9f, 0xFFFF8A3D.toInt(), 4),
    FEAST10("x10 Feast", 6f, 0xFFE040FB.toInt(), 0);

    val feastFactor: Float
        get() = when (this) {
            FEAST5 -> 5f
            FEAST10 -> 10f
            else -> 1f
        }

    companion object {
        val ALL: Array<Perk> = values()
        private val rollTotal = ALL.sumOf { it.roll }

        fun random(rng: kotlin.random.Random): Perk {
            var pick = rng.nextInt(rollTotal)
            for (p in ALL) {
                if (pick < p.roll) return p
                pick -= p.roll
            }
            return MAGNET
        }
    }
}
