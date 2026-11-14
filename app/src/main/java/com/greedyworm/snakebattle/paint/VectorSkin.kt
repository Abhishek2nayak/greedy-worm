package com.greedyworm.snakebattle.paint

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.PathParser
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.VEdge
import com.greedyworm.snakebattle.sim.VHead
import com.greedyworm.snakebattle.sim.VMotif
import com.greedyworm.snakebattle.sim.Vec
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

// Code-drawn skin parts (sim/Vec.kt). Like StickerArt it rides along the tube as SnakeArt finishes it a run at a
// time: side pieces go under each run, icons and the back ridge over it. Heads are drawn in a unit box 1.4 body radii
// across, with the same outline as the body, so the head reads as part of the worm rather than something it wears.
class VectorSkin : SnakeArt.RunHook {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    private val strokes = HashMap<VMotif, Path?>()
    private val fills = HashMap<VMotif, Path?>()
    private val holes = HashMap<VMotif, Path?>()

    private val bean = Path().apply { addOval(RectF(-1.07f, -0.98f, 1.17f, 0.98f), Path.Direction.CW) }
    private val circle = Path().apply { addCircle(0f, 0f, 1f, Path.Direction.CW) }
    private val square = Path().apply { addRoundRect(RectF(-0.95f, -0.95f, 1.0f, 0.95f), 0.32f, 0.32f, Path.Direction.CW) }
    private val wedge = parse("M1.45 0 Q1.1 -0.55 0.25 -0.95 Q-0.95 -1.05 -0.98 0 Q-0.95 1.05 0.25 0.95 Q1.1 0.55 1.45 0 Z")!!
    private val cone = parse("M1.5 0 L0.1 -0.98 Q-1.0 -0.95 -1.0 0 Q-1.0 0.95 0.1 0.98 Z")!!
    private val skull = parse("M-0.95 0 C-0.95 -0.62 -0.5 -1.0 0.05 -1.0 C0.6 -1.0 0.95 -0.65 1.0 -0.35 L1.25 -0.3 " +
        "Q1.38 0 1.25 0.3 L1.0 0.35 C0.95 0.65 0.6 1.0 0.05 1.0 C-0.5 1.0 -0.95 0.62 -0.95 0 Z")!!

    private var vec = Vec()
    private var outline = 0
    private var xs = FloatArray(0)
    private var ys = FloatArray(0)
    private var rs = FloatArray(0)
    private var idx = IntArray(0)
    private var c: Canvas? = null
    private var time = 0f
    private var lastSeg = 0f

    fun begin(c: Canvas, look: Look, vec: Vec, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray, n: Int, time: Float) {
        this.c = c
        this.vec = vec
        this.outline = outlineOf(look)
        this.xs = xs
        this.ys = ys
        this.rs = rs
        this.idx = idx
        this.time = time
        lastSeg = idx[n - 1] * TAIL_KEEP
    }

    override fun under(hi: Int, lo: Int) {
        val edge = vec.edge ?: return
        if (edge == VEdge.RIDGE) return
        val canvas = c ?: return
        val gap = edge.gap / SEG
        along(hi, lo, gap, gap * 0.5f) { x, y, r, a, j -> side(canvas, edge, x, y, r, a, j) }
    }

    override fun over(hi: Int, lo: Int) {
        val canvas = c ?: return
        val motif = vec.motif
        if (motif != null) {
            along(hi, lo, max(0.6f, vec.motifGap) / SEG, 0f) { x, y, r, a, j -> stamp(canvas, motif, x, y, r, a, j) }
        }
        if (vec.edge == VEdge.RIDGE) {
            along(hi, lo, VEdge.RIDGE.gap / SEG, VEdge.RIDGE.gap / SEG * 0.5f) { x, y, r, a, _ -> ridge(canvas, x, y, r, a) }
        }
    }

