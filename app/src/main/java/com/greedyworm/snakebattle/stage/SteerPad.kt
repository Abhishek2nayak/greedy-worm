package com.greedyworm.snakebattle.stage

import android.view.MotionEvent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class SteerPad {

    private var ui = 1f

    val ringRadius: Float get() = RING * ui
    val knobRadius: Float get() = KNOB * ui

    var padX = 0f
        private set
    var padY = 0f
        private set
    var sprintX = 0f
        private set
    var sprintY = 0f
        private set

    var steering = false
        private set
    var sprinting = false
        private set

    var angle = 0f
        private set
    var hasAngle = false
        private set

    private var steerId = -1
    private var sprintId = -1

    fun setScale(ui: Float) {
        this.ui = ui
    }

    fun handle(e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                val id = e.getPointerId(i)
                if (steerId == -1) {
                    grab(id, e.getX(i), e.getY(i))
                } else if (sprintId == -1) {
                    sprintId = id
                    sprinting = true
                    sprintX = e.getX(i)
                    sprintY = e.getY(i)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (steerId != -1) {
                    val i = e.findPointerIndex(steerId)
                    if (i >= 0) drag(e.getX(i), e.getY(i))
                }
                if (sprintId != -1) {
                    val i = e.findPointerIndex(sprintId)
                    if (i >= 0) {
                        sprintX = e.getX(i)
                        sprintY = e.getY(i)
                    }
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val id = e.getPointerId(e.actionIndex)
                if (id == steerId) {
                    steerId = -1
                    steering = false
                    if (sprintId != -1) {
                        val i = e.findPointerIndex(sprintId)
                        val heir = sprintId
                        sprintId = -1
                        sprinting = false
                        if (i >= 0) grab(heir, e.getX(i), e.getY(i))
                    }
                } else if (id == sprintId) {
                    sprintId = -1
                    sprinting = false
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> letGo()
        }
    }

    private fun grab(id: Int, x: Float, y: Float) {
        steerId = id
        steering = true
        padX = x
        padY = y
    }

    private fun drag(x: Float, y: Float) {
        var dx = x - padX
        var dy = y - padY
        val d = sqrt(dx * dx + dy * dy)
        val r = ringRadius
        if (d > r) {
            val k = (d - r) / d
            padX += dx * k
            padY += dy * k
            dx = x - padX
            dy = y - padY
        }
        if (d > DEAD * ui) {
            angle = atan2(dy, dx)
            hasAngle = true
        }
    }

    fun letGo() {
        steerId = -1
        sprintId = -1
        steering = false
        sprinting = false
    }

    fun reset() {
        letGo()
        hasAngle = false
    }

    fun knobX(): Float = if (hasAngle) padX + cos(angle) * ringRadius * 0.62f else padX
    fun knobY(): Float = if (hasAngle) padY + sin(angle) * ringRadius * 0.62f else padY

    private companion object {
        const val RING = 92f
        const val KNOB = 30f
        const val DEAD = 8f
    }
}
