package com.greedyworm.snakebattle

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.audio.Music
import com.greedyworm.snakebattle.databinding.ActivityHomeBinding
import com.greedyworm.snakebattle.paint.SkinSprites
import com.greedyworm.snakebattle.paint.StickerArt
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.sim.Rarity
import com.greedyworm.snakebattle.ui.Daily
import com.greedyworm.snakebattle.ui.Juice
import com.greedyworm.snakebattle.ui.LookSwatch
import com.greedyworm.snakebattle.ui.Profile

class HomeActivity : AppCompatActivity() {

    private lateinit var ui: ActivityHomeBinding
    private lateinit var profile: Profile
    private lateinit var music: Music
    private val swatches = ArrayList<LookSwatch>()
    private var browsing = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(ui.root)
        profile = Profile(this)
        music = Music(this, R.raw.music_home, 0.6f)
        goFullscreen(ui.root)

        ui.nameInput.setText(profile.nickname)
        ui.avatar.boxed = false
        ui.avatar.look = Look.byId(profile.lookId)
        ui.avatar.setOnClickListener { openSkins() }
        // The lobby shows both modes, so PLAY starts a classic round straight away.
        ui.playButton.setOnClickListener { play() }
        ui.powerHomeButton.setOnClickListener { powerPlay() }
        ui.coinPlus.setOnClickListener { watchAdForCoins() }
        ui.shopButton.setOnClickListener { Toast.makeText(this, R.string.shop_soon, Toast.LENGTH_SHORT).show() }
        Juice.pressable(ui.playButton, ui.powerHomeButton, ui.skinsButton, ui.studioButton, ui.shopButton,
            ui.coinPlus, ui.settingsButton, ui.adCoinsSection)
        // The breathing goes on the button's holder so it doesn't fight the press squash on the button itself.
        Juice.breathe(ui.playButton.parent as View, 1.04f, 850)
        ObjectAnimator.ofFloat(ui.playGlow, View.ALPHA, 0.35f, 1f).apply {
            duration = 850
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        Juice.float(ui.logoImage, 6f * resources.displayMetrics.density)
        val slide = 160f * resources.displayMetrics.density
        Juice.enter(ui.tilesColumn, -slide, 0f, 80)
        Juice.enter(ui.statsColumn, slide, 0f, 160)
        Juice.enter(ui.playRow, 0f, slide, 240)
        Juice.enter(ui.profileBlock, 0f, -slide * 0.6f, 0)
        Juice.enter(ui.walletBlock, 0f, -slide * 0.6f, 0)
        ui.heroWorm.floorVisible = false
        ui.heroWorm.size = HERO_SIZE
        ui.heroWorm.lengthScale = HERO_LENGTH
        ui.skinPreview.floorVisible = false
        ui.skinPreview.size = PREVIEW_SIZE
        ui.skinPreview.lengthScale = PREVIEW_LENGTH
        ui.skinsButton.setOnClickListener { openSkins() }
        ui.studioButton.setOnClickListener { startActivity(Intent(this, StudioActivity::class.java)) }
        ui.skinsDone.setOnClickListener { closeSkins() }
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
        Juice.pressable(ui.settingsDone, ui.settingsClose, ui.skinsDone, ui.skinAction, ui.soundToggle, ui.musicToggle)
        ui.adCoinsSection.setOnClickListener { watchAdForCoins() }
        val chips = listOf(ui.modeClassic, ui.modeTimeRush, ui.modeZone)
        chips.forEachIndexed { i, chip -> chip.setOnClickListener { pickMode(i) } }
        Juice.pressable(*chips.toTypedArray())
        Juice.enter(ui.modeRow, 0f, slide, 200)
        showMode()
        showSound()
        buildSkins()
        AdMobAds.start(this)
        AdMobAds.instance()?.loadBanner(ui.bannerContainer)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    ui.skinsSheet.visibility == View.VISIBLE -> closeSkins()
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
        // Short form (1.3L) so a big record fits beside its label on the lobby card.
        ui.longestValue.text = Score.short(profile.bestLength.toFloat())
        ui.takedownsValue.text = groupDigits(profile.takedowns)
        ui.roundsValue.text = groupDigits(profile.rounds)
        showAvatar()
        showLevel()
        if (ui.skinsSheet.visibility == View.VISIBLE) showSkins()
        music.enabled = profile.musicOn
        refreshAdCoins()
        showDaily()
    }

    override fun onPause() {
        super.onPause()
        music.pause()
    }