    // Calls [put] at every place a part sits in samples hi..lo, every [gap] segments from the head starting at
    // [offset], pinned to body segments so the parts ride the body rather than sliding as the sampling changes.
    private inline fun along(hi: Int, lo: Int, gap: Float, offset: Float, put: (Float, Float, Float, Float, Int) -> Unit) {
        for (k in hi downTo lo) {
            val a0 = idx[k - 1].toFloat()
            val a1 = idx[k].toFloat()
            if (a1 <= a0) continue
            var j = ceil((a0 - offset) / gap).toInt()
            while (true) {
                val s = offset + j * gap
                if (s >= a1 || s > lastSeg) break
                if (s >= HEAD_SKIP) {
                    val t = (s - a0) / (a1 - a0)
                    put(
                        xs[k - 1] + (xs[k] - xs[k - 1]) * t,
                        ys[k - 1] + (ys[k] - ys[k - 1]) * t,
                        rs[k - 1] + (rs[k] - rs[k - 1]) * t,
                        atan2(ys[k - 1] - ys[k], xs[k - 1] - xs[k]),
                        j
                    )
                }
                j++
            }
        }
    }

    private fun stamp(canvas: Canvas, m: VMotif, x: Float, y: Float, r: Float, a: Float, j: Int) {
        stampAt(canvas, m, x, y, r * vec.motifScale, a + m.turn + if (m.spin) time * 1.2f + j else 0f,
            m.flip && j % 2 != 0, vec.motifColor, vec.motifGlow)
    }

    // A Studio tile picture of an icon, [size] across, in [color] with a dark outline.
    fun motifIcon(canvas: Canvas, m: VMotif, x: Float, y: Float, size: Float, color: Int) {
        outline = 0xFF1C1033.toInt()
        stampAt(canvas, m, x, y, size * 0.5f, m.turn, false, color, false)
    }

    // A Studio tile picture of side pieces: a short stub of body with three sets of them.
    fun edgeIcon(canvas: Canvas, e: VEdge, x: Float, y: Float, r: Float, color: Int, body: Int) {
        c = canvas
        vec = Vec(edge = e, edgeColor = color)
        outline = 0xFF1C1033.toInt()
        time = 0f
        line.strokeWidth = r * 0.12f
        for (k in -1..1) if (e != VEdge.RIDGE) side(canvas, e, x + k * r * 1.1f, y, r, 0f, k + 1)
        fill.color = Look.mix(body, BLACK, 0.4f)
        oval.set(x - r * 2.2f, y - r, x + r * 2.2f, y + r)
        canvas.drawRoundRect(oval, r, r, fill)
        fill.color = body
        oval.inset(r * 0.12f, r * 0.12f)
        canvas.drawRoundRect(oval, r, r, fill)
        if (e == VEdge.RIDGE) for (k in -1..1) ridge(canvas, x + k * r * 1.1f, y, r, 0f)
    }

    private fun stampAt(canvas: Canvas, m: VMotif, x: Float, y: Float, size: Float, angle: Float, flipped: Boolean, color: Int, glow: Boolean) {
        val s = strokeOf(m)
        val f = fillOf(m)
        val h = holesOf(m)
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(deg(angle))
        canvas.scale(size, if (flipped) -size else size)
        fill.style = Paint.Style.FILL
        if (glow) {
            line.color = withAlpha(color, 0.3f)
            if (s != null) { line.strokeWidth = m.lw + 0.42f; canvas.drawPath(s, line) }
            if (f != null) { line.strokeWidth = 0.42f; canvas.drawPath(f, line) }
        }
        line.color = outline
        if (s != null) { line.strokeWidth = m.lw + 0.14f; canvas.drawPath(s, line) }
        if (f != null) { line.strokeWidth = 0.14f; canvas.drawPath(f, line) }
        line.color = color
        fill.color = color
        if (s != null) { line.strokeWidth = m.lw; canvas.drawPath(s, line) }
        if (f != null) canvas.drawPath(f, fill)
        if (h != null) { fill.color = outline; canvas.drawPath(h, fill) }
        canvas.restore()
    }

