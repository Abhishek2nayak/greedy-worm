package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.sim.Arena
import com.greedyworm.snakebattle.sim.Morsel
import com.greedyworm.snakebattle.sim.Perk
import com.greedyworm.snakebattle.sim.Treat
import com.greedyworm.snakebattle.sim.Tune
import com.greedyworm.snakebattle.stage.Viewport
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class PelletPainter(res: Resources) {

    private val foods: Array<Bitmap?> = Array(Art.FOODS.size) { Art.load(res, Art.FOODS[it]) }
    private val flasks: Array<Bitmap?> = Array(Perk.ALL.size) { Art.flask(res, Perk.ALL[it]) }
    private val treats: Array<Bitmap?> = Array(Treat.ALL.size) { Art.treat(res, Treat.ALL[it]) }
    private val coin: Bitmap? = Art.load(res, R.drawable.coin)
    private val glow: Bitmap? = Art.load(res, R.drawable.drop_glow)

    private val blit = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    private class Flight {
        var active = false
        var x = 0f
        var y = 0f
        var who = -1
        var morsel = Morsel.FOOD
        var art = 0
        var worth = 0f
        var t = 0f
    }

    private val flights = Array(96) { Flight() }
    private var nextFlight = 0

    fun launch(x: Float, y: Float, who: Int, morsel: Morsel, art: Int, worth: Float) {
        val f = flights[nextFlight]
        nextFlight = (nextFlight + 1) % flights.size
        f.active = true
        f.x = x
        f.y = y
        f.who = who
        f.morsel = morsel
        f.art = art
        f.worth = worth
        f.t = 0f
    }

    fun tick(dt: Float) {
        for (f in flights) if (f.active) {
            f.t += dt
            if (f.t >= FLIGHT_TIME) f.active = false
        }
    }

    fun clear() {
        for (f in flights) f.active = false
    }

    fun draw(c: Canvas, arena: Arena, v: Viewport) {
        val pantry = arena.pantry
        val now = arena.clock
        val reach = max(v.right - v.left, v.bottom - v.top) * 0.75f + 120f
        pantry.forEachNear(v.cx, v.cy, reach) { i ->
            if (pantry.live[i]) {
                val kind = pantry.kind(i)
                val x = pantry.x[i]
                val y = pantry.y[i]
                if (v.visible(x, y, 160f)) {
                    val age = now - pantry.bornAt[i]
                    var grow = min(1f, age / Tune.PELLET_GROW_IN)
                    val left = pantry.expireAt[i] - now
                    if (left < 2f) grow *= max(0f, left / 2f)
                    val bob = sin(now * 2.2f + pantry.wobble[i])
                    if (kind == Morsel.DROP) halo(c, v, x, y, sizeOf(kind, pantry.worth[i]) * 1.5f * grow, now + pantry.wobble[i])
                    if (kind == Morsel.FLASK && pantry.art[i] == Perk.FEAST10.ordinal) halo(c, v, x, y, 250f * grow, now * 2f)
                    if (kind == Morsel.TREAT) halo(c, v, x, y, sizeOf(kind, 0f) * 1.6f * grow, now + pantry.wobble[i])
                    item(c, v, kind, pantry.art[i], pantry.worth[i], x, y + bob * 3f, grow, bob * 6f, 255)
                }
            }
        }
        for (f in flights) {
            if (!f.active) continue
            val k = f.t / FLIGHT_TIME
            var tx = f.x
            var ty = f.y
            for (s in arena.snakes) if (s.id == f.who) {
                if (s.alive) { tx = s.hx; ty = s.hy }
                break
            }
            val x = f.x + (tx - f.x) * k
            val y = f.y + (ty - f.y) * k
            if (v.visible(x, y, 80f)) item(c, v, f.morsel, f.art, f.worth, x, y, 1f - k * 0.6f, 0f, ((1f - k) * 255f).toInt())
        }
    }

    private fun sizeOf(kind: Morsel, worth: Float): Float = when (kind) {
        Morsel.FOOD -> 46f + 6f * ln(worth + 1f)
        Morsel.DROP -> min(84f, 50f + 8f * ln(worth + 1f))
        Morsel.COIN -> 72f
        Morsel.FLASK -> 88f
        Morsel.TREAT -> 78f
    }

    private fun halo(c: Canvas, v: Viewport, x: Float, y: Float, size: Float, phase: Float) {
        val g = glow ?: return
        val s = size * 0.5f * (0.94f + 0.06f * sin(phase * 3f)) * v.scale
        if (s < 2f) return
        val px = v.sx(x)
        val py = v.sy(y)
        rect.set(px - s, py - s, px + s, py + s)
        blit.alpha = 200
        c.drawBitmap(g, null, rect, blit)
    }

    private fun item(c: Canvas, v: Viewport, kind: Morsel, art: Int, worth: Float, x: Float, y: Float, grow: Float, tilt: Float, alpha: Int) {
        val bmp = when (kind) {
            Morsel.FOOD, Morsel.DROP -> foods.getOrNull(art)
            Morsel.COIN -> coin
            Morsel.FLASK -> flasks.getOrNull(art)
            Morsel.TREAT -> treats.getOrNull(art)
        }
        val half = sizeOf(kind, worth) * 0.5f / Art.ITEM_FILL * grow * v.scale
        if (half < 0.8f) return
        val px = v.sx(x)
        val py = v.sy(y)
        if (bmp == null) {
            dot.color = when (kind) {
                Morsel.COIN -> 0xFFFFC83D.toInt()
                Morsel.FLASK -> Perk.ALL[art].tint
                else -> 0xFFFF8A65.toInt()
            }
            dot.alpha = alpha
            c.drawCircle(px, py, half * Art.ITEM_FILL, dot)
            return
        }
        blit.alpha = alpha
        rect.set(px - half, py - half, px + half, py + half)
        if (half > 4f && tilt != 0f) {
            c.save()
            c.rotate(tilt, px, py)
            c.drawBitmap(bmp, null, rect, blit)
            c.restore()
        } else {
            c.drawBitmap(bmp, null, rect, blit)
        }
    }

    fun release() {
        for (b in foods) b?.recycle()
        for (b in flasks) b?.recycle()
        for (b in treats) b?.recycle()
        coin?.recycle()
        glow?.recycle()
    }

    private companion object {
        const val FLIGHT_TIME = 0.14f
    }
}
