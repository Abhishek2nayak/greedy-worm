package com.greedyworm.snakebattle

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        goFullscreen(window.decorView)

        val logo = findViewById<ImageView>(R.id.splashLogo)
        logo.alpha = 0f
        logo.scaleX = 0.8f
        logo.scaleY = 0.8f
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(500).start()

        val bar = findViewById<ProgressBar>(R.id.splashProgress)
        val anim = ObjectAnimator.ofInt(bar, "progress", 0, 100)
        anim.duration = 2500
        anim.interpolator = AccelerateDecelerateInterpolator()
        anim.start()

        handler.postDelayed({ goHome() }, 3000)

        // Tap to skip
        findViewById<android.view.View>(android.R.id.content).setOnClickListener { goHome() }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun goHome() {
        if (isFinishing) return
        handler.removeCallbacksAndMessages(null)
        startActivity(Intent(this, HomeActivity::class.java))
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
