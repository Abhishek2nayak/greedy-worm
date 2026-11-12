package com.greedyworm.snakebattle.ui

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator

// Small motions that make the menus feel like a game: buttons squash when pressed and spring back, the main button
// breathes, the logo floats, and panels slide in when a screen opens.
object Juice {

    // Squashes the view while a finger is on it and springs it back on release. Click handling is left untouched.
    @SuppressLint("ClickableViewAccessibility")
    fun pressable(vararg views: View) {
        for (v in views) {
            v.setOnTouchListener { view, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN ->
                        view.animate().scaleX(PRESSED).scaleY(PRESSED).setDuration(70).setInterpolator(DecelerateInterpolator()).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(OvershootInterpolator(4f)).start()
                }
                false
            }
        }
    }

    // A slow grow-and-shrink that keeps drawing the eye. Returns the animator so the caller can stop it.
    fun breathe(v: View, amount: Float = 1.05f, millis: Long = 900): ValueAnimator =
        ObjectAnimator.ofPropertyValuesHolder(
            v,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, amount),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, amount)
        ).apply {
            duration = millis
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

    // Gently bobs the view up and down.
    fun float(v: View, rise: Float, millis: Long = 1800): ValueAnimator =
        ObjectAnimator.ofFloat(v, View.TRANSLATION_Y, 0f, -rise).apply {
            duration = millis
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

    // Slides the view in from [dx], [dy] with a little overshoot, after [delay].
    fun enter(v: View, dx: Float, dy: Float, delay: Long) {
        v.translationX = dx
        v.translationY = dy
        v.alpha = 0f
        v.animate().translationX(0f).translationY(0f).alpha(1f)
            .setStartDelay(delay).setDuration(420).setInterpolator(OvershootInterpolator(1.2f)).start()
    }

    // Pops the view up from small, for popups opening.
    fun pop(v: View) {
        v.scaleX = 0.8f
        v.scaleY = 0.8f
        v.alpha = 0f
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260).setInterpolator(OvershootInterpolator(2f)).start()
    }

    private const val PRESSED = 0.92f
}
