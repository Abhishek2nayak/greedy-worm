package com.greedyworm.snakebattle

import android.app.Activity

// The one place an ad network plugs in. Until one is added, NoAds shows nothing and every callback runs at once.
interface Ads {

    // Between rounds, before the next one starts: may show a full-screen ad, then must call [next].
    fun roundBreak(activity: Activity, next: () -> Unit)

    // True when a rewarded ad is loaded and can be offered (for example "watch to revive").
    val rewardReady: Boolean

    // Shows a rewarded ad. [rewarded] runs only if the player watched it through; [closed] always runs after.
    fun showReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit)

    companion object {
        var current: Ads = NoAds
    }
}

object NoAds : Ads {
    override fun roundBreak(activity: Activity, next: () -> Unit) = next()
    override val rewardReady: Boolean get() = false
    override fun showReward(activity: Activity, rewarded: () -> Unit, closed: () -> Unit) = closed()
}
