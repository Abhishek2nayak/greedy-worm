package com.greedyworm.snakebattle.paint

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.greedyworm.snakebattle.sim.Crest
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Marks
import com.greedyworm.snakebattle.sim.Mathx
import com.greedyworm.snakebattle.sim.Pattern
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Draws a snake from screen-space samples, head first. idx[k] is the body segment each sample came from,
// so colours and markings stay pinned to the same spot on the body however coarsely it is sampled.
class SnakeArt {

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val oval = RectF()

    fun body(
        c: Canvas, look: Look, total: Int, n: Int,
        xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray, glow: Float
    ) {
        if (n < 2) return
        underlay(c, look, total, n, xs, ys, rs, glow)
        if (!look.crest.snakeHead) {
            beads(c, look, total, n, xs, ys, rs, idx)
            return
        }
        for (k in n - 1 downTo 1) stroke(c, xs, ys, k, rs[k], Look.mix(colour(look, idx[k], total), 0xFF000000.toInt(), 0.55f))
        for (k in n - 1 downTo 1) stroke(c, xs, ys, k, rs[k] * 0.9f, Look.mix(colour(look, idx[k], total), 0xFF000000.toInt(), 0.22f))
        if (rs[0] < 3f) {
            for (k in n - 1 downTo 1) stroke(c, xs, ys, k, rs[k] * 0.7f, colour(look, idx[k], total))
            return
        }
        // A tube lit from the top left: each lighter, narrower pass is nudged toward the light.
        for (k in n - 1 downTo 1) shifted(c, xs, ys, k, rs[k], 0.68f, 0.12f, colour(look, idx[k], total))
        if (look.marks != Marks.NONE) marks(c, look, total, n, xs, ys, rs, idx)
        for (k in n - 1 downTo 1) shifted(c, xs, ys, k, rs[k], 0.36f, 0.3f, Look.mix(colour(look, idx[k], total), 0xFFFFFFFF.toInt(), 0.28f))
        for (k in n - 1 downTo 1) shifted(c, xs, ys, k, rs[k], 0.12f, 0.44f, Look.mix(colour(look, idx[k], total), 0xFFFFFFFF.toInt(), 0.62f))
    }

    // A worm is a row of round beads drawn tail first, so each one overlaps the one behind it and leaves a sliver of
    // its rim showing. Every bead carries its own shine toward the top-left light.
    private fun beads(c: Canvas, look: Look, total: Int, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray) {
        val detail = rs[0] >= 3f
        for (k in n - 1 downTo 1) bead(c, colour(look, idx[k], total), xs[k], ys[k], rs[k], detail)
        if (detail && look.marks != Marks.NONE && look.marks != Marks.SCALES) marks(c, look, total, n, xs, ys, rs, idx)
    }

    private fun bead(c: Canvas, base: Int, x: Float, y: Float, r: Float, detail: Boolean) {
        fill.color = Look.mix(base, 0xFF000000.toInt(), 0.4f)
        c.drawCircle(x, y, r, fill)
        fill.color = base
        c.drawCircle(x, y, r * 0.86f, fill)
        if (!detail) return
        fill.color = Look.mix(base, 0xFFFFFFFF.toInt(), 0.45f)
        c.drawCircle(x + LIGHT_X * r * 0.36f, y + LIGHT_Y * r * 0.36f, r * 0.26f, fill)
    }

    // Banded skins blend over the segment either side of each band edge instead of switching colour abruptly.
    private fun colour(look: Look, i: Int, total: Int): Int {
        if (look.pattern != Pattern.BANDS || look.band < 2) return look.colorAt(i, total)
        val here = look.colorAt(i, total)
        return when {
            i % look.band == 0 && i > 0 -> Look.mix(here, look.colorAt(i - 1, total), 0.35f)
            i % look.band == look.band - 1 -> Look.mix(here, look.colorAt(i + 1, total), 0.35f)
            else -> here
        }
    }

    private fun shifted(c: Canvas, xs: FloatArray, ys: FloatArray, k: Int, r: Float, width: Float, shift: Float, color: Int) {
        val ox = LIGHT_X * r * shift
        val oy = LIGHT_Y * r * shift
        line.color = color
        line.strokeWidth = r * 2f * width
        c.drawLine(xs[k] + ox, ys[k] + oy, xs[k - 1] + ox, ys[k - 1] + oy, line)
    }