    private fun side(canvas: Canvas, type: VEdge, x: Float, y: Float, r: Float, a: Float, j: Int) {
        val dx = cos(a)
        val dy = sin(a)
        val nx = -dy
        val ny = dx
        val w = sin(time * 5f + j * 0.9f) * 0.12f
        line.strokeWidth = r * 0.12f
        for (sd in SIDES) {
            val bx = x + nx * sd * r * 0.72f
            val by = y + ny * sd * r * 0.72f
            when (type) {
                VEdge.SPIKES -> {
                    val l = r * (1f + w)
                    path.reset()
                    path.moveTo(bx + dx * r * 0.4f, by + dy * r * 0.4f)
                    path.lineTo(bx + nx * sd * l - dx * r * 0.6f, by + ny * sd * l - dy * r * 0.6f)
                    path.lineTo(bx - dx * r * 0.4f, by - dy * r * 0.4f)
                    path.close()
                    shape(canvas, path, vec.edgeColor)
                }
                VEdge.FINS -> {
                    canvas.save()
                    canvas.translate(bx + nx * sd * r * 0.25f - dx * r * 0.15f, by + ny * sd * r * 0.25f - dy * r * 0.15f)
                    canvas.rotate(deg(a - sd * 0.55f))
                    val ry = r * max(0.2f, 0.42f + w * 0.6f)
                    oval.set(-r * 0.85f, -ry, r * 0.85f, ry)
                    fill.color = withAlpha(vec.edgeColor, 0.85f)
                    canvas.drawOval(oval, fill)
                    line.color = outline
                    canvas.drawOval(oval, line)
                    canvas.restore()
                }
                VEdge.THORNS -> {
                    path.reset()
                    path.moveTo(bx, by)
                    path.quadTo(bx + nx * sd * r * 0.9f, by + ny * sd * r * 0.9f,
                        bx + nx * sd * r * (0.75f + w) - dx * r * 0.85f, by + ny * sd * r * (0.75f + w) - dy * r * 0.85f)
                    line.color = outline
                    line.strokeWidth = r * 0.34f
                    canvas.drawPath(path, line)
                    line.color = vec.edgeColor
                    line.strokeWidth = r * 0.18f
                    canvas.drawPath(path, line)
                    line.strokeWidth = r * 0.12f
                }
                VEdge.RIDGE -> Unit
            }
        }
    }

    private fun ridge(canvas: Canvas, x: Float, y: Float, r: Float, a: Float) {
        val dx = cos(a)
        val dy = sin(a)
        val nx = -dy
        val ny = dx
        path.reset()
        path.moveTo(x + dx * r * 0.32f, y + dy * r * 0.32f)
        path.lineTo(x - dx * r * 0.5f + nx * r * 0.3f, y - dy * r * 0.5f + ny * r * 0.3f)
        path.lineTo(x - dx * r * 0.3f, y - dy * r * 0.3f)
        path.lineTo(x - dx * r * 0.5f - nx * r * 0.3f, y - dy * r * 0.5f - ny * r * 0.3f)
        path.close()
        line.strokeWidth = r * 0.1f
        shape(canvas, path, vec.edgeColor)
    }

    private fun shape(canvas: Canvas, p: Path, color: Int) {
        fill.color = color
        canvas.drawPath(p, fill)
        line.color = outline
        canvas.drawPath(p, line)
    }

    // ---- heads ----

    private var u = 0f // outline width in head units
    private var base = 0
    private var skin = 0

