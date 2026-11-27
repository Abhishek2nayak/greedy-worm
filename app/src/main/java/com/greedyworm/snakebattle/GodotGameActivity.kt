package com.greedyworm.snakebattle

import android.os.Bundle
import android.os.Looper
import androidx.annotation.Keep
import com.greedyworm.snakebattle.store.Catalog
import com.greedyworm.snakebattle.store.Grants
import com.greedyworm.snakebattle.store.PlayStore
import com.greedyworm.snakebattle.ui.Profile
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotActivity
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.FutureTask

// Hosts the Godot game. The game reads and writes the same SharedPreferences ("greedy_profile") the Kotlin screens
// used, so a player's coins, skins and bests carry over, and purchases granted here show up in the game at once.
class GodotGameActivity : GodotActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        goFullscreen(window.decorView)
        matchScreenToSimulation()
        Grants.sync(Profile(this))
        AdMobAds.start(this)
        PlayStore.start(this)
    }

    override fun onResume() {
        super.onResume()
        goFullscreen(window.decorView)
    }

    override fun getHostPlugins(godot: Godot): Set<GodotPlugin> = setOf(AndroidServices(godot, this))

    // The game steps 60 times a second; on a 90 or 120 Hz screen some frames would show no movement and the worms
    // would stutter, so the display is asked for 60 Hz (as PlayActivity did).
    @Suppress("DEPRECATION")
    private fun matchScreenToSimulation() {
        val d = windowManager.defaultDisplay
        val now = d.mode
        val mode = d.supportedModes.firstOrNull {
            kotlin.math.abs(it.refreshRate - 60f) < 1f && it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight
        } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = mode.modeId }
    }
}

@Keep
class AndroidServices(godot: Godot, private val host: GodotGameActivity) : GodotPlugin(godot) {
    private val profile = Profile(host)
    private val prefs = host.getSharedPreferences("greedy_profile", 0)
    private val store get() = PlayStore.start(host)

    override fun getPluginName() = "WormAndroid"

    private fun <T> onUi(block: () -> T): T {
        if (Looper.getMainLooper() == Looper.myLooper()) return block()
        return FutureTask(block).also { host.runOnUiThread(it) }.get()
    }

    // --- The player's profile, key for key as ui/Profile.kt stores it ---

    @UsedByGodot fun getInt(key: String, def: Int): Int = prefs.getInt(key, def)
    @UsedByGodot fun putInt(key: String, value: Int) { prefs.edit().putInt(key, value).apply() }
    @UsedByGodot fun getBool(key: String, def: Boolean): Boolean = prefs.getBoolean(key, def)
    @UsedByGodot fun putBool(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }
    @UsedByGodot fun getString(key: String, def: String): String = prefs.getString(key, def) ?: def
    @UsedByGodot fun putString(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    @UsedByGodot fun has(key: String): Boolean = prefs.contains(key)
    @UsedByGodot fun getStringSet(key: String): Array<String> = (prefs.getStringSet(key, emptySet()) ?: emptySet()).toTypedArray()

    @UsedByGodot
    fun products(): String = onUi {
        JSONArray(Catalog.ALL.map { p -> JSONObject().put("id", p.id).put("name", p.title)
            .put("price", store.price(p)).put("owned", p.id in profile.offers) }).toString()
    }

    @UsedByGodot
    fun buy(id: String) = host.runOnUiThread {
        Catalog.byId(id)?.let { if (it.id !in profile.offers) store.buy(host, it) }
    }

    @UsedByGodot
    fun privacy() = host.runOnUiThread { AdMobAds.showPrivacyOptions(host) }

    @UsedByGodot
    fun privacyRequired(): Boolean = onUi { AdMobAds.privacyOptionsRequired(host) }

    @Volatile private var adResult = 0
    private var banner: android.widget.FrameLayout? = null

    @UsedByGodot
    // Hiding keeps the loaded banner (paused, so it doesn't refresh unseen) and showing it again resumes it, so a popup
    // opening and closing on Home doesn't fire a new ad request each time. No Ads removes it for good.
    fun setBanner(show: Boolean) = host.runOnUiThread {
        val ad = banner?.getChildAt(0) as? com.google.android.gms.ads.AdView
        if (profile.noAds) {
            banner?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
            ad?.destroy()
            banner = null
        } else if (!show) {
            banner?.visibility = android.view.View.GONE
            ad?.pause()
        } else if (banner != null) {
            banner?.visibility = android.view.View.VISIBLE
            ad?.resume()
        } else {
            val network = AdMobAds.instance() ?: return@runOnUiThread
            val container = android.widget.FrameLayout(host)
            host.addContentView(container, android.widget.FrameLayout.LayoutParams(-2, -2, android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL))
            network.loadBanner(container)
            banner = container
        }
    }

    @UsedByGodot
    fun adReady(kind: String): Boolean = onUi {
        when (kind) {
            "revive" -> Ads.current.rewardReady
            "power" -> Ads.current.powerRewardReady
            "coins" -> Ads.current.coinRewardReady && profile.canWatchAdForCoins
            else -> true
        }
    }

    @UsedByGodot
    fun getAdResult(): Int = adResult

    @UsedByGodot
    fun requestAd(kind: String) {
        adResult = 0
        host.runOnUiThread {
            var earned = false
            val reward = { earned = true }
            val close = { adResult = if (earned) 1 else -1 }
            when (kind) {
                "revive" -> Ads.current.showReward(host, reward, close)
                "power" -> Ads.current.showPowerReward(host, reward, close)
                // The coins are paid here, natively, so the reward counts even if Godot is paused.
                "coins" -> if (profile.canWatchAdForCoins) Ads.current.showCoinReward(host, {
                    earned = true
                    profile.recordAdCoinWatch()
                    profile.coins += Profile.AD_COIN_REWARD
                }, close) else adResult = -1
                else -> Ads.current.roundBreak(host) { adResult = 1 }
            }
        }
    }
}
