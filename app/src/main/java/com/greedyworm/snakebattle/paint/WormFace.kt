package com.greedyworm.snakebattle.paint

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.greedyworm.snakebattle.sim.Face
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Mathx
import kotlin.math.cos
import kotlin.math.sin

// Cartoon faces for round-headed worms: bold ink outlines, white eyes with black pupils, brows and a mouth that
// change with what the worm is doing. Drawn in the head's frame: +x is forward (the mouth end), y across.
// "Up" on the face is backwards (-x), so brows sit behind the eyes and lids close from the back.
class WormFace {

    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = INK
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val oval = RectF()

    // sprint is 0..1 (the worm's sprint glow), gaze the aim relative to the heading.
    fun draw(c: Canvas, face: Face, base: Int, r: Float, gaze: Float, time: Float, seed: Int, sprint: Float) {
        val line = r * 0.075f
        ink.strokeWidth = line
        val cycle = (time * 0.4f + (seed % 23) * 0.173f) % 1f
        val chomp = if (cycle < 0.12f) sin(cycle / 0.12f * Mathx.PI) else 0f
        val angry = sprint > 0.25f
        val blink = !angry && ((time * 0.23f + (seed % 13) * 0.29f + 0.5f) % 1f) < 0.035f
        val gx = cos(gaze) * r * 0.1f
        val gy = sin(gaze) * r * 0.1f

        mouth(c, face, r, if (angry) -1f else chomp)
        for (side in SIDES) {
            val big = if (face == Face.GOOGLY && side > 0) 1.25f else if (face == Face.GOOGLY) 0.8f else 1f
            val ex = r * 0.18f
            val ey = r * 0.4f * side
            val er = r * 0.3f * big
            when {
                blink -> closed(c, ex, ey, er)
                face == Face.TALL -> pill(c, ex, ey, er, gx, gy)
                else -> eye(c, face, ex, ey, er, gx, gy, time, seed)
            }
            if (face == Face.SLEEPY && !blink) lid(c, base, ex, ey, er, if (angry) 0.42f else 0.55f)
            if (face == Face.GLASSES) {
                ink.strokeWidth = line * 1.15f
                c.drawCircle(ex, ey, er * 1.22f, ink)
                ink.strokeWidth = line
            }
            brow(c, face, ex, ey, er, side, angry)
        }
        if (face == Face.GLASSES) c.drawLine(r * 0.18f, -r * 0.4f + r * 0.36f, r * 0.18f, r * 0.4f - r * 0.36f, ink)
    }

    private fun eye(c: Canvas, face: Face, ex: Float, ey: Float, er: Float, gx: Float, gy: Float, time: Float, seed: Int) {
        fill.color = 0xFFFFFFFF.toInt()
        c.drawCircle(ex, ey, er, fill)
        c.drawCircle(ex, ey, er, ink)
        val pr = er * if (face == Face.SPARKLE) 0.62f else 0.5f
        val px = ex + gx
        val py = ey + gy
        fill.color = INK
        c.drawCircle(px, py, pr, fill)
        fill.color = 0xFFFFFFFF.toInt()
        if (face == Face.SPARKLE) {
            // A four-point star glint that twinkles.
            val s = pr * (0.55f + 0.15f * sin(time * 6f + seed))
            star(c, px - pr * 0.15f, py - pr * 0.15f, s)
        } else {
            c.drawCircle(px - pr * 0.35f, py - pr * 0.35f, pr * 0.3f, fill)
        }
    }

    private fun pill(c: Canvas, ex: Float, ey: Float, er: Float, gx: Float, gy: Float) {
        // Tall cartoon eyes: long along the head, narrow across.
        oval.set(ex - er * 1.25f, ey - er * 0.78f, ex + er * 1.0f, ey + er * 0.78f)
        fill.color = 0xFFFFFFFF.toInt()
        c.drawOval(oval, fill)
        c.drawOval(oval, ink)
        fill.color = INK
        oval.set(ex + gx - er * 0.55f, ey + gy - er * 0.38f, ex + gx + er * 0.45f, ey + gy + er * 0.38f)
        c.drawOval(oval, fill)
        fill.color = 0xFFFFFFFF.toInt()
        c.drawCircle(ex + gx - er * 0.25f, ey + gy - er * 0.15f, er * 0.13f, fill)
    }

    private fun closed(c: Canvas, ex: Float, ey: Float, er: Float) {
        // A happy closed eye: an arc bowing toward the back of the head.
        oval.set(ex - er * 0.7f, ey - er, ex + er * 0.7f, ey + er)
        c.drawArc(oval, 120f, 120f, false, ink)
    }

    private fun lid(c: Canvas, base: Int, ex: Float, ey: Float, er: Float, cover: Float) {
        // Covers the back part of the eye in skin colour, with a heavy lid line.
        val edge = ex - er + er * 2f * cover
        c.save()
        c.clipRect(ex - er * 1.2f, ey - er * 1.2f, edge, ey + er * 1.2f)
        fill.color = base
        c.drawCircle(ex, ey, er + ink.strokeWidth * 0.5f, fill)
        c.restore()
        val half = kotlin.math.sqrt(maxOf(0f, er * er - (edge - ex) * (edge - ex)))
        c.drawLine(edge, ey - half, edge, ey + half, ink)
        c.drawCircle(ex, ey, er, ink)
    }

