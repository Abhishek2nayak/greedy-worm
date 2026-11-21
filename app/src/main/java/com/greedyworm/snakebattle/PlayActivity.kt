package com.greedyworm.snakebattle

import android.os.Bundle
import android.os.CountDownTimer
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.audio.Music
import com.greedyworm.snakebattle.databinding.ActivityPlayBinding
import com.greedyworm.snakebattle.sim.Mode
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
    private var adPowerUp = false
    private var mode = Mode.CLASSIC

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityPlayBinding.inflate(layoutInflater)
        setContentView(ui.root)
        profile = Profile(this)
        music = Music(this, R.raw.music_game, 0.35f)
        goFullscreen(ui.root)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        matchScreenToSimulation()

        adPowerUp = intent.getBooleanExtra(EXTRA_AD_POWER, false)
        mode = Mode.of(intent.getIntExtra(EXTRA_MODE, 0))
        ui.arena.mode = mode

        ui.arena.host = this
        setupArena()
        if (adPowerUp) ui.arena.adPowerUp = true
        ui.arena.beginRound()
        if (BuildConfig.DEBUG) Toast.makeText(this, "Test build: Volume Up = bigger, Volume Down = smaller", Toast.LENGTH_LONG).show()

        ui.againButton.setOnClickListener { Ads.current.roundBreak(this) { again() } }
        ui.homeButton.setOnClickListener { finish() }
        ui.resumeButton.setOnClickListener { hidePause() }
        ui.playSettings.setOnClickListener { showPause() }
        // Place the gear between the score and leaderboard, leaving both HUD panels readable.
        ui.root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val scale = ui.root.height / 720f
            val scoreRight = ui.root.width / 2f + 110f * scale
            val leaderboardLeft = ui.root.width - 248f * scale
            ui.playSettings.x = (scoreRight + leaderboardLeft - ui.playSettings.width) / 2f
        }
        ui.pauseSound.setOnClickListener {
            profile.soundOn = !profile.soundOn
            ui.arena.setSoundEnabled(profile.soundOn)
            showAudioSettings()
        }
        ui.pauseMusic.setOnClickListener {
            profile.musicOn = !profile.musicOn
            music.enabled = profile.musicOn
            showAudioSettings()
        }
        ui.pausePrivacy.setOnClickListener { AdMobAds.showPrivacyOptions(this) }
        ui.leaveButton.setOnClickListener { finish() }
        ui.reviveButton.setOnClickListener { revive() }
        ui.reviveAdButton.setOnClickListener { reviveForAd() }
        ui.skipButton.setOnClickListener { showSummary() }
        ui.powerAgainButton.setOnClickListener { powerAgain() }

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
        ui.arena.setup(name, profile.lookId, profile.bestLength, profile.soundOn, profile.aura)
    }

    // Test builds: the volume keys resize the player's worm, to check how skins look from tiny to huge.
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (BuildConfig.DEBUG) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> { ui.arena.debugResize(DEBUG_GROW); return true }
                KeyEvent.KEYCODE_VOLUME_DOWN -> { ui.arena.debugResize(1f / DEBUG_GROW); return true }
                // adb shell input keyevent KEYCODE_MEDIA_FAST_FORWARD: jump the mode clock 20 seconds.
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { ui.arena.debugSkip(20f); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onRoundOver(summary: RunSummary) {
        last = summary
        profile.coins = profile.coins + (summary.coins - banked)
        banked = summary.coins
        val canRevive = profile.coins >= Tune.REVIVE_COST || Ads.current.rewardReady
        if (!summary.finished && !revived && summary.length > 0 && canRevive) offerRevive(summary) else showSummary()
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
        profile.bestKills = maxOf(profile.bestKills, s.takedowns)
        profile.takedowns += s.takedowns
        profile.addXp(Profile.roundXp(s.length, s.takedowns))
        if (s.length > profile.bestLength) profile.bestLength = s.length

        ui.rankValue.text = getString(R.string.rank_badge, s.rank)
        ui.fieldValue.text = getString(R.string.rank_of, s.field)
        ui.lengthValue.text = Score.full(s.length.toFloat())
        ui.bestBadge.visibility = if (s.isBest) View.VISIBLE else View.GONE
        val bonus = bonusFor(s)
        if (bonus > 0) profile.coins = profile.coins + bonus
        val daily = profile.daily.record(s)
        if (daily > 0) profile.coins = profile.coins + daily
        ui.dailyBadge.text = getString(R.string.daily_complete, daily)
        ui.dailyBadge.visibility = if (daily > 0) View.VISIBLE else View.GONE
        ui.summaryTitle.text = getString(when {
            s.mode == Mode.ZONE_ROYALE && s.won -> R.string.title_last_standing
            s.finished -> R.string.title_time_up
            s.mode == Mode.TIME_RUSH -> R.string.mode_time_rush
            s.mode == Mode.ZONE_ROYALE -> R.string.mode_zone
            else -> R.string.round_over
        })
        val cause = when {
            s.finished -> getString(R.string.finished_rank, s.rank)
            s.lostToZone -> getString(R.string.lost_to_zone)
            s.lostToRed -> getString(R.string.lost_to_red)
            else -> s.caughtBy?.let { getString(R.string.caught_by, it) } ?: getString(R.string.hit_edge)
        }
        ui.causeValue.text = if (bonus > 0) getString(R.string.with_bonus, cause, bonus) else cause
        ui.coinsValue.text = (s.coins + bonus).toString()
        ui.takedownsValue.text = s.takedowns.toString()
        ui.timeValue.text = clock(s.seconds)
        ui.snacksValue.text = groupDigits(s.snacks)
        ui.powerAgainButton.visibility = if (Ads.current.powerRewardReady) View.VISIBLE else View.GONE
        ui.summaryCard.visibility = View.VISIBLE
        ui.arena.playSummaryCue()
    }

    // Reward for placing well in a mode that ranks its rounds.
    private fun bonusFor(s: RunSummary): Int = when (s.mode) {
        Mode.CLASSIC -> 0
        Mode.TIME_RUSH -> if (!s.finished) 0 else when {
            s.rank == 1 -> 150
            s.rank <= 3 -> 75
            s.rank <= 10 -> 40
            else -> 15
        }
        Mode.ZONE_ROYALE -> when {
            s.won -> 200
            s.rank <= 3 -> 80
            s.rank <= 10 -> 40
            else -> 0
        }
    }

    private fun again() {
        ui.summaryCard.visibility = View.GONE
        last = null
        banked = 0
        revived = false
        adPowerUp = false
        setupArena()
        ui.arena.beginRound()
    }

    private fun powerAgain() {
        if (!Ads.current.powerRewardReady) return
        Ads.current.showPowerReward(this, rewarded = {
            ui.summaryCard.visibility = View.GONE
            last = null
            banked = 0
            revived = false
            adPowerUp = true
            setupArena()
            ui.arena.adPowerUp = true
            ui.arena.beginRound()
        }, closed = {
            ui.powerAgainButton.visibility = if (Ads.current.powerRewardReady) View.VISIBLE else View.GONE
        })
    }

    private fun showPause() {
        if (ui.summaryCard.visibility == View.VISIBLE || ui.reviveCard.visibility == View.VISIBLE) return
        showAudioSettings()
        ui.pausePrivacy.visibility = if (AdMobAds.privacyOptionsRequired(this)) View.VISIBLE else View.GONE
        ui.pauseLength.text = Score.full(ui.arena.liveLength.toFloat())
        ui.pauseCard.visibility = View.VISIBLE
        ui.arena.paused = true
    }

    private fun showAudioSettings() {
        for ((view, on) in listOf(ui.pauseSound to profile.soundOn, ui.pauseMusic to profile.musicOn)) {
            view.setBackgroundResource(if (on) R.drawable.switch_on else R.drawable.switch_off)
            view.text = if (on) "ON" else "OFF"
            view.contentDescription = (if (view === ui.pauseSound) "Sound " else "Music ") + view.text
            view.gravity = (if (on) android.view.Gravity.START else android.view.Gravity.END) or android.view.Gravity.CENTER_VERTICAL
            val pad = (14 * resources.displayMetrics.density).toInt()
            view.setPadding(pad, 0, pad, 0)
        }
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
        music.enabled = profile.musicOn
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

    companion object {
        const val EXTRA_AD_POWER = "ad_power"
        const val EXTRA_MODE = "mode"
        private const val REVIVE_SECONDS = 6
        private const val DEBUG_GROW = 1.8f
    }
}
