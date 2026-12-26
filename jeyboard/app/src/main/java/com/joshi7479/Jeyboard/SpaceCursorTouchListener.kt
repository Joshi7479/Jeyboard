package com.joshi7479.Jeyboard

import android.annotation.SuppressLint
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import android.content.Context
import android.content.SharedPreferences

class SpaceCursorTouchListener(
    private val ime: InputMethodService
) : View.OnTouchListener {

    private var downX = 0f
    private var currentX = 0f
    private var lastStepX = 0f
    private var cursorMode = false
    private var longPress: Runnable? = null
    private val sharedPref: SharedPreferences by lazy {
        ime.getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, event: MotionEvent): Boolean {
        val density = v.resources.displayMetrics.density
        val stepPx = 10 * density
        val swipeStartPx = 20 * density

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                currentX = event.x
                cursorMode = false
                v.isPressed = true
                longPress = Runnable { startCursorMode(v) }.also {
                    v.postDelayed(it, ViewConfiguration.getLongPressTimeout().toLong())
                }
            }

            MotionEvent.ACTION_MOVE -> {
                currentX = event.x
                if (!cursorMode && abs(currentX - downX) > swipeStartPx) {
                    startCursorMode(v)
                }
                if (cursorMode) {
                    val steps = ((currentX - lastStepX) / stepPx).toInt()
                    if (steps != 0) {
                        moveCursor(steps)
                        lastStepX += steps * stepPx
                    }
                }
            }

            MotionEvent.ACTION_UP -> {
                cancelLongPress(v)
                v.isPressed = false
                if (!cursorMode) v.performClick()
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelLongPress(v)
                v.isPressed = false
            }
        }
        return true
    }

    private fun startCursorMode(v: View) {
        cancelLongPress(v)
        cursorMode = true
        lastStepX = currentX
        v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun cancelLongPress(v: View) {
        longPress?.let { v.removeCallbacks(it) }
        longPress = null
    }

    private fun moveCursor(steps: Int) {
        val ic = ime.currentInputConnection ?: return
        val left = steps < 0

        repeat(abs(steps)) {
            val text = if (left) ic.getTextBeforeCursor(1, 0) else ic.getTextAfterCursor(1, 0)
            if (text.isNullOrEmpty()) return

            vibrateKey()

            ime.sendDownUpKeyEvents(
                if (left) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            )
        }
    }

    private fun vibrateKey() {
        val vibrate = sharedPref.getBoolean("vibmode", true)
        val vibrator = ime.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        if (vibrate) vibrator.vibrate(
            android.os.VibrationEffect.createOneShot(40, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }
}