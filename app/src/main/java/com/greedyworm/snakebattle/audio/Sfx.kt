package com.greedyworm.snakebattle.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.greedyworm.snakebattle.R

class Sfx(context: Context) {

    enum class Cue { MUNCH, COIN, MEGA, TAKEDOWN, FALL, TAP, ARRIVE, SUMMARY }

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = IntArray(Cue.values().size)
    private var munchUntil = 0L

    var enabled = true

    init {
        ids[Cue.MUNCH.ordinal] = pool.load(context, R.raw.sfx_eat, 1)
        ids[Cue.COIN.ordinal] = pool.load(context, R.raw.sfx_coin, 1)
        ids[Cue.MEGA.ordinal] = pool.load(context, R.raw.sfx_powerup, 1)
        ids[Cue.TAKEDOWN.ordinal] = pool.load(context, R.raw.sfx_kill, 1)
        ids[Cue.FALL.ordinal] = pool.load(context, R.raw.sfx_die, 1)
        ids[Cue.TAP.ordinal] = pool.load(context, R.raw.sfx_click, 1)
        ids[Cue.ARRIVE.ordinal] = pool.load(context, R.raw.sfx_spawn, 1)
        ids[Cue.SUMMARY.ordinal] = pool.load(context, R.raw.sfx_results, 1)
    }

    fun play(cue: Cue, volume: Float = 1f) {
        if (!enabled) return
        pool.play(ids[cue.ordinal], volume, volume, 1, 0, 1f)
    }

    fun munch(volume: Float) {
        val now = SystemClock.uptimeMillis()
        if (now < munchUntil) return
        munchUntil = now + MUNCH_GAP_MS
        play(Cue.MUNCH, volume)
    }

    fun release() = pool.release()

    private companion object {
        const val MUNCH_GAP_MS = 670L
    }
}
