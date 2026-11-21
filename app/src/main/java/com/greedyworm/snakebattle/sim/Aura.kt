package com.greedyworm.snakebattle.sim

// A glow worn on top of any skin, bought and chosen separately from it (Skins → Glow FX). Drawn by paint/GlowFx:
// soft light blobs along the body in these colours, plus sparks lifting off it when [sparks] is set.
// NONE keeps a skin's own built-in glow, if it has one.
enum class Aura(val title: String, val palette: IntArray, val price: Int, val sparks: Boolean = true) {
    NONE("No Glow", intArrayOf(), 0, false),
    EMBER("Ember", intArrayOf(0xFFFF5A1F.toInt(), 0xFFFFB13D.toInt(), 0xFFE0281E.toInt()), 0),
    FROST("Frost", intArrayOf(0xFF7FE8FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF3D9BFF.toInt()), 1200),
    TOXIC("Toxic", intArrayOf(0xFF8CFF3D.toInt(), 0xFF3DFF8C.toInt(), 0xFFE6FF5A.toInt()), 1200),
    NEON("Neon", intArrayOf(0xFFFF3DD8.toInt(), 0xFF3DE8FF.toInt()), 1800),
    GOLD("Royal Gold", intArrayOf(0xFFFFD43B.toInt(), 0xFFFFF2B0.toInt(), 0xFFFF9D1F.toInt()), 2200),
    VOID("Galaxy", intArrayOf(0xFFB04DFF.toInt(), 0xFFFF4FD8.toInt(), 0xFF5B5BFF.toInt(), 0xFFFFFFFF.toInt()), 2500),
    RAINBOW("Rainbow", intArrayOf(
        0xFFFF4D4D.toInt(), 0xFFFF9F1F.toInt(), 0xFFFFE14D.toInt(), 0xFF5AE65A.toInt(),
        0xFF3DB8FF.toInt(), 0xFF8C5BFF.toInt()
    ), 3500);

    companion object {
        fun byName(name: String?): Aura = values().firstOrNull { it.name == name } ?: NONE
    }
}
