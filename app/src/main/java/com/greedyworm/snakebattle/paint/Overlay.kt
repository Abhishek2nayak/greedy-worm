package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.greedyworm.snakebattle.R
import com.greedyworm.snakebattle.Score
import com.greedyworm.snakebattle.sim.Arena
import com.greedyworm.snakebattle.sim.Mathx
import com.greedyworm.snakebattle.sim.Mode
import com.greedyworm.snakebattle.sim.Perk
import com.greedyworm.snakebattle.sim.RedZone
import com.greedyworm.snakebattle.sim.Tune
import com.greedyworm.snakebattle.stage.SteerPad
import com.greedyworm.snakebattle.stage.Viewport
import kotlin.math.max
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class Overlay(res: Resources) {

    val shelf = arrayOf(Perk.MAGNET, Perk.TURBO, Perk.EAGLE_EYE)

    private val badges: Array<Bitmap?> = Array(Perk.ALL.size) { Art.badge(res, Perk.ALL[it]) }
    private val coinArt = Art.load(res, R.drawable.coin)
    private val ringArt = Art.load(res, R.drawable.ui_ring)
    private val knobArt = Art.load(res, R.drawable.ui_dot)
    private val sprintArt = Art.load(res, R.drawable.ui_boost_chevrons)

    private val heavy = Typeface.create("sans-serif-black", Typeface.NORMAL)
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE; typeface = medium }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val blit = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val vignette = Paint()
    private val rect = RectF()
    private val path = Path()
    private val dash = DashPathEffect(floatArrayOf(28f, 22f), 0f)
    private var alarm = 0f

    var insetLeft = 0f
    var insetRight = 0f

    val buttonX = FloatArray(3)
    var buttonY = 0f
        private set
    var buttonR = 0f
        private set

    private val notes = Array(3) { "" }
    private val noteTime = FloatArray(3)
    private var banner = ""
    private var bannerTime = 0f
    private var streak = 0
    private var lastTakedown = -100f
    private var clock = 0f

    fun note(msg: String) {
        for (i in notes.size - 1 downTo 1) {
            notes[i] = notes[i - 1]
            noteTime[i] = noteTime[i - 1]
        }
        notes[0] = msg
        noteTime[0] = NOTE_SECONDS
    }

    fun takedown(victim: String) {
        streak = if (clock - lastTakedown < STREAK_WINDOW) streak + 1 else 1
        lastTakedown = clock
        note("You took down $victim!")
        val call = when (streak) {
            1 -> ""
            2 -> "DOUBLE TAKEDOWN!"
            3 -> "TRIPLE TAKEDOWN!"
            else -> "UNSTOPPABLE!"
        }
        if (call.isNotEmpty()) {
            banner = call
            bannerTime = BANNER_SECONDS
        }
    }

    private var flash = 0f

    fun redBlast() {
        flash = FLASH_SECONDS
    }

    fun boss(name: String) {
        banner = "BOSS INCOMING!"
        bannerTime = BANNER_SECONDS * 1.5f
        note("$name is hunting you! Take it down for +100 coins")
    }

    fun bossDown() {
        banner = "BOSS DOWN! +100"
        bannerTime = BANNER_SECONDS * 1.5f
    }

    fun zoneAlarm() {
        alarm = ALARM_SECONDS
        note("The zone is closing! Get inside the safe circle")
    }

    fun reset() {
        alarm = 0f
        flash = 0f
        for (i in notes.indices) { notes[i] = ""; noteTime[i] = 0f }
        banner = ""
        bannerTime = 0f
        streak = 0
        lastTakedown = -100f
    }

    fun tick(dt: Float) {
        clock += dt
        for (i in noteTime.indices) if (noteTime[i] > 0f) noteTime[i] -= dt
        if (bannerTime > 0f) bannerTime -= dt
        if (alarm > 0f) alarm -= dt
        if (flash > 0f) flash -= dt
    }

    fun draw(c: Canvas, a: Arena, v: Viewport, pad: SteerPad, stock: IntArray, countdown: Float) {
        val u = v.ui
        edgeWarning(c, a, v)
        zoneWarning(c, a, v, u)
        redWarning(c, a, v, u)
        scoreCard(c, a, v, u)
        topFive(c, a, v, u)
        minimap(c, a, v, u)
        modeCard(c, a, u)
        perkRow(c, a, v, u)
        shelfButtons(c, v, u, stock)
        notesAndBanner(c, v, u)
        controls(c, pad)
        if (countdown > 0f) countdownText(c, v, u, countdown)
    }

    private fun card(c: Canvas, l: Float, t: Float, r: Float, b: Float, u: Float) {
        rect.set(l, t, r, b)
        fill.color = 0xB31C1033.toInt()
        c.drawRoundRect(rect, 18f * u, 18f * u, fill)
        stroke.color = 0x40FFFFFF
        stroke.strokeWidth = 1.5f * u
        c.drawRoundRect(rect, 18f * u, 18f * u, stroke)
    }

    private fun scoreCard(c: Canvas, a: Arena, v: Viewport, u: Float) {
        val p = a.player
        val l = v.screenW / 2 - 110f * u
        val t = 12f * u
        card(c, l, t, l + 220f * u, t + 84f * u, u)
        text.typeface = medium
        text.textAlign = Paint.Align.LEFT
        text.textSize = 13f * u
        text.color = SOFT
        c.drawText("LENGTH", l + 16f * u, t + 26f * u, text)
        text.typeface = heavy
        text.textSize = 34f * u
        text.color = SUN
        c.drawText(Score.full(p.mass), l + 16f * u, t + 66f * u, text)

        val chipY = t + 96f * u
        val rankText = "#${a.playerRank} of ${a.ranking.size}"
        val coinText = p.coins.toString()
        val total = chipWidth(rankText, null, u) + 8f * u + chipWidth(coinText, coinArt, u)
        val start = v.screenW / 2 - total / 2
        val w1 = chip(c, start, chipY, rankText, null, u)
        chip(c, start + w1 + 8f * u, chipY, coinText, coinArt, u)
    }

    private fun chipWidth(label: String, icon: Bitmap?, u: Float): Float {
        text.typeface = medium
        text.textSize = 15f * u
        return text.measureText(label) + (if (icon != null) 24f * u else 0f) + 26f * u
    }

    private fun chip(c: Canvas, l: Float, t: Float, label: String, icon: Bitmap?, u: Float): Float {
        text.typeface = medium
        text.textSize = 15f * u
        text.textAlign = Paint.Align.LEFT
        val iconW = if (icon != null) 24f * u else 0f
        val w = text.measureText(label) + iconW + 26f * u
        val h = 32f * u
        rect.set(l, t, l + w, t + h)
        fill.color = 0x991C1033.toInt()
        c.drawRoundRect(rect, h / 2, h / 2, fill)
        if (icon != null) {
            val cx = l + 13f * u + 10f * u
            val cy = t + h / 2
            val half = 11f * u / Art.ITEM_FILL
            rect.set(cx - half, cy - half, cx + half, cy + half)
            blit.alpha = 255
            c.drawBitmap(icon, null, rect, blit)
        }
        text.color = WHITE
        c.drawText(label, l + 13f * u + iconW, t + h / 2 + 5.5f * u, text)
        return w
    }

    private fun topFive(c: Canvas, a: Arena, v: Viewport, u: Float) {
        val w = 230f * u
        val r = v.screenW - insetRight - 18f * u
        val l = r - w
        val t = 16f * u
        val rows = min(5, a.ranking.size)
        val inTop = a.playerRank <= 5
        val h = (44f + rows * 25f + (if (inTop) 0f else 30f)) * u
        card(c, l, t, r, t + h, u)
        crown(c, l + 24f * u, t + 22f * u, 10f * u)
        text.typeface = heavy
        text.textSize = 15f * u
        text.textAlign = Paint.Align.LEFT
        text.color = SUN
        c.drawText("TOP 5", l + 40f * u, t + 28f * u, text)
        var y = t + 54f * u
        for (i in 0 until rows) {
            val s = a.ranking[i]
            row(c, l, r, y, i + 1, if (s.isPlayer) "You" else s.name, s.mass, s.isPlayer, u)
            y += 25f * u
        }
        if (!inTop) {
            stroke.color = 0x33FFFFFF
            stroke.strokeWidth = 1f * u
            c.drawLine(l + 14f * u, y - 14f * u, r - 14f * u, y - 14f * u, stroke)
            row(c, l, r, y + 4f * u, a.playerRank, "You", a.player.mass, true, u)
        }
    }

    private fun row(c: Canvas, l: Float, r: Float, y: Float, rank: Int, name: String, mass: Float, mine: Boolean, u: Float) {
        text.typeface = if (mine) heavy else medium
        text.textSize = 14f * u
        text.color = if (mine) SUN else WHITE
        text.textAlign = Paint.Align.LEFT
        c.drawText("$rank", l + 16f * u, y, text)
        val shown = if (name.length > 14) name.take(13) + "…" else name
        c.drawText(shown, l + 44f * u, y, text)
        text.textAlign = Paint.Align.RIGHT
        c.drawText(Score.short(mass), r - 16f * u, y, text)
    }

    private fun crown(c: Canvas, x: Float, y: Float, s: Float) {
        path.reset()
        path.moveTo(x - s, y + s * 0.6f)
        path.lineTo(x - s, y - s * 0.4f)
        path.lineTo(x - s * 0.45f, y + s * 0.05f)
        path.lineTo(x, y - s * 0.8f)
        path.lineTo(x + s * 0.45f, y + s * 0.05f)
        path.lineTo(x + s, y - s * 0.4f)
        path.lineTo(x + s, y + s * 0.6f)
        path.close()
        fill.color = SUN
        c.drawPath(path, fill)
    }

    private fun minimap(c: Canvas, a: Arena, v: Viewport, u: Float) {
        val r = 74f * u
        val cx = insetLeft + 22f * u + r
        val cy = 18f * u + r
        fill.color = 0xB31C1033.toInt()
        c.drawCircle(cx, cy, r, fill)
        stroke.color = 0x66FF6B5A
        stroke.strokeWidth = 2f * u
        c.drawCircle(cx, cy, r, stroke)
        val k = r / Tune.ARENA_RADIUS

        if (a.player.has(Perk.RADAR)) {
            for (s in a.snakes) {
                if (!s.alive || s.isPlayer) continue
                fill.color = s.look.colors[0]
                c.drawCircle(cx + (s.hx - Tune.CENTER) * k, cy + (s.hy - Tune.CENTER) * k, max(1.5f * u, s.radius * k * 6f), fill)
            }
        }
        val lead = a.leader()
        if (lead != null && !lead.isPlayer) crown(c, cx + (lead.hx - Tune.CENTER) * k, cy + (lead.hy - Tune.CENTER) * k, 6f * u)
        val mega = a.megaFlask
        if (mega >= 0 && a.pantry.live[mega]) {
            val pulse = 4f * u + 2f * u * sin(clock * 6f)
            fill.color = Perk.FEAST10.tint
            c.drawCircle(cx + (a.pantry.x[mega] - Tune.CENTER) * k, cy + (a.pantry.y[mega] - Tune.CENTER) * k, pulse, fill)
        }
        val red = a.redZone
        if (red.showing) {
            fill.color = if (red.phase == RedZone.Phase.ARMED) 0xAAFF2D2D.toInt() else 0x66FF2D2D
            c.drawCircle(cx + (red.x - Tune.CENTER) * k, cy + (red.y - Tune.CENTER) * k, max(6f * u, red.r * k), fill)
        }
        val boss = a.snakes.getOrNull(a.bossId)
        if (boss != null && boss.alive) {
            val pulse = 4f * u + 1.5f * u * sin(clock * 8f)
            fill.color = 0xFFFF2D2D.toInt()
            c.drawCircle(cx + (boss.hx - Tune.CENTER) * k, cy + (boss.hy - Tune.CENTER) * k, pulse, fill)
            stroke.color = WHITE
            stroke.strokeWidth = 1.5f * u
            c.drawCircle(cx + (boss.hx - Tune.CENTER) * k, cy + (boss.hy - Tune.CENTER) * k, pulse, stroke)
        }
        if (a.mode == Mode.ZONE_ROYALE) {
            val z = a.zone
            if (!z.shrinking && !z.closed) {
                stroke.color = 0xCCFFFFFF.toInt()
                stroke.strokeWidth = 1.5f * u
                c.drawCircle(cx + (z.nextX - Tune.CENTER) * k, cy + (z.nextY - Tune.CENTER) * k, max(1.5f * u, z.nextR * k), stroke)
            }
            stroke.color = ZONE_RED
            stroke.strokeWidth = 2.5f * u
            c.drawCircle(cx + (z.x - Tune.CENTER) * k, cy + (z.y - Tune.CENTER) * k, max(1.5f * u, min(z.r, Tune.ARENA_RADIUS) * k), stroke)
        }
        val p = a.player
        val px = cx + (p.hx - Tune.CENTER) * k
        val py = cy + (p.hy - Tune.CENTER) * k
        fill.color = WHITE
        c.drawCircle(px, py, 4.5f * u, fill)
        stroke.color = SUN
        stroke.strokeWidth = 2f * u
        c.drawCircle(px, py, 7.5f * u, stroke)
    }

    private fun perkRow(c: Canvas, a: Arena, v: Viewport, u: Float) {
        val p = a.player
        var n = 0
        for (perk in Perk.ALL) if (p.has(perk)) n++
        if (n == 0) return
        val gap = 64f * u
        var x = v.screenW * 0.5f - (n - 1) * gap * 0.5f
        val y = v.screenH - 46f * u
        val r = 25f * u
        for (perk in Perk.ALL) {
            val left = p.perks[perk.ordinal]
            if (left <= 0f) continue
            fill.color = 0xCC1C1033.toInt()
            c.drawCircle(x, y, r, fill)
            stroke.color = 0x33FFFFFF
            stroke.strokeWidth = 4f * u
            c.drawCircle(x, y, r, stroke)
            stroke.color = perk.tint
            rect.set(x - r, y - r, x + r, y + r)
            c.drawArc(rect, -90f, 360f * (left / perk.seconds), false, stroke)
            badges[perk.ordinal]?.let { sprite(c, it, x, y, r * 0.7f, 255) }
            text.typeface = heavy
            text.textSize = 12f * u
            text.textAlign = Paint.Align.CENTER
            text.color = WHITE
            c.drawText("${left.toInt() + 1}s", x, y + r + 14f * u, text)
            x += gap
        }
    }

    private fun shelfButtons(c: Canvas, v: Viewport, u: Float, stock: IntArray) {
        buttonR = 34f * u
        buttonY = v.screenH - 52f * u
        for (i in 0 until 3) {
            val x = v.screenW - insetRight - 56f * u - (2 - i) * 84f * u
            buttonX[i] = x
            val ready = stock[i] > 0
            fill.color = if (ready) 0xE6402677.toInt() else 0x80402677.toInt()
            c.drawCircle(x, buttonY, buttonR, fill)
            stroke.color = if (ready) SUN else 0x55FFFFFF
            stroke.strokeWidth = 2.5f * u
            c.drawCircle(x, buttonY, buttonR, stroke)
            badges[shelf[i].ordinal]?.let { sprite(c, it, x, buttonY, buttonR * 0.62f, if (ready) 255 else 110) }
            val bx = x + buttonR * 0.72f
            val by = buttonY - buttonR * 0.72f
            fill.color = if (ready) 0xFFFF4F7B.toInt() else 0xFF5A5470.toInt()
            c.drawCircle(bx, by, 11f * u, fill)
            text.typeface = heavy
            text.textSize = 13f * u
            text.textAlign = Paint.Align.CENTER
            text.color = WHITE
            c.drawText(stock[i].toString(), bx, by + 4.5f * u, text)
        }
    }

    fun buttonAt(x: Float, y: Float): Int {
        for (i in 0 until 3) {
            val dx = x - buttonX[i]
            val dy = y - buttonY
            if (dx * dx + dy * dy <= buttonR * buttonR * 1.3f) return i
        }
        return -1
    }

    private fun notesAndBanner(c: Canvas, v: Viewport, u: Float) {
        var y = NOTES_TOP * u
        for (i in notes.indices) {
            val t = noteTime[i]
            if (t <= 0f || notes[i].isEmpty()) continue
            val alpha = (min(1f, t / 0.4f) * 255f).toInt()
            text.typeface = medium
            text.textSize = 17f * u
            text.textAlign = Paint.Align.CENTER
            val w = text.measureText(notes[i]) + 36f * u
            rect.set(v.screenW / 2 - w / 2, y - 24f * u, v.screenW / 2 + w / 2, y + 10f * u)
            fill.color = 0xB31C1033.toInt()
            fill.alpha = alpha * 7 / 10
            c.drawRoundRect(rect, 17f * u, 17f * u, fill)
            fill.alpha = 255
            text.color = WHITE
            text.alpha = alpha
            c.drawText(notes[i], v.screenW / 2, y, text)
            text.alpha = 255
            y += 42f * u
        }
        if (bannerTime > 0f && banner.isNotEmpty()) {
            val age = BANNER_SECONDS - bannerTime
            val pop = min(1f, age / 0.18f)
            val alpha = (min(1f, bannerTime / 0.5f) * 255f).toInt()
            text.typeface = heavy
            text.textSize = (40f + 14f * (1f - pop)) * u
            text.textAlign = Paint.Align.CENTER
            text.color = 0xFF5A1E00.toInt()
            text.alpha = alpha
            c.drawText(banner, v.screenW / 2 + 3f * u, v.screenH * BANNER_AT + 4f * u, text)
            text.color = SUN
            text.alpha = alpha
            c.drawText(banner, v.screenW / 2, v.screenH * BANNER_AT, text)
            text.alpha = 255
        }
    }

    // The world outside the zone washed red, its edge a bright wall, and while it holds still a dashed white ring
    // where it will close to next. Drawn on the floor, under the food and the worms.
    fun zoneWorld(c: Canvas, a: Arena, v: Viewport) {
        redWorld(c, a, v)
        if (a.mode != Mode.ZONE_ROYALE) return
        val z = a.zone
        val u = v.ui
        val cx = v.sx(z.x)
        val cy = v.sy(z.y)
        val r = max(0.5f, min(z.r, Tune.ARENA_RADIUS) * v.scale)
        path.reset()
        path.fillType = Path.FillType.EVEN_ODD
        path.addRect(0f, 0f, v.screenW, v.screenH, Path.Direction.CW)
        path.addCircle(cx, cy, r, Path.Direction.CW)
        fill.color = 0x59E8283C
        c.drawPath(path, fill)
        path.fillType = Path.FillType.WINDING
        if (!z.shrinking && !z.closed) {
            stroke.pathEffect = dash
            stroke.color = 0xB3FFFFFF.toInt()
            stroke.strokeWidth = 4f * u
            c.drawCircle(v.sx(z.nextX), v.sy(z.nextY), max(0.5f, z.nextR * v.scale), stroke)
            stroke.pathEffect = null
        }
        val pulse = 0.5f + 0.5f * sin(clock * 6f)
        stroke.color = (((0x50 + 0x40 * pulse).toInt()) shl 24) or 0xFF3B3B
        stroke.strokeWidth = 22f * u
        c.drawCircle(cx, cy, r, stroke)
        stroke.color = ZONE_RED
        stroke.strokeWidth = 6f * u
        c.drawCircle(cx, cy, r, stroke)
    }

    // The Red Zone on the floor: while warning, a pulsing dashed ring and a faint wash; once armed, a solid red disc
    // with its countdown printed in the middle. When it goes off, a white-red flash fills it.
    private fun redWorld(c: Canvas, a: Arena, v: Viewport) {
        val z = a.redZone
        val u = v.ui
        val cx = v.sx(z.x)
        val cy = v.sy(z.y)
        val r = z.r * v.scale
        if (flash > 0f) {
            val t = flash / FLASH_SECONDS
            fill.color = ((t * 200f).toInt() shl 24) or 0xFFE0D0
            c.drawCircle(cx, cy, r * (1f + 0.25f * (1f - t)), fill)
        }
        if (!z.showing) return
        if (cx + r < 0f || cx - r > v.screenW || cy + r < 0f || cy - r > v.screenH) return
        val pulse = 0.5f + 0.5f * sin(clock * (if (z.phase == RedZone.Phase.ARMED) 12f else 6f))
        if (z.phase == RedZone.Phase.WARN) {
            fill.color = (((0x30 + 0x30 * pulse).toInt()) shl 24) or 0xFF3030
            c.drawCircle(cx, cy, r, fill)
            stroke.pathEffect = dash
            stroke.color = 0xFFFF4D4D.toInt()
            stroke.strokeWidth = 6f * u
            c.drawCircle(cx, cy, r, stroke)
            stroke.pathEffect = null
        } else {
            fill.color = (((0x40 + 0x30 * pulse).toInt()) shl 24) or 0xFF1A1A
            c.drawCircle(cx, cy, r, fill)
            stroke.color = (((0x60 + 0x50 * pulse).toInt()) shl 24) or 0xFF3B3B
            stroke.strokeWidth = 24f * u
            c.drawCircle(cx, cy, r, stroke)
            stroke.color = ZONE_RED
            stroke.strokeWidth = 7f * u
            c.drawCircle(cx, cy, r, stroke)
            val n = kotlin.math.ceil(z.left).toInt()
            text.typeface = heavy
            text.textAlign = Paint.Align.CENTER
            text.textSize = min(r * 0.6f, 150f * u)
            text.color = 0x66FFFFFF
            c.drawText(n.toString(), cx, cy + text.textSize * 0.35f, text)
        }
    }

    // Player inside a Red Zone: a shout, the seconds left, and an arrow pointing the quickest way out.
    private fun redWarning(c: Canvas, a: Arena, v: Viewport, u: Float) {
        val z = a.redZone
        val p = a.player
        if (!p.alive || !z.inside(p.hx, p.hy)) return
        val pulse = 0.6f + 0.4f * sin(clock * 10f)
        val alpha = (pulse * (if (z.phase == RedZone.Phase.ARMED) 190f else 110f)).toInt()
        vignette.shader = RadialGradient(v.screenW / 2, v.screenH / 2, max(v.screenW, v.screenH) * 0.7f,
            intArrayOf(0x00FF2D2D, (alpha shl 24) or 0xFF2D2D), floatArrayOf(0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, v.screenW, v.screenH, vignette)
        val msg = if (z.phase == RedZone.Phase.ARMED) "GET OUT! ${kotlin.math.ceil(z.left).toInt()}" else "RED ZONE! GET OUT!"
        text.typeface = heavy
        text.textAlign = Paint.Align.CENTER
        text.textSize = 34f * u
        text.color = 0xAA000000.toInt()
        c.drawText(msg, v.screenW / 2 + 3f * u, v.screenH * 0.3f + 3f * u, text)
        text.color = 0xFFFF5A5A.toInt()
        c.drawText(msg, v.screenW / 2, v.screenH * 0.3f, text)
        arrow(c, v, u, p.hx, p.hy, p.radius, atan2(p.hy - z.y, p.hx - z.x), pulse)
    }

    private fun arrow(c: Canvas, v: Viewport, u: Float, hx: Float, hy: Float, radius: Float, ang: Float, pulse: Float) {
        val d = radius * v.scale * 2.2f + 70f * u
        c.save()
        c.translate(v.sx(hx) + cos(ang) * d, v.sy(hy) + sin(ang) * d)
        c.rotate(Math.toDegrees(ang.toDouble()).toFloat())
        val s = 26f * u * (0.9f + 0.1f * pulse)
        path.reset()
        path.moveTo(s, 0f)
        path.lineTo(-s * 0.7f, -s * 0.75f)
        path.lineTo(-s * 0.3f, 0f)
        path.lineTo(-s * 0.7f, s * 0.75f)
        path.close()
        fill.color = WHITE
        c.drawPath(path, fill)
        stroke.color = ZONE_RED
        stroke.strokeWidth = 3f * u
        c.drawPath(path, stroke)
        c.restore()
    }

    // Outside the zone: a pulsing red screen edge, a shout, and an arrow from the player toward safety.
    private fun zoneWarning(c: Canvas, a: Arena, v: Viewport, u: Float) {
        if (a.mode != Mode.ZONE_ROYALE) return
        val p = a.player
        if (!p.alive) return
        val out = a.zone.outside(p.hx, p.hy)
        if (out <= 0f) return
        val pulse = 0.6f + 0.4f * sin(clock * 9f)
        val alpha = (pulse * 170f).toInt()
        vignette.shader = RadialGradient(v.screenW / 2, v.screenH / 2, max(v.screenW, v.screenH) * 0.7f,
            intArrayOf(0x00FF2D2D, (alpha shl 24) or 0xFF2D2D), floatArrayOf(0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, v.screenW, v.screenH, vignette)

        text.typeface = heavy
        text.textAlign = Paint.Align.CENTER
        text.textSize = 30f * u
        text.color = 0xAA000000.toInt()
        c.drawText("GET INSIDE THE ZONE!", v.screenW / 2 + 3f * u, v.screenH * 0.3f + 3f * u, text)
        text.color = 0xFFFF5A5A.toInt()
        c.drawText("GET INSIDE THE ZONE!", v.screenW / 2, v.screenH * 0.3f, text)

        val ang = atan2(a.zone.y - p.hy, a.zone.x - p.hx)
        val px = v.sx(p.hx)
        val py = v.sy(p.hy)
        val d = p.radius * v.scale * 2.2f + 70f * u
        val ax = px + cos(ang) * d
        val ay = py + sin(ang) * d
        c.save()
        c.translate(ax, ay)
        c.rotate(Math.toDegrees(ang.toDouble()).toFloat())
        val s = 26f * u * (0.9f + 0.1f * pulse)
        path.reset()
        path.moveTo(s, 0f)
        path.lineTo(-s * 0.7f, -s * 0.75f)
        path.lineTo(-s * 0.3f, 0f)
        path.lineTo(-s * 0.7f, s * 0.75f)
        path.close()
        fill.color = WHITE
        c.drawPath(path, fill)
        stroke.color = ZONE_RED
        stroke.strokeWidth = 3f * u
        c.drawPath(path, stroke)
        c.restore()
    }

    // Under the minimap: the Time Rush clock, or the zone's state and how many are left in Zone Royale.
    private fun modeCard(c: Canvas, a: Arena, u: Float) {
        if (a.mode == Mode.CLASSIC) return
        val l = insetLeft + 22f * u
        val t = 182f * u
        val w = 148f * u
        var footer = ""
        var urgent = false
        val label: String
        val value: String
        if (a.mode == Mode.TIME_RUSH) {
            val left = a.timeLeft
            urgent = left < 10f
            label = "TIME LEFT"
            value = clockText(left)
        } else {
            val z = a.zone
            urgent = z.shrinking || alarm > 0f
            label = when {
                z.closed -> "FINAL ZONE"
                z.shrinking -> "ZONE CLOSING!"
                else -> "ZONE SHRINKS IN"
            }
            value = if (z.closed) "LAST ONE WINS" else clockText(z.phaseLeft)
            footer = "${a.survivors()} ALIVE"
        }
        val h = (if (footer.isEmpty()) 64f else 86f) * u
        val pop = if (urgent) 1f + 0.06f * sin(clock * 10f) else 1f
        c.save()
        c.scale(pop, pop, l + w / 2, t + h / 2)
        rect.set(l, t, l + w, t + h)
        fill.color = if (urgent) 0xE6B3123F.toInt() else 0xB31C1033.toInt()
        c.drawRoundRect(rect, 18f * u, 18f * u, fill)
        stroke.color = if (urgent) 0xFFFF6B6B.toInt() else 0x40FFFFFF
        stroke.strokeWidth = 1.5f * u
        c.drawRoundRect(rect, 18f * u, 18f * u, stroke)
        text.textAlign = Paint.Align.CENTER
        text.typeface = medium
        text.textSize = 12f * u
        text.color = SOFT
        c.drawText(label, l + w / 2, t + 20f * u, text)
        text.typeface = heavy
        text.textSize = (if (value.length > 6) 15f else 26f) * u
        text.color = if (urgent) WHITE else SUN
        c.drawText(value, l + w / 2, t + 52f * u, text)
        if (footer.isNotEmpty()) {
            text.typeface = medium
            text.textSize = 13f * u
            text.color = WHITE
            c.drawText(footer, l + w / 2, t + 76f * u, text)
        }
        c.restore()
    }

    private fun clockText(seconds: Float): String {
        val s = kotlin.math.ceil(seconds).toInt().coerceAtLeast(0)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }

    private fun edgeWarning(c: Canvas, a: Arena, v: Viewport) {
        val p = a.player
        if (!p.alive) return
        val gap = Tune.ARENA_RADIUS - Mathx.dist(p.hx, p.hy, Tune.CENTER, Tune.CENTER)
        if (gap > 700f) return
        val k = 1f - max(0f, gap) / 700f
        val alpha = (k * 150f).toInt()
        vignette.shader = RadialGradient(v.screenW / 2, v.screenH / 2, max(v.screenW, v.screenH) * 0.7f,
            intArrayOf(0x00FF2D2D, (alpha shl 24) or 0xFF2D2D), floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, v.screenW, v.screenH, vignette)
    }

    private fun controls(c: Canvas, pad: SteerPad) {
        if (pad.sprinting) {
            fill.color = 0x40FFC83D
            c.drawCircle(pad.sprintX, pad.sprintY, pad.ringRadius * 0.8f, fill)
            ringArt?.let { sprite(c, it, pad.sprintX, pad.sprintY, pad.ringRadius * 0.8f, 255) }
            sprintArt?.let { sprite(c, it, pad.sprintX, pad.sprintY, pad.ringRadius * 0.45f, 255) }
        }
        if (!pad.steering) return
        val ring = ringArt
        if (ring != null) sprite(c, ring, pad.padX, pad.padY, pad.ringRadius, 200)
        else {
            stroke.color = SUN
            stroke.strokeWidth = 4f
            c.drawCircle(pad.padX, pad.padY, pad.ringRadius, stroke)
        }
        val knob = knobArt
        if (knob != null) sprite(c, knob, pad.knobX(), pad.knobY(), pad.knobRadius, 255)
        else {
            fill.color = SUN
            c.drawCircle(pad.knobX(), pad.knobY(), pad.knobRadius, fill)
        }
    }

    private fun countdownText(c: Canvas, v: Viewport, u: Float, t: Float) {
        val n = t.toInt() + 1
        val label = if (n > 3) "GET READY" else n.toString()
        val frac = t - t.toInt()
        text.typeface = heavy
        text.textAlign = Paint.Align.CENTER
        text.textSize = (if (n > 3) 46f else 96f + 30f * frac) * u
        text.color = 0x88000000.toInt()
        c.drawText(label, v.screenW / 2 + 4f * u, v.screenH * 0.42f + 5f * u, text)
        text.color = SUN
        c.drawText(label, v.screenW / 2, v.screenH * 0.42f, text)
    }

    private fun sprite(c: Canvas, b: Bitmap, x: Float, y: Float, half: Float, alpha: Int) {
        val h = half / Art.ICON_FILL
        rect.set(x - h, y - h, x + h, y + h)
        blit.alpha = alpha
        c.drawBitmap(b, null, rect, blit)
    }

    companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val SOFT = 0xB3FFFFFF.toInt()
        const val SUN = 0xFFFFC83D.toInt()
        const val ZONE_RED = 0xFFFF3B3B.toInt()
        const val ALARM_SECONDS = 3f
        const val FLASH_SECONDS = 0.6f
        const val NOTE_SECONDS = 2.6f
        const val BANNER_SECONDS = 1.8f
        const val STREAK_WINDOW = 5f
        const val NOTES_TOP = 180f
        const val BANNER_AT = 0.45f
    }
}
