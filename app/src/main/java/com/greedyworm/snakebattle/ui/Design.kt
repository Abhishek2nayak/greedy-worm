package com.greedyworm.snakebattle.ui

import com.greedyworm.snakebattle.paint.Recolor
import com.greedyworm.snakebattle.sim.Face
import com.greedyworm.snakebattle.sim.Kitbash
import com.greedyworm.snakebattle.sim.Fin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Marks
import com.greedyworm.snakebattle.sim.Motif
import com.greedyworm.snakebattle.sim.Parts
import com.greedyworm.snakebattle.sim.Pattern
import com.greedyworm.snakebattle.sim.VEdge
import com.greedyworm.snakebattle.sim.VHead
import com.greedyworm.snakebattle.sim.VMotif
import com.greedyworm.snakebattle.sim.Vec

// The player's own worm, as chosen in the Skin Studio. The pattern and the spikes can be either a code-drawn part
// (key "v:NAME", sim/Vec.kt) or an image part (key "s:NAME", sim/Sticker.kt); null means none.
data class Design(
    val body: Int = 0,
    val stripes: Boolean = false,
    val head: VHead? = null,
    val pattern: String? = null,
    val motifColor: Int = 0xFFFFFFFF.toInt(),
    val spikes: String? = null,
    val finColor: Int = 0xFFFFFFFF.toInt(),
    val face: Face = Face.ROUND,
    // Painted parts (Skin Studio): the skins whose head, body and tail this worm wears, and its colour. When set,
    // these replace everything above.
    val kitbash: Kitbash? = null
) {
    val vMotif: VMotif? get() = pattern.part("v:") { VMotif.valueOf(it) }
    val sMotif: Motif? get() = pattern.part("s:") { Motif.valueOf(it) }
    val vEdge: VEdge? get() = spikes.part("v:") { VEdge.valueOf(it) }
    val sFin: Fin? get() = spikes.part("s:") { Fin.valueOf(it) }

    fun toLook(): Look {
        kitbash?.let { k ->
            val body = Look.byId(k.body)
            val colors = if (k.hue == Kitbash.ORIGINAL) body.colors else IntArray(body.colors.size) { Recolor.color(body.colors[it], k.hue) }
            return Look(Look.CUSTOM_ID, "My Worm", colors, Pattern.FADE, marks = Marks.NONE,
                snout = Look.byId(k.head).snout, kitbash = k)
        }
        val colors = BODIES[body.coerceIn(0, BODIES.size - 1)]
        val vm = vMotif
        val ve = vEdge
        val sm = sMotif
        val sf = sFin
        val vec = if (head == null && vm == null && ve == null) null else
            Vec(head, vm, motifColor, motifScale(vm), motifGap(vm), false, ve, finColor, glowFor(colors))
        val parts = if (sm == null && sf == null) null else Parts(null, sm, motifColor, sf, finColor)
        // With nothing to wear it stays a regular disc worm like everyone else's.
        return Look(Look.CUSTOM_ID, "My Worm", colors, if (stripes) Pattern.BANDS else Pattern.FADE, 3,
            marks = Marks.NONE, parts = parts, vec = vec, face = face)
    }

    companion object {
        // Body colour pairs: the head end first, the tail end second.
        val BODIES: List<IntArray> = listOf(
            intArrayOf(0xFFB54BFF.toInt(), 0xFF1FA2FF.toInt()),
            intArrayOf(0xFFB3123F.toInt(), 0xFF6E0A2A.toInt()),
            intArrayOf(0xFF22E39A.toInt(), 0xFF0F9F78.toInt()),
            intArrayOf(0xFFFFC83D.toInt(), 0xFF1E1E24.toInt()),
            intArrayOf(0xFFF4F1E6.toInt(), 0xFF1F3FA8.toInt()),
            intArrayOf(0xFFFF9933.toInt(), 0xFF138808.toInt()),
            intArrayOf(0xFFFF4FA3.toInt(), 0xFFFFD1F0.toInt()),
            intArrayOf(0xFF2EE6D6.toInt(), 0xFF2547EB.toInt()),
            intArrayOf(0xFF3A2A5C.toInt(), 0xFF17121F.toInt()),
            intArrayOf(0xFFE8283C.toInt(), 0xFFFFF4F4.toInt()),
            intArrayOf(0xFF8FB339.toInt(), 0xFF2E3B12.toInt()),
            intArrayOf(0xFFFF7A1A.toInt(), 0xFFE0281E.toInt())
        )

        // Studio colours: hue in degrees, ORIGINAL first (each part keeps its own colours).
        val HUES: IntArray = intArrayOf(Kitbash.ORIGINAL, 0, 22, 45, 80, 125, 160, 188, 212, 240, 268, 292, 325)

        // Tints for icons and spikes.
        val TINTS: IntArray = intArrayOf(
            0xFFFFFFFF.toInt(), 0xFFFFC83D.toInt(), 0xFFFF7A1A.toInt(), 0xFFE8283C.toInt(), 0xFFFF4FA3.toInt(),
            0xFFB54BFF.toInt(), 0xFF1FA2FF.toInt(), 0xFF2EE6D6.toInt(), 0xFF22E39A.toInt(), 0xFFB6E03A.toInt(),
            0xFFD9CDB4.toInt(), 0xFF2A2A2A.toInt()
        )

        // Every pattern and spike option the Studio offers, code-drawn first.
        val PATTERNS: List<String> = VMotif.values().map { "v:${it.name}" } + Motif.values().map { "s:${it.name}" }
        val SPIKES: List<String> = VEdge.values().map { "v:${it.name}" } + Fin.values().map { "s:${it.name}" }

        private fun motifGap(m: VMotif?): Float = when (m) {
            VMotif.ARROW -> 1.3f
            VMotif.TRISHUL -> 2.3f
            VMotif.DOTS -> 1.6f
            else -> 1.8f
        }

        private fun motifScale(m: VMotif?): Float = when (m) {
            VMotif.ARROW, VMotif.STAR -> 0.8f
            VMotif.CRACK -> 1.05f
            else -> 0.9f
        }

        // Eyes, lamps and sparks glow in a light version of the body's head colour.
        private fun glowFor(colors: IntArray): Int = Look.mix(colors[0], 0xFFFFFFFF.toInt(), 0.45f)

        private inline fun <T> String?.part(prefix: String, of: (String) -> T): T? {
            if (this == null || !startsWith(prefix)) return null
            return try { of(removePrefix(prefix)) } catch (e: IllegalArgumentException) { null }
        }
    }
}
