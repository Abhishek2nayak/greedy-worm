package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Kitbash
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
        // A tube skin's body is one seamless tile wrapped along the worm (see tube()); these are the top and bottom of
        // its core band (outline to outline) as shares of the tile height. Zero for skins made of round pieces.
        val tubeTop: Float = 0f,
        val tubeBottom: Float = 0f,
        // Where the strip's first tile starts, in tile widths ahead of the head point (0 or negative), so a joint of a
        // plated tube lands exactly at the back edge of a head built from the same plates.
        val tubeStart: Float = 0f,
        // Colours of the living glow round the worm (GlowFx), head colour first; empty for no glow.
        val glow: IntArray = intArrayOf()
    )

    // [owned] sets made their own bitmaps (Studio repaints) and recycle them; others share the skins' own.
    class Set(val spec: Spec, val head: Bitmap, val bodies: Array<Bitmap>, val tail: Bitmap, val owned: Boolean = false)

    private val loaded = HashMap<Int, Set?>()
    private val m = Matrix()
    private val blit = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Studio worms built from parts, newest last; only a few are kept, since every colour change makes a new one.
    private val kits = LinkedHashMap<Kitbash, Set?>()

    fun get(look: Look): Set? {
        look.kitbash?.let { return kit(it) }
        val spec = SPECS[look.id] ?: return null
        return loaded.getOrPut(look.id) { load(spec) }
    }

    fun preload(looks: Iterable<Look>) {
        for (l in looks) get(l)
    }

    private fun kit(k: Kitbash): Set? {
        kits[k]?.let { return it }
        val h = SPECS[k.head] ?: return null
        val b = SPECS[k.body] ?: return null
        val t = SPECS[k.tail] ?: return null
        val head = get(Look.byId(k.head))?.head ?: return null
        val bodies = get(Look.byId(k.body))?.bodies ?: return null
        val tail = get(Look.byId(k.tail))?.tail ?: return null
        val spec = Spec(head = h.head, bodies = b.bodies, tail = t.tail, card = b.card, bodyCore = b.bodyCore,
            headNeckX = h.headNeckX, headLength = h.headLength, headBack = h.headBack, pieceGap = b.pieceGap,
            tailCoreX = t.tailCoreX, tailCoreR = t.tailCoreR, tubeTop = b.tubeTop, tubeBottom = b.tubeBottom, tubeStart = b.tubeStart,
            glow = if (k.hue == Kitbash.ORIGINAL) b.glow else IntArray(b.glow.size) { Recolor.color(b.glow[it], k.hue) })
        val set = if (k.hue == Kitbash.ORIGINAL) Set(spec, head, bodies, tail)
        else Set(spec, Recolor.copy(head, k.hue), Array(bodies.size) { Recolor.copy(bodies[it], k.hue) }, Recolor.copy(tail, k.hue), owned = true)
        while (kits.size >= MAX_KITS) {
            val oldest = kits.keys.first()
            kits.remove(oldest)?.let(::free)
        }
        kits[k] = set
        return set
    }

    private fun free(s: Set) {
        if (!s.owned) return
        s.head.recycle()
        s.tail.recycle()
        for (b in s.bodies) b.recycle()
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
        val away = awayAngle(n, xs, ys, rs)
        // Everything is laid tail first, so where the worm crosses itself the part nearer the head lies on top.
        place(c, tail, spec.tailCoreX * tail.width, tail.height * 0.5f, tailScale, away + PI, xs[last], ys[last])
        if (spec.tubeBottom > 0f) {
            tube(c, set, n, xs, ys, rs, idx)
            return
        }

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

    // Lays the tube tile along the body as a bent strip, one bitmap mesh per tile length, with the tile's right side
    // toward the head. The pattern is pinned to segment positions counted from the head, like the round pieces, so it
    // travels with the worm and stays put when a busy frame samples the body more coarsely.
    private fun tube(c: Canvas, set: Set, n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray, idx: IntArray) {
        val spec = set.spec
        val bmp = set.bodies[0]
        val tw = bmp.width.toFloat()
        val th = bmp.height.toFloat()
        val core = (spec.tubeBottom - spec.tubeTop) * th
        val mid = (spec.tubeTop + spec.tubeBottom) * 0.5f * th
        // Segments sit Tune.spacing(1) radii apart and the core band is two radii across.
        val perIdx = Tune.spacing(1f) * core * 0.5f
        val last = n - 1
        val end = (idx[last] - idx[0]) * perIdx
        val cols = TUBE_COLS
        val row = cols + 1
        var k = last - 1
        // Tiles that start ahead of the head point fold onto it; the head is drawn over that part anyway.
        val first = spec.tubeStart * tw
        if (end <= first) return
        // Laid tail first, like every other piece, so where the worm crosses itself the part nearer the head is on top.
        var tile = ceil((end - first) / tw).toInt() - 1
        while (tile >= 0) {
            val start = first + tile * tw
            // Bitmap column i sits (tw - i * tw / cols) tile pixels behind this chunk's start; walk head-ward so k only falls.
            for (i in 0..cols) {
                val f = (start + tw - i * tw / cols).coerceIn(0f, end) / perIdx + idx[0]
                while (k > 0 && idx[k] > f) k--
                val span = (idx[k + 1] - idx[k]).toFloat()
                val t = if (span > 0f) ((f - idx[k]) / span).coerceIn(0f, 1f) else 0f
                val x = xs[k] + (xs[k + 1] - xs[k]) * t
                val y = ys[k] + (ys[k + 1] - ys[k]) * t
                val r = rs[k] + (rs[k + 1] - rs[k]) * t
                // Forward direction, blended between the two points' own directions so bends stay smooth.
                var fx = ahead(xs, k, last) * (1f - t) + ahead(xs, k + 1, last) * t
                var fy = ahead(ys, k, last) * (1f - t) + ahead(ys, k + 1, last) * t
                val len = kotlin.math.sqrt(fx * fx + fy * fy)
                if (len > 1e-4f) { fx /= len; fy /= len } else { fx = 1f; fy = 0f }
                val s = 2f * r / core
                // The tile's downward side is to the right of forward on screen.
                val nx = -fy
                val ny = fx
                mesh[2 * i] = x - nx * mid * s
                mesh[2 * i + 1] = y - ny * mid * s
                mesh[2 * (row + i)] = x + nx * (th - mid) * s
                mesh[2 * (row + i) + 1] = y + ny * (th - mid) * s
            }
            c.drawBitmapMesh(bmp, cols, 1, mesh, 0, null, 0, blit)
            tile--
        }
    }

    // Which way the tail points. The last point may be only a sliver past the one before it while the tail is still
    // growing out, so step back until the two are far enough apart for the angle to be steady.
    private fun awayAngle(n: Int, xs: FloatArray, ys: FloatArray, rs: FloatArray): Float {
        val last = n - 1
        val minGap = rs[last] * 0.35f
        var k = last - 1
        while (k > 0 && Math.hypot((xs[last] - xs[k]).toDouble(), (ys[last] - ys[k]).toDouble()) < minGap) k--
        return atan2(ys[last] - ys[k], xs[last] - xs[k])
    }

    // Unnormalised direction toward the head at point j of a body sampled head-first.
    private fun ahead(v: FloatArray, j: Int, last: Int): Float = v[maxOf(j - 1, 0)] - v[minOf(j + 1, last)]

    private val mesh = FloatArray(2 * 2 * (TUBE_COLS + 1))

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
        for (k in kits.values) k?.let(::free)
        kits.clear()
    }

    companion object {
        private const val PI = 3.1415927f
        private const val MAX_KITS = 3
        private const val TUBE_COLS = 16 // mesh columns per tile length; enough for smooth bends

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
                0.304263f, 2.72904f, 0.572848f, 0.318709f,
                intArrayOf(0xFFFF3F60.toInt(), 0xFFFFE8BC.toInt())),
            32 to fitted(R.drawable.head_doodle_blue, R.drawable.body_doodle_blue, R.drawable.tail_doodle_blue, R.drawable.card_doodle_blue,
                0.333624f, 2.59119f, 0.664751f, 0.369732f,
                intArrayOf(0xFF27BCEE.toInt(), 0xFFD4F8FF.toInt())),
            33 to fitted(R.drawable.head_doodle_orange, R.drawable.body_doodle_orange, R.drawable.tail_doodle_orange, R.drawable.card_doodle_orange,
                0.377897f, 2.25396f, 0.613074f, 0.340989f,
                intArrayOf(0xFFFF6A1A.toInt(), 0xFFFFE4AB.toInt())),
            34 to fitted(R.drawable.head_geometric, R.drawable.body_geometric, R.drawable.tail_geometric, R.drawable.card_geometric,
                0.28918f, 2.67135f, 0.685149f, 0.380198f,
                intArrayOf(0xFF15DDE8.toInt(), 0xFF6230D9.toInt(), 0xFFFF729D.toInt())),
            35 to fitted(R.drawable.head_orange_crab, R.drawable.body_orange_crab, R.drawable.tail_orange_crab, R.drawable.card_orange_crab,
                0.3424f, 2.32558f, 0.603839f, 0.335951f,
                intArrayOf(0xFFFF831F.toInt(), 0xFFFFDA73.toInt())),
            36 to fitted(R.drawable.head_pink_python, R.drawable.body_pink_python, R.drawable.tail_pink_python, R.drawable.card_pink_python,
                0.250718f, 2.53418f, 0.637868f, 0.354779f,
                intArrayOf(0xFFFF4F9F.toInt(), 0xFFFFD4E5.toInt())),
            37 to fitted(R.drawable.head_retro_lcd, R.drawable.body_retro_lcd, R.drawable.tail_retro_lcd, R.drawable.card_retro_lcd,
                0.277228f, 1.82085f, 0.729958f, 0.405063f,
                intArrayOf(0xFFCEC146.toInt(), 0xFF9C9439.toInt())),
            38 to fitted(R.drawable.head_sharkbite, R.drawable.body_sharkbite, R.drawable.tail_sharkbite, R.drawable.card_sharkbite,
                0.281256f, 2.64256f, 0.676413f, 0.376218f,
                intArrayOf(0xFF85C5E8.toInt(), 0xFF387BB7.toInt())),
            39 to fitted(R.drawable.head_soldier_armor, R.drawable.body_soldier_armor, R.drawable.tail_soldier_armor, R.drawable.card_soldier_armor,
                0.330621f, 2.29083f, 0.685149f, 0.381188f,
                intArrayOf(0xFFACA773.toInt(), 0xFFFFBB39.toInt())),
            40 to fitted(R.drawable.head_magma_titan, R.drawable.body_magma_titan, R.drawable.tail_magma_titan, R.drawable.card_magma_titan,
                0.233061f, 2.47841f, 0.690583f, 0.383408f,
                intArrayOf(0xFFFF6A1A.toInt(), 0xFFFFB13D.toInt(), 0xFFE0281E.toInt())),
            41 to fitted(R.drawable.head_frost_wyrm, R.drawable.body_frost_wyrm, R.drawable.tail_frost_wyrm, R.drawable.card_frost_wyrm,
                0.499523f, 3.79978f, 0.508489f, 0.282683f,
                intArrayOf(0xFF7FE8FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF3D9BFF.toInt())),
            42 to fitted(R.drawable.head_piranha_commander, R.drawable.body_piranha_commander, R.drawable.tail_piranha_commander, R.drawable.card_piranha_commander,
                0.411638f, 3.67165f, 0.787611f, 0.438053f,
                intArrayOf(0xFFFF2A35.toInt(), 0xFFFFC23D.toInt(), 0xFF8A0F1A.toInt()), tubeTop = 0.088235f, tubeBottom = 0.911765f),
            43 to fitted(R.drawable.head_astro_mech, R.drawable.body_astro_mech, R.drawable.tail_astro_mech, R.drawable.card_astro_mech,
                0.483f, 4.66154f, 0.890294f, 0.365686f,
                intArrayOf(0xFF3DE8FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF1E9BFF.toInt()),
                tubeTop = 0.0775f, tubeBottom = 0.9275f, tubeStart = -0.114154f),
            44 to fitted(R.drawable.head_jungle_python, R.drawable.body_jungle_python, R.drawable.tail_jungle_python, R.drawable.card_jungle_python,
                0.341794f, 2.44251f, 0.817863f, 0.454466f,
                intArrayOf(0xFF6B7D3A.toInt(), 0xFFD4B86A.toInt(), 0xFF3A2A1A.toInt()),
                tubeTop = 0.0f, tubeBottom = 0.998145f),
            // Worms Zone style: the head is fitted by its neck band, not its skull, and its round front sits on the
            // head point, so head, body and tail are all exactly one body width across with no step between them.
            45 to fitted(R.drawable.head_sapphire_scale, R.drawable.body_sapphire_scale, R.drawable.tail_sapphire_scale, R.drawable.card_sapphire_scale,
                0.67834f, 2.61356f, 0.818966f, 0.454741f,
                intArrayOf(0xFF2E86F0.toInt(), 0xFF8FD2FF.toInt(), 0xFF1B3FC8.toInt()),
                tubeTop = 0f, tubeBottom = 1f)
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
        // [tubeTop] and [tubeBottom] are set for a tube body (prep_reference_skins.py TUBE) and left at 0 otherwise.
        private fun fitted(
            head: Int, body: Int, tail: Int, card: Int, neckX: Float, length: Float, tailX: Float, tailR: Float,
            glow: IntArray, tubeTop: Float = 0f, tubeBottom: Float = 0f, tubeStart: Float = 0f
        ) = Spec(head = head, bodies = intArrayOf(body), tail = tail, card = card, bodyCore = 0.962f,
            headNeckX = neckX, headLength = length, headBack = 0f, pieceGap = 0.9f,
            tailCoreX = tailX, tailCoreR = tailR, tubeTop = tubeTop, tubeBottom = tubeBottom, tubeStart = tubeStart, glow = glow)

        // How wide the skull is drawn, in body widths. Bigger made the head look like a helmet on a thin body.
        private const val HEAD_FIT = 1.1f

        fun card(res: Resources, look: Look): Bitmap? = SPECS[look.id]?.let { Art.load(res, it.card) }

        fun glow(look: Look): IntArray? {
            val k = look.kitbash
            if (k != null) {
                val g = SPECS[k.body]?.glow ?: return null
                return if (k.hue == Kitbash.ORIGINAL) g else IntArray(g.size) { Recolor.color(g[it], k.hue) }
            }
            return SPECS[look.id]?.glow?.takeIf { it.isNotEmpty() }
        }

        // Skins with painted parts the Skin Studio can mix: the shipping list only, so a Studio worm can never be
        // built from a head or tail that does not match a body.
        val PAINTED: List<Int> get() = Look.READY.filter { SPECS.containsKey(it) }

        // A painted skin's head, first body piece and tail images, for the Studio's part tiles.
        fun partImages(id: Int): IntArray? = SPECS[id]?.let { intArrayOf(it.head, it.bodies[0], it.tail) }
    }
}
