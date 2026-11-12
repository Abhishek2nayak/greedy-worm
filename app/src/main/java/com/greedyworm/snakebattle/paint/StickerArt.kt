package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Fin
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Mask
import com.greedyworm.snakebattle.sim.Motif
import com.greedyworm.snakebattle.sim.Parts
import com.greedyworm.snakebattle.sim.Tune
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// Image parts worn over a drawn body (sim/Sticker.kt). SnakeArt finishes the tube a short run at a time from the tail,
// calling under() before each run and over() after it, so side fins tuck beneath their own run, motifs print on top of
// it, and where the worm crosses itself the part nearer the head covers the other part's stickers too.
class StickerArt(private val res: Resources) : SnakeArt.RunHook {

    // A head image with its neck measured: the neck's left edge, its centre line and its height, in bitmap pixels.
    private class Head(val bmp: Bitmap, val neckX: Float, val neckY: Float, val neckH: Float)

    private val heads = HashMap<Mask, Head?>()
    private val motifs = HashMap<Motif, Bitmap?>()
    private val fins = HashMap<Fin, Bitmap?>()
    private val tints = HashMap<Int, Paint>()
    private val plain = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val m = Matrix()

    private var parts: Parts = Parts()
    private var xs = FloatArray(0)
    private var ys = FloatArray(0)
    private var rs = FloatArray(0)
    private var idx = IntArray(0)
    private var c: Canvas? = null
    private var lastSeg = 0f

    fun begin(c: Canvas, parts: Parts, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray, n: Int) {
        this.c = c
        this.parts = parts
        this.xs = xs
        this.ys = ys
        this.rs = rs
        this.idx = idx
        lastSeg = idx[n - 1] - TAIL_SKIP
    }

    override fun under(hi: Int, lo: Int) {
        val fin = parts.fin ?: return
        if (fin.onTop) return
        val bmp = finOf(fin) ?: return
        val canvas = c ?: return
        val paint = tint(parts.finColor)
        val gap = fin.gap / Tune.spacing(1f)
        along(hi, lo, gap, gap * 0.5f) { x, y, r, a ->
            val nx = -sin(a)
            val ny = cos(a)
            val scale = fin.length * r / bmp.width
            for (side in SIDES) {
                val flip = if (fin.curl == 0) 1f else -side * fin.curl
                place(canvas, bmp, 0f, bmp.height * 0.5f, scale, flip, a + side * (HALF_PI + fin.sweep),
                    x + nx * side * r * FIN_ROOT, y + ny * side * r * FIN_ROOT, paint)
            }
        }
    }

    override fun over(hi: Int, lo: Int) {
        val canvas = c ?: return
        val motif = parts.motif
        if (motif != null) {
            val bmp = motifOf(motif)
            if (bmp != null) {
                val paint = tint(parts.motifColor)
                along(hi, lo, motif.gap / Tune.spacing(1f), 0f) { x, y, r, a ->
                    val scale = minOf(MOTIF_W * r / bmp.width, MOTIF_H * r / bmp.height) * motif.size
                    place(canvas, bmp, bmp.width * 0.5f, bmp.height * 0.5f, scale, 1f, a, x, y, paint)
                }
            }
        }
        val fin = parts.fin ?: return
        if (!fin.onTop) return
        val bmp = finOf(fin) ?: return
        val paint = tint(parts.finColor)
        val gap = fin.gap / Tune.spacing(1f)
        along(hi, lo, gap, gap * 0.5f) { x, y, r, a ->
            // Along the spine with the point trailing back, the base just ahead of the sample.
            place(canvas, bmp, 0f, bmp.height * 0.5f, fin.length * r / bmp.width, 1f, a + PI,
                x + cos(a) * r * 0.4f, y + sin(a) * r * 0.4f, paint)
        }
    }

