package com.greedyworm.snakebattle

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        goFullscreen(window.decorView)

        val video = findViewById<VideoView>(R.id.splashVideo)
        val uri = Uri.parse("android.resource://$packageName/${R.raw.splash_video}")
        video.setVideoURI(uri)

        video.setOnCompletionListener { goHome() }
        video.setOnErrorListener { _, _, _ -> goHome(); true }

        // Let the user tap to skip
        video.setOnClickListener { goHome() }

        video.start()
    }

    private fun goHome() {
        if (isFinishing) return
        startActivity(Intent(this, HomeActivity::class.java))
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