    private fun brow(c: Canvas, face: Face, ex: Float, ey: Float, er: Float, side: Float, angry: Boolean) {
        val bx = ex - er * 1.45f
        // Outer end first (away from the middle), inner end near the centre line.
        val outY = ey + side * er * 0.7f
        val inY = ey - side * er * 0.55f
        when {
            angry -> c.drawLine(bx - er * 0.25f, outY, bx + er * 0.45f, inY, ink)
            face == Face.SLEEPY -> c.drawLine(bx + er * 0.1f, outY, bx + er * 0.1f, inY, ink)
            face == Face.GOOGLY && side > 0 -> {
                // One brow raised high: the curious look.
                oval.set(bx - er * 0.9f, ey - er * 0.8f, bx + er * 0.1f, ey + er * 0.8f)
                c.drawArc(oval, 140f, 80f, false, ink)
            }
            face == Face.GLASSES -> Unit
            else -> {
                oval.set(bx - er * 0.35f, ey - er * 0.7f, bx + er * 0.35f, ey + er * 0.7f)
                c.drawArc(oval, 130f, 100f, false, ink)
            }
        }
    }

    // open: -1 gritted sprint grin, 0 the face's resting mouth, up to 1 a chomp.
    private fun mouth(c: Canvas, face: Face, r: Float, open: Float) {
        val mx = r * 0.72f
        if (open < 0f) {
            // Gritted teeth: a white bar with ink outline and tooth lines.
            oval.set(mx - r * 0.12f, -r * 0.3f, mx + r * 0.08f, r * 0.3f)
            fill.color = 0xFFFFFFFF.toInt()
            c.drawRoundRect(oval, r * 0.08f, r * 0.08f, fill)
            c.drawRoundRect(oval, r * 0.08f, r * 0.08f, ink)
            c.drawLine(mx - r * 0.02f, -r * 0.28f, mx - r * 0.02f, r * 0.28f, ink)
            for (k in -1..1) c.drawLine(mx - r * 0.12f, k * r * 0.12f, mx + r * 0.08f, k * r * 0.12f, ink)
            return
        }
        if (open > 0.05f) {
            oval.set(mx - r * 0.14f, -r * 0.28f, mx + r * 0.1f * (0.6f + open), r * 0.28f)
            oval.inset(0f, r * 0.28f * (1f - open) * 0.6f)
            fill.color = 0xFF4A1226.toInt()
            c.drawOval(oval, fill)
            fill.color = 0xFFFF7FA0.toInt()
            c.drawCircle(mx, 0f, r * 0.1f * open, fill)
            c.drawOval(oval, ink)
            return
        }
        when (face) {
            Face.ROUND, Face.TALL -> smile(c, mx, r, 0.26f)
            Face.SLEEPY -> c.drawLine(mx, -r * 0.18f, mx + r * 0.02f, r * 0.14f, ink)
            Face.GOOGLY -> {
                smile(c, mx, r, 0.22f)
                // Tongue poking out at one corner.
                oval.set(mx + r * 0.02f, r * 0.04f, mx + r * 0.24f, r * 0.24f)
                fill.color = 0xFFFF6F91.toInt()
                c.drawOval(oval, fill)
                c.drawOval(oval, ink)
            }
            Face.GLASSES -> {
                smile(c, mx, r, 0.22f)
                // Two buck teeth under the smile.
                fill.color = 0xFFFFFFFF.toInt()
                for (s in SIDES) {
                    oval.set(mx + r * 0.08f, s * r * 0.01f, mx + r * 0.22f, s * r * 0.11f)
                    oval.sort()
                    c.drawRect(oval, fill)
                    c.drawRect(oval, ink)
                }
            }
            Face.SPARKLE -> {
                // A big open "D" grin.
                path.reset()
                path.moveTo(mx - r * 0.06f, -r * 0.28f)
                path.quadTo(mx + r * 0.34f, 0f, mx - r * 0.06f, r * 0.28f)
                path.close()
                fill.color = 0xFF4A1226.toInt()
                c.drawPath(path, fill)
                c.drawPath(path, ink)
            }
            Face.SMIRK -> {
                path.reset()
                path.moveTo(mx - r * 0.02f, -r * 0.22f)
                path.quadTo(mx + r * 0.08f, r * 0.02f, mx - r * 0.1f, r * 0.24f)
                c.drawPath(path, ink)
            }
        }
    }

    private fun smile(c: Canvas, mx: Float, r: Float, half: Float) {
        path.reset()
        path.moveTo(mx - r * 0.06f, -r * half)
        path.quadTo(mx + r * 0.18f, 0f, mx - r * 0.06f, r * half)
        c.drawPath(path, ink)
    }

    private fun star(c: Canvas, x: Float, y: Float, s: Float) {
        path.reset()
        path.moveTo(x, y - s)
        path.quadTo(x, y, x + s, y)
        path.quadTo(x, y, x, y + s)
        path.quadTo(x, y, x - s, y)
        path.quadTo(x, y, x, y - s)
        path.close()
        c.drawPath(path, fill)
    }

    private companion object {
        const val INK = 0xFF1B1226.toInt()
        val SIDES = floatArrayOf(-1f, 1f)
    }
}
