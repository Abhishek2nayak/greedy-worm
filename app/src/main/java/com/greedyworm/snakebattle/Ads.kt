package com.greedyworm.snakebattle

import android.app.Activity

// The one place an ad network plugs in. Until one is added, NoAds shows nothing and every callback runs at once.
interface Ads {

    fun roundBreak(activity: Activity, next: () -> Unit)

    val rewardReady: Boolean
    fun showReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit)

    val coinRewardReady: Boolean
    fun showCoinReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit)

    val powerRewardReady: Boolean
    fun showPowerReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit)

    companion object {
        var current: Ads = NoAds
    }
}

object NoAds : Ads {
    override fun roundBreak(activity: Activity, next: () -> Unit) = next()
    override val rewardReady: Boolean get() = false
    override fun showReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) = closed()
    override val coinRewardReady: Boolean get() = false
    override fun showCoinReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) = closed()
    override val powerRewardReady: Boolean get() = false
    override fun showPowerReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) = closed()
}