    override fun onDestroy() {
        music.release()
        super.onDestroy()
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

    private fun buildSkins() {
        val inflater = LayoutInflater.from(this)
        for (look in Look.SHOP) {
            val item = inflater.inflate(R.layout.item_look, ui.skinRow, false)
            val swatch = item.findViewById<LookSwatch>(R.id.swatch)
            swatch.look = look
            swatch.card = SkinSprites.card(resources, look) ?: StickerArt.card(resources, look)
            swatch.setOnClickListener { browse(look.id) }
            item.setOnClickListener { browse(look.id) }
            item.findViewById<TextView>(R.id.lookName).text = look.title
            val tag = item.findViewById<TextView>(R.id.lookRarity)
            tag.setText(rarityName(look.rarity))
            tag.background = rarityTag(look.rarity)
            ui.skinRow.addView(item)
            swatches.add(swatch)
        }
        ui.skinAction.setOnClickListener { skinAction() }
    }

    private fun showAvatar() {
        val look = Look.byId(profile.lookId)
        ui.avatar.look = look
        ui.avatar.card = swatches.firstOrNull { it.look.id == look.id }?.card
        ui.heroWorm.look = look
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

    private fun browse(id: Int) {
        browsing = id
        if (profile.owns(Look.byId(id))) {
            profile.lookId = id
            showAvatar()
        }
        showSkins()
    }

    private fun showSkins() {
        val equipped = profile.lookId
        ui.skinsCoins.text = groupDigits(profile.coins)
        for ((i, s) in swatches.withIndex()) {
            val look = s.look
            val owned = profile.owns(look)
            s.isSelected = look.id == browsing
            s.locked = !owned
            val item = ui.skinRow.getChildAt(i)
            val price = item.findViewById<TextView>(R.id.lookPrice)
            item.findViewById<View>(R.id.lookCoin).visibility = if (owned) View.GONE else View.VISIBLE
            price.text = when {
                look.id == equipped -> getString(R.string.skin_equipped)
                look.price == 0 -> getString(R.string.skin_free)
                owned -> getString(R.string.skin_owned)
                else -> groupDigits(look.price)
            }
        }
        val look = Look.byId(browsing)
        ui.skinName.text = look.title.uppercase()
        ui.skinRarity.setText(rarityName(look.rarity))
        ui.skinRarity.background = rarityTag(look.rarity)
        ui.skinPreview.look = look
        val action = ui.skinAction
        when {
            look.id == equipped -> {
                action.text = getString(R.string.skin_equipped)
                action.isEnabled = false
            }
            profile.owns(look) -> {
                action.text = getString(R.string.skin_equip)
                action.isEnabled = true
            }
            profile.coins >= look.price -> {
                action.text = getString(R.string.skin_buy, look.price)
                action.isEnabled = true
            }
            else -> {
                action.text = getString(R.string.skin_need, look.price)
                action.isEnabled = false
            }
        }
    }

    private fun skinAction() {
        val look = Look.byId(browsing)
        val fresh = !profile.owns(look)
        if (!profile.buy(look)) return
        profile.lookId = look.id
        showAvatar()
        ui.coinsValue.text = groupDigits(profile.coins)
        if (fresh) Toast.makeText(this, getString(R.string.skin_unlocked, look.title), Toast.LENGTH_SHORT).show()
        showSkins()
    }

    private fun openSkins() {
        browsing = profile.lookId
        showSkins()
        ui.skinsSheet.visibility = View.VISIBLE
        Juice.pop(ui.skinsCard)
    }

    private fun rarityTag(r: Rarity) = GradientDrawable().apply {
        cornerRadius = 999f
        setColor(r.color)
        setStroke((2 * resources.displayMetrics.density).toInt(), 0xFF1C1033.toInt())
    }

    private fun rarityName(r: Rarity): Int = when (r) {
        Rarity.COMMON -> R.string.rarity_common
        Rarity.RARE -> R.string.rarity_rare
        Rarity.EPIC -> R.string.rarity_epic
        Rarity.LEGENDARY -> R.string.rarity_legendary
    }

    private fun closeSkins() {
        ui.skinsSheet.visibility = View.GONE
    }

    private fun pickMode(i: Int) {
        profile.mode = i
        showMode()
    }

    private fun showMode() {
        val chips = listOf(ui.modeClassic, ui.modeTimeRush, ui.modeZone)
        val m = profile.mode.coerceIn(0, chips.size - 1)
        chips.forEachIndexed { i, chip ->
            chip.setBackgroundResource(if (i == m) R.drawable.chip_on else R.drawable.chip_off)
            // Setting a background replaces the view's padding with the drawable's, so restore the chip's own.
            val side = (14 * resources.displayMetrics.density).toInt()
            chip.setPaddingRelative(side, 0, side, (3 * resources.displayMetrics.density).toInt())
            chip.setTextColor(getColor(if (i == m) R.color.text_main else R.color.text_soft))
        }
        ui.modeHint.setText(when (m) {
            1 -> R.string.mode_time_rush_hint
            2 -> R.string.mode_zone_hint
            else -> R.string.mode_classic_hint
        })
    }

    private fun play() {
        profile.nickname = ui.nameInput.text?.toString().orEmpty()
        startActivity(Intent(this, PlayActivity::class.java).putExtra(PlayActivity.EXTRA_MODE, profile.mode))
    }

    private fun powerPlay() {
        if (!Ads.current.powerRewardReady) {
            Toast.makeText(this, "Ad not ready yet, try again", Toast.LENGTH_SHORT).show()
            return
        }
        Ads.current.showPowerReward(this, rewarded = {
            profile.nickname = ui.nameInput.text?.toString().orEmpty()
            startActivity(Intent(this, PlayActivity::class.java)
                .putExtra(PlayActivity.EXTRA_AD_POWER, true)
                .putExtra(PlayActivity.EXTRA_MODE, profile.mode))
        }, closed = {})
    }

    private fun showDaily() {
        val d = profile.daily
        val t = d.task
        val p = d.progress
        ui.dailyFlame.text = if (d.streak > 0) getString(R.string.daily_streak, d.streak) else "🔥"
        ui.dailyTitle.text = if (d.done) getString(R.string.daily_title_done) else getString(R.string.daily_title, d.reward)
        ui.dailyText.text = when (t.kind) {
            Daily.Kind.LENGTH -> getString(R.string.daily_length, Score.indian(t.target.toLong()), Score.indian(p.toLong()))
            Daily.Kind.TAKEDOWNS -> getString(R.string.daily_takedowns, t.target, minOf(p, t.target))
            Daily.Kind.ROUNDS -> getString(R.string.daily_rounds, t.target, minOf(p, t.target))
            Daily.Kind.COINS -> getString(R.string.daily_coins, t.target, minOf(p, t.target))
            Daily.Kind.TIME_RUSH_TOP -> getString(R.string.daily_time_rush, t.target)
            Daily.Kind.ZONE_TOP -> getString(R.string.daily_zone, t.target)
            Daily.Kind.BOSS -> getString(R.string.daily_boss)
        }
        ui.dailyCard.alpha = if (d.done) 0.7f else 1f
    }

    private fun refreshAdCoins() {
        ui.watchAdButton.text = getString(R.string.watch_ad_short, Profile.AD_COIN_REWARD)
        if (profile.canWatchAdForCoins) {
            val left = Profile.MAX_AD_COINS_PER_DAY - profile.adCoinsWatchedToday
            ui.adCoinsLeft.text = getString(R.string.ad_coins_left, left, Profile.MAX_AD_COINS_PER_DAY)
            ui.adCoinsSection.isClickable = true
            ui.adCoinsSection.alpha = 1f
        } else {
            ui.adCoinsLeft.text = getString(R.string.ad_coins_done)
            ui.adCoinsSection.isClickable = false
            ui.adCoinsSection.alpha = 0.5f
        }
    }

    private fun watchAdForCoins() {
        if (!profile.canWatchAdForCoins) return
        if (!Ads.current.coinRewardReady) {
            Toast.makeText(this, "Ad not ready yet, try again", Toast.LENGTH_SHORT).show()
            return
        }
        Ads.current.showCoinReward(this, rewarded = {
            profile.recordAdCoinWatch()
            profile.coins += Profile.AD_COIN_REWARD
            ui.coinsValue.text = groupDigits(profile.coins)
            Toast.makeText(this, getString(R.string.ad_coins_earned, Profile.AD_COIN_REWARD), Toast.LENGTH_SHORT).show()
            refreshAdCoins()
        }, closed = {
            refreshAdCoins()
        })
    }

    private companion object {
        // The lobby worm's body width as a share of its stage's height.
        const val HERO_SIZE = 0.11f
        const val HERO_LENGTH = 0.7f
        const val PREVIEW_SIZE = 0.07f
        const val PREVIEW_LENGTH = 0.9f
    }
}
