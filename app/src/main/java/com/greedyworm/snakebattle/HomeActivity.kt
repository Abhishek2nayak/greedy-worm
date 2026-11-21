package com.greedyworm.snakebattle

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.content.ContextCompat
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.audio.Music
import com.greedyworm.snakebattle.databinding.ActivityHomeBinding
import com.greedyworm.snakebattle.paint.SnakePainter
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.store.Grants
import com.greedyworm.snakebattle.store.PlayStore
import com.greedyworm.snakebattle.ui.Daily
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.Kit
import com.greedyworm.snakebattle.ui.Profile

class HomeActivity : AppCompatActivity() {

    private lateinit var ui: ActivityHomeBinding
    private lateinit var profile: Profile
    private lateinit var music: Music
    private lateinit var kit: Kit
    private lateinit var modeCards: List<FrameLayout>
    private var spinPulse: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(ui.root)
        profile = Profile(this)
        kit = Kit(this)
        music = Music(this, R.raw.music_home, 0.6f)
        goFullscreen(ui.root)
        protectCutout(ui.lobby)
        protectCutout(ui.modeSheet)
        protectCutout(ui.settingsSheet)
        protectCutout(ui.dailySheet)
        Grants.sync(profile)
        PlayStore.start(this)

        ui.root.isFocusableInTouchMode = true
        ui.nameInput.setText(profile.nickname)
        ui.avatar.painter = SnakePainter(resources)
        ui.avatar.headOnly = true
        ui.avatar.setOnClickListener { openSkins(SkinsActivity.TAB_MINE) }
        ui.playButton.setOnClickListener { openModes() }
        ui.coinPlus.setOnClickListener { openSkins(SkinsActivity.TAB_STORE) }
        ui.shopButton.setOnClickListener { openSkins(SkinsActivity.TAB_STORE) }
        ui.skinsButton.setOnClickListener { openSkins(SkinsActivity.TAB_EXPLORE) }
        ui.adChip.setOnClickListener { watchAdForCoins() }
        ui.dailyChip.setOnClickListener { openDaily() }
        ui.spinButton.setOnClickListener { startActivity(Intent(this, SpinActivity::class.java)) }
        Juice.pressable(ui.playButton, ui.shopButton, ui.skinsButton, ui.themesButton, ui.coinPlus, ui.settingsButton, ui.adChip, ui.dailyChip, ui.spinButton)
        ui.themesButton.setOnClickListener { openSkins(SkinsActivity.TAB_BACKGROUNDS) }
        icon(ui.skinsButton, R.drawable.icon_tshirt)
        icon(ui.shopButton, R.drawable.pic_chest)
        icon(ui.dailyChip, R.drawable.icon_streak)
        icon(ui.themesButton, R.drawable.icon_themes)
        icon(ui.adChip, R.drawable.icon_watch_ad)
        icon(ui.playButton, R.drawable.icon_play_tri, scale = .5f)

