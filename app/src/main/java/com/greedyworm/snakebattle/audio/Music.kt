package com.greedyworm.snakebattle.audio

import android.content.Context
import android.media.MediaPlayer

class Music(private val context: Context, private val track: Int, private val volume: Float) {

    private var player: MediaPlayer? = null

    var enabled = true
        set(v) {
            field = v
            if (v) resume() else pause()
        }

    fun resume() {
        if (!enabled) return
        val p = player ?: MediaPlayer.create(context, track)?.also {
            it.isLooping = true
            it.setVolume(volume, volume)
            player = it
        } ?: return
        if (!p.isPlaying) p.start()
    }

    fun pause() {
        player?.let { if (it.isPlaying) it.pause() }
    }

    fun release() {
        player?.release()
        player = null
    }
}
