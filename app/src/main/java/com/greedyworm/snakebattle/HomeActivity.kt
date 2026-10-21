package com.greedyworm.snakebattle

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.greedyworm.snakebattle.audio.Music
import com.greedyworm.snakebattle.databinding.ActivityHomeBinding
import com.greedyworm.snakebattle.sim.Look
import com.greedyworm.snakebattle.ui.LookSwatch
import com.greedyworm.snakebattle.ui.Profile

class HomeActivity : AppCompatActivity() {

    private lateinit var ui: ActivityHomeBinding
    private lateinit var profile: Profile
    private lateinit var music: Music
    private val swatches = ArrayList<LookSwatch>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(ui.root)
        profile = Profile(this)
        music = Music(this, R.raw.music_loop, 0.6f)
        goFullscreen(ui.root)

        ui.nameInput.setText(profile.nickname)
        ui.avatar.boxed = false
        ui.avatar.look = Look.byId(profile.lookId)
        ui.avatar.setOnClickListener { openSkins() }
        ui.playButton.setOnClickListener { play() }
        ui.skinsButton.setOnClickListener { openSkins() }
        ui.skinsDone.setOnClickListener { closeSkins() }
        ui.soundToggle.setOnClickListener {
            profile.soundOn = !profile.soundOn
            music.enabled = profile.soundOn
            showSound()
        }
        showSound()
        buildSkins()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (ui.skinsSheet.visibility == View.VISIBLE) closeSkins() else finish()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        goFullscreen(ui.root)
        ui.coinsValue.text = groupDigits(profile.coins)
        ui.longestValue.text = getString(R.string.stat_longest) + "  " + groupDigits(profile.bestLength)
        ui.takedownsValue.text = getString(R.string.stat_takedowns) + "  " + profile.takedowns
        ui.roundsValue.text = getString(R.string.stat_rounds) + "  " + profile.rounds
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
    }

    private fun buildSkins() {
        val inflater = LayoutInflater.from(this)
        for (look in Look.PLAYABLE) {
            val item = inflater.inflate(R.layout.item_look, ui.skinRow, false)
            val swatch = item.findViewById<LookSwatch>(R.id.swatch)
            swatch.look = look
            swatch.isSelected = look.id == profile.lookId
            swatch.setOnClickListener { pick(look.id) }
            item.findViewById<TextView>(R.id.lookName).text = look.title
            ui.skinRow.addView(item)
            swatches.add(swatch)
        }
    }

    private fun pick(id: Int) {
        profile.lookId = id
        for (s in swatches) s.isSelected = s.look.id == id
        ui.avatar.look = Look.byId(id)
    }

    private fun openSkins() {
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
