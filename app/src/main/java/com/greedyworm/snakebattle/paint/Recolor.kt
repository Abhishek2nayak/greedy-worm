package com.greedyworm.snakebattle.paint

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

// Repaints painted skin parts in a new colour for the Skin Studio. Each part's main hue is measured once, then the
// whole image is hue-rotated so that hue lands on the chosen one. The rotation keeps brightness, so the painted
// shading, highlights and outlines survive and parts taken from different skins end up matching.
object Recolor {

    private val hues = HashMap<Bitmap, Float>()

    // The part's main hue in degrees: the circular mean of its pixels' hues, weighted by how colourful each is.
    fun dominantHue(b: Bitmap): Float = hues.getOrPut(b) {
        val small = Bitmap.createScaledBitmap(b, 32, 32, true)
        val hsv = FloatArray(3)
        var x = 0.0
        var y = 0.0
        for (py in 0 until small.height) for (px in 0 until small.width) {
            val c = small.getPixel(px, py)
            if (Color.alpha(c) < 128) continue
            Color.colorToHSV(c, hsv)
            val w = hsv[1] * hsv[2]
            val a = Math.toRadians(hsv[0].toDouble())
            x += cos(a) * w
            y += sin(a) * w
        }
        if (small !== b) small.recycle()
        ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    // How far to turn [b]'s hue so its main colour becomes [target].
    fun turnFor(b: Bitmap, target: Int): Float = target - dominantHue(b)

    // Luminance-preserving hue rotation (the SVG hueRotate matrix).
    fun matrix(degrees: Float): ColorMatrix {
        val a = Math.toRadians(degrees.toDouble())
        val c = cos(a).toFloat()
        val s = sin(a).toFloat()
        return ColorMatrix(floatArrayOf(
            0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f, 0f, 0f,
            0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f, 0f, 0f,
            0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
    }

    fun filter(b: Bitmap, target: Int) = ColorMatrixColorFilter(matrix(turnFor(b, target)))

    // A copy of [b] repainted so its main colour is [target] degrees.
    fun copy(b: Bitmap, target: Int): Bitmap {
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = filter(b, target) })
        return out
    }

    // [color] with its hue set to [target], keeping its saturation and brightness.
    fun color(color: Int, target: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[0] = target.toFloat()
        return Color.HSVToColor(Color.alpha(color), hsv)
    }

    fun forget(b: Bitmap) { hues.remove(b) }
}