    fun underlay(c: Canvas, look: Look, total: Int, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, glow: Float) {
        chunks(c, n, xs, ys, rs, 1.0f, 0x38000000, rs[0] * 0.16f, rs[0] * 0.28f)
        if (glow > 0.02f) {
            val g = Look.mix(look.colorAt(0, total), 0xFFFFFFFF.toInt(), 0.5f)
            chunks(c, n, xs, ys, rs, 1.45f, ((90f * glow).toInt() shl 24) or (g and 0xFFFFFF), 0f, 0f)
        }
    }

    private fun stroke(c: Canvas, xs: FloatArray, ys: FloatArray, k: Int, r: Float, color: Int) {
        line.color = color
        line.strokeWidth = r * 2f
        c.drawLine(xs[k], ys[k], xs[k - 1], ys[k - 1], line)
    }

    // Translucent passes go through a few paths, not one stroke per segment, so overlaps don't darken.
    private fun chunks(c: Canvas, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, k: Float, color: Int, ox: Float, oy: Float) {
        line.color = color
        var start = 0
        while (start < n - 1) {
            val end = minOf(n - 1, start + CHUNK)
            path.reset()
            path.moveTo(xs[start] + ox, ys[start] + oy)
            for (j in start + 1..end) path.lineTo(xs[j] + ox, ys[j] + oy)
            line.strokeWidth = rs[(start + end) / 2] * 2f * k
            c.drawPath(path, line)
            start = end
        }
    }

    private fun marks(c: Canvas, look: Look, total: Int, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray) {
        val every = when (look.marks) {
            Marks.NONE -> return
            Marks.SCALES -> 2
            Marks.DIAMONDS -> 4
            Marks.STRIPES -> 3
            Marks.SPOTS -> 2
            Marks.SPINES -> 2
            Marks.STARS -> 3
        }
        for (k in n - 2 downTo 1) {
            if (idx[k] / every == idx[k + 1] / every) continue
            var dx = xs[k - 1] - xs[k + 1]
            var dy = ys[k - 1] - ys[k + 1]
            val d = sqrt(dx * dx + dy * dy)
            if (d < 1e-3f) continue
            dx /= d
            dy /= d
            val nx = -dy
            val ny = dx
            val x = xs[k]
            val y = ys[k]
            val r = rs[k]
            val base = look.colorAt(idx[k], total)
            val i = idx[k]
            when (look.marks) {
                Marks.SCALES -> {
                    line.color = (Look.mix(base, 0xFF000000.toInt(), 0.4f) and 0xFFFFFF) or 0x70000000
                    line.strokeWidth = r * 0.08f
                    for (side in SIDES) {
                        val cx = x + nx * r * 0.48f * side
                        val cy = y + ny * r * 0.48f * side
                        c.drawLine(cx - dx * r * 0.22f + nx * r * 0.2f, cy - dy * r * 0.22f + ny * r * 0.2f, cx + dx * r * 0.08f, cy + dy * r * 0.08f, line)
                        c.drawLine(cx - dx * r * 0.22f - nx * r * 0.2f, cy - dy * r * 0.22f - ny * r * 0.2f, cx + dx * r * 0.08f, cy + dy * r * 0.08f, line)
                    }
                }
                Marks.DIAMONDS -> {
                    diamond(x, y, dx, dy, nx, ny, r * 0.8f, r * 0.62f)
                    fill.color = look.accent
                    c.drawPath(path, fill)
                    diamond(x, y, dx, dy, nx, ny, r * 0.38f, r * 0.28f)
                    fill.color = Look.mix(base, 0xFFFFFFFF.toInt(), 0.35f)
                    c.drawPath(path, fill)
                }
                Marks.STRIPES -> {
                    line.color = look.accent
                    line.strokeWidth = r * (if ((i / every) % 2 == 0) 0.26f else 0.18f)
                    val reach = if ((i / every) % 2 == 0) 0.86f else 0.62f
                    path.reset()
                    path.moveTo(x + nx * r * reach - dx * r * 0.3f, y + ny * r * reach - dy * r * 0.3f)
                    path.lineTo(x + dx * r * 0.12f, y + dy * r * 0.12f)
                    path.lineTo(x - nx * r * reach - dx * r * 0.3f, y - ny * r * reach - dy * r * 0.3f)
                    c.drawPath(path, line)
                }
                Marks.SPOTS -> {
                    val h = hash(i)
                    val side = (h % 100) / 100f - 0.5f
                    val size = r * (0.2f + (h / 100 % 10) * 0.017f)
                    fill.color = look.accent
                    c.drawCircle(x + nx * r * side, y + ny * r * side, size, fill)
                }
                Marks.SPINES -> {
                    path.reset()
                    path.moveTo(x + dx * r * 0.32f + nx * r * 0.24f, y + dy * r * 0.32f + ny * r * 0.24f)
                    path.lineTo(x - dx * r * 0.55f, y - dy * r * 0.55f)
                    path.lineTo(x + dx * r * 0.32f - nx * r * 0.24f, y + dy * r * 0.32f - ny * r * 0.24f)
                    path.close()
                    fill.color = look.accent
                    c.drawPath(path, fill)
                    line.color = Look.mix(base, 0xFF000000.toInt(), 0.35f)
                    line.strokeWidth = r * 0.09f
                    for (side in SIDES) {
                        val cx = x + nx * r * 0.62f * side
                        val cy = y + ny * r * 0.62f * side
                        c.drawLine(cx + dx * r * 0.15f, cy + dy * r * 0.15f, cx - dx * r * 0.15f - nx * r * 0.12f * side, cy - dy * r * 0.15f - ny * r * 0.12f * side, line)
                    }
                }
                Marks.STARS -> {
                    val h = hash(i)
                    val side = (h % 100) / 100f * 1.2f - 0.6f
                    val s = r * (0.1f + (h / 100 % 10) * 0.012f)
                    val sx = x + nx * r * side
                    val sy = y + ny * r * side
                    line.color = look.accent
                    line.strokeWidth = s * 0.45f
                    c.drawLine(sx - s, sy, sx + s, sy, line)
                    c.drawLine(sx, sy - s, sx, sy + s, line)
                }
                Marks.NONE -> Unit
            }
        }
    }

