package com.greedyworm.snakebattle.stage

import android.content.Context
import android.graphics.Canvas
import android.os.Build
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.core.view.ViewCompat
import java.util.concurrent.locks.LockSupport
import androidx.core.view.WindowInsetsCompat
import com.greedyworm.snakebattle.audio.Sfx
import com.greedyworm.snakebattle.paint.FloorPainter
import com.greedyworm.snakebattle.paint.Overlay
import com.greedyworm.snakebattle.paint.Popups
import com.greedyworm.snakebattle.paint.PelletPainter
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.sim.Arena
import com.greedyworm.snakebattle.sim.Beat
import com.greedyworm.snakebattle.sim.Mode
import com.greedyworm.snakebattle.sim.Morsel
import com.greedyworm.snakebattle.sim.Perk
import com.greedyworm.snakebattle.sim.Treat
import com.greedyworm.snakebattle.sim.Tune

data class RunSummary(
    val length: Int,
    val isBest: Boolean,
    val rank: Int,
    val field: Int,
    val takedowns: Int,
    val coins: Int,
    val snacks: Int,
    val seconds: Int,
    val caughtBy: String?,
    val mode: Mode = Mode.CLASSIC,
    // The round was decided while the player was still in it: Time Rush ran out, or the player won Zone Royale.
    val finished: Boolean = false,
    val won: Boolean = false,
    val lostToZone: Boolean = false,
    val lostToRed: Boolean = false,
    val bosses: Int = 0
)

class ArenaSurface @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback, Runnable {

    fun interface Host {
        fun onRoundOver(summary: RunSummary)
    }

    var host: Host? = null

    private val view = Viewport()
    private val floor = com.greedyworm.snakebattle.ui.Profile(context).arenaBackground.let { FloorPainter(resources, it.tile(resources), it.rim) }
    private val snakes = SnakePainter(resources)
    private val pellets = PelletPainter(resources)
    private val overlay = Overlay(resources)
    private val popups = Popups()
    private val pad = SteerPad()

    private var sfx: Sfx? = null
    @Volatile private var arena: Arena? = null
    @Volatile private var running = false
    @Volatile var paused = false
    @Volatile private var wantStart = false
    @Volatile private var wantRevive = false
    @Volatile var adPowerUp = false
    @Volatile var mode = Mode.CLASSIC
    private var lastBeep = -1
    private var loop: Thread? = null

    private var nickname = "Wormy"
    private var lookId = 0
    private var aura = com.greedyworm.snakebattle.sim.Aura.NONE
    private var best = 0
    private val stock = IntArray(3)
    private var quality = 1
    private var frameMs = 16.6f
    private var countdown = 0f
    private var afterFall = 0f
    private var reported = false

