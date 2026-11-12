package com.greedyworm.snakebattle.ui

import com.greedyworm.snakebattle.sim.Fin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Marks
import com.greedyworm.snakebattle.sim.Mask
import com.greedyworm.snakebattle.sim.Motif
import com.greedyworm.snakebattle.sim.Parts
import com.greedyworm.snakebattle.sim.Pattern

// The player's own worm, as chosen in the Skin Studio. A null part means "none" (or the drawn worm head for [mask]).
data class Design(
    val body: Int = 0,
    val stripes: Boolean = false,
    val mask: Mask? = null,
    val motif: Motif? = null,
    val motifColor: Int = 0xFFFFFFFF.toInt(),
    val fin: Fin? = null,
    val finColor: Int = 0xFFFFFFFF.toInt()
) {
    fun toLook(): Look {
        val colors = BODIES[body.coerceIn(0, BODIES.size - 1)]
        return Look(
            Look.CUSTOM_ID, "My Worm", colors, if (stripes) Pattern.BANDS else Pattern.FADE, 3,
            marks = Marks.NONE,
            // Head images are off until they are redrawn to match the body; the drawn worm head is used meanwhile.
            // With nothing to wear it stays a regular disc worm like everyone else's.
            parts = if (motif == null && fin == null) null else Parts(null, motif, motifColor, fin, finColor)
        )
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

        // Tints for icons and spikes.
        val TINTS: IntArray = intArrayOf(
            0xFFFFFFFF.toInt(), 0xFFFFC83D.toInt(), 0xFFFF7A1A.toInt(), 0xFFE8283C.toInt(), 0xFFFF4FA3.toInt(),
            0xFFB54BFF.toInt(), 0xFF1FA2FF.toInt(), 0xFF2EE6D6.toInt(), 0xFF22E39A.toInt(), 0xFFB6E03A.toInt(),
            0xFFD9CDB4.toInt(), 0xFF2A2A2A.toInt()
        )
    }
}