        // Mode picker.
        modeCards = listOf(ui.modeClassic, ui.modeTimeRush, ui.modeZone)
        modeCards.forEachIndexed { i, card ->
            card.setOnClickListener { pickMode(i) }
            // Clip the art to the rounded card so the selection ring, drawn on top, always follows the corners.
            card.outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(v: View, o: android.graphics.Outline) = o.setRoundRect(0, 0, v.width, v.height, 18 * kit.dp)
            }
            card.clipToOutline = true
            card.setBackgroundColor(0xFF1A0E1A.toInt())
        }
        icon(ui.modePlayButton, R.drawable.icon_play_tri, scale = .5f)
        icon(ui.powerButton, R.drawable.bottle_speedup)
        ui.modePlayButton.setOnClickListener { play() }
        ui.powerButton.setOnClickListener { powerPlay() }
        ui.powerAdTab.setOnClickListener { powerPlay() }
        ui.modeClose.setOnClickListener { closeModes() }
        Juice.pressable(ui.modePlayButton, ui.powerButton, ui.modeClose)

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
                    ui.modeSheet.visibility == View.VISIBLE -> closeModes()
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
        showSpin()
        // A purchase of "No Ads" may have just happened in the shop.
        if (profile.noAds) ui.bannerContainer.removeAllViews()
    }

    override fun onPause() {
        super.onPause()
        profile.nickname = ui.nameInput.text?.toString().orEmpty()
        music.pause()
        spinPulse?.cancel()
    }

    override fun onDestroy() {
        ui.avatar.painter.release()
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
        ui.avatar.look = Look.byId(profile.lookId)
        ui.bestScore.text = groupDigits(profile.bestLength)
        // Best kills started being recorded after many players already had rounds, so show a dash until one is saved.
        ui.bestKills.text = if (profile.hasBestKills) groupDigits(profile.bestKills) else "—"
        ui.takedowns.text = groupDigits(profile.takedowns)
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
        // Android 12+ blurs the live lobby with RenderEffect below; older phones get a blurred snapshot of it instead.
        if (android.os.Build.VERSION.SDK_INT < 31) ui.modeSheet.background = android.graphics.drawable.LayerDrawable(arrayOf(
            blurredSnapshot(), android.graphics.drawable.ColorDrawable(0x80000000.toInt())))
        ui.modeSheet.visibility = View.VISIBLE
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val radius = 23f * kit.dp
            val blur = android.graphics.RenderEffect.createBlurEffect(radius, radius, android.graphics.Shader.TileMode.CLAMP)
            ui.lobby.setRenderEffect(blur)
            ui.lobbyBackdrop.setRenderEffect(blur)
        } else ui.lobby.visibility = View.INVISIBLE
        ui.lobby.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        ui.modeSheet.requestFocus()
    }

    // Shrinks the lobby to a tiny bitmap and lets it be stretched back with filtering, which reads as a soft blur.
    private fun blurredSnapshot(): android.graphics.drawable.Drawable {
        val w = ui.root.width.coerceAtLeast(1)
        val h = ui.root.height.coerceAtLeast(1)
        val shot = android.graphics.Bitmap.createBitmap((w / 4).coerceAtLeast(1), (h / 4).coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(shot).apply { scale(.25f, .25f); ui.root.draw(this) }
        val tiny = android.graphics.Bitmap.createScaledBitmap(shot, (w / 40).coerceAtLeast(1), (h / 40).coerceAtLeast(1), true)
        shot.recycle()
        return android.graphics.drawable.BitmapDrawable(resources, tiny).apply { isFilterBitmap = true }
    }

    private fun closeModes() {
        ui.modeSheet.visibility = View.GONE
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            ui.lobby.setRenderEffect(null)
            ui.lobbyBackdrop.setRenderEffect(null)
        }
        ui.lobby.visibility = View.VISIBLE
        ui.lobby.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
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
            card.foreground = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 18 * kit.dp
                setStroke(((if (chosen) 4f else 1.5f) * kit.dp).toInt(), if (chosen) Kit.SUN else 0x59FFFFFF)
            }
            card.alpha = if (chosen) 1f else 0.8f
            card.scaleX = if (chosen) 1.03f else 1f
            card.scaleY = card.scaleX
            card.isSelected = chosen
        }
        listOf(ui.modeClassicCheck, ui.modeTimeRushCheck, ui.modeZoneCheck).forEachIndexed { i, v ->
            v.visibility = if (i == m) View.VISIBLE else View.GONE
        }
        // Keep clickable while loading so the existing ad-not-ready message explains the state.
        ui.powerButton.isEnabled = true
    }

    private fun play() {
        profile.nickname = ui.nameInput.text?.toString().orEmpty()
        closeModes()
        startActivity(Intent(this, PlayActivity::class.java).putExtra(PlayActivity.EXTRA_MODE, profile.mode))
    }

    private fun powerPlay() {
        if (!Ads.current.powerRewardReady) {
            Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show()
            return
        }
        Ads.current.showPowerReward(this, rewarded = {
            profile.nickname = ui.nameInput.text?.toString().orEmpty()
            closeModes()
            startActivity(Intent(this, PlayActivity::class.java)
                .putExtra(PlayActivity.EXTRA_AD_POWER, true)
                .putExtra(PlayActivity.EXTRA_MODE, profile.mode))
        }, closed = { showMode() })
    }

    // Puts an icon at the left of a lobby button, sized to the button, with the label kept centred.
    private fun icon(v: TextView, res: Int, scale: Float = .62f) {
        v.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top == oldBottom - oldTop) return@addOnLayoutChangeListener
            val h = bottom - top
            val d = ContextCompat.getDrawable(this, res) ?: return@addOnLayoutChangeListener
            val size = (h * scale).toInt()
            d.setBounds(0, 0, size, size)
            v.setCompoundDrawables(d, null, null, null)
            val pad = (h * .3f).toInt()
            // The 3D button face sits above its bottom lip, so nudge content up a little.
            v.setPadding(pad, 0, pad + size, (h * .08f).toInt())
            // Re-run auto-sizing now that the text area is narrower, so labels shrink instead of wrapping out of view.
            v.post {
                androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                    v, 10, (v.textSize / resources.displayMetrics.scaledDensity).toInt().coerceAtLeast(11), 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            }
        }
    }

    // ---- Daily spin ----

    // While a spin is waiting, the halo breathes and the wheel rocks to draw the eye; otherwise it rests and shows the wait.
    private fun showSpin() {
        spinPulse?.cancel()
        val ready = profile.canSpin || profile.spinPending
        ui.spinGlow.visibility = if (ready) View.VISIBLE else View.INVISIBLE
        ui.spinGlow.post { glowBackground() }
        if (!ready) {
            val mins = profile.nextSpinMillis / 60_000
            ui.spinLabel.text = if (mins >= 60) "NEXT IN ${mins / 60}H ${mins % 60}M" else "NEXT IN ${mins}M"
            ui.spinWheel.wheelAngle = 0f
            ui.spinLabel.scaleX = 1f; ui.spinLabel.scaleY = 1f
            return
        }
        ui.spinLabel.text = "DAILY SPIN"
        spinPulse = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 950
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                ui.spinGlow.alpha = .45f + .55f * t
                ui.spinGlow.scaleX = .9f + .16f * t
                ui.spinGlow.scaleY = ui.spinGlow.scaleX
                ui.spinWheel.wheelAngle = -8f + 16f * t
                ui.spinLabel.scaleX = 1f + .06f * t
                ui.spinLabel.scaleY = ui.spinLabel.scaleX
            }
            start()
        }
    }

    // A radial halo sized to the view; an XML radial gradient cannot follow the view's size.
    private fun glowBackground() {
        val r = minOf(ui.spinGlow.width, ui.spinGlow.height) / 2f
        if (r <= 0f) return
        ui.spinGlow.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            gradientType = android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT
            gradientRadius = r
            colors = intArrayOf(0xF2FFE070.toInt(), 0xCCFFB02E.toInt(), 0x66FF6A3D, 0x00FF4A8A)
        }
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
        ui.dailyChip.text = if (d.done) "Challenges ✓" else "Challenges"

    }

    // ---- Coins for an ad ----

    private fun refreshAdChip() {
        ui.adChip.text = "Watch Ad +${Profile.AD_COIN_REWARD}"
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

}