    init {
        holder.addCallback(this)
        isFocusable = true
        isHapticFeedbackEnabled = true
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val cut = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            overlay.insetLeft = cut.left.toFloat()
            overlay.insetRight = cut.right.toFloat()
            insets
        }
    }

    fun setSoundEnabled(enabled: Boolean) { sfx?.enabled = enabled }

    fun setup(name: String, look: Int, bestLength: Int, sound: Boolean, glow: com.greedyworm.snakebattle.sim.Aura = com.greedyworm.snakebattle.sim.Aura.NONE) {
        nickname = name
        lookId = look
        aura = glow
        best = bestLength
        if (sfx == null) sfx = Sfx(context)
        sfx?.enabled = sound
    }

    fun beginRound() {
        wantStart = true
        paused = false
    }

    fun revive() {
        wantRevive = true
        paused = false
    }

    fun playSummaryCue() = sfx?.play(Sfx.Cue.SUMMARY, 0.8f)

    val liveLength: Int get() = arena?.player?.mass?.toInt() ?: 0

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        view.resize(w, h)
        pad.setScale(view.ui)
    }

    // The simulation runs at a fixed 60 steps a second, so on a 90 or 120 Hz screen some frames would show no movement
    // and the snakes would stutter. Asking for 60 Hz gives every frame exactly one step.
    override fun surfaceCreated(h: SurfaceHolder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            h.surface.setFrameRate(1f / Tune.STEP, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
        }
        startLoop()
    }

    override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, hh: Int) {
        view.resize(w, hh)
        pad.setScale(view.ui)
    }

    override fun surfaceDestroyed(h: SurfaceHolder) = stopLoop()

    fun resumeLoop() {
        if (holder.surface.isValid) startLoop()
    }

    fun pauseLoop() {
        paused = true
        stopLoop()
    }

    fun release() {
        stopLoop()
        sfx?.release()
        sfx = null
        floor.release()
        snakes.release()
        pellets.release()
    }

    private fun startLoop() {
        if (running) return
        running = true
        loop = Thread(this, "greedy-loop").also { it.start() }
    }

    private fun stopLoop() {
        running = false
        loop?.let {
            try {
                it.join(800)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        loop = null
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (paused) return false
        val m = e.actionMasked
        if (m == MotionEvent.ACTION_DOWN || m == MotionEvent.ACTION_POINTER_DOWN) {
            val i = e.actionIndex
            val b = overlay.buttonAt(e.getX(i), e.getY(i))
            if (b >= 0) {
                usePerk(b)
                return true
            }
        }
        if (m == MotionEvent.ACTION_UP) performClick()
        pad.handle(e)
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    private fun usePerk(i: Int) {
        val a = arena ?: return
        if (stock[i] <= 0 || !a.player.alive || countdown > 0f) return
        stock[i]--
        val perk = overlay.shelf[i]
        a.player.perks[perk.ordinal] = perk.seconds
        sfx?.play(Sfx.Cue.TAP, 0.6f)
    }

    override fun run() {
        var last = System.nanoTime()
        var lastDraw = last
        var acc = 0f
        while (running) {
            val now = System.nanoTime()
            var dt = (now - last) / 1_000_000_000f
            last = now
            if (dt > 0.25f) dt = 0.25f

            if (wantStart) {
                wantStart = false
                wantRevive = false
                blank()
                startRound()
                last = System.nanoTime()
                acc = 0f
                continue
            }
            if (wantRevive) {
                wantRevive = false
                reviveRound()
            }

            if (!paused) {
                acc += dt
                var n = 0
                while (acc >= Tune.STEP && n < 5) {
                    tick(Tune.STEP)
                    acc -= Tune.STEP
                    n++
                }
                if (acc > Tune.STEP * 5) acc = 0f
                // Nothing moved since the last frame: wait for the next step instead of drawing the same picture again,
                // which on a fast screen shows up as stutter.
                if (n == 0) {
                    LockSupport.parkNanos(((Tune.STEP - acc) * 1_000_000_000f).toLong())
                    continue
                }
            } else {
                acc = 0f
            }

            if (!holder.surface.isValid) continue
            val c = try { lock() } catch (e: RuntimeException) { null } ?: continue
            val drawAt = System.nanoTime()
            val gap = (drawAt - lastDraw) / 1_000_000f
            lastDraw = drawAt
            if (gap < 250f) frameMs += (gap - frameMs) * (if (gap > frameMs) 0.25f else 0.1f)
            if (frameMs > 20f && quality < 3) quality++ else if (frameMs < 14f && quality > 1) quality--
            try {
                render(c)
            } finally {
                try { holder.unlockCanvasAndPost(c) } catch (e: IllegalStateException) { }
            }
        }
    }

    private fun startRound() {
        arena = null
        val a = Arena(System.nanoTime())
        a.start(nickname, lookId, mode = mode, aura = aura)
        lastBeep = -1
        pellets.clear()
        snakes.clearGhosts()
        snakes.preload(a.snakes.map { it.look })
        overlay.reset()
        popups.reset(a.player)
        pad.reset()
        if (adPowerUp) {
            stock.fill(5)
            for (p in Perk.ALL) a.player.perks[p.ordinal] = p.seconds
            adPowerUp = false
        } else {
            stock.fill(2)
        }
        countdown = COUNTDOWN
        afterFall = 0f
        reported = false
        view.reset(a.player)
        arena = a
    }

    private fun reviveRound() {
        val a = arena ?: return
        a.revivePlayer()
        pad.reset()
        afterFall = 0f
        reported = false
        view.reset(a.player)
        sfx?.play(Sfx.Cue.ARRIVE, 0.6f)
    }

    // Test builds only: scales the player's mass from the UI thread; applied on the next tick so the game thread does
    // the write. The body then eases to its new size the way it does after a meal.
    @Volatile private var pendingResize = 1f

    fun debugResize(factor: Float) {
        pendingResize *= factor
    }

    @Volatile private var pendingSkip = 0f

    fun debugSkip(seconds: Float) {
        pendingSkip += seconds
    }

    private fun tick(dt: Float) {
        val a = arena ?: return
        val p = a.player
        val resize = pendingResize
        if (resize != 1f) {
            pendingResize = 1f
            if (p.alive) p.mass = (p.mass * resize).coerceIn(DEBUG_MIN_MASS, DEBUG_MAX_MASS)
        }
        val skip = pendingSkip
        if (skip > 0f && countdown <= 0f) {
            pendingSkip = 0f
            a.debugSkip(skip)
        }
        if (countdown > 0f) {
            countdown -= dt
            view.update(p, dt)
            return
        }
        if (p.alive) {
            if (pad.hasAngle) p.aim = pad.angle
            p.wantsSprint = pad.sprinting
        }
        a.step(dt)
        react(a)
        if (a.over && !reported) {
            reported = true
            sfx?.play(Sfx.Cue.MEGA, 0.8f)
            report(a)
        }
        if (a.mode == Mode.TIME_RUSH && !a.over) {
            val left = a.timeLeft.toInt()
            if (left < 10 && left != lastBeep) {
                lastBeep = left
                sfx?.play(Sfx.Cue.TAP, 0.9f)
                if (left == 9) overlay.note("10 seconds left! Grab everything!")
            }
            if (lastBeep < 0 && left == 60) {
                lastBeep = 60
                overlay.note("1 minute left!")
            }
        }
        popups.track(p, dt)
        pellets.tick(dt)
        snakes.tick(dt)
        overlay.tick(dt)
        view.update(p, dt)

        if (!p.alive) {
            afterFall += dt
            if (!reported && afterFall > FALL_HOLD) {
                reported = true
                report(a)
            }
        }
    }

    private fun react(a: Arena) {
        val me = a.player.id
        for (h in a.feed) {
            when (h.beat) {
                Beat.ATE -> {
                    if (view.visible(h.x, h.y, 200f)) pellets.launch(h.x, h.y, h.who, h.morsel, h.art, h.amount)
                    if (h.who == me && (h.morsel == Morsel.FOOD || h.morsel == Morsel.DROP)) sfx?.munch(0.35f)
                }
                Beat.COIN -> sfx?.play(Sfx.Cue.COIN, 0.6f)
                Beat.PERK -> {
                    val perk = h.perk ?: continue
                    if (perk == Perk.FEAST10) {
                        sfx?.play(Sfx.Cue.MEGA, 0.85f)
                        overlay.note("x10 FEAST! Everything counts ten times")
                    } else if (perk == Perk.SHIELD) {
                        sfx?.play(Sfx.Cue.ARRIVE, 0.7f)
                        overlay.note("SHIELD UP! Untouchable for ${perk.seconds.toInt()}s")
                    }
                }
                Beat.TREAT -> {
                    val t = Treat.ALL[h.art]
                    sfx?.play(if (t.coins > 0) Sfx.Cue.COIN else Sfx.Cue.TAP, 0.7f)
                    val surprise = h.perk
                    overlay.note(if (surprise != null) "${t.blurb} ${surprise.title} for ${surprise.seconds.toInt()}s" else t.blurb)
                }
                Beat.PLAYER_KILL -> {
                    sfx?.play(Sfx.Cue.TAKEDOWN, 0.8f)
                    overlay.takedown(h.label)
                    buzz()
                }
                Beat.PLAYER_FELL -> {
                    sfx?.play(Sfx.Cue.FALL, 0.85f)
                    buzz()
                }
                Beat.MEGA_FLASK -> overlay.note("x10 Feast spotted nearby! Check the map")
                Beat.RED_WARN -> {
                    sfx?.play(Sfx.Cue.ARRIVE, 0.9f)
                    overlay.note("RED ZONE incoming! Stay out of the circle")
                    buzz()
                }
                Beat.RED_ARMED -> {
                    sfx?.play(Sfx.Cue.MEGA, 0.7f)
                    overlay.note("Red Zone armed! Bonus food inside... dare?")
                }
                Beat.RED_BLAST -> {
                    sfx?.play(Sfx.Cue.FALL, 0.9f)
                    overlay.redBlast()
                    val n = h.amount.toInt()
                    if (n > 0 && a.player.alive) overlay.note(if (n == 1) "BOOM! 1 worm caught in the Red Zone" else "BOOM! $n worms caught in the Red Zone")
                    if (view.visible(h.x, h.y, 1500f)) buzz()
                }
                Beat.BOSS_IN -> {
                    sfx?.play(Sfx.Cue.MEGA, 0.9f)
                    overlay.boss(h.label)
                    buzz()
                }
                Beat.BOSS_DOWN -> {
                    sfx?.play(Sfx.Cue.MEGA, 1f)
                    overlay.bossDown()
                }
                Beat.ZONE_SHRINK -> {
                    sfx?.play(Sfx.Cue.ARRIVE, 0.9f)
                    overlay.zoneAlarm()
                    buzz()
                }
                Beat.FELL -> {
                    val s = a.snakes.getOrNull(h.who)
                    if (s != null && s.id == h.who && view.visible(h.x, h.y, 1500f)) snakes.fallen(s)
                }
            }
        }
    }

    private fun buzz() {
        post { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
    }

    private fun report(a: Arena) {
        val p = a.player
        val length = p.mass.toInt()
        val summary = RunSummary(
            length = length,
            isBest = length > best,
            rank = if (a.mode == Mode.ZONE_ROYALE && !p.alive) a.placeAtDeath else a.playerRank,
            field = if (a.mode == Mode.ZONE_ROYALE) a.snakes.size else a.ranking.size + 1,
            takedowns = p.kills,
            coins = p.coins,
            snacks = p.morsels,
            seconds = p.aliveFor.toInt(),
            caughtBy = a.killerName,
            mode = a.mode,
            finished = a.over && p.alive,
            won = a.won,
            lostToZone = a.lostToZone,
            lostToRed = a.lostToRed,
            bosses = a.bossKills
        )
        post { host?.onRoundOver(summary) }
    }

    private fun lock(): Canvas? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) holder.lockHardwareCanvas() else holder.lockCanvas()

    private fun blank() {
        if (!holder.surface.isValid) return
        val c = try { lock() } catch (e: RuntimeException) { null } ?: return
        try {
            c.drawColor(BLANK)
        } finally {
            try { holder.unlockCanvasAndPost(c) } catch (e: IllegalStateException) { }
        }
    }

    private fun render(c: Canvas) {
        val a = arena
        if (a == null) {
            c.drawColor(BLANK)
            return
        }
        view.frame()
        a.updateCamera(view.left, view.right, view.top, view.bottom)
        floor.draw(c, view)
        overlay.zoneWorld(c, a, view)
        pellets.draw(c, a, view)
        snakes.drawGhosts(c, view)
        val lead = a.leader()
        for (s in a.snakes) {
            if (!s.isPlayer) snakes.draw(c, s, view, quality, showName = s === lead || s.mass > 2000f || s.id == a.bossId, crowned = s === lead)
        }
        snakes.draw(c, a.player, view, quality, showName = false, crowned = a.player === lead)
        popups.draw(c, a.player, view)
        overlay.draw(c, a, view, pad, stock, countdown)
    }

    private companion object {
        const val BLANK = 0xFF1C1033.toInt()
        const val COUNTDOWN = 3.5f
        const val FALL_HOLD = 0.8f
        const val DEBUG_MIN_MASS = 10f
        const val DEBUG_MAX_MASS = 200_000f
    }
}
