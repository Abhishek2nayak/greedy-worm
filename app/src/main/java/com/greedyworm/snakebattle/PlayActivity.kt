package com.greedyworm.snakebattle

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.audio.Music
import com.greedyworm.snakebattle.databinding.ActivityPlayBinding
import com.greedyworm.snakebattle.sim.Tune
import com.greedyworm.snakebattle.stage.ArenaSurface
import com.greedyworm.snakebattle.stage.RunSummary
import com.greedyworm.snakebattle.ui.Profile

class PlayActivity : AppCompatActivity(), ArenaSurface.Host {

    private lateinit var ui: ActivityPlayBinding
    private lateinit var profile: Profile
    private lateinit var music: Music
    private var last: RunSummary? = null
    private var timer: CountDownTimer? = null
    private var banked = 0
    private var revived = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityPlayBinding.inflate(layoutInflater)
        setContentView(ui.root)
        profile = Profile(this)
        music = Music(this, R.raw.music_loop2, 0.35f)
        goFullscreen(ui.root)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        matchScreenToSimulation()

        ui.arena.host = this
        setupArena()
        ui.arena.beginRound()

        ui.againButton.setOnClickListener { Ads.current.roundBreak(this) { again() } }
        ui.homeButton.setOnClickListener { finish() }
        ui.resumeButton.setOnClickListener { hidePause() }
        ui.leaveButton.setOnClickListener { finish() }
        ui.reviveButton.setOnClickListener { revive() }
        ui.reviveAdButton.setOnClickListener { reviveForAd() }
        ui.skipButton.setOnClickListener { showSummary() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    ui.summaryCard.visibility == View.VISIBLE -> finish()
                    ui.reviveCard.visibility == View.VISIBLE -> showSummary()
                    ui.pauseCard.visibility == View.VISIBLE -> hidePause()
                    else -> showPause()
                }
            }
        })
    }

    private fun setupArena() {
        val name = profile.nickname.ifBlank { getString(R.string.default_name) }
        ui.arena.setup(name, profile.lookId, profile.bestLength, profile.soundOn)
    }

    override fun onRoundOver(summary: RunSummary) {
        last = summary
        profile.coins = profile.coins + (summary.coins - banked)
        banked = summary.coins
        val canRevive = profile.coins >= Tune.REVIVE_COST || Ads.current.rewardReady
        if (!revived && summary.length > 0 && canRevive) offerRevive(summary) else showSummary()
    }

    private fun offerRevive(s: RunSummary) {
        val keep = s.length * Tune.REVIVE_KEEP
        ui.reviveInfo.text = getString(R.string.revive_info, Score.full(keep), profile.coins)
        ui.reviveButton.text = getString(R.string.revive_cost, Tune.REVIVE_COST)
        ui.reviveButton.visibility = if (profile.coins >= Tune.REVIVE_COST) View.VISIBLE else View.GONE
        ui.reviveAdButton.visibility = if (Ads.current.rewardReady) View.VISIBLE else View.GONE
        ui.reviveCard.visibility = View.VISIBLE
        timer?.cancel()
        timer = object : CountDownTimer(REVIVE_SECONDS * 1000L, 100L) {
            override fun onTick(ms: Long) {
                ui.reviveTimer.text = ((ms + 999) / 1000).toString()
            }

            override fun onFinish() {
                if (ui.reviveCard.visibility == View.VISIBLE) showSummary()
            }
        }.start()
    }

    private fun revive() {
        timer?.cancel()
        if (profile.coins < Tune.REVIVE_COST) {
            showSummary()
            return
        }
        profile.coins = profile.coins - Tune.REVIVE_COST
        comeBack()
    }

    private fun reviveForAd() {
        timer?.cancel()
        var back = false
        Ads.current.showReward(this, rewarded = {
            back = true
            comeBack()
        }, closed = {
            if (!back) showSummary()
        })
    }

    private fun comeBack() {
        revived = true
        ui.reviveCard.visibility = View.GONE
        ui.arena.revive()
    }

    private fun showSummary() {
        timer?.cancel()
        ui.reviveCard.visibility = View.GONE
        val s = last ?: return
        profile.rounds += 1
        profile.takedowns += s.takedowns
        if (s.length > profile.bestLength) profile.bestLength = s.length

        ui.rankValue.text = getString(R.string.rank_badge, s.rank)
        ui.fieldValue.text = getString(R.string.rank_of, s.field)
        ui.lengthValue.text = Score.full(s.length.toFloat())
        ui.bestBadge.visibility = if (s.isBest) View.VISIBLE else View.GONE
        ui.causeValue.text = s.caughtBy?.let { getString(R.string.caught_by, it) } ?: getString(R.string.hit_edge)
        ui.coinsValue.text = s.coins.toString()
        ui.takedownsValue.text = s.takedowns.toString()
        ui.timeValue.text = clock(s.seconds)
        ui.snacksValue.text = groupDigits(s.snacks)
        ui.summaryCard.visibility = View.VISIBLE
        ui.arena.playSummaryCue()
    }

    private fun again() {
        ui.summaryCard.visibility = View.GONE
        last = null
        banked = 0
        revived = false
        setupArena()
        ui.arena.beginRound()
    }

    private fun showPause() {
        if (ui.summaryCard.visibility == View.VISIBLE || ui.reviveCard.visibility == View.VISIBLE) return
        ui.pauseLength.text = Score.full(ui.arena.liveLength.toFloat())
        ui.pauseCard.visibility = View.VISIBLE
        ui.arena.paused = true
    }

    private fun hidePause() {
        ui.pauseCard.visibility = View.GONE
        ui.arena.paused = false
    }

    private fun clock(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    override fun onResume() {
        super.onResume()
        goFullscreen(ui.root)
        ui.arena.resumeLoop()
        music.enabled = profile.soundOn
        val covered = ui.pauseCard.visibility == View.VISIBLE ||
            ui.summaryCard.visibility == View.VISIBLE ||
            ui.reviveCard.visibility == View.VISIBLE
        if (!covered) ui.arena.paused = false
    }

    override fun onPause() {
        super.onPause()
        ui.arena.pauseLoop()
        music.pause()
        showPause()
    }

    override fun onDestroy() {
        timer?.cancel()
        ui.arena.release()
        music.release()
        super.onDestroy()
    }

    // The game draws one frame per 60 Hz simulation step. On a 90 or 120 Hz screen those frames land unevenly on the
    // refresh and the snakes judder, so while playing the screen is switched to its 60 Hz mode where it has one.
    @Suppress("DEPRECATION")
    private fun matchScreenToSimulation() {
        val d = windowManager.defaultDisplay
        val now = d.mode
        val want = 1f / Tune.STEP
        val mode = d.supportedModes.firstOrNull {
            kotlin.math.abs(it.refreshRate - want) < 1f &&
                it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight
        } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = mode.modeId }
    }

    private companion object {
        const val REVIVE_SECONDS = 6
    }
}