    // Calls [put] at every place a part sits in samples hi..lo: every [gap] segments from the head, starting at
    // [offset]. Places are pinned to body segments, not to samples, so the stickers ride the body instead of sliding
    // along it as the sampling changes from frame to frame.
    private inline fun along(hi: Int, lo: Int, gap: Float, offset: Float, put: (Float, Float, Float, Float) -> Unit) {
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
                        atan2(ys[k - 1] - ys[k], xs[k - 1] - xs[k])
                    )
                }
                j++
            }
        }
    }

    // Draws the head with its neck tucked into the body just behind (x, y). False when the art couldn't be loaded,
    // so the caller can fall back to a drawn head.
    fun head(c: Canvas, mask: Mask, x: Float, y: Float, r: Float, heading: Float): Boolean {
        val h = headOf(mask) ?: return false
        val scale = 2f * r * mask.neckFit / h.neckH
        val back = r * NECK_BACK
        place(c, h.bmp, h.neckX, h.neckY, scale, 1f, heading, x - cos(heading) * back, y - sin(heading) * back, plain)
        return true
    }

    fun preload(looks: Iterable<Look>) {
        for (l in looks) {
            val p = l.parts ?: continue
            p.mask?.let { headOf(it) }
            p.motif?.let { motifOf(it) }
            p.fin?.let { finOf(it) }
        }
    }

    fun release() {
        for (h in heads.values) h?.bmp?.recycle()
        for (b in motifs.values) b?.recycle()
        for (b in fins.values) b?.recycle()
        heads.clear()
        motifs.clear()
        fins.clear()
    }

    private fun place(c: Canvas, b: Bitmap, ax: Float, ay: Float, scale: Float, flipY: Float, angle: Float, x: Float, y: Float, p: Paint) {
        m.reset()
        m.postTranslate(-ax, -ay)
        m.postScale(scale, scale * flipY)
        m.postRotate(Math.toDegrees(angle.toDouble()).toFloat())
        m.postTranslate(x, y)
        c.drawBitmap(b, m, p)
    }

    // White art multiplied by the colour: white takes the colour, grey shading darkens it, black outlines stay black.
    private fun tint(color: Int): Paint = tints.getOrPut(color) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY)
        }
    }

    private fun headOf(mask: Mask): Head? = heads.getOrPut(mask) { Art.load(res, headRes(mask))?.let { measure(it) } }

    private fun motifOf(motif: Motif): Bitmap? = motifs.getOrPut(motif) { Art.load(res, motifRes(motif)) }

    private fun finOf(fin: Fin): Bitmap? = fins.getOrPut(fin) { Art.load(res, finRes(fin)) }

    // The art is cropped to its outline, so the neck starts at the first opaque column; its height is read a couple
    // of pixels in, past the outline's anti-aliased edge.
    private fun measure(b: Bitmap): Head? {
        var left = 0
        while (left < b.width && !opaqueColumn(b, left)) left++
        if (left >= b.width) return null
        val x = minOf(b.width - 1, left + max(2, b.width / 50))
        var top = 0
        while (top < b.height && alpha(b, x, top) < 128) top++
        var bottom = b.height - 1
        while (bottom > top && alpha(b, x, bottom) < 128) bottom--
        if (bottom <= top) return null
        return Head(b, left.toFloat(), (top + bottom) * 0.5f, (bottom - top + 1).toFloat())
    }

    private fun opaqueColumn(b: Bitmap, x: Int): Boolean {
        var y = 0
        while (y < b.height) {
            if (alpha(b, x, y) >= 128) return true
            y += 2
        }
        return false
    }

    private fun alpha(b: Bitmap, x: Int, y: Int): Int = b.getPixel(x, y) ushr 24

    companion object {
        // Below this body radius on screen the stickers are too small to read, so only the drawn body shows.
        const val MIN_PX = 3f

        private const val PI = 3.1415927f
        private const val HALF_PI = PI / 2f
        private val SIDES = floatArrayOf(-1f, 1f)
        private const val HEAD_SKIP = 2.5f
        private const val TAIL_SKIP = 1f
        private const val NECK_BACK = 0.9f
        private const val FIN_ROOT = 0.55f
        private const val MOTIF_W = 1.75f
        private const val MOTIF_H = 1.25f

        private fun headRes(m: Mask): Int = when (m) {
            Mask.DOOM -> R.drawable.skin_doomsday_head
            Mask.BULLET -> R.drawable.skin_arrow_rush_head
            Mask.AUTO -> R.drawable.skin_jugaad_auto_head
            Mask.CRICKET -> R.drawable.skin_six_hitter_head
        }

        fun motifRes(m: Motif): Int = when (m) {
            Motif.CRACK -> R.drawable.skin_doomsday_motif
            Motif.CHEVRON -> R.drawable.skin_arrow_rush_motif
            Motif.MARIGOLD -> R.drawable.skin_jugaad_auto_motif
            Motif.BALL -> R.drawable.skin_six_hitter_motif
        }

        fun finRes(f: Fin): Int = when (f) {
            Fin.RIDGE -> R.drawable.skin_doomsday_edge
            Fin.BLADE -> R.drawable.skin_arrow_rush_edge
            Fin.NIMBU -> R.drawable.skin_jugaad_auto_edge
            Fin.BAT -> R.drawable.skin_six_hitter_edge
        }

        // The shop picture for a sticker skin: its poster, or its head where there is no poster yet.
        fun card(res: Resources, look: Look): Bitmap? = if (look.id == Look.CUSTOM_ID) null else when (look.parts?.mask) {
            Mask.DOOM -> Art.load(res, R.drawable.skin_doomsday_card)
            Mask.BULLET -> Art.load(res, R.drawable.skin_arrow_rush_card)
            Mask.AUTO -> Art.load(res, R.drawable.skin_jugaad_auto_card)
            Mask.CRICKET -> Art.load(res, R.drawable.skin_six_hitter_head)
            null -> null
        }
    }
}