    private fun diamond(x: Float, y: Float, dx: Float, dy: Float, nx: Float, ny: Float, along: Float, across: Float) {
        path.reset()
        path.moveTo(x + dx * along, y + dy * along)
        path.lineTo(x + nx * across, y + ny * across)
        path.lineTo(x - dx * along, y - dy * along)
        path.lineTo(x - nx * across, y - ny * across)
        path.close()
    }

    fun head(
        c: Canvas, look: Look, total: Int, x: Float, y: Float, r: Float, heading: Float, aim: Float, time: Float, seed: Int,
        glow: Float = 0f
    ) {
        val base = look.colorAt(0, total)
        val edge = Look.mix(base, 0xFF000000.toInt(), 0.42f)
        if (r < 3f) {
            fill.color = base
            c.drawCircle(x, y, r * 1.1f, fill)
            return
        }
        c.save()
        c.translate(x, y)
        c.rotate(Math.toDegrees(heading.toDouble()).toFloat())

        when (look.crest) {
            Crest.COBRA -> hood(c, look, base, edge, r)
            Crest.DRAGON -> horns(c, look, edge, r)
            Crest.TIGER -> ears(c, base, edge, r)
            Crest.DOG -> dogEars(c, look, r)
            Crest.VIPER, Crest.WORM -> Unit
        }
        val worm = !look.crest.snakeHead
        if (!worm) tongue(c, r, time, seed)

        if (worm) {
            bead(c, base, 0f, 0f, r, true)
            wormFace(c, base, r, aim - heading, time, seed, glow)
            c.restore()
            return
        }
        skull(r)
        // The same light as the body, turned into the head's frame so the highlight stays top left as it steers.
        val lx = LIGHT_X * cos(heading) + LIGHT_Y * sin(heading)
        val ly = LIGHT_Y * cos(heading) - LIGHT_X * sin(heading)
        layer(c, Look.mix(base, 0xFF000000.toInt(), 0.55f), 1f, 0f, 0f, r, 0f)
        layer(c, Look.mix(base, 0xFF000000.toInt(), 0.22f), 0.9f, 0f, 0f, r, 0.9f)
        layer(c, base, 0.74f, lx * 0.12f, ly * 0.12f, r, 0.68f)
        neck(c, Look.mix(base, 0xFFFFFFFF.toInt(), 0.28f), 0.36f, lx * 0.3f, ly * 0.3f, r)
        neck(c, Look.mix(base, 0xFFFFFFFF.toInt(), 0.62f), 0.12f, lx * 0.44f, ly * 0.44f, r)

        nostrils(c, edge, r)
        eyes(c, look, r, aim - heading)
        c.restore()
    }

    // One shading layer of the head: the skull scaled and nudged toward the light, plus the matching body pass run
    // back along the neck so the head's rim doesn't cut across it.
    private fun layer(c: Canvas, color: Int, scale: Float, ox: Float, oy: Float, r: Float, neckWidth: Float) {
        fill.color = color
        c.save()
        c.translate(ox * r, oy * r)
        c.scale(scale, scale)
        c.drawPath(path, fill)
        c.restore()
        if (neckWidth > 0f) neck(c, color, neckWidth, ox, oy, r)
    }

