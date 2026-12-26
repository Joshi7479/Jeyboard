package com.joshi7479.Jeyboard

import android.content.Context
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

enum class Swipe { LEFT, RIGHT, UP, DOWN }

class KeyTouchListener(
    context: Context,
    private val onTap: () -> Unit,
    private val onSwipe: (Swipe) -> Unit
) : View.OnTouchListener {

    private val threshold = 24 * context.resources.displayMetrics.density

    private var startX = 0f
    private var startY = 0f
    private var swiped = false

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                swiped = false
                v.isPressed = true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - startX
                val dy = event.y - startY
                if (!swiped && maxOf(abs(dx), abs(dy)) > threshold) {
                    swiped = true
                    val direction = if (abs(dx) > abs(dy)) {
                        if (dx > 0) Swipe.RIGHT else Swipe.LEFT
                    } else {
                        if (dy > 0) Swipe.DOWN else Swipe.UP
                    }
                    onSwipe(direction)
                }
            }
            MotionEvent.ACTION_UP -> {
                v.isPressed = false
                if (!swiped) onTap()
            }
            MotionEvent.ACTION_CANCEL -> v.isPressed = false
        }
        return true
    }
}