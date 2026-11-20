package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Tune
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

// Image-based skins: a head, repeating body pieces and a tail laid along the snake's path.
// Skins without an entry here keep the drawn look from SnakeArt.
class SkinSprites(private val res: Resources) {

    // Geometry is measured on the art canvas (see tools/prep_art.py, which keeps these canvases uncropped).
    class Spec(
        val head: Int,
        val bodies: IntArray,
        val tail: Int,
        val card: Int,
        val bodyCore: Float = 0.86f,
        val headNeckX: Float = 0.195f,
        val headLength: Float = 4.4f,
        val headBack: Float = 0.7f,
        val pieceGap: Float = 1.2f,
        val tailCoreX: Float = 0.767f,
        val tailCoreR: Float = 0.169f,
        // Colours of the living glow round the worm (GlowFx), head colour first; empty for no glow.
        val glow: IntArray = intArrayOf()
    )

    class Set(val spec: Spec, val head: Bitmap, val bodies: Array<Bitmap>, val tail: Bitmap)

    private val loaded = HashMap<Int, Set?>()
    private val m = Matrix()
    private val blit = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun get(look: Look): Set? {
        val spec = SPECS[look.id] ?: return null
        return loaded.getOrPut(look.id) { load(spec) }
    }

    fun preload(looks: Iterable<Look>) {
        for (l in looks) get(l)
    }

    private fun load(spec: Spec): Set? {
        val head = Art.load(res, spec.head) ?: return null
        val tail = Art.load(res, spec.tail) ?: return null
        val bodies = spec.bodies.map { Art.load(res, it) ?: return null }.toTypedArray()
        return Set(spec, head, bodies, tail)
    }

    fun body(c: Canvas, set: Set, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray) {
        val spec = set.spec
        val last = n - 1
        val tail = set.tail
        val tailScale = rs[last] / (spec.tailCoreR * tail.width)
        val away = atan2(ys[last] - ys[last - 1], xs[last] - xs[last - 1])
        place(c, tail, spec.tailCoreX * tail.width, tail.height * 0.5f, tailScale, away + PI, xs[last], ys[last])

        // Pieces sit about 1.2 radii apart, so each scale ball and its frills read separately instead of merging.
        // They are pinned to fixed places along the body (every `gap` segments from the head) and slid between
        // whichever points were sampled, so a crowded, slow frame that samples the body more coarsely still shows
        // every piece instead of dropping some.
        val gap = spec.pieceGap / Tune.spacing(1f)
        var j = ceil(idx[last] / gap).toInt() - 1
        for (k in last downTo 1) {
            val a = idx[k]
            val b = idx[k - 1]
            val span = (a - b).toFloat()
            if (span <= 0f) continue
            val dx = xs[k - 1] - xs[k]
            val dy = ys[k - 1] - ys[k]
            val ahead = atan2(dy, dx)
            while (j >= 0 && j * gap >= b) {
                val t = (a - j * gap) / span
                val r = rs[k] + (rs[k - 1] - rs[k]) * t
                val bmp = set.bodies[j % set.bodies.size]
                place(c, bmp, bmp.width * 0.5f, bmp.height * 0.5f, r * 2f / (spec.bodyCore * bmp.width), ahead, xs[k] + dx * t, ys[k] + dy * t)
                j--
            }
        }
    }

    fun head(c: Canvas, set: Set, x: Float, y: Float, r: Float, heading: Float) {
        val spec = set.spec
        val bmp = set.head
        val scale = r * spec.headLength / bmp.width
        val bx = x - cos(heading) * r * spec.headBack
        val by = y - sin(heading) * r * spec.headBack
        place(c, bmp, spec.headNeckX * bmp.width, bmp.height * 0.5f, scale, heading, bx, by)
    }

    private fun place(c: Canvas, b: Bitmap, ax: Float, ay: Float, scale: Float, angle: Float, x: Float, y: Float) {
        m.reset()
        m.postTranslate(-ax, -ay)
        m.postScale(scale, scale)
        m.postRotate(Math.toDegrees(angle.toDouble()).toFloat())
        m.postTranslate(x, y)
        c.drawBitmap(b, m, blit)
    }

    fun release() {
        for (s in loaded.values) {
            if (s == null) continue
            s.head.recycle()
            s.tail.recycle()
            for (b in s.bodies) b.recycle()
        }
        loaded.clear()
    }

    companion object {
        private const val PI = 3.1415927f

        private val SPECS: Map<Int, Spec> = mapOf(
            10 to Spec(
                head = R.drawable.head_fire_dragon,
                bodies = intArrayOf(R.drawable.body_fire_dragon_1, R.drawable.body_fire_dragon_2),
                tail = R.drawable.tail_fire_dragon,
                card = R.drawable.card_fire_dragon,
                glow = intArrayOf(0xFFFF5A1F.toInt(), 0xFFFFB13D.toInt(), 0xFFE0281E.toInt())
            ),
            // Doomsday: lava-cracked head, body and tail drawn in PixelLab, matching pieces from one reference, so the
            // head reads as the front of the same worm rather than something it wears. See art/skins/doomsday/.
            19 to Spec(
                head = R.drawable.head_doomsday,
                bodies = intArrayOf(R.drawable.body_doomsday_1, R.drawable.body_doomsday_2),
                tail = R.drawable.tail_doomsday,
                card = R.drawable.skin_doomsday_card,
                bodyCore = 0.89f,
                headNeckX = 0.117f,
                headLength = 4.3f * HEAD_FIT / 1.44f, // skull (horns aside) is 1.44 body widths at 4.3
                headBack = 1.4f,
                pieceGap = 0.9f,
                tailCoreX = 0.734f,
                tailCoreR = 0.203f,
                glow = intArrayOf(0xFFFF2A1A.toInt(), 0xFFFF7B2E.toInt(), 0xFFB3120A.toInt())
            ),
            // PixelLab sets from art/skins/pixellab/, cut by the same steps: the neck's outline trimmed and faded so the
            // head flows out of the body, and the skull drawn only a touch wider than the body so head and body match.
            9 to pixel(R.drawable.head_galaxy, R.drawable.body_galaxy, R.drawable.tail_galaxy, R.drawable.card_galaxy,
                0.021f, 2.967f, 1.292f, 0.766f, 0.23f,
                intArrayOf(0xFFB04DFF.toInt(), 0xFFFF4FD8.toInt(), 0xFF5B5BFF.toInt(), 0xFF3DE8FF.toInt())),
            25 to pixel(R.drawable.head_bijli, R.drawable.body_bijli, R.drawable.tail_bijli, R.drawable.card_bijli,
                0.023f, 2.911f, 1.272f, 0.76f, 0.236f,
                intArrayOf(0xFF3DE0FF.toInt(), 0xFF1E7BFF.toInt(), 0xFFB8F4FF.toInt())),
            29 to pixel(R.drawable.head_baby, R.drawable.body_baby, R.drawable.tail_baby, R.drawable.card_baby,
                0.021f, 3.226f, 1.31f, 0.765f, 0.231f,
                intArrayOf(0xFF7CC8FF.toInt(), 0xFFFFB3D1.toInt(), 0xFFFFFFFF.toInt())),
            30 to pixel(R.drawable.head_surya, R.drawable.body_surya, R.drawable.tail_surya, R.drawable.card_surya,
                0.02f, 3.639f, 1.44f, 0.831f, 0.165f,
                intArrayOf(0xFFFFC21F.toInt(), 0xFFFF7A1A.toInt(), 0xFFFFE680.toInt())),
            // Reference triplets, fitted by tools/prep_reference_skins.py (numbers in art/skins/reference_specs.json):
            // the skull is SKULL_FIT body widths wide and sits on the head point, long snouts and tails are shortened.
            31 to fitted(R.drawable.head_cherry_racer, R.drawable.body_cherry_racer, R.drawable.tail_cherry_racer, R.drawable.card_cherry_racer,
                0.304263f, 2.729038f, 0.876018f, 0.273826f,
                intArrayOf(0xFFFF3F60.toInt(), 0xFFFFE8BC.toInt())),
            32 to fitted(R.drawable.head_doodle_blue, R.drawable.body_doodle_blue, R.drawable.tail_doodle_blue, R.drawable.card_doodle_blue,
                0.333624f, 2.591186f, 0.87006f, 0.271831f,
                intArrayOf(0xFF27BCEE.toInt(), 0xFFD4F8FF.toInt())),
            33 to fitted(R.drawable.head_doodle_orange, R.drawable.body_doodle_orange, R.drawable.tail_doodle_orange, R.drawable.card_doodle_orange,
                0.377897f, 2.253956f, 0.87295f, 0.272984f,
                intArrayOf(0xFFFF6A1A.toInt(), 0xFFFFE4AB.toInt())),
            34 to fitted(R.drawable.head_geometric, R.drawable.body_geometric, R.drawable.tail_geometric, R.drawable.card_geometric,
                0.28918f, 2.671351f, 0.864449f, 0.270042f,
                intArrayOf(0xFF15DDE8.toInt(), 0xFF6230D9.toInt(), 0xFFFF729D.toInt())),
            35 to fitted(R.drawable.head_orange_crab, R.drawable.body_orange_crab, R.drawable.tail_orange_crab, R.drawable.card_orange_crab,
                0.3424f, 2.325581f, 0.87123f, 0.272277f,
                intArrayOf(0xFFFF831F.toInt(), 0xFFFFDA73.toInt())),
            36 to fitted(R.drawable.head_pink_python, R.drawable.body_pink_python, R.drawable.tail_pink_python, R.drawable.card_pink_python,
                0.250718f, 2.534177f, 0.886067f, 0.276901f,
                intArrayOf(0xFFFF4F9F.toInt(), 0xFFFFD4E5.toInt())),
            37 to fitted(R.drawable.head_retro_lcd, R.drawable.body_retro_lcd, R.drawable.tail_retro_lcd, R.drawable.card_retro_lcd,
                0.277228f, 1.820845f, 0.878588f, 0.274678f,
                intArrayOf(0xFFCEC146.toInt(), 0xFF9C9439.toInt())),
            38 to fitted(R.drawable.head_sharkbite, R.drawable.body_sharkbite, R.drawable.tail_sharkbite, R.drawable.card_sharkbite,
                0.281256f, 2.642562f, 0.873806f, 0.272984f,
                intArrayOf(0xFF85C5E8.toInt(), 0xFF387BB7.toInt())),
            39 to fitted(R.drawable.head_soldier_armor, R.drawable.body_soldier_armor, R.drawable.tail_soldier_armor, R.drawable.card_soldier_armor,
                0.330621f, 2.290832f, 0.820842f, 0.256667f,
                intArrayOf(0xFFACA773.toInt(), 0xFFFFBB39.toInt()))
        )

        // [neckLength] is the head image's width in body radii when its neck is exactly as wide as the body.
        // [skull] is the widest part of the head (spikes, rays and ears aside) over the neck, measured on the image.
        private fun pixel(
            head: Int, body: Int, tail: Int, card: Int, neckX: Float, neckLength: Float, skull: Float,
            tailX: Float, tailR: Float,
            glow: IntArray
        ) = Spec(head = head, bodies = intArrayOf(body), tail = tail, card = card, bodyCore = 0.962f,
            headNeckX = neckX, headLength = neckLength * HEAD_FIT / skull, headBack = 0f, pieceGap = 0.9f,
            tailCoreX = tailX, tailCoreR = tailR, glow = glow)

        // A fitted head: [neckX] is its skull centre across the image, [length] the image width in body radii.
        private fun fitted(
            head: Int, body: Int, tail: Int, card: Int, neckX: Float, length: Float, tailX: Float, tailR: Float,
            glow: IntArray
        ) = Spec(head = head, bodies = intArrayOf(body), tail = tail, card = card, bodyCore = 0.962f,
            headNeckX = neckX, headLength = length, headBack = 0f, pieceGap = 0.9f,
            tailCoreX = tailX, tailCoreR = tailR, glow = glow)

        // How wide the skull is drawn, in body widths. Bigger made the head look like a helmet on a thin body.
        private const val HEAD_FIT = 1.1f

        fun card(res: Resources, look: Look): Bitmap? = SPECS[look.id]?.let { Art.load(res, it.card) }

        fun glow(look: Look): IntArray? = SPECS[look.id]?.glow?.takeIf { it.isNotEmpty() }
    }
}
