package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import com.greedyworm.snakebattle.sim.Aura
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Perk
import com.greedyworm.snakebattle.sim.Snake
import com.greedyworm.snakebattle.sim.Tune
import com.greedyworm.snakebattle.stage.Viewport
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class SnakePainter(res: Resources) {

    private val art = SnakeArt()
    private val sprites = SkinSprites(res)
    private val stickers = StickerArt(res)
    private val vectors = VectorSkin()
    private val both = Both()
    private val fx = GlowFx()
    private val palettes = HashMap<Look, IntArray>()

    private class Both : SnakeArt.RunHook {
        var a: SnakeArt.RunHook? = null
        var b: SnakeArt.RunHook? = null
        override fun under(hi: Int, lo: Int) { a?.under(hi, lo); b?.under(hi, lo) }
        override fun over(hi: Int, lo: Int) { a?.over(hi, lo); b?.over(hi, lo) }
    }
    private val xs = FloatArray(Tune.MAX_SEGMENTS + 1)
    private val ys = FloatArray(Tune.MAX_SEGMENTS + 1)
    private val rs = FloatArray(Tune.MAX_SEGMENTS + 1)
    private val idx = IntArray(Tune.MAX_SEGMENTS + 1)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        color = 0xE6FFFFFF.toInt()
        setShadowLayer(3f, 0f, 1f, 0xAA000000.toInt())
    }

    private val crownPath = Path()
    private val crownGold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFC83D.toInt() }
    private val crownBand = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE89A1C.toInt() }
    private val crownEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = 0xFF3A2400.toInt()
    }
    private val crownGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40FFD54F }
    private val gem = Paint(Paint.ANTI_ALIAS_FLAG)

    private class Ghost {
        var age = GHOST_LIFE
        var look = Look.byId(0)
        var total = 0
        var n = 0
        var heading = 0f
        var seed = 0
        val wx = FloatArray(GHOST_POINTS)
        val wy = FloatArray(GHOST_POINTS)
        val wr = FloatArray(GHOST_POINTS)
        val part = IntArray(GHOST_POINTS)
    }

    private val ghosts = Array(8) { Ghost() }
    private var nextGhost = 0

    fun draw(c: Canvas, s: Snake, v: Viewport, quality: Int, showName: Boolean, crowned: Boolean = false) {
        if (!s.alive || s.length < 2) return
        val r = s.radius
        val sr = r * v.scale
        if (sr < 0.4f) return
        if (!onScreen(s, v, r)) return

        val gapPx = Tune.spacing(r) * v.scale
        var stride = 1
        while (gapPx * stride < MIN_SAMPLE_PX) stride++
        // A slow frame may thin the samples, but only to every other segment: any sparser and a worm's beads,
        // 0.6 radii apart per segment, pull apart into a string of separate balls.
        stride = min(stride * quality, max(stride, 2))

        var n = 0
        var i = 0
        while (i < s.length) {
            put(n++, i, s, v)
            i += stride
        }
        if (idx[n - 1] != s.length - 1) put(n++, s.length - 1, s, v)

        paint(c, s.look, s.length, n, s.sprintGlow, s.heading, s.aim, s.aliveFor, s.id, s.aura)
        if (s.guarded) bubble(c, s, v, r)
        if (showName && sr > 5f) {
            tag.textSize = max(22f, sr * 0.9f)
            c.drawText(s.name, v.sx(s.hx), v.sy(s.hy) - sr * 2.1f, tag)
        }
        if (crowned) {
            // Floats above the name (or the head, when no name is shown) and stays upright whichever way the worm turns.
            val k = max(12f, sr * 0.95f)
            val bob = sin(s.aliveFor * 3f) * k * 0.12f
            val lift = if (showName && sr > 5f) sr * 2.1f + tag.textSize + k * 0.4f else sr * 1.9f
            crown(c, v.sx(s.hx), v.sy(s.hy) - lift + bob, k)
        }
    }

    private fun crown(c: Canvas, x: Float, y: Float, k: Float) {
        c.drawCircle(x, y - k * 0.55f, k * 1.45f, crownGlow)
        val p = crownPath
        p.reset()
        p.moveTo(x - k, y)
        p.lineTo(x - k * 1.05f, y - k * 0.95f)
        p.lineTo(x - k * 0.5f, y - k * 0.45f)
        p.lineTo(x, y - k * 1.25f)
        p.lineTo(x + k * 0.5f, y - k * 0.45f)
        p.lineTo(x + k * 1.05f, y - k * 0.95f)
        p.lineTo(x + k, y)
        p.close()
        crownEdge.strokeWidth = max(1.5f, k * 0.12f)
        c.drawPath(p, crownGold)
        c.drawRect(x - k, y - k * 0.24f, x + k, y, crownBand)
        c.drawPath(p, crownEdge)
        val tip = k * 0.15f
        gem.color = 0xFFFFF4C2.toInt()
        c.drawCircle(x - k * 1.05f, y - k * 0.95f, tip, gem)
        c.drawCircle(x, y - k * 1.25f, tip, gem)
        c.drawCircle(x + k * 1.05f, y - k * 0.95f, tip, gem)
        gem.color = 0xFFE8283C.toInt()
        c.drawCircle(x, y - k * 0.12f, k * 0.13f, gem)
        gem.color = 0xFF2EA8FF.toInt()
        c.drawCircle(x - k * 0.55f, y - k * 0.12f, k * 0.09f, gem)
        c.drawCircle(x + k * 0.55f, y - k * 0.12f, k * 0.09f, gem)
    }

    private fun paint(c: Canvas, look: Look, total: Int, n: Int, glow: Float, heading: Float, aim: Float, time: Float, seed: Int,
                      aura: Aura = Aura.NONE) {
        val vec = look.vec
        // A skin with painted head, body and tail pieces uses them whenever it is big enough on screen to read; its
        // code-drawn parts stay as the small-size fallback and lend it their glow colour.
        // A worn Glow FX replaces the skin's own glow and lights skins that have none.
        val worn = aura != Aura.NONE
        val shine = if (rs[0] < GLOW_MIN_PX) null else if (worn) aura.palette else palette(look)
        val sparks = shine != null && rs[0] >= SPARK_MIN_PX && (!worn || aura.sparks)
        if (worn && shine != null && look.vec == null && (rs[0] < SPRITE_MIN_PX || sprites.get(look) == null)) {
            // Drawn skins have no glow pass of their own, so the worn glow is laid under them here.
            fx.aura(c, shine, n, xs, ys, rs, idx, time, seed, glow)
            drawPlain(c, look, total, n, glow, heading, aim, time, seed)
            if (sparks) fx.sparks(c, shine, n, xs, ys, rs, idx, time, seed, glow)
            return
        }
        val pieces = if (rs[0] >= SPRITE_MIN_PX) sprites.get(look) else null
        if (pieces != null) {
            if (shine != null) fx.aura(c, shine, n, xs, ys, rs, idx, time, seed, glow)
            art.underlay(c, look, total, n, xs, ys, rs, glow, idx)
            sprites.body(c, pieces, n, xs, ys, rs, idx)
            sprites.head(c, pieces, xs[0], ys[0], rs[0], heading)
            if (sparks) fx.sparks(c, shine!!, n, xs, ys, rs, idx, time, seed, glow)
            return
        }
        if (vec != null) {
            val detail = rs[0] >= StickerArt.MIN_PX
            if (detail && shine != null) fx.aura(c, shine, n, xs, ys, rs, idx, time, seed, glow)
            val parts = look.parts
            var hook: SnakeArt.RunHook? = null
            if (detail) {
                vectors.begin(c, look, vec, xs, ys, rs, idx, n, time)
                hook = vectors
                // A Studio worm may wear an image pattern or fin alongside its code-drawn head.
                if (parts != null) {
                    stickers.begin(c, parts, xs, ys, rs, idx, n)
                    both.a = stickers
                    both.b = vectors
                    hook = both
                }
            }
            art.body(c, look, total, n, xs, ys, rs, idx, glow, time, hook)
            val head = vec.head
            if (head != null && detail) {
                vectors.head(c, look, vec, head, total, xs[0], ys[0], rs[0], heading, time, seed)
            } else {
                art.head(c, look, total, xs[0], ys[0], rs[0], heading, aim, time, seed, glow)
            }
            if (sparks && detail) fx.sparks(c, shine!!, n, xs, ys, rs, idx, time, seed, glow)
            return
        }
        val parts = look.parts
        if (parts != null) {
            val detail = rs[0] >= StickerArt.MIN_PX
            if (detail) stickers.begin(c, parts, xs, ys, rs, idx, n)
            art.body(c, look, total, n, xs, ys, rs, idx, glow, time, if (detail) stickers else null)
            val mask = parts.mask
            if (mask == null || !detail || !stickers.head(c, mask, xs[0], ys[0], rs[0], heading)) {
                art.head(c, look, total, xs[0], ys[0], rs[0], heading, aim, time, seed, glow)
            }
            return
        }
        val set = if (rs[0] >= SPRITE_MIN_PX) sprites.get(look) else null
        if (set == null) {
            art.body(c, look, total, n, xs, ys, rs, idx, glow, time)
            art.head(c, look, total, xs[0], ys[0], rs[0], heading, aim, time, seed, glow)
            return
        }
        art.underlay(c, look, total, n, xs, ys, rs, glow, idx)
        sprites.body(c, set, n, xs, ys, rs, idx)
        sprites.head(c, set, xs[0], ys[0], rs[0], heading)
    }

    // A skin with neither painted pieces nor code-drawn parts: sticker parts if it has them, else the drawn worm.
    private fun drawPlain(c: Canvas, look: Look, total: Int, n: Int, glow: Float, heading: Float, aim: Float, time: Float, seed: Int) {
        val parts = look.parts
        if (parts != null) {
            val detail = rs[0] >= StickerArt.MIN_PX
            if (detail) stickers.begin(c, parts, xs, ys, rs, idx, n)
            art.body(c, look, total, n, xs, ys, rs, idx, glow, time, if (detail) stickers else null)
            val mask = parts.mask
            if (mask == null || !detail || !stickers.head(c, mask, xs[0], ys[0], rs[0], heading)) {
                art.head(c, look, total, xs[0], ys[0], rs[0], heading, aim, time, seed, glow)
            }
            return
        }
        art.body(c, look, total, n, xs, ys, rs, idx, glow, time)
        art.head(c, look, total, xs[0], ys[0], rs[0], heading, aim, time, seed, glow)
    }

    fun preload(looks: Iterable<Look>) {
        sprites.preload(looks)
        stickers.preload(looks)
    }

    // The glow colours of a glowing skin: its painted set's own, or from its code-drawn parts; null for no glow.
    private fun palette(look: Look): IntArray? {
        palettes[look]?.let { return it.takeIf { p -> p.isNotEmpty() } }
        val vec = look.vec
        val p = SkinSprites.glow(look)
            ?: if (vec != null) intArrayOf(vec.glow, Look.mix(vec.glow, WHITE, 0.4f), Look.mix(look.colors[0], WHITE, 0.3f))
            else intArrayOf()
        palettes[look] = p
        return p.takeIf { it.isNotEmpty() }
    }

    fun release() {
        fx.release()
        sprites.release()
        stickers.release()
    }

    // Draws a worm from screen points laid head first one segment apart, for previews outside a round.
    fun preview(c: Canvas, look: Look, px: FloatArray, py: FloatArray, n: Int, r: Float, time: Float, aura: Aura = Aura.NONE) {
        val count = min(n, xs.size)
        if (count < 2) return
        for (k in 0 until count) {
            xs[k] = px[k]
            ys[k] = py[k]
            rs[k] = r
            idx[k] = k
        }
        val heading = atan2(py[0] - py[1], px[0] - px[1])
        paint(c, look, count, count, 0f, heading, heading, time, PREVIEW_SEED, aura)
    }

    private fun put(k: Int, i: Int, s: Snake, v: Viewport) {
        xs[k] = v.sx(s.bx[i])
        ys[k] = v.sy(s.by[i])
        rs[k] = s.radiusAt(i) * v.scale
        idx[k] = i
    }

    fun fallen(s: Snake) {
        if (s.length < 2) return
        val g = ghosts[nextGhost]
        nextGhost = (nextGhost + 1) % ghosts.size
        g.age = 0f
        g.look = s.look
        g.total = s.length
        g.heading = s.heading
        g.seed = s.id
        val stride = max(1, (s.length + GHOST_POINTS - 2) / (GHOST_POINTS - 1))
        var n = 0
        var i = 0
        while (i < s.length && n < GHOST_POINTS - 1) {
            g.wx[n] = s.bx[i]; g.wy[n] = s.by[i]; g.wr[n] = s.radiusAt(i); g.part[n] = i
            n++
            i += stride
        }
        val last = s.length - 1
        if (g.part[n - 1] != last) {
            g.wx[n] = s.bx[last]; g.wy[n] = s.by[last]; g.wr[n] = s.radiusAt(last); g.part[n] = last
            n++
        }
        g.n = n
    }

    fun tick(dt: Float) {
        for (g in ghosts) if (g.age < GHOST_LIFE) g.age += dt
    }

    fun clearGhosts() {
        for (g in ghosts) g.age = GHOST_LIFE
    }

    // A fallen snake swells and fades over half a second while its food scatters, instead of vanishing.
    fun drawGhosts(c: Canvas, v: Viewport) {
        for (g in ghosts) {
            if (g.age >= GHOST_LIFE || g.n < 2) continue
            var seen = false
            for (k in 0 until g.n) if (v.visible(g.wx[k], g.wy[k], g.wr[k] * 2f)) { seen = true; break }
            if (!seen) continue
            val t = g.age / GHOST_LIFE
            val swell = 1f + 0.35f * t
            val alpha = ((1f - t) * (1f - t) * 230f).toInt()
            for (k in 0 until g.n) {
                xs[k] = v.sx(g.wx[k]); ys[k] = v.sy(g.wy[k]); rs[k] = g.wr[k] * v.scale * swell; idx[k] = g.part[k]
            }
            c.saveLayerAlpha(0f, 0f, v.screenW, v.screenH, alpha)
            paint(c, g.look, g.total, g.n, 0f, g.heading, g.heading, 0.5f, g.seed)
            c.restore()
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

    private fun bubble(c: Canvas, s: Snake, v: Viewport, r: Float) {
        val sr = r * v.scale * 2.1f
        val left = s.shieldLeft
        val shielded = s.has(Perk.SHIELD)
        var a = (min(1f, left * 1.5f) * (if (shielded) 210f else 160f)).toInt()
        if (shielded && left < 1.5f && sin(s.aliveFor * 22f) < 0f) a /= 3
        val cx = v.sx(s.hx)
        val cy = v.sy(s.hy)
        fill.color = if (shielded) 0x4F4FE3FF else 0x2280E8FF
        fill.alpha = a / 4
        c.drawCircle(cx, cy, sr, fill)
        fill.alpha = 255
        ring.color = if (shielded) Perk.SHIELD.tint else 0xFF9BEBFF.toInt()
        ring.alpha = a
        ring.strokeWidth = max(2f, sr * (if (shielded) 0.1f else 0.07f))
        c.drawCircle(cx, cy, sr, ring)
    }

    private companion object {
        const val MIN_SAMPLE_PX = 2.5f
        const val SPRITE_MIN_PX = 3f
        // On-screen head radius from which a glowing skin shows its glow, and its sparks.
        const val GLOW_MIN_PX = 4f
        const val SPARK_MIN_PX = 7f
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GHOST_POINTS = 64
        const val GHOST_LIFE = 0.5f
        const val PREVIEW_SEED = 7
    }
}