    // Draws [head] at (x, y) facing [heading]. [seed] staggers blinks so a crowd of the same skin doesn't blink at once.
    fun head(canvas: Canvas, look: Look, vec: Vec, head: VHead, total: Int, x: Float, y: Float, r: Float, heading: Float, time: Float, seed: Int) {
        c = canvas
        val hr = r * HEAD_SIZE
        base = look.colorAt(0, total)
        outline = outlineOf(look)
        skin = Look.mix(base, WHITE, 0.14f)
        val dark = Look.mix(base, BLACK, 0.45f)
        u = max(0.075f, 1.8f / hr)
        val blink = if ((time + (seed % 17) * 0.41f) % 3.7f < 0.13f) 0.12f else 1f
        val glow = vec.glow
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(deg(heading))
        canvas.scale(hr, hr)
        fill.style = Paint.Style.FILL
        when (head) {
            VHead.THIRD_EYE -> {
                // Jata bun with a crescent moon behind, three lines of ash and an eye that opens now and then.
                disc(-0.98f, 0f, 0.5f, dark, true)
                disc(-1.08f, 0f, 0.3f, 0xFFFFD75A.toInt(), false)
                disc(-1.0f, -0.1f, 0.27f, dark, false)
                body(bean, skin)
                sheen(canvas)
                stroke(0xFFF4F1E6.toInt(), 0.075f)
                for (lx in floatArrayOf(-0.1f, -0.24f, -0.38f)) canvas.drawLine(lx, -0.5f, lx, 0.5f, line)
                val open = (sin(time * 0.9f) * 2.2f).coerceIn(0f, 1f)
                ellipse(canvas, 0.14f, 0f, 0.22f, 0.1f, dark, true)
                if (open > 0.05f) {
                    halo(canvas, 0.14f, 0f, 0.35f * open, glow)
                    ellipse(canvas, 0.14f, 0f, 0.2f, 0.085f * open, glow, false)
                }
                for (sd in SIDES) eye(canvas, 0.5f, sd * 0.46f, 0.27f, blink)
                smile(canvas, 0.8f, 0.25f)
            }
            VHead.BULLET -> {
                stroke(withAlpha(glow, 0.7f), 0.09f)
                for (i in 0..2) {
                    val ly = -0.55f + i * 0.55f
                    val len = 0.4f + 0.35f * (0.5f + 0.5f * sin(time * 9f + i * 1.6f))
                    canvas.drawLine(-1.15f, ly, -1.15f - len, ly, line)
                }
                body(wedge, skin)
                sheen(canvas)
                stroke(0xBFFFFFFF.toInt(), 0.1f)
                for (ly in floatArrayOf(-0.13f, 0.13f)) canvas.drawLine(-0.9f, ly, 0.1f, ly, line)
                // Shades with a glint sweeping across.
                oval.set(0.22f, -0.8f, 0.72f, 0.8f)
                path.reset()
                path.addRoundRect(oval, 0.25f, 0.25f, Path.Direction.CW)
                outlined(path, 0xFF120A22.toInt())
                canvas.save()
                canvas.clipPath(path)
                val sy = ((time * 0.8f) % 1f) * 2.6f - 1.3f
                path.reset()
                path.moveTo(0.2f, sy - 0.25f)
                path.lineTo(0.75f, sy + 0.05f)
                path.lineTo(0.75f, sy + 0.25f)
                path.lineTo(0.2f, sy - 0.05f)
                path.close()
                fill.color = withAlpha(glow, 0.6f)
                canvas.drawPath(path, fill)
                canvas.restore()
                path.reset()
                path.moveTo(1.05f, -0.18f)
                path.quadTo(1.18f, 0.05f, 1.0f, 0.22f)
                stroke(outline, 0.08f)
                canvas.drawPath(path, line)
            }
            VHead.THORN -> {
                for (i in 0..8) {
                    val a = HALF_PI + i * (PI / 8f)
                    val tl = 1.5f + 0.08f * sin(time * 4f + i)
                    tri(cos(a - 0.2f) * 0.85f, sin(a - 0.2f) * 0.85f, cos(a) * tl, sin(a) * tl,
                        cos(a + 0.2f) * 0.85f, sin(a + 0.2f) * 0.85f, vec.edgeColor)
                }
                body(circle, skin)
                sheen(canvas)
                for (sd in SIDES) eye(canvas, 0.38f, sd * 0.42f, 0.27f, blink)
                stroke(outline, 0.14f)
                for (sd in SIDES) canvas.drawLine(0.08f, sd * 0.74f, 0.6f, sd * 0.2f, line)
                path.reset()
                path.moveTo(0.82f, -0.42f)
                path.quadTo(1.0f, 0f, 0.82f, 0.42f)
                stroke(outline, 0.09f)
                canvas.drawPath(path, line)
                for (sd in SIDES) tri(0.89f, sd * 0.27f, 0.89f, sd * 0.12f, 0.75f, sd * 0.2f, WHITE)
            }
            VHead.DOOM -> {
                for (sd in SIDES) {
                    path.reset()
                    path.moveTo(0.1f, sd * 0.6f)
                    path.quadTo(-0.15f, sd * 1.6f, -1.3f, sd * 1.45f)
                    path.quadTo(-0.5f, sd * 1.12f, -0.45f, sd * 0.62f)
                    path.close()
                    outlined(path, 0xFFD8C9A8.toInt())
                    stroke(0x59000000, 0.05f)
                    for (t in floatArrayOf(0.3f, 0.55f, 0.8f)) {
                        canvas.drawLine(-0.2f - t * 0.9f, sd * (0.75f + t * 0.55f), -0.05f - t * 0.8f, sd * (0.95f + t * 0.45f), line)
                    }
                }
                body(skull, 0xFFE6DCC6.toInt())
                path.reset()
                path.moveTo(-0.7f, -0.3f)
                path.lineTo(-0.35f, -0.1f)
                path.lineTo(-0.2f, -0.45f)
                path.lineTo(0.05f, -0.6f)
                stroke(withAlpha(glow, 0.35f), 0.16f)
                canvas.drawPath(path, line)
                stroke(glow, 0.06f)
                canvas.drawPath(path, line)
                val pulse = 0.7f + 0.3f * sin(time * 4f)
                for (sd in SIDES) {
                    canvas.save()
                    canvas.rotate(deg(sd * 0.3f), 0.32f, sd * 0.4f)
                    ellipse(canvas, 0.32f, sd * 0.4f, 0.27f, 0.24f, 0xFF140606.toInt(), false)
                    canvas.restore()
                    halo(canvas, 0.38f, sd * 0.4f, 0.26f * pulse, 0xFFFF2A1A.toInt())
                    disc(0.38f, sd * 0.4f, 0.1f * pulse + 0.03f, 0xFFFF2A1A.toInt(), false)
                }
                tri(0.72f, 0f, 0.86f, -0.09f, 0.86f, 0.09f, 0xFF140606.toInt(), edge = false)
                fill.color = 0xFF140606.toInt()
                canvas.drawRect(1.0f, -0.28f, 1.22f, 0.28f, fill)
                stroke(0xFFE6DCC6.toInt(), 0.05f)
                line.strokeCap = Paint.Cap.BUTT
                for (ty in floatArrayOf(-0.14f, 0f, 0.14f)) canvas.drawLine(1.0f, ty, 1.22f, ty, line)
                canvas.drawLine(1.11f, -0.28f, 1.11f, 0.28f, line)
                line.strokeCap = Paint.Cap.ROUND
            }
            VHead.ROBOT -> {
                val bulb = if (sin(time * 5f) > 0f) 1f else 0.35f
                stroke(outline, 0.14f)
                canvas.drawLine(-0.3f, -0.9f, -0.75f, -1.45f, line)
                stroke(0xFFC9C3D9.toInt(), 0.07f)
                canvas.drawLine(-0.3f, -0.9f, -0.75f, -1.45f, line)
                halo(canvas, -0.78f, -1.5f, 0.34f * bulb, glow)
                disc(-0.78f, -1.5f, 0.17f, withAlpha(glow, bulb), true)
                for (sd in SIDES) {
                    val top = if (sd > 0) 0.88f else -1.1f
                    oval.set(-0.35f, top, 0.05f, top + 0.22f)
                    path.reset()
                    path.addRoundRect(oval, 0.06f, 0.06f, Path.Direction.CW)
                    outlined(path, 0xFF8A83A3.toInt())
                }
                body(square, Look.mix(base, 0xFFC9C3D9.toInt(), 0.4f))
                fill.color = 0x2EFFFFFF
                canvas.drawRect(-0.8f, -0.8f, 0.4f, -0.58f, fill)
                fill.color = outline
                for (p in RIVETS) canvas.drawCircle(p[0], p[1], 0.06f, fill)
                oval.set(0.22f, -0.72f, 0.6f, 0.72f)
                path.reset()
                path.addRoundRect(oval, 0.14f, 0.14f, Path.Direction.CW)
                outlined(path, 0xFF0B0716.toInt())
                val ly = sin(time * 2.6f) * 0.5f
                halo(canvas, 0.41f, ly, 0.3f, glow)
                oval.set(0.27f, ly - 0.14f, 0.55f, ly + 0.14f)
                fill.color = glow
                canvas.drawRoundRect(oval, 0.08f, 0.08f, fill)
                stroke(outline, 0.06f)
                for (gy in floatArrayOf(-0.2f, 0f, 0.2f)) canvas.drawLine(0.78f, gy, 0.92f, gy, line)
            }
            VHead.ROCKET -> {
                for (sd in SIDES) tri(-0.55f, sd * 0.88f, -1.3f, sd * 1.35f, -1.05f, sd * 0.4f, vec.motifColor)
                fill.color = look.colors[0]
                canvas.drawPath(cone, fill)
                canvas.save()
                canvas.clipPath(cone)
                fill.color = look.colors.getOrElse(1) { WHITE }
                var sx = -1.0f
                while (sx < 1.6f) { canvas.drawRect(sx, -1.1f, sx + 0.22f, 1.1f, fill); sx += 0.5f }
                canvas.restore()
                stroke(outline, u * 1.3f)
                canvas.drawPath(cone, line)
                sheen(canvas)
                for (sd in SIDES) eye(canvas, -0.05f, sd * 0.42f, 0.26f, blink)
                blush(canvas, 0.28f, 0.6f)
                path.reset()
                path.moveTo(1.48f, 0f)
                path.quadTo(1.62f, -0.05f, 1.75f, 0.06f)
                stroke(0xFF3A2A1A.toInt(), 0.07f)
                canvas.drawPath(path, line)
                val fx = 1.78f
                val fy = 0.07f
                line.strokeWidth = 0.05f
                for (i in 0 until 12) {
                    val ph = time * 1.8f + i * 0.137f
                    val f = ph - floor(ph)
                    val ang = i * 2.39f + floor(ph) * 1.3f
                    val ddx = cos(ang)
                    val ddy = sin(ang)
                    line.color = argb(1f - f, 255, 200 + (55 * f).toInt(), (120 * f).toInt())
                    canvas.drawLine(fx + ddx * f * 0.35f, fy + ddy * f * 0.35f, fx + ddx * (f * 0.35f + 0.18f), fy + ddy * (f * 0.35f + 0.18f), line)
                }
                halo(canvas, fx, fy, 0.3f, 0xFFFFCF3D.toInt())
                disc(fx, fy, 0.1f, 0xFFFFF6C9.toInt(), false)
            }
            VHead.CAT -> {
                for (sd in SIDES) {
                    tri(0.3f, sd * 0.6f, 0.05f, sd * 1.35f, -0.55f, sd * 0.72f, skin)
                    tri(0.14f, sd * 0.75f, 0.03f, sd * 1.1f, -0.3f, sd * 0.8f, 0xFFFF9EC7.toInt(), edge = false)
                }
                body(circle, skin)
                sheen(canvas)
                blush(canvas, 0.62f, 0.6f)
                for (sd in SIDES) eye(canvas, 0.36f, sd * 0.42f, 0.28f, blink, white = 0xFFE8FF8A.toInt(), slit = true)
                tri(0.88f, 0f, 0.76f, -0.1f, 0.76f, 0.1f, 0xFFFF7AA8.toInt())
                stroke(outline, 0.06f)
                for (sd in SIDES) for (k in floatArrayOf(-0.12f, 0f, 0.12f)) {
                    canvas.drawLine(0.76f, sd * (0.3f + k * 0.4f), 0.92f + k * 2f, sd * 1.2f, line)
                }
            }
            VHead.CYCLOPS -> {
                for (k in floatArrayOf(-0.6f, -0.2f, 0.2f, 0.6f)) {
                    val w1 = sin(time * 5f + k * 4f) * 0.3f
                    val w2 = sin(time * 5f + k * 4f + 1.3f) * 0.35f
                    path.reset()
                    path.moveTo(-0.6f, k * 1.1f)
                    path.quadTo(-1.3f, k * 1.5f + w1, -1.85f, k * 1.9f + w2)
                    stroke(outline, 0.3f)
                    canvas.drawPath(path, line)
                    stroke(vec.edgeColor, 0.18f)
                    canvas.drawPath(path, line)
                    disc(-1.85f, k * 1.9f + w2, 0.13f, glow, true)
                }
                body(bean, skin)
                sheen(canvas)
                eye(canvas, 0.38f, 0f, 0.55f, blink, iris = glow)
                smile(canvas, 0.92f, 0.22f)
            }
        }
        canvas.restore()
    }

