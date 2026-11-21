package com.greedyworm.snakebattle.paint

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import com.greedyworm.snakebattle.sim.Tune
import com.greedyworm.snakebattle.stage.Viewport

class FloorPainter(res: Resources, tileResource: Int, rimColor: Int = 0xFFFF6B5A.toInt()) {

    private val tile: Bitmap = Art.load(res, tileResource) ?: plainTile()
    private val tileWorld = 480f
    private val floor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        isFilterBitmap = true
    }
    private val matrix = Matrix()
    private val outside = darkened(tile)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        // The edge glows in the floor's own theme colour.
        color = (rimColor and 0xFFFFFF) or 0x66000000
    }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = rimColor
    }
    private val rimCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFFFFE3D6.toInt()
    }

    private fun plainTile(): Bitmap {
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        b.eraseColor(0xFF2A2340.toInt())
        return b
    }

    private fun darkened(b: Bitmap): Int {
        val one = Bitmap.createScaledBitmap(b, 1, 1, true)
        val c = one.getPixel(0, 0)
        if (one !== b) one.recycle()
        val r = ((c shr 16) and 0xFF) * 40 / 100
        val g = ((c shr 8) and 0xFF) * 40 / 100
        val bl = (c and 0xFF) * 40 / 100
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }

    fun draw(c: Canvas, v: Viewport) {
        c.drawColor(outside)
        val ox = v.sx(Tune.CENTER)
        val oy = v.sy(Tune.CENTER)
        val r = Tune.ARENA_RADIUS * v.scale
        val k = v.scale * tileWorld / tile.width
        matrix.setScale(k, k)
        matrix.postTranslate(v.sx(0f), v.sy(0f))
        floor.shader?.setLocalMatrix(matrix)
        c.save()
        c.clipRect(0f, 0f, v.screenW, v.screenH)
        c.drawCircle(ox, oy, r, floor)

        glow.strokeWidth = 90f * v.scale
        c.drawCircle(ox, oy, r + 30f * v.scale, glow)
        rim.strokeWidth = 26f * v.scale
        c.drawCircle(ox, oy, r + 13f * v.scale, rim)
        rimCore.strokeWidth = 6f * v.scale
        c.drawCircle(ox, oy, r + 4f * v.scale, rimCore)
        c.restore()
    }

    fun release() {
        if (!tile.isRecycled) tile.recycle()
    }
}