    private fun neck(c: Canvas, color: Int, width: Float, ox: Float, oy: Float, r: Float) {
        line.color = color
        line.strokeWidth = r * 2f * width
        c.drawLine(-r * 1.3f + ox * r, oy * r, -r * 0.2f + ox * r, oy * r, line)
    }

    // Big googly eyes that follow the aim and blink now and then, and a greedy mouth at the front that chomps every
    // few seconds and gapes while sprinting. Everything stays inside the head bead.
    private fun wormFace(c: Canvas, base: Int, r: Float, gaze: Float, time: Float, seed: Int, glow: Float) {
        val ink = 0xFF1B1226.toInt()
        val cycle = (time * 0.4f + (seed % 23) * 0.173f) % 1f
        val chomp = if (cycle < 0.12f) sin(cycle / 0.12f * Mathx.PI) else 0f
        val open = maxOf(chomp, glow * 0.85f)
        val mx = r * 0.72f
        if (open > 0.05f) {
            oval.set(mx - r * 0.14f, -r * 0.3f, mx + r * 0.12f * (0.6f + open), r * 0.3f)
            oval.inset(0f, r * 0.3f * (1f - open) * 0.7f)
            fill.color = 0xFF5A1730.toInt()
            c.drawOval(oval, fill)
            fill.color = 0xFFFF7FA0.toInt()
            c.drawCircle(mx - r * 0.06f, 0f, r * 0.12f * open, fill)
        } else {
            line.color = ink
            line.strokeWidth = r * 0.08f
            path.reset()
            path.moveTo(mx - r * 0.08f, -r * 0.24f)
            path.quadTo(mx + r * 0.14f, 0f, mx - r * 0.08f, r * 0.24f)
            c.drawPath(path, line)
        }
        val blink = ((time * 0.23f + (seed % 13) * 0.29f + 0.5f) % 1f) < 0.035f
        val gx = cos(gaze) * r * 0.12f
        val gy = sin(gaze) * r * 0.12f
        for (side in SIDES) {
            val ex = r * 0.22f
            val ey = r * 0.42f * side
            fill.color = Look.mix(base, 0xFF000000.toInt(), 0.45f)
            c.drawCircle(ex, ey, r * 0.4f, fill)
            if (blink) {
                fill.color = base
                c.drawCircle(ex, ey, r * 0.34f, fill)
                line.color = ink
                line.strokeWidth = r * 0.07f
                c.drawLine(ex, ey - r * 0.26f, ex, ey + r * 0.26f, line)
                continue
            }
            fill.color = 0xFFFFFFFF.toInt()
            c.drawCircle(ex, ey, r * 0.34f, fill)
            fill.color = ink
            c.drawCircle(ex + gx, ey + gy, r * 0.19f, fill)
            fill.color = 0xF2FFFFFF.toInt()
            c.drawCircle(ex + gx - r * 0.06f, ey + gy - r * 0.07f, r * 0.075f, fill)
        }
    }

    private fun skull(r: Float) {
        path.reset()
        path.moveTo(r * 1.35f, 0f)
        path.cubicTo(r * 1.35f, r * 0.55f, r * 0.65f, r * 1.1f, 0f, r * 1.08f)
        path.cubicTo(-r * 0.55f, r * 1.05f, -r * 0.82f, r * 0.6f, -r * 0.82f, 0f)
        path.cubicTo(-r * 0.82f, -r * 0.6f, -r * 0.55f, -r * 1.05f, 0f, -r * 1.08f)
        path.cubicTo(r * 0.65f, -r * 1.1f, r * 1.35f, -r * 0.55f, r * 1.35f, 0f)
        path.close()
    }

    private fun eyes(c: Canvas, look: Look, r: Float, gaze: Float) {
        val gx = cos(gaze) * r * 0.07f
        val gy = sin(gaze) * r * 0.07f
        for (side in SIDES) {
            val ex = r * 0.38f
            val ey = r * 0.6f * side
            if (look.crest == Crest.DOG) {
                fill.color = 0xFFFFFFFF.toInt()
                c.drawCircle(ex, ey, r * 0.32f, fill)
                fill.color = 0xFF3B2414.toInt()
                c.drawCircle(ex + gx, ey + gy, r * 0.22f, fill)
                fill.color = 0xFFFFFFFF.toInt()
                c.drawCircle(ex + gx - r * 0.06f, ey + gy - r * 0.07f, r * 0.07f, fill)
                continue
            }
            fill.color = 0xFF14101F.toInt()
            c.drawCircle(ex, ey, r * 0.36f, fill)
            fill.color = when (look.crest) {
                Crest.DRAGON -> 0xFFFFB020.toInt()
                Crest.TIGER -> 0xFFC6F062.toInt()
                Crest.COBRA -> 0xFFFF5A6E.toInt()
                else -> 0xFFFFE066.toInt()
            }
            c.drawCircle(ex, ey, r * 0.3f, fill)
            fill.color = 0xFF14101F.toInt()
            c.drawCircle(ex + gx * 1.3f, ey + gy * 1.3f, r * 0.17f, fill)
            fill.color = 0xEEFFFFFF.toInt()
            c.drawCircle(ex + gx * 1.3f + r * 0.06f, ey + gy * 1.3f - r * 0.07f, r * 0.065f, fill)
        }
    }