    private fun body(p: Path, color: Int) {
        val canvas = c ?: return
        fill.color = color
        canvas.drawPath(p, fill)
        stroke(outline, u * 1.3f)
        canvas.drawPath(p, line)
    }

    private fun outlined(p: Path, color: Int) {
        val canvas = c ?: return
        fill.color = color
        canvas.drawPath(p, fill)
        stroke(outline, u)
        canvas.drawPath(p, line)
    }

    private fun stroke(color: Int, width: Float) {
        line.color = color
        line.strokeWidth = width
    }

    private fun disc(x: Float, y: Float, r: Float, color: Int, edged: Boolean) {
        val canvas = c ?: return
        fill.color = color
        canvas.drawCircle(x, y, r, fill)
        if (edged) {
            stroke(outline, u)
            canvas.drawCircle(x, y, r, line)
        }
    }

    private fun ellipse(canvas: Canvas, x: Float, y: Float, rx: Float, ry: Float, color: Int, edged: Boolean) {
        oval.set(x - rx, y - ry, x + rx, y + ry)
        fill.color = color
        canvas.drawOval(oval, fill)
        if (edged) {
            stroke(outline, u)
            canvas.drawOval(oval, line)
        }
    }

    private fun tri(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, color: Int, edge: Boolean = true) {
        val canvas = c ?: return
        path.reset()
        path.moveTo(ax, ay)
        path.lineTo(bx, by)
        path.lineTo(cx, cy)
        path.close()
        fill.color = color
        canvas.drawPath(path, fill)
        if (edge) {
            stroke(outline, u)
            canvas.drawPath(path, line)
        }
    }

