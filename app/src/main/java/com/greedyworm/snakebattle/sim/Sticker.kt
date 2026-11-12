package com.greedyworm.snakebattle.sim

// Image parts a skin can wear over its drawn body. Each part's art lives in art/skins/<folder>/ and is drawn by
// paint/StickerArt. Sizes and gaps are in body radii, so a part keeps its proportions however big the worm grows.

// A head image facing right, its flat neck on the left edge. [neckFit] is the neck's height as a share of the body's
// width: below 1 the neck tucks inside the body instead of bulging past its outline.
enum class Mask(val title: String, val folder: String, val neckFit: Float) {
    DOOM("Doom Skull", "doomsday", 0.9f),
    BULLET("Bullet Shades", "arrow_rush", 0.95f),
    AUTO("Auto Rickshaw", "jugaad_auto", 0.9f),
    CRICKET("Cricket Helmet", "six_hitter", 0.9f)
}

// A white icon stamped along the body every [gap] radii, tinted to the skin's colour.
enum class Motif(val title: String, val gap: Float, val size: Float) {
    CRACK("Lava Crack", 2.1f, 1.15f),
    CHEVRON("Chevrons", 1.7f, 0.85f),
    MARIGOLD("Marigold", 2.1f, 0.95f),
    BALL("Cricket Ball", 2.3f, 0.85f)
}

// A white piece that sticks out of the body: a pair on the sides every [gap] radii, or one along the spine when
// [onTop]. [sweep] tilts side pieces back toward the tail; [curl] says which way the art bends (1 up, -1 down,
// 0 symmetric) so the pair is mirrored to bend backward on both sides.
enum class Fin(val title: String, val gap: Float, val length: Float, val sweep: Float, val curl: Int, val onTop: Boolean) {
    RIDGE("Bone Ridge", 1.4f, 0.95f, 0f, 0, true),
    BLADE("Speed Fins", 2.6f, 1.3f, 0.5f, 1, false),
    NIMBU("Nimbu-Mirchi", 3.2f, 1.6f, 0.7f, -1, false),
    BAT("Cricket Bats", 3.4f, 1.5f, 0.75f, 0, false)
}

class Parts(
    val mask: Mask? = null,
    val motif: Motif? = null,
    val motifColor: Int = 0xFFFFFFFF.toInt(),
    val fin: Fin? = null,
    val finColor: Int = 0xFFFFFFFF.toInt()
)
