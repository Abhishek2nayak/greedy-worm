package com.greedyworm.snakebattle.sim

import kotlin.random.Random

enum class Pattern { BANDS, FADE }

// The cartoon face a round-headed worm wears (paint/WormFace.kt). Skins with their own painted or themed heads ignore it.
enum class Face(val title: String) {
    ROUND("Classic"), SLEEPY("Sleepy"), GOOGLY("Goofy"), GLASSES("Nerd"), SPARKLE("Star Eyes"), TALL("Toon"), SMIRK("Smirk")
}

enum class Marks { NONE, SCALES, DIAMONDS, STRIPES, SPOTS, SPINES, STARS }

// WORM is the game's own round-faced worm; the rest are themed heads, and VIPER, COBRA and DRAGON keep a snake's head.
enum class Crest { WORM, VIPER, COBRA, DRAGON, TIGER, DOG;

    val snakeHead: Boolean get() = this == VIPER || this == COBRA || this == DRAGON
}

class Look(
    val id: Int,
    val title: String,
    val colors: IntArray,
    val pattern: Pattern,
    val band: Int = 3,
    val marks: Marks = Marks.SCALES,
    val crest: Crest = Crest.WORM,
    val accent: Int = mix(colors[0], 0xFF000000.toInt(), 0.55f),
    val price: Int = 0,
    // How much further forward than a standard head this skin's head reaches, in body radii.
    val snout: Float = 0f,
    // Image parts worn over the body. A skin with parts is drawn as one smooth tube rather than a stack of discs.
    val parts: Parts? = null,
    // Code-drawn head, icons and side pieces (sim/Vec.kt). Also drawn as one smooth tube.
    val vec: Vec? = null,
    // Null picks one from the worm's id, so every bot gets its own character.
    val face: Face? = null,
    // A Skin Studio worm built from painted parts of other skins (paint/SkinSprites).
    val kitbash: Kitbash? = null
) {
    fun faceFor(seed: Int): Face = face ?: Face.values()[Math.floorMod(seed * 7 + id * 3, Face.values().size)]

    // Drawn as one smooth tube rather than a stack of discs, so parts worn on it sit on a clean surface.
    val tube: Boolean get() = parts != null || vec != null

    val rarity: Rarity
        get() = when {
            price <= 600 -> Rarity.COMMON
            price <= 1200 -> Rarity.RARE
            price <= 2000 -> Rarity.EPIC
            else -> Rarity.LEGENDARY
        }

    fun colorAt(i: Int, count: Int): Int = when (pattern) {
        Pattern.BANDS -> colors[(i / band) % colors.size]
        Pattern.FADE -> {
            val t = if (count <= 1) 0f else (i * FADE_STEPS / (count - 1)).toFloat() / FADE_STEPS
            val pos = t * (colors.size - 1)
            val k = pos.toInt().coerceAtMost(colors.size - 2)
            mix(colors[k], colors[k + 1], pos - k)
        }
    }

    companion object {
        private const val FADE_STEPS = 8

        val ALL: List<Look> = listOf(
            Look(0, "Sunny Stripe", intArrayOf(0xFFFFC83D.toInt(), 0xFFFF8A1F.toInt()), Pattern.BANDS, 3, face = Face.ROUND),
            Look(1, "Ocean Glow", intArrayOf(0xFF2EE6D6.toInt(), 0xFF1FA2FF.toInt(), 0xFF2547EB.toInt()), Pattern.FADE, face = Face.SPARKLE),
            Look(2, "Berry Blast", intArrayOf(0xFFB54BFF.toInt(), 0xFFFF4FA3.toInt(), 0xFFFFD1F0.toInt()), Pattern.BANDS, 2, face = Face.GOOGLY),
            Look(3, "Jungle Python", intArrayOf(0xFF8FB339.toInt(), 0xFF5E7D1E.toInt()), Pattern.FADE,
                marks = Marks.DIAMONDS, accent = 0xFF2E3B12.toInt(), price = 400, face = Face.SLEEPY),
            Look(4, "Coral Snake", intArrayOf(0xFFE53935.toInt(), 0xFF1A1A1A.toInt(), 0xFFFFD54F.toInt(), 0xFF1A1A1A.toInt()),
                Pattern.BANDS, 2, marks = Marks.NONE, accent = 0xFF1A1A1A.toInt(), price = 600, face = Face.SMIRK),
            Look(5, "Royal Tiger", intArrayOf(0xFFFF9A2E.toInt(), 0xFFFF7A12.toInt()), Pattern.FADE,
                marks = Marks.STRIPES, crest = Crest.TIGER, accent = 0xFF1A1208.toInt(), price = 900),
            Look(6, "Good Boy", intArrayOf(0xFFE8C48A.toInt(), 0xFFF6E7C8.toInt()), Pattern.FADE,
                marks = Marks.SPOTS, crest = Crest.DOG, accent = 0xFF6B3E1E.toInt(), price = 900),
            Look(7, "Snow Leopard", intArrayOf(0xFFEEF1F4.toInt(), 0xFFC4CBD3.toInt()), Pattern.FADE,
                marks = Marks.SPOTS, crest = Crest.TIGER, accent = 0xFF4A4F57.toInt(), price = 1200),
            Look(8, "Midnight Cobra", intArrayOf(0xFF3A2A5C.toInt(), 0xFF17121F.toInt()), Pattern.FADE,
                marks = Marks.SCALES, crest = Crest.COBRA, accent = 0xFFC08CFF.toInt(), price = 1500),
            // Painted skins (paint/SkinSprites.kt): these colours are only seen on a worm too small on screen for its images.
            Look(9, "Galaxy Naag", intArrayOf(0xFF4A1A8C.toInt(), 0xFF2A0F5C.toInt(), 0xFFB04DFF.toInt()), Pattern.FADE,
                marks = Marks.STARS, accent = 0xFFFFFFFF.toInt(), price = 4000),
            Look(10, "Fire Dragon", intArrayOf(0xFFE0281E.toInt(), 0xFFFF7A1A.toInt()), Pattern.FADE,
                marks = Marks.SPINES, crest = Crest.DRAGON, accent = 0xFFFFD43B.toInt(), price = 2500, snout = 1.2f),
            Look(11, "Frost Dragon", intArrayOf(0xFF4DD0E1.toInt(), 0xFF1E5BD8.toInt()), Pattern.FADE,
                marks = Marks.SPINES, crest = Crest.DRAGON, accent = 0xFFE0F7FF.toInt(), price = 2500),
            // Striped worms: bold bands that blend softly at their edges along the glossy tube.
            Look(12, "Candy Cane", intArrayOf(0xFFE8283C.toInt(), 0xFFFFF4F4.toInt()), Pattern.BANDS, 2,
                marks = Marks.NONE, price = 300, face = Face.TALL),
            Look(13, "Tiranga", intArrayOf(0xFFFF9933.toInt(), 0xFFF7F7F2.toInt(), 0xFF138808.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, price = 500, face = Face.SPARKLE),
            Look(14, "Bumblebee", intArrayOf(0xFFFFC61A.toInt(), 0xFF2A2A2A.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, price = 400, face = Face.GLASSES),
            Look(15, "Ocean Wave", intArrayOf(0xFFFF8A1F.toInt(), 0xFFF4F8FA.toInt(), 0xFF22C6E8.toInt()), Pattern.BANDS, 2,
                marks = Marks.NONE, price = 500, face = Face.GOOGLY),
            Look(16, "Zebra", intArrayOf(0xFFF2F2F2.toInt(), 0xFF222222.toInt()), Pattern.BANDS, 2,
                marks = Marks.NONE, price = 600, face = Face.SLEEPY),
            Look(17, "Watermelon", intArrayOf(
                0xFFE8344A.toInt(), 0xFFE8344A.toInt(), 0xFFE8344A.toInt(), 0xFFE8344A.toInt(),
                0xFF1E7B34.toInt(), 0xFF8BD45A.toInt()
            ), Pattern.BANDS, 2, marks = Marks.SPOTS, accent = 0xFF1A1A1A.toInt(), price = 700, face = Face.ROUND),
            Look(18, "Rainbow", intArrayOf(
                0xFFE53935.toInt(), 0xFFFF8F1F.toInt(), 0xFFFFD43B.toInt(), 0xFF4CC94C.toInt(),
                0xFF2EA8FF.toInt(), 0xFF5B5BE8.toInt(), 0xFFB04DE8.toInt()
            ), Pattern.BANDS, 3, marks = Marks.NONE, price = 1000, face = Face.SPARKLE),
            // Code-drawn skins from the Skin Lab: a head in the body's own style, icons along the back, side pieces.
            Look(19, "Doomsday", intArrayOf(0xFF2E1414.toInt(), 0xFF120808.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFF2A1A.toInt(), price = 5000,
                vec = Vec(VHead.DOOM, VMotif.CRACK, 0xFFFF5A1F.toInt(), 1.05f, 1.9f, true,
                    VEdge.RIDGE, 0xFFFF7B2E.toInt(), 0xFFFF2A1A.toInt())),
            Look(20, "Arrow Rush", intArrayOf(0xFF22E39A.toInt(), 0xFF0A6F6A.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFF3DFFB0.toInt(), price = 3500,
                vec = Vec(VHead.BULLET, VMotif.ARROW, 0xFFF4FFF9.toInt(), 0.8f, 1.25f, false,
                    VEdge.FINS, 0xFFB8FFE0.toInt(), 0xFF3DFFB0.toInt())),
            // Sticker skins: drawn body plus image parts from art/skins/. Kept out of the shop (see SHOP).
            Look(21, "Jugaad Auto", intArrayOf(0xFFFFC83D.toInt(), 0xFF1E1E24.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, accent = 0xFFFFB21F.toInt(), price = 3500,
                parts = Parts(Mask.AUTO, Motif.MARIGOLD, 0xFFFF7A1A.toInt(), Fin.NIMBU, 0xFFB6E03A.toInt())),
            Look(22, "Six Hitter", intArrayOf(0xFFF4F1E6.toInt(), 0xFF1F3FA8.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, accent = 0xFF4FA3FF.toInt(), price = 3000,
                parts = Parts(Mask.CRICKET, Motif.BALL, 0xFFE8283C.toInt(), Fin.BAT, 0xFFE0B878.toInt())),
            Look(23, "Trishul Tandav", intArrayOf(0xFF2D40A0.toInt(), 0xFF121A4D.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFC83D.toInt(), price = 4000,
                vec = Vec(VHead.THIRD_EYE, VMotif.TRISHUL, 0xFFFFC83D.toInt(), 0.95f, 2.3f, false,
                    null, 0xFFFFC83D.toInt(), 0xFFFF9D2E.toInt())),
            Look(24, "Kaanta King", intArrayOf(0xFF4A8C2F.toInt(), 0xFF2C5C1C.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, accent = 0xFF9CFF4A.toInt(), price = 3000,
                vec = Vec(VHead.THORN, VMotif.DOTS, 0xFF1B3510.toInt(), 0.9f, 1.6f, false,
                    VEdge.SPIKES, 0xFFEFE6C4.toInt(), 0xFF9CFF4A.toInt())),
            Look(25, "Bijli Bolt", intArrayOf(0xFF1E7BFF.toInt(), 0xFF0B3FB0.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFF3DE0FF.toInt(), price = 3500),
            Look(26, "Diwali Patakha", intArrayOf(0xFFE8283C.toInt(), 0xFFFFB21F.toInt()), Pattern.BANDS, 3,
                marks = Marks.NONE, accent = 0xFFFFCF3D.toInt(), price = 3000,
                vec = Vec(VHead.ROCKET, VMotif.STAR, 0xFFFFF6C9.toInt(), 0.8f, 1.8f, true,
                    null, 0xFFFFF6C9.toInt(), 0xFFFFCF3D.toInt())),
            Look(27, "Meow Meow", intArrayOf(0xFFFF7AC8.toInt(), 0xFF7A5CFF.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFE0F2.toInt(), price = 2200,
                vec = Vec(VHead.CAT, VMotif.STAR, 0xFFFFF4FA.toInt(), 0.7f, 1.9f, false,
                    null, 0xFFFFFFFF.toInt(), 0xFFFF9EC7.toInt())),
            Look(28, "Alien Bhai", intArrayOf(0xFF3DD68C.toInt(), 0xFF14532D.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFB8FF3D.toInt(), price = 2500,
                vec = Vec(VHead.CYCLOPS, VMotif.DOTS, 0xFFC8FFD8.toInt(), 0.9f, 1.6f, false,
                    null, 0xFF7CF0B0.toInt(), 0xFFB8FF3D.toInt())),
            Look(29, "Baby Boy", intArrayOf(0xFF7CC0F2.toInt(), 0xFF5AA6E6.toInt()), Pattern.FADE,
                marks = Marks.SPOTS, accent = 0xFFFFFFFF.toInt(), price = 0),
            Look(30, "Surya Dev", intArrayOf(0xFFFFA21F.toInt(), 0xFFFF6A12.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFE680.toInt(), price = 4500),
            // Matching painted triplets imported from app/reference/outputs. Keep IDs stable for saved selections.
            Look(31, "Cherry Racer", intArrayOf(0xFFD90B30.toInt(), 0xFFFFE8BC.toInt()), Pattern.BANDS,
                marks = Marks.NONE, accent = 0xFFFF3F60.toInt(), price = 2500, snout = 0.9f),
            Look(32, "Doodle Blue", intArrayOf(0xFF27BCEE.toInt(), 0xFF75DCFF.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFFFFF.toInt(), price = 0, snout = 0.73f),
            Look(33, "Doodle Orange", intArrayOf(0xFFFF5815.toInt(), 0xFFFF8B28.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFF0C8.toInt(), price = 0, snout = 0.4f),
            Look(34, "Geometric", intArrayOf(0xFF15DDE8.toInt(), 0xFF6230D9.toInt(), 0xFFFF729D.toInt()), Pattern.BANDS,
                marks = Marks.DIAMONDS, accent = 0xFF33EFFF.toInt(), price = 3500, snout = 0.9f),
            Look(35, "Orange Crab", intArrayOf(0xFFFF831F.toInt(), 0xFFFFB64C.toInt()), Pattern.FADE,
                marks = Marks.SCALES, accent = 0xFFFFDA73.toInt(), price = 2500, snout = 0.53f),
            Look(36, "Pink Python", intArrayOf(0xFFE9368B.toInt(), 0xFFFFB5D2.toInt()), Pattern.FADE,
                marks = Marks.SPOTS, accent = 0xFFFFD4E5.toInt(), price = 3000, snout = 0.9f),
            Look(37, "Retro LCD", intArrayOf(0xFF393510.toInt(), 0xFF68601C.toInt()), Pattern.BANDS,
                marks = Marks.NONE, accent = 0xFFCEC146.toInt(), price = 2200, snout = 0.32f),
            Look(38, "Sharkbite", intArrayOf(0xFF214A78.toInt(), 0xFF85C5E8.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFD9F3FF.toInt(), price = 3500, snout = 0.9f),
            Look(39, "Soldier Armor", intArrayOf(0xFF5B623B.toInt(), 0xFFA6A06A.toInt()), Pattern.FADE,
                marks = Marks.SCALES, accent = 0xFFFFBB39.toInt(), price = 3000, snout = 0.53f),
            // Premium painted sets from art/PROMPTS_skin_screen.md, fitted by tools/prep_reference_skins.py.
            Look(40, "Magma Titan", intArrayOf(0xFF3A2620.toInt(), 0xFFFF7A1A.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFB13D.toInt(), price = 4000, snout = 0.9f),
            Look(41, "Frost Wyrm", intArrayOf(0xFF7FD8FF.toInt(), 0xFFE6F8FF.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFFFFF.toInt(), price = 4000, snout = 0.9f),
            Look(42, "Piranha Commander", intArrayOf(0xFF4A5560.toInt(), 0xFFD8262E.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFFFFC23D.toInt(), price = 4000, snout = 1.16f),
            Look(43, "Astro Mech", intArrayOf(0xFFE8ECF2.toInt(), 0xFF3DE8FF.toInt()), Pattern.FADE,
                marks = Marks.NONE, accent = 0xFF3DE8FF.toInt(), price = 4000, snout = 1.41f),
            Look(44, "Jungle Python", intArrayOf(0xFF6B7D3A.toInt(), 0xFFD4B86A.toInt()), Pattern.FADE,
                marks = Marks.DIAMONDS, accent = 0xFFF0E8C8.toInt(), price = 2500, snout = 0.61f),
            // Its head is exactly one body width across and reaches no further forward than a plain head, so snout is 0.
            Look(45, "Sapphire Scale", intArrayOf(0xFF1B3FC8.toInt(), 0xFF2E86F0.toInt()), Pattern.FADE,
                marks = Marks.SCALES, accent = 0xFF8FD2FF.toInt(), price = 3000)
        )

        // The player's own skin from the Skin Studio. It isn't in ALL, so bots never wear it and the shop never sells it.
        const val CUSTOM_ID = 100

        // Painted skins every player owns from the start (price 0); a new player wears the first.
        const val STARTER_ID = 32
        var custom: Look = Look(CUSTOM_ID, "My Worm", intArrayOf(0xFFB54BFF.toInt(), 0xFF1FA2FF.toInt()), Pattern.FADE,
            marks = Marks.NONE, parts = Parts())

        private val WILD = intArrayOf(
            0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFD43B.toInt(), 0xFF8CE99A.toInt(),
            0xFF38D9A9.toInt(), 0xFF4DABF7.toInt(), 0xFF748FFC.toInt(), 0xFFDA77F2.toInt(),
            0xFFF783AC.toInt(), 0xFFE9ECEF.toInt(), 0xFF495057.toInt(), 0xFF20C997.toInt()
        )

        private val WILD_MARKS = arrayOf(Marks.SCALES, Marks.SCALES, Marks.DIAMONDS, Marks.STRIPES, Marks.SPOTS, Marks.NONE)

        fun byId(id: Int): Look = if (id == CUSTOM_ID) custom else ALL.getOrElse(id) { ALL[0] }

        // The skins that ship for now, in the order the shop shows them. Every other look stays in ALL so saved
        // selections, the Skin Studio's parts and the old art keep working, but it is out of the shop and off the bots
        // until its head, body and tail are redrawn to match: a head that reads as a helmet on the body, or a long
        // needle tail on a fat worm, looks broken in play.
        //  * free:  Doodle Blue (the starter), Doodle Orange
        //  * paid:  Cherry Racer, Pink Python, Jungle Python, Sapphire Scale, Magma Titan, Astro Mech
        val READY: IntArray = intArrayOf(32, 33, 31, 36, 44, 45, 40, 43)

        // Skins on sale in the shop and worn by bots.
        val SHOP: List<Look> = READY.map { id -> ALL.first { it.id == id } }

        fun wild(rng: Random): Look {
            if (rng.nextFloat() < 0.35f) return SHOP[rng.nextInt(SHOP.size)]
            val a = WILD[rng.nextInt(WILD.size)]
            var b = WILD[rng.nextInt(WILD.size)]
            if (b == a) b = WILD[(WILD.indexOf(a) + 3) % WILD.size]
            val marks = WILD_MARKS[rng.nextInt(WILD_MARKS.size)]
            return if (rng.nextBoolean()) {
                Look(-1, "", intArrayOf(a, b), Pattern.BANDS, 2 + rng.nextInt(3), marks)
            } else {
                Look(-1, "", intArrayOf(a, b), Pattern.FADE, marks = marks)
            }
        }

        fun mix(a: Int, b: Int, t: Float): Int {
            fun ch(c: Int, s: Int) = (c shr s) and 0xFF
            val r = (ch(a, 16) + (ch(b, 16) - ch(a, 16)) * t).toInt()
            val g = (ch(a, 8) + (ch(b, 8) - ch(a, 8)) * t).toInt()
            val bl = (ch(a, 0) + (ch(b, 0) - ch(a, 0)) * t).toInt()
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
        }
    }
}

// A Studio worm made of painted parts: the head, body and tail of the skins with these ids, repainted so their main
// colour is [hue] degrees, or in their own colours when [hue] is ORIGINAL.
data class Kitbash(val head: Int, val body: Int, val tail: Int, val hue: Int = ORIGINAL) {
    companion object { const val ORIGINAL = -1 }
}

// How special a skin is, shown as a coloured tag in the shop. Read from its price so the two never disagree.
enum class Rarity(val color: Int) {
    COMMON(0xFF8A90A8.toInt()),
    RARE(0xFF2E9BFF.toInt()),
    EPIC(0xFFB54BFF.toInt()),
    LEGENDARY(0xFFFFB21F.toInt())
}
