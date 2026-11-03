package com.greedyworm.snakebattle

import android.content.Intent
import android.os.Bundle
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
import com.greedyworm.snakebattle.sim.Look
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
        music = Music(this, R.raw.music_loop2, 0.6f)
        goFullscreen(ui.root)

        ui.nameInput.setText(profile.nickname)
        ui.avatar.boxed = false
        ui.avatar.look = Look.byId(profile.lookId)
        ui.avatar.setOnClickListener { openSkins() }
        ui.playButton.setOnClickListener { play() }
        ui.skinsButton.setOnClickListener { openSkins() }
        ui.skinsDone.setOnClickListener { closeSkins() }
        ui.settingsButton.setOnClickListener {
            ui.privacyButton.visibility = if (AdMobAds.privacyOptionsRequired(this)) View.VISIBLE else View.GONE
            ui.settingsSheet.visibility = View.VISIBLE
        }
        ui.privacyButton.setOnClickListener { AdMobAds.showPrivacyOptions(this) }
        ui.settingsDone.setOnClickListener { ui.settingsSheet.visibility = View.GONE }
        ui.nameEdit.setOnClickListener { editName() }
        ui.soundToggle.setOnClickListener {
            profile.soundOn = !profile.soundOn
            music.enabled = profile.soundOn
            showSound()
        }
        showSound()
        buildSkins()
        AdMobAds.start(this)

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
        ui.longestValue.text = Score.full(profile.bestLength.toFloat())
        ui.takedownsValue.text = groupDigits(profile.takedowns)
        ui.roundsValue.text = groupDigits(profile.rounds)
        showAvatar()
        if (ui.skinsSheet.visibility == View.VISIBLE) showSkins()
        music.enabled = profile.soundOn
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
        ui.soundToggle.setText(if (profile.soundOn) R.string.sound_on else R.string.sound_off)
        val icon = getDrawable(if (profile.soundOn) R.drawable.icon_sound_on else R.drawable.icon_sound_off)
        val side = (30 * resources.displayMetrics.density).toInt()
        icon?.setBounds(0, 0, side, side)
        ui.soundToggle.setCompoundDrawablesRelative(icon, null, null, null)
        ui.soundToggle.compoundDrawablePadding = (8 * resources.displayMetrics.density).toInt()
    }

    private fun editName() {
        ui.nameInput.requestFocus()
        ui.nameInput.setSelection(ui.nameInput.text?.length ?: 0)
        getSystemService(InputMethodManager::class.java)?.showSoftInput(ui.nameInput, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun buildSkins() {
        val inflater = LayoutInflater.from(this)
        for (look in Look.ALL) {
            val item = inflater.inflate(R.layout.item_look, ui.skinRow, false)
            val swatch = item.findViewById<LookSwatch>(R.id.swatch)
            swatch.look = look
            swatch.card = SkinSprites.card(resources, look)
            swatch.setOnClickListener { browse(look.id) }
            item.findViewById<TextView>(R.id.lookName).text = look.title
            ui.skinRow.addView(item)
            swatches.add(swatch)
        }
        ui.skinAction.setOnClickListener { skinAction() }
    }

    private fun showAvatar() {
        val look = Look.byId(profile.lookId)
        ui.avatar.look = look
        ui.avatar.card = swatches.firstOrNull { it.look.id == look.id }?.card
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
    }

    private fun closeSkins() {
        ui.skinsSheet.visibility = View.GONE
    }

    private fun play() {
        profile.nickname = ui.nameInput.text?.toString().orEmpty()
        startActivity(Intent(this, PlayActivity::class.java))
    }
}
