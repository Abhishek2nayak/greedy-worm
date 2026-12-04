package com.greedyworm.snakebattle

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

class AdMobAds private constructor(private val app: Context) : Ads {

    private val main = Handler(Looper.getMainLooper())
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var coinRewarded: RewardedAd? = null
    private var powerRewarded: RewardedAd? = null
    private var breaks = 0
    private var lastShown = 0L

    override val rewardReady: Boolean get() = rewarded != null
    override val coinRewardReady: Boolean get() = coinRewarded != null
    override val powerRewardReady: Boolean get() = powerRewarded != null

    override fun roundBreak(activity: Activity, next: () -> Unit) {
        if (noAds) {
            next()
            return
        }
        breaks++
        val ad = interstitial
        val rested = SystemClock.elapsedRealtime() - lastShown >= MIN_GAP_MS
        if (ad == null || breaks % BREAKS_PER_AD != 0 || !rested) {
            next()
            return
        }
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastShown = SystemClock.elapsedRealtime()
                next()
                loadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                next()
                loadInterstitial()
            }
        }
        ad.show(activity)
    }

    override fun showReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) {
        showRewardedAd(this.rewarded, activity, rewarded, closed) {
            this.rewarded = null
            loadRewarded()
        }
    }

    override fun showCoinReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) {
        showRewardedAd(this.coinRewarded, activity, rewarded, closed) {
            this.coinRewarded = null
            loadCoinRewarded()
        }
    }

    override fun showPowerReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) {
        showRewardedAd(this.powerRewarded, activity, rewarded, closed) {
            this.powerRewarded = null
            loadPowerRewarded()
        }
    }

    private inline fun showRewardedAd(
        ad: RewardedAd?,
        activity: Activity,
        crossinline rewarded: () -> Unit,
        crossinline closed: () -> Unit,
        crossinline onConsumed: () -> Unit
    ) {
        if (ad == null) {
            closed()
            return
        }
        onConsumed()
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastShown = SystemClock.elapsedRealtime()
                if (earned) rewarded()
                closed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                closed()
            }
        }
        ad.show(activity) { earned = true }
    }

    private fun begin() {
        Thread {
            MobileAds.initialize(app) {
                main.post { slots.forEach { it.request() } }
            }
        }.start()
    }

    // One ad unit's loading. After a failure (no fill) it waits longer each time: 30 s, 1, 2, 4, 8, then every 15 min,
    // back to 30 s after a success. Nothing is requested while the app is in the background: a load that comes due then
    // waits and runs when the player is back (onForeground). Before this, every unit retried every 30 s forever, even in
    // the background, which sent thousands of requests with almost no impressions.
    private inner class Slot(private val load: (Slot) -> Unit) {
        private var failures = 0
        private var busy = false
        var waiting = false

        fun request() {
            if (busy) return
            if (!foreground) {
                waiting = true
                return
            }
            waiting = false
            busy = true
            load(this)
        }

        fun loaded() {
            busy = false
            failures = 0
        }

        fun failed() {
            busy = false
            failures++
            val delay = minOf(RETRY_MS shl minOf(failures - 1, 6), MAX_RETRY_MS)
            main.postDelayed({ request() }, delay)
        }
    }

    private val interstitialSlot = Slot { slot ->
        if (BuildConfig.AD_ROUND_BREAK.isEmpty()) return@Slot
        InterstitialAd.load(app, BuildConfig.AD_ROUND_BREAK, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    slot.loaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) = slot.failed()
            })
    }

    private fun rewardedSlot(unit: String, keep: (RewardedAd) -> Unit) = Slot { slot ->
        if (unit.isEmpty()) return@Slot
        RewardedAd.load(app, unit, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    keep(ad)
                    slot.loaded()
                }

                override fun onAdFailedToLoad(error: LoadAdError) = slot.failed()
            })
    }

    private val rewardedSlot = rewardedSlot(BuildConfig.AD_REVIVE) { rewarded = it }
    private val coinSlot = rewardedSlot(BuildConfig.AD_COIN_REWARD) { coinRewarded = it }
    private val powerSlot = rewardedSlot(BuildConfig.AD_POWER_UP) { powerRewarded = it }
    private val slots = listOf(interstitialSlot, rewardedSlot, coinSlot, powerSlot)

    private fun loadInterstitial() = interstitialSlot.request()
    private fun loadRewarded() = rewardedSlot.request()
    private fun loadCoinRewarded() = coinSlot.request()
    private fun loadPowerRewarded() = powerSlot.request()

    companion object {
        private const val BREAKS_PER_AD = 3
        private const val MIN_GAP_MS = 60_000L
        private const val RETRY_MS = 30_000L
        private const val MAX_RETRY_MS = 15 * 60_000L

        // False while the game is in the background (GodotGameActivity onPause / onResume).
        @Volatile private var foreground = true

        fun onForeground(on: Boolean) {
            foreground = on
            if (on) started?.let { ads -> ads.main.post { ads.slots.filter { it.waiting }.forEach { it.request() } } }
        }

        private var started: AdMobAds? = null

        // Set from the profile when the player owns "Remove Ads" (store/Grants.kt).
        @Volatile var noAds = false

        fun start(activity: Activity) {
            if (started != null) return
            val ads = AdMobAds(activity.applicationContext)
            val consent = UserMessagingPlatform.getConsentInformation(activity)
            val go = {
                if (started == null && consent.canRequestAds()) {
                    started = ads
                    Ads.current = ads
                    ads.begin()
                }
            }
            consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { go() }
            }, { go() })
            go()
        }

        fun instance(): AdMobAds? = started

        fun privacyOptionsRequired(context: Context): Boolean =
            UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

        fun showPrivacyOptions(activity: Activity) {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
        }
    }
}
