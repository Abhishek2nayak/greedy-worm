package com.greedyworm.snakebattle.sim

// Skins drawn entirely in code (paint/VectorSkin): a themed head the same size and style as the body, an icon
// stamped along the back, and pieces sticking out of the sides. Nothing is an image, so every part keeps its
// outline crisp at any size and the head always matches the body it sits on.

enum class VHead(val title: String) {
    THIRD_EYE("Third Eye"),
    BULLET("Bullet Shades"),
    THORN("Thorn Crown"),
    DOOM("Doom Skull"),
    ROBOT("Robo"),
    ROCKET("Rocket"),
    CAT("Cat"),
    CYCLOPS("Cyclops")
}

// An icon facing right in a unit box: [stroke] is drawn as lines [lw] wide, [fill] is filled, [holes] are cut back
// out in the outline colour. [turn] rotates it, [spin] makes it turn as the worm moves, and [flip] mirrors every
// other one so a pattern like a crack doesn't repeat exactly.
enum class VMotif(
    val title: String,
    val stroke: String? = null,
    val fill: String? = null,
    val holes: String? = null,
    val lw: Float = 0f,
    val turn: Float = 0f,
    val spin: Boolean = false,
    val flip: Boolean = false
) {
    TRISHUL("Trishul",
        stroke = "M-0.85 0 L0.74 0 M0.8 -0.52 Q0.28 -0.55 0.28 0 Q0.28 0.55 0.8 0.52 M-0.42 -0.17 L-0.42 0.17",
        fill = "M0.68 -0.12 L1.04 0 L0.68 0.12 Z M0.72 -0.63 L0.99 -0.52 L0.72 -0.42 Z M0.72 0.42 L0.99 0.52 L0.72 0.63 Z " +
            "M-0.14 0 L-0.02 -0.13 L0.1 0 L-0.02 0.13 Z",
        lw = 0.13f),
    ARROW("Arrows", stroke = "M-0.6 -0.55 L-0.05 0 L-0.6 0.55 M0.02 -0.55 L0.57 0 L0.02 0.55", lw = 0.2f),
    STAR("Stars",
        fill = "M0 -0.68 L0.165 -0.227 L0.647 -0.21 L0.266 0.087 L0.4 0.55 L0 0.28 L-0.4 0.55 L-0.266 0.087 " +
            "L-0.647 -0.21 L-0.165 -0.227 Z",
        spin = true),
    BOLT("Bolts", fill = "M0.15 -0.78 L-0.36 0.08 L0.02 0.08 L-0.2 0.78 L0.44 -0.16 L0.06 -0.16 L0.28 -0.78 Z",
        turn = 1.5707964f),
    FLAME("Flames",
        fill = "M0.62 0 C0.62 -0.42 0.2 -0.55 -0.1 -0.4 C0.08 -0.3 -0.15 -0.22 -0.8 0 C-0.15 0.22 0.08 0.3 -0.1 0.4 " +
            "C0.2 0.55 0.62 0.42 0.62 0 Z"),
    SKULL("Skulls",
        fill = "M0 -0.62 C0.45 -0.62 0.62 -0.32 0.62 -0.02 C0.62 0.24 0.46 0.34 0.36 0.4 L0.36 0.62 L-0.36 0.62 " +
            "L-0.36 0.4 C-0.46 0.34 -0.62 0.24 -0.62 -0.02 C-0.62 -0.32 -0.45 -0.62 0 -0.62 Z",
        holes = "M-0.39 -0.02 a0.15 0.15 0 1 0 0.3 0 a0.15 0.15 0 1 0 -0.3 0 " +
            "M0.09 -0.02 a0.15 0.15 0 1 0 0.3 0 a0.15 0.15 0 1 0 -0.3 0 M0 0.16 L-0.08 0.3 L0.08 0.3 Z",
        turn = 1.5707964f),
    CRACK("Lava Cracks",
        stroke = "M-0.95 -0.08 L-0.55 0.18 L-0.22 -0.2 L0.12 0.12 L0.42 -0.24 L0.95 0.06 M-0.22 -0.2 L-0.1 -0.62 " +
            "M0.12 0.12 L0.3 0.6 M-0.55 0.18 L-0.62 0.55",
        lw = 0.11f, flip = true),
    DOTS("Dots",
        fill = "M-0.48 -0.3 a0.13 0.13 0 1 0 0.26 0 a0.13 0.13 0 1 0 -0.26 0 " +
            "M0.1 0.32 a0.15 0.15 0 1 0 0.3 0 a0.15 0.15 0 1 0 -0.3 0 " +
            "M0.3 -0.38 a0.1 0.1 0 1 0 0.2 0 a0.1 0.1 0 1 0 -0.2 0 " +
            "M-0.29 0.38 a0.09 0.09 0 1 0 0.18 0 a0.09 0.09 0 1 0 -0.18 0",
        flip = true)
}

enum class VEdge(val title: String, val gap: Float) {
    SPIKES("Spikes", 1.1f),
    FINS("Fins", 1.7f),
    THORNS("Hooks", 1.1f),
    RIDGE("Back Ridge", 0.95f)
}

// Sizes and gaps are in body radii. [glow] lights the head's eyes, lamps and sparks.
class Vec(
    val head: VHead? = null,
    val motif: VMotif? = null,
    val motifColor: Int = 0xFFFFFFFF.toInt(),
    val motifScale: Float = 0.9f,
    val motifGap: Float = 1.8f,
    val motifGlow: Boolean = false,
    val edge: VEdge? = null,
    val edgeColor: Int = 0xFFFFFFFF.toInt(),
    val glow: Int = 0xFFFFD43B.toInt()
)
