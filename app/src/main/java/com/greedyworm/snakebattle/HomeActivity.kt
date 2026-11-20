package com.greedyworm.snakebattle

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.audio.Music
import com.greedyworm.snakebattle.databinding.ActivityHomeBinding
import com.greedyworm.snakebattle.paint.SkinSprites
import com.greedyworm.snakebattle.paint.StickerArt
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.store.Grants
import com.greedyworm.snakebattle.store.PlayStore
import com.greedyworm.snakebattle.ui.Daily
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.Kit
import com.greedyworm.snakebattle.ui.Profile

// The lobby: the player's worm crawling about a disco floor, Shop and Skins on the left, and one PLAY button with the
// ad and daily chips above it. PLAY opens the mode picker, which holds PLAY and PLAY WITH POWER.
class HomeActivity : AppCompatActivity() {

    private lateinit var ui: ActivityHomeBinding
    private lateinit var profile: Profile
    private lateinit var music: Music
    private lateinit var kit: Kit
    private lateinit var modeCards: List<FrameLayout>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(ui.root)
        profile = Profile(this)
        kit = Kit(this)
        music = Music(this, R.raw.music_home, 0.6f)
        goFullscreen(ui.root)
        Grants.sync(profile)
        PlayStore.start(this)

        ui.nameInput.setText(profile.nickname)
        ui.avatar.boxed = false
        ui.avatar.setOnClickListener { openSkins(SkinsActivity.TAB_MINE) }
        ui.playButton.setOnClickListener { openModes() }
        ui.coinPlus.setOnClickListener { openSkins(TAB_FREE) }
        ui.shopButton.setOnClickListener { openSkins(SkinsActivity.TAB_EXPLORE) }
        ui.skinsButton.setOnClickListener { openSkins(SkinsActivity.TAB_EXPLORE) }
        ui.adChip.setOnClickListener { watchAdForCoins() }
        ui.dailyChip.setOnClickListener { openDaily() }
        ui.spinButton.setOnClickListener { startActivity(Intent(this, SpinActivity::class.java)) }
        Juice.pressable(ui.playButton, ui.shopButton, ui.skinsButton, ui.coinPlus, ui.settingsButton, ui.adChip, ui.dailyChip, ui.spinButton)
        // The breathing goes on the button's holder so it doesn't fight the press squash on the button itself.
        Juice.breathe(ui.playButton, 1.035f, 900)
        val slide = 160f * resources.displayMetrics.density
        Juice.enter(ui.sideColumn, -slide, 0f, 80)
        Juice.enter(ui.playColumn, 0f, slide, 200)
        Juice.enter(ui.profileBlock, 0f, -slide * 0.6f, 0)
        Juice.enter(ui.walletBlock, 0f, -slide * 0.6f, 0)
        Juice.float(ui.logoImage, 5f * resources.displayMetrics.density)

        // Mode picker.
        modeCards = listOf(ui.modeClassic, ui.modeTimeRush, ui.modeZone)
        modeCards.forEachIndexed { i, card -> card.setOnClickListener { pickMode(i) } }
        ui.modePlayButton.setOnClickListener { play() }
        ui.powerButton.setOnClickListener { powerPlay() }
        ui.modeClose.setOnClickListener { ui.modeSheet.visibility = View.GONE }
        Juice.pressable(*modeCards.toTypedArray(), ui.modePlayButton, ui.powerButton, ui.modeClose)

        // Daily challenge.
        ui.dailyGo.setOnClickListener {
            ui.dailySheet.visibility = View.GONE
            openModes()
        }
        ui.dailyClose.setOnClickListener { ui.dailySheet.visibility = View.GONE }
        Juice.pressable(ui.dailyGo, ui.dailyClose)

        // Settings.
        ui.settingsButton.setOnClickListener {
            // Kept in place but hidden when not needed, so the DONE button stays centred.
            ui.privacyButton.visibility = if (AdMobAds.privacyOptionsRequired(this)) View.VISIBLE else View.INVISIBLE
            ui.settingsSheet.visibility = View.VISIBLE
            Juice.pop(ui.settingsCard)
        }
        ui.privacyButton.setOnClickListener { AdMobAds.showPrivacyOptions(this) }
        ui.settingsDone.setOnClickListener { ui.settingsSheet.visibility = View.GONE }
        ui.settingsClose.setOnClickListener { ui.settingsSheet.visibility = View.GONE }
        ui.nameEdit.setOnClickListener { editName() }
        ui.soundToggle.setOnClickListener {
            profile.soundOn = !profile.soundOn
            showSound()
        }
        ui.musicToggle.setOnClickListener {
            profile.musicOn = !profile.musicOn
            music.enabled = profile.musicOn
            showSound()
        }
        Juice.pressable(ui.settingsDone, ui.settingsClose, ui.soundToggle, ui.musicToggle)

