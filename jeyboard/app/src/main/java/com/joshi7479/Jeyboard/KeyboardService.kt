package com.joshi7479.Jeyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import android.content.res.Resources
import android.content.SharedPreferences
import androidx.core.view.isVisible

class KeyboardService : InputMethodService() {

    private var isShifted = false
    private val letterKeys = mutableListOf<Button>()
    private lateinit var keyboardView: View
    private val longPressChars = mapOf("a" to "ä", "o" to "ö", "u" to "ü", "s" to "ß", "." to ",")
    private val sharedPref: SharedPreferences by lazy {
        getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
    }
    private var currentlayout = "qwertz"

    override fun onCreateInputView(): View {
        keyboardView = layoutInflater.inflate(R.layout.keyboard_view, null)
        letterKeys.clear()
        isShifted = false
        setupKeys(keyboardView as ViewGroup)

        ViewCompat.setOnApplyWindowInsetsListener(keyboardView) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(bottom = bars.bottom)
            insets
        }
        return keyboardView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val language = Resources.getSystem().configuration.locales[0].language
        setLayout(if (language == "de") "qwertz" else "qwerty")
    }

    private fun setLayout(layout: String) {
        val use_device_settings = Boolean
        val qwertz = keyboardView.findViewById<LinearLayout>(R.id.qwertz_letter_layout)
        val qwerty = keyboardView.findViewById<LinearLayout>(R.id.qwerty_letter_layout)
        val numberview = keyboardView.findViewById<LinearLayout>(R.id.numberview)

        if (layout == "qwertz") {
            qwertz.visibility = View.VISIBLE
            currentlayout = "qwertz"
        } else {
            qwertz.visibility = View.GONE
        }

        if (layout == "qwerty") {
            qwerty.visibility = View.VISIBLE
            currentlayout = "qwerty"
        } else {
            qwerty.visibility = View.GONE
        }

        numberview.visibility = if (layout == "numbers") View.VISIBLE else View.GONE
    }

    private fun setupKeys(group: ViewGroup) {
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is Button -> {
                    child.setOnClickListener { onKey(child) }
                    val extra = longPressChars[child.text.toString()]
                    if (extra != null) {
                        child.setOnLongClickListener {
                            typeText(extra)
                            true
                        }
                    }
                    if (child.tag == null) letterKeys.add(child)
                }
                is ViewGroup -> setupKeys(child)
            }
        }
    }

    private fun onKey(key: Button) {
        val input = currentInputConnection ?: return
        val numberview = keyboardView.findViewById<LinearLayout>(R.id.numberview)
        val numberbutton = keyboardView.findViewById<Button>(R.id.numberbutton)
        val numbers = keyboardView.findViewById<LinearLayout>(R.id.numbers)
        val mathview = keyboardView.findViewById<LinearLayout>(R.id.maths)
        val mathbutton = keyboardView.findViewById<Button>(R.id.mathsbutton)

        when (key.tag) {
            "shift" -> setShift(!isShifted)
            "delete" -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            "space" -> input.commitText(" ", 1)
            "numbers" -> {
                if (!numberview.isVisible) {
                    setLayout("numbers")
                    numberbutton.setText("ABC")
                }
                else {

                    setLayout(currentlayout)
                    numberbutton.setText("123")
                }
            }
            "maths" -> {
                if (!numbers.isVisible) {
                    mathview.visibility = View.GONE
                    numbers.visibility = View.VISIBLE
                    mathbutton.setText("#+=")
                } else {
                    mathview.visibility = View.VISIBLE
                    numbers.visibility = View.GONE
                    mathbutton.setText("123")
                }
            }
            "enter" -> {
                if (!sendDefaultEditorAction(true)) input.commitText("\n", 1)
            }
            else -> {
                input.commitText(key.text, 1)
                if (isShifted) setShift(false)
            }
        }
    }

    private fun typeText(text: String) {
        val output = if (isShifted) text.first().uppercaseChar().toString() else text
        currentInputConnection?.commitText(output, 1)
        if (isShifted) setShift(false)
    }

    private fun setShift(shifted: Boolean) {
        isShifted = shifted
        for (key in letterKeys) {
            val char = key.text.first()
            key.text = (if (shifted) char.uppercaseChar() else char.lowercaseChar()).toString()
        }
    }
}