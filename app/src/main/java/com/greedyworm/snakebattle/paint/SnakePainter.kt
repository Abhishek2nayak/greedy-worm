package com.greedyworm.snakebattle.paint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Snake
import com.greedyworm.snakebattle.stage.Viewport
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class SnakePainter {

    private val discPx = 64
    private val discs = HashMap<Int, Bitmap>()
    private val blit = Paint(Paint.FILTER_BITMAP_FLAG)
    private val rect = RectF()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        color = 0xE6FFFFFF.toInt()
        setShadowLayer(3f, 0f, 1f, 0xAA000000.toInt())
    }

    private fun disc(color: Int): Bitmap = discs[color] ?: makeDisc(color)

    private fun makeDisc(color: Int): Bitmap {
        if (discs.size >= DISC_CACHE) discs.clear()
        val b = Bitmap.createBitmap(discPx, discPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val r = discPx * 0.5f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            r * 0.72f, r * 0.62f, r * 1.15f,
            intArrayOf(Look.mix(color, 0xFFFFFFFF.toInt(), 0.35f), color, Look.mix(color, 0xFF000000.toInt(), 0.35f)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(r, r, r - 0.5f, p)
        discs[color] = b
        return b
    }

    fun draw(c: Canvas, s: Snake, v: Viewport, quality: Int, showName: Boolean) {
        if (!s.alive || s.length < 2) return
        val r = s.radius * LOOK_SCALE
        val sr = r * v.scale
        if (sr < 0.4f) return
        if (!onScreen(s, v, r)) return

        val gapPx = s.radius * 0.6f * v.scale
        var stride = 1
        while (gapPx * stride < 1.6f) stride++
        stride *= quality

        fill.color = 0x40000000
        var i = s.length - 1
        i -= i % stride
        while (i >= 0) {
            val x = s.bx[i]
            val y = s.by[i]
            if (v.visible(x, y, r * 1.4f)) {
                c.drawCircle(v.sx(x) + sr * 0.18f, v.sy(y) + sr * 0.3f, sr * 1.02f, fill)
            }
            i -= stride * 2
        }

        if (s.sprintGlow > 0.02f) {
            fill.color = Look.mix(s.look.colorAt(0, s.length), 0xFFFFFFFF.toInt(), 0.5f)
            fill.alpha = (90f * s.sprintGlow).toInt()
            var k = 0
            val step = max(1, s.length / 30)
            while (k < s.length) {
                if (v.visible(s.bx[k], s.by[k], r * 1.6f)) c.drawCircle(v.sx(s.bx[k]), v.sy(s.by[k]), sr * 1.45f, fill)
                k += step
            }
            fill.alpha = 255
        }

        i = s.length - 1
        i -= i % stride
        while (i >= 1) {
            segment(c, s, v, i, r)
            i -= stride
        }
        segment(c, s, v, 0, r * 1.08f)
        face(c, s, v, r)
        if (s.guarded) bubble(c, s, v, r)
        if (showName && sr > 5f) {
            tag.textSize = max(22f, sr * 0.9f)
            c.drawText(s.name, v.sx(s.hx), v.sy(s.hy) - sr * 2.1f, tag)
        }
    }

    private fun onScreen(s: Snake, v: Viewport, r: Float): Boolean {
        var x0 = Float.MAX_VALUE
        var x1 = -Float.MAX_VALUE
        var y0 = Float.MAX_VALUE
        var y1 = -Float.MAX_VALUE
        val step = max(1, s.length / 24)
        var i = 0
        while (i < s.length) {
            x0 = min(x0, s.bx[i]); x1 = max(x1, s.bx[i])
            y0 = min(y0, s.by[i]); y1 = max(y1, s.by[i])
            i += step
        }
        x0 = min(x0, s.bx[s.length - 1]); x1 = max(x1, s.bx[s.length - 1])
        y0 = min(y0, s.by[s.length - 1]); y1 = max(y1, s.by[s.length - 1])
        val pad = r * 2f + 40f
        return !(x1 + pad < v.left || x0 - pad > v.right || y1 + pad < v.top || y0 - pad > v.bottom)
    }

    private fun segment(c: Canvas, s: Snake, v: Viewport, i: Int, r: Float) {
        val x = s.bx[i]
        val y = s.by[i]
        if (!v.visible(x, y, r)) return
        val beat = 1f + 0.035f * sin(s.pulse - i * 0.45f)
        val sr = r * beat * v.scale
        val px = v.sx(x)
        val py = v.sy(y)
        rect.set(px - sr, py - sr, px + sr, py + sr)
        c.drawBitmap(disc(s.look.colorAt(i, s.length)), null, rect, blit)
    }

    private fun face(c: Canvas, s: Snake, v: Viewport, r: Float) {
        val sr = r * v.scale
        if (sr < 2.5f) return
        val hx = v.sx(s.hx)
        val hy = v.sy(s.hy)
        val fx = cos(s.heading)
        val fy = sin(s.heading)
        val gx = cos(s.aim)
        val gy = sin(s.aim)
        val eye = sr * 0.38f
        for (side in intArrayOf(-1, 1)) {
            val ex = hx + fx * sr * 0.38f - fy * sr * 0.46f * side
            val ey = hy + fy * sr * 0.38f + fx * sr * 0.46f * side
            fill.color = 0xFFFFFFFF.toInt()
            c.drawCircle(ex, ey, eye, fill)
            fill.color = 0xFF14101F.toInt()
            c.drawCircle(ex + gx * eye * 0.4f, ey + gy * eye * 0.4f, eye * 0.55f, fill)
            if (eye > 4f) {
                fill.color = 0xFFFFFFFF.toInt()
                c.drawCircle(ex + gx * eye * 0.25f - eye * 0.12f, ey + gy * eye * 0.25f - eye * 0.18f, eye * 0.18f, fill)
            }
        }
    }

    private fun bubble(c: Canvas, s: Snake, v: Viewport, r: Float) {
        val sr = r * v.scale * 2.1f
        val a = (min(1f, s.guard * 1.5f) * 160f).toInt()
        fill.color = 0x2280E8FF
        fill.alpha = a / 4
        c.drawCircle(v.sx(s.hx), v.sy(s.hy), sr, fill)
        fill.alpha = 255
        ring.color = 0xFF9BEBFF.toInt()
        ring.alpha = a
        ring.strokeWidth = max(2f, sr * 0.07f)
        c.drawCircle(v.sx(s.hx), v.sy(s.hy), sr, ring)
    }

    fun release() {
        for (b in discs.values) if (!b.isRecycled) b.recycle()
        discs.clear()
    }

    private companion object {
        const val LOOK_SCALE = 1.3f
        const val DISC_CACHE = 320
    }
}
