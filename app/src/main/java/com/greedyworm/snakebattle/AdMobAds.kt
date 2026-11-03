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

// AdMob behind the Ads interface. An interstitial plays on every few round breaks, never sooner than a minute after
// the last one; a rewarded ad backs the free revive. Each ad is loaded again as soon as the previous one closes.
class AdMobAds private constructor(private val app: Context) : Ads {

    private val main = Handler(Looper.getMainLooper())
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var breaks = 0
    private var lastShown = 0L

    override val rewardReady: Boolean get() = rewarded != null

    override fun roundBreak(activity: Activity, next: () -> Unit) {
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
        val ad = this.rewarded
        if (ad == null) {
            closed()
            return
        }
        this.rewarded = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastShown = SystemClock.elapsedRealtime()
                if (earned) rewarded()
                closed()
                loadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                closed()
                loadRewarded()
            }
        }
        ad.show(activity) { earned = true }
    }

    private fun begin() {
        Thread {
            MobileAds.initialize(app) {
                main.post {
                    loadInterstitial()
                    loadRewarded()
                }
            }
        }.start()
    }

    private fun loadInterstitial() {
        if (BuildConfig.AD_ROUND_BREAK.isEmpty()) return
        InterstitialAd.load(app, BuildConfig.AD_ROUND_BREAK, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    main.postDelayed({ loadInterstitial() }, RETRY_MS)
                }
            })
    }

    private fun loadRewarded() {
        if (BuildConfig.AD_REVIVE.isEmpty()) return
        RewardedAd.load(app, BuildConfig.AD_REVIVE, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    main.postDelayed({ loadRewarded() }, RETRY_MS)
                }
            })
    }

    companion object {
        private const val BREAKS_PER_AD = 3
        private const val MIN_GAP_MS = 60_000L
        private const val RETRY_MS = 30_000L

        private var started: AdMobAds? = null

        // Asks for consent where the law needs it (EEA, UK), then starts AdMob once ads may be requested.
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

        fun privacyOptionsRequired(context: Context): Boolean =
            UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

        fun showPrivacyOptions(activity: Activity) {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
        }
    }
}