    // A soft glow in place of a blur, which would be far too slow with a crowd on screen.
    private fun halo(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        if (r <= 0f) return
        fill.color = withAlpha(color, 0.14f)
        canvas.drawCircle(x, y, r * 1.4f, fill)
        fill.color = withAlpha(color, 0.22f)
        canvas.drawCircle(x, y, r, fill)
        fill.color = withAlpha(color, 0.32f)
        canvas.drawCircle(x, y, r * 0.65f, fill)
    }

    private fun sheen(canvas: Canvas) {
        canvas.save()
        canvas.rotate(deg(-0.3f), -0.2f, -0.48f)
        ellipse(canvas, -0.2f, -0.48f, 0.42f, 0.17f, 0x38FFFFFF, false)
        canvas.restore()
    }

    private fun blush(canvas: Canvas, x: Float, y: Float) {
        for (sd in SIDES) ellipse(canvas, x, sd * y, 0.16f, 0.09f, 0x73FF78AA, false)
    }

    private fun smile(canvas: Canvas, x: Float, r: Float) {
        oval.set(x - r, -r, x + r, r)
        stroke(outline, 0.08f)
        canvas.drawArc(oval, deg(-1f), deg(2f), false, line)
    }

    private fun eye(canvas: Canvas, x: Float, y: Float, s: Float, blink: Float, white: Int = WHITE, iris: Int = 0, slit: Boolean = false) {
        ellipse(canvas, x, y, s, max(0.02f, s * blink), white, true)
        if (blink < 0.5f) return
        val px = x + s * 0.3f
        if (iris != 0) disc(px, y, s * 0.62f, iris, false)
        fill.color = INK
        if (slit) {
            oval.set(px - s * 0.16f, y - s * 0.6f, px + s * 0.16f, y + s * 0.6f)
            canvas.drawOval(oval, fill)
        } else {
            canvas.drawCircle(px, y, s * (if (iris != 0) 0.32f else 0.5f), fill)
        }
        fill.color = WHITE
        canvas.drawCircle(px - s * 0.22f, y - s * 0.24f, s * 0.16f, fill)
    }

