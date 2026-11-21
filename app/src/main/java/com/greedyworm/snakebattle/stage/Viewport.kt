package com.greedyworm.snakebattle.stage

import com.greedyworm.snakebattle.sim.Mathx
import com.greedyworm.snakebattle.sim.Perk
import com.greedyworm.snakebattle.sim.Snake

class Viewport {
    var cx = 0f
        private set
    var cy = 0f
        private set
    var span = BASE_SPAN
        private set
    var scale = 1f
        private set
    var screenW = 1f
        private set
    var screenH = 1f
        private set

    val ui: Float get() = screenH / UI_HEIGHT

    var left = 0f; private set
    var right = 0f; private set
    var top = 0f; private set
    var bottom = 0f; private set

    fun resize(w: Int, h: Int) {
        screenW = w.toFloat().coerceAtLeast(1f)
        screenH = h.toFloat().coerceAtLeast(1f)
    }

    private fun wanted(s: Snake): Float {
        // Zooms out more slowly than the body widens, so a growing worm looks thicker on screen.
        var v = BASE_SPAN * (1f + 0.4f * (s.girth - 1f))
        if (s.has(Perk.EAGLE_EYE)) v *= 1.18f
        if (!s.alive) v *= 1.3f
        return v
    }

    fun reset(s: Snake) {
        span = wanted(s) * 1.6f
        cx = s.hx
        cy = s.hy
        frame()
    }

    fun update(s: Snake, dt: Float) {
        span = Mathx.ease(span, wanted(s), 1.8f, dt)
        if (s.alive) {
            cx = Mathx.ease(cx, s.hx, 14f, dt)
            cy = Mathx.ease(cy, s.hy, 14f, dt)
        }
    }

    fun frame() {
        scale = screenH / span
        val hw = screenW * 0.5f / scale
        val hh = screenH * 0.5f / scale
        left = cx - hw
        right = cx + hw
        top = cy - hh
        bottom = cy + hh
    }

    fun sx(wx: Float): Float = (wx - cx) * scale + screenW * 0.5f
    fun sy(wy: Float): Float = (wy - cy) * scale + screenH * 0.5f

    fun visible(wx: Float, wy: Float, pad: Float): Boolean =
        wx + pad >= left && wx - pad <= right && wy + pad >= top && wy - pad <= bottom

    private companion object {
        const val BASE_SPAN = 460f
        const val UI_HEIGHT = 720f
    }
}