    private fun nostrils(c: Canvas, edge: Int, r: Float) {
        fill.color = edge
        c.drawCircle(r * 1.08f, r * 0.2f, r * 0.06f, fill)
        c.drawCircle(r * 1.08f, -r * 0.2f, r * 0.06f, fill)
    }

    private fun tongue(c: Canvas, r: Float, time: Float, seed: Int) {
        val cycle = (time * 0.65f + (seed % 17) * 0.137f) % 1f
        if (cycle > 0.22f) return
        val out = sin(cycle / 0.22f * Mathx.PI) * r * 0.85f
        line.color = 0xFFE5304F.toInt()
        line.strokeWidth = r * 0.09f
        val tip = r * 1.25f + out
        c.drawLine(r * 1.1f, 0f, tip, 0f, line)
        c.drawLine(tip, 0f, tip + r * 0.28f, r * 0.17f, line)
        c.drawLine(tip, 0f, tip + r * 0.28f, -r * 0.17f, line)
    }

    private fun hood(c: Canvas, look: Look, base: Int, edge: Int, r: Float) {
        oval.set(-r * 1.9f, -r * 1.75f, r * 0.2f, r * 1.75f)
        fill.color = edge
        c.drawOval(oval, fill)
        oval.inset(r * 0.14f, r * 0.14f)
        fill.color = base
        c.drawOval(oval, fill)
        line.color = look.accent
        line.strokeWidth = r * 0.12f
        for (side in SIDES) {
            oval.set(-r * 1.25f, r * 0.75f * side - r * 0.32f, -r * 0.6f, r * 0.75f * side + r * 0.32f)
            c.drawOval(oval, line)
        }
    }

    private fun horns(c: Canvas, look: Look, edge: Int, r: Float) {
        for (side in SIDES) {
            path.reset()
            path.moveTo(-r * 0.2f, r * 0.62f * side)
            path.quadTo(-r * 1.0f, r * 1.0f * side, -r * 1.75f, r * 1.3f * side)
            path.quadTo(-r * 1.0f, r * 0.62f * side, -r * 0.6f, r * 0.2f * side)
            path.close()
            fill.color = look.accent
            c.drawPath(path, fill)
            line.color = edge
            line.strokeWidth = r * 0.07f
            c.drawPath(path, line)
        }
        line.color = look.accent
        line.strokeWidth = r * 0.07f
        for (side in SIDES) {
            path.reset()
            path.moveTo(r * 1.05f, r * 0.32f * side)
            path.quadTo(r * 1.5f, r * 0.75f * side, r * 1.25f, r * 1.25f * side)
            c.drawPath(path, line)
        }
    }

    private fun ears(c: Canvas, base: Int, edge: Int, r: Float) {
        for (side in SIDES) {
            fill.color = edge
            c.drawCircle(-r * 0.3f, r * 0.92f * side, r * 0.38f, fill)
            fill.color = base
            c.drawCircle(-r * 0.3f, r * 0.92f * side, r * 0.3f, fill)
            fill.color = 0xFFF2A0A8.toInt()
            c.drawCircle(-r * 0.28f, r * 0.9f * side, r * 0.15f, fill)
        }
    }

    private fun dogEars(c: Canvas, look: Look, r: Float) {
        for (side in SIDES) {
            c.save()
            c.rotate(-18f * side, -r * 0.2f, r * 0.85f * side)
            oval.set(-r * 0.75f, r * 0.85f * side - r * 0.32f, r * 0.25f, r * 0.85f * side + r * 0.32f)
            fill.color = look.accent
            c.drawOval(oval, fill)
            c.restore()
        }
    }

    private companion object {
        val SIDES = intArrayOf(-1, 1)
        const val LIGHT_X = -0.6f
        const val LIGHT_Y = -0.8f
        const val CHUNK = 10

        fun hash(i: Int): Int {
            var h = i * 0x45d9f3b
            h = (h xor (h ushr 16)) * 0x45d9f3b
            h = h xor (h ushr 16)
            return h and 0x7fffffff
        }
    }
}
