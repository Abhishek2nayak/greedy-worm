package com.greedyworm.snakebattle

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.FrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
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

    fun loadBanner(container: FrameLayout) {
        if (noAds) {
            container.removeAllViews()
            return
        }
        if (BuildConfig.AD_BANNER.isEmpty()) return
        val adView = AdView(container.context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = BuildConfig.AD_BANNER
        }
        container.removeAllViews()
        container.addView(adView)
        adView.loadAd(AdRequest.Builder().build())
    }

    private fun begin() {
        Thread {
            MobileAds.initialize(app) {
                main.post {
                    loadInterstitial()
                    loadRewarded()
                    loadCoinRewarded()
                    loadPowerRewarded()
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

    private fun loadCoinRewarded() {
        if (BuildConfig.AD_COIN_REWARD.isEmpty()) return
        RewardedAd.load(app, BuildConfig.AD_COIN_REWARD, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    coinRewarded = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    main.postDelayed({ loadCoinRewarded() }, RETRY_MS)
                }
            })
    }

    private fun loadPowerRewarded() {
        if (BuildConfig.AD_POWER_UP.isEmpty()) return
        RewardedAd.load(app, BuildConfig.AD_POWER_UP, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    powerRewarded = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    main.postDelayed({ loadPowerRewarded() }, RETRY_MS)
                }
            })
    }

    companion object {
        private const val BREAKS_PER_AD = 3
        private const val MIN_GAP_MS = 60_000L
        private const val RETRY_MS = 30_000L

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