        showMode()
        showSound()
        AdMobAds.start(this)
        AdMobAds.instance()?.loadBanner(ui.bannerContainer)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    ui.modeSheet.visibility == View.VISIBLE -> ui.modeSheet.visibility = View.GONE
                    ui.dailySheet.visibility == View.VISIBLE -> ui.dailySheet.visibility = View.GONE
                    ui.settingsSheet.visibility == View.VISIBLE -> ui.settingsSheet.visibility = View.GONE
                    else -> finish()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        goFullscreen(ui.root)
        ui.coinsValue.text = groupDigits(profile.coins)
        showAvatar()
        showLevel()
        showSound()
        music.enabled = profile.musicOn
        refreshAdChip()
        showDaily()
        // A purchase of "No Ads" may have just happened in the shop.
        if (profile.noAds) ui.bannerContainer.removeAllViews()
    }

    override fun onPause() {
        super.onPause()
        profile.nickname = ui.nameInput.text?.toString().orEmpty()
        music.pause()
    }

    override fun onDestroy() {
        music.release()
        super.onDestroy()
    }

    private fun openSkins(tab: Int) {
        startActivity(Intent(this, SkinsActivity::class.java).putExtra(SkinsActivity.EXTRA_TAB, tab))
    }



    private fun showSound() {
        showSwitch(ui.soundToggle, profile.soundOn)
        showSwitch(ui.musicToggle, profile.musicOn)
    }

    // ON sits left of the knob on a green track, OFF right of it on a grey one.
    private fun showSwitch(v: TextView, on: Boolean) {
        val pad = (14 * resources.displayMetrics.density).toInt()
        v.setBackgroundResource(if (on) R.drawable.switch_on else R.drawable.switch_off)
        v.setText(if (on) R.string.switch_on else R.string.switch_off)
        v.gravity = (if (on) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
        v.setPadding(pad, 0, pad, 0)
    }

    private fun editName() {
        ui.nameInput.requestFocus()
        ui.nameInput.setSelection(ui.nameInput.text?.length ?: 0)
        getSystemService(InputMethodManager::class.java)?.showSoftInput(ui.nameInput, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun showAvatar() {
        val look = Look.byId(profile.lookId)
        if (ui.avatar.look.id != look.id || ui.avatar.card == null) {
            ui.avatar.look = look
            ui.avatar.card = SkinSprites.card(resources, look) ?: StickerArt.card(resources, look)
        }
        ui.room.look = look
    }

    private fun showLevel() {
        val level = profile.level
        val need = profile.xpToNext(level)
        val have = profile.xpInLevel
        ui.levelBadge.text = getString(R.string.level_badge, level)
        ui.xpBar.max = need
        ui.xpBar.progress = have
        ui.xpText.text = getString(R.string.xp_progress, groupDigits(have), groupDigits(need))
    }

    // ---- Modes ----

    private fun openModes() {
        showMode()
        ui.modeSheet.visibility = View.VISIBLE
        Juice.pop(ui.modeCard)
    }

    private fun pickMode(i: Int) {
        profile.mode = i
        showMode()
    }

    // Each mode is a sticker card in its own colour; the chosen one gets a white ring and lifts a little.
    private fun showMode() {
        val m = profile.mode.coerceIn(0, modeCards.size - 1)
        modeCards.forEachIndexed { i, card ->
            val chosen = i == m
            card.background = if (chosen) kit.card(0xFFFFE8B4.toInt(), ring = Kit.SUN, ringWidth = 4) else kit.card(0xFFE5C38B.toInt(), ring = 0xFFAC731C.toInt())
            card.alpha = if (chosen) 1f else 0.82f
            card.animate().translationY(if (chosen) -6f * kit.dp else 0f).setDuration(120).start()
            card.isSelected = chosen
        }
        listOf(ui.modeClassicCheck, ui.modeTimeRushCheck, ui.modeZoneCheck).forEachIndexed { i, v ->
            v.visibility = if (i == m) View.VISIBLE else View.GONE
        }
        val modeName = arrayOf("CLASSIC", "TIME RUSH", "ZONE ROYALE")[m]
        ui.modePlayButton.text = "▶ PLAY ${modeName.uppercase()}"
        // Keep clickable while loading so the existing ad-not-ready message explains the state.
        ui.powerButton.isEnabled = true
    }

    private fun play() {
        profile.nickname = ui.nameInput.text?.toString().orEmpty()
        ui.modeSheet.visibility = View.GONE
        startActivity(Intent(this, PlayActivity::class.java).putExtra(PlayActivity.EXTRA_MODE, profile.mode))
    }

    private fun powerPlay() {
        if (!Ads.current.powerRewardReady) {
            Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        Ads.current.showPowerReward(this, rewarded = {
            profile.nickname = ui.nameInput.text?.toString().orEmpty()
            ui.modeSheet.visibility = View.GONE
            startActivity(Intent(this, PlayActivity::class.java)
                .putExtra(PlayActivity.EXTRA_AD_POWER, true)
                .putExtra(PlayActivity.EXTRA_MODE, profile.mode))
        }, closed = { showMode() })
    }

    // ---- Daily ----

    private fun openDaily() {
        showDaily()
        ui.dailySheet.visibility = View.VISIBLE
        Juice.pop(ui.dailyCard)
    }

    private fun showDaily() {
        val d = profile.daily
        val t = d.task
        val p = d.progress
        val goal = d.goal(t)
        ui.dailyText.text = when (t.kind) {
            Daily.Kind.LENGTH -> getString(R.string.daily_length, Score.indian(t.target.toLong()), Score.indian(p.toLong()))
            Daily.Kind.TAKEDOWNS -> getString(R.string.daily_takedowns, t.target, minOf(p, t.target))
            Daily.Kind.ROUNDS -> getString(R.string.daily_rounds, t.target, minOf(p, t.target))
            Daily.Kind.COINS -> getString(R.string.daily_coins, t.target, minOf(p, t.target))
            Daily.Kind.TIME_RUSH_TOP -> getString(R.string.daily_time_rush, t.target)
            Daily.Kind.ZONE_TOP -> getString(R.string.daily_zone, t.target)
            Daily.Kind.BOSS -> getString(R.string.daily_boss)
        }
        val shown = if (d.done) goal else minOf(p, goal)
        ui.dailyBar.max = goal
        ui.dailyBar.progress = shown
        ui.dailyProgress.text = if (d.done) getString(R.string.daily_done_short) else "${Score.indian(shown.toLong())} / ${Score.indian(goal.toLong())}"
        ui.dailyReward.text = getString(R.string.daily_reward, d.reward)
        ui.dailyStreak.text = getString(R.string.daily_streak_days, d.streak)
        ui.dailyGo.visibility = if (d.done) View.GONE else View.VISIBLE
        // The chip's corner: a red "!" while the challenge is open, a green tick once it is done.
        ui.dailyDot.text = if (d.done) "✓" else "!"
        ui.dailyDot.background = kit.pill(if (d.done) 0xFF2FD36A.toInt() else 0xFFFF4A4A.toInt())
    }

    // ---- Coins for an ad ----

    private fun refreshAdChip() {
        ui.adChipText.text = getString(R.string.lobby_ad, Profile.AD_COIN_REWARD)
        val can = profile.canWatchAdForCoins
        ui.adChip.isEnabled = can
        ui.adChip.alpha = if (can) 1f else 0.55f
    }

    private fun watchAdForCoins() {
        if (!profile.canWatchAdForCoins) return
        if (!Ads.current.coinRewardReady) {
            Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        Ads.current.showCoinReward(this, rewarded = {
            profile.recordAdCoinWatch()
            profile.coins += Profile.AD_COIN_REWARD
            ui.coinsValue.text = groupDigits(profile.coins)
            Toast.makeText(this, getString(R.string.ad_coins_earned, Profile.AD_COIN_REWARD), Toast.LENGTH_SHORT).show()
            refreshAdChip()
        }, closed = { refreshAdChip() })
    }

    private companion object {
        const val TAB_FREE = 3
        val MODE_COLORS = intArrayOf(0xFFFFD23D.toInt(), 0xFF2FA8FF.toInt(), 0xFFFF5A5A.toInt())
    }
}