    private fun strokeOf(m: VMotif): Path? = strokes.getOrPut(m) { m.stroke?.let { parse(it) } }
    private fun fillOf(m: VMotif): Path? = fills.getOrPut(m) { m.fill?.let { parse(it) } }
    private fun holesOf(m: VMotif): Path? = holes.getOrPut(m) { m.holes?.let { parse(it) } }

    companion object {
        const val HEAD_SIZE = 1.4f
        private const val PI = 3.1415927f
        private const val HALF_PI = PI / 2f
        private const val SEG = 0.6f // body radii per segment, Tune.spacing(1f)
        private const val HEAD_SKIP = 2.5f
        private const val TAIL_KEEP = 0.92f
        private const val WHITE = 0xFFFFFFFF.toInt()
        private const val BLACK = 0xFF000000.toInt()
        private const val INK = 0xFF16101F.toInt()
        private val SIDES = floatArrayOf(-1f, 1f)
        private val RIVETS = arrayOf(floatArrayOf(-0.72f, -0.72f), floatArrayOf(-0.72f, 0.72f), floatArrayOf(0.78f, -0.72f), floatArrayOf(0.78f, 0.72f))

        fun outlineOf(look: Look): Int = Look.mix(look.colors[0], BLACK, 0.72f)

        private fun parse(d: String): Path? = try { PathParser.createPathFromPathData(d) } catch (e: RuntimeException) { null }

        private fun deg(rad: Float): Float = Math.toDegrees(rad.toDouble()).toFloat()

        private fun withAlpha(color: Int, a: Float): Int =
            (color and 0xFFFFFF) or ((((color ushr 24) * a).toInt().coerceIn(0, 255)) shl 24)

        private fun argb(a: Float, r: Int, g: Int, b: Int): Int =
            ((a * 255).toInt().coerceIn(0, 255) shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
    }
}
