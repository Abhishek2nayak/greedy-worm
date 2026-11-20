package com.greedyworm.snakebattle

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/** Preserve older shop entry points while presenting every section in one hub. */
class ShopActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, SkinsActivity::class.java)
            .putExtra(SkinsActivity.EXTRA_TAB, 3))
        finish()
    }
    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_COINS = 0
        const val TAB_OFFERS = 1
        const val TAB_FREE = 2
    }
}
