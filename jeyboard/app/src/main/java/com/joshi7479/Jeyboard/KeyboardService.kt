package com.joshi7479.Jeyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import androidx.core.animation.doOnEnd
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.joshi7479.Jeyboard.dictionary.DictionaryLoader
import com.joshi7479.Jeyboard.suggest.SuggestionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.widget.PopupWindow
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import java.time.LocalTime
import java.time.format.FormatStyle
import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import kotlin.random.Random

class KeyboardService : InputMethodService() {

    private var isShifted = false
    private val letterKeys = mutableListOf<Button>()
    private var useDeviceSettings = true
    private lateinit var keyboardView: View
    private val longPressChars = mapOf("a" to "ä", "o" to "ö", "u" to "ü", "s" to "ß", "." to ",")
    private val tags = listOf<String>("!", ".", ",", "?", ";", ":")
    private val sharedPref: SharedPreferences by lazy {
        getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
    }
    private var currentLayout = "qwertz"
    private var vibrationIsActive = true

    private val scope = MainScope()
    private var suggestJob: Job? = null
    private var loadJob: Job? = null
    private var engine: SuggestionEngine? = null
    private var language = "en"
    private var loading = false
    private var suggestionsOn = true
    private var typed = ""
    private lateinit var slots: List<TextView>
    private val handler = Handler(Looper.getMainLooper())
    private var repeatCount = 0
    private var allCaps = false
    private var appliedColors = emptyList<Int>()
    private var shortcuts = listOf<Shortcut>()
    private var isReplacement = false
    private val originalTints = mutableMapOf<Button, ColorStateList?>()
    private val keyAnimators = mutableMapOf<Button, ValueAnimator>()
    private var flash = false
    private fun readColors() =
        listOf("background", "text", "key", "numberkey").map { sharedPref.getInt(it, 0) }

    private val deleteRunnable = object : Runnable {
        override fun run() {
            deleteOnce()
            repeatCount++
            val delay = if (repeatCount > 20) 25L else 50L
            handler.postDelayed(this, delay)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val deviceLanguage = Resources.getSystem().configuration.locales[0].language
        switchLanguage(if (deviceLanguage == "de") "de" else "en")
    }

    override fun onCreateInputView(): View {
        val themed = ContextThemeWrapper(this, R.style.Theme_Jeyboard)
        keyboardView = LayoutInflater.from(themed).inflate(R.layout.keyboard_view, null)
        letterKeys.clear()
        keyAnimators.values.toList().forEach { it.cancel() }
        keyAnimators.clear()
        originalTints.clear()
        isShifted = false
        appliedColors = readColors()
        setupKeys(keyboardView as ViewGroup)
        slots = listOf(R.id.slot1, R.id.slot2, R.id.slot3).map { id ->
            keyboardView.findViewById<TextView>(id).apply {
                setOnClickListener {
                    pick(text.toString())
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                }
            }
        }

        keyboardView.findViewById<View>(R.id.period).setOnLongClickListener {
            showPunctuation(it)
            true
        }

        ViewCompat.setOnApplyWindowInsetsListener(keyboardView) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(bottom = bars.bottom)
            insets
        }

        val copyButton = keyboardView.findViewById<TextView>(R.id.copy)
        val pasteButton = keyboardView.findViewById<TextView>(R.id.clipboard)

        copyButton.setOnClickListener {
            val ic = currentInputConnection ?: return@setOnClickListener
            val selectedText = ic.getSelectedText(0)?.toString()
            if (!selectedText.isNullOrEmpty()) {
                this.copyToClipboard(selectedText)
            }
        }

        pasteButton.setOnClickListener {
            val ic = currentInputConnection ?: return@setOnClickListener
            val pastedText = this.pasteFromClipboard()

            if (!pastedText.isNullOrEmpty()) {
                ic.commitText(pastedText, 1)
            }
        }

        return keyboardView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        flash = sharedPref.getBoolean("fadeColors", false)
        if (readColors() != appliedColors) setInputView(onCreateInputView())
        useDeviceSettings = sharedPref.getBoolean("use_device_settings", true)
        val deviceLanguage = Resources.getSystem().configuration.locales[0].language
        vibrationIsActive = sharedPref.getBoolean("vibmode", true)

        val layout = if (useDeviceSettings) {
            if (deviceLanguage == "de") "qwertz" else "qwerty"
        } else {
            sharedPref.getString("layout", "qwertz") ?: "qwertz"
        }

        if (!sharedPref.getBoolean("use_device_settings_for_lg", true)) {
            language = sharedPref.getString("suggestion_lg", "en") ?: "en"
        } else {
            language = Resources.getSystem().configuration.locales[0].language
        }
        setLayout(layout)
        keyboardView.findViewById<Button>(R.id.numberbutton).text = "12"
        suggestionsOn = info != null && suggestionsAllowed(info) && sharedPref.getBoolean("suggestion", true)
        keyboardView.findViewById<LinearLayout>(R.id.suggestion_layout).visibility = if (suggestionsOn) View.VISIBLE else View.GONE
        Log.d("JeyboardLog", "Suggestionmode: $suggestionsOn")
        shortcuts = ShortcutStore.load(sharedPref)
        refresh()
        Log.d("JeyboardLog", "${info?.packageName} inputType=0x${info?.inputType?.toString(16)}")
        Log.d("JeyboardLog", "Suggestion language: $language")
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd, newSelStart, newSelEnd,
            candidatesStart, candidatesEnd
        )
        refresh()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun setLayout(layout: String) {
        val qwertz = keyboardView.findViewById<LinearLayout>(R.id.qwertz_letter_layout)
        val qwerty = keyboardView.findViewById<LinearLayout>(R.id.qwerty_letter_layout)
        val numberview = keyboardView.findViewById<LinearLayout>(R.id.numberview)
        val devmode = sharedPref.getBoolean("devmode", false)

        keyboardView.findViewById<LinearLayout>(R.id.devrow).visibility = if (devmode) View.VISIBLE else View.GONE
        qwertz.isVisible = layout == "qwertz"
        qwerty.isVisible = layout == "qwerty"
        numberview.isVisible = layout == "numbers"
        if (layout != "numbers") currentLayout = layout
    }

    private fun Context.copyToClipboard(text: String, label: String = "copied text") {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }

    fun Context.pasteFromClipboard(): String? {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        if (!clipboard.hasPrimaryClip()) return null

        val item = clipboard.primaryClip?.getItemAt(0)
        return item?.coerceToText(this)?.toString()
    }

    private fun deleteLastWord() {
        val input = currentInputConnection ?: return
        if (!input.getSelectedText(0).isNullOrEmpty()) {
            input.commitText("", 1)
            return
        }
        val before = input.getTextBeforeCursor(100, 0)?.toString() ?: return
        val wordStart = before.trimEnd().indexOfLast { it.isWhitespace() } + 1
        val count = before.length - wordStart
        if (count > 0) input.deleteSurroundingText(count, 0)
    }


    @SuppressLint("ClickableViewAccessibility")
    private fun setupKeys(group: ViewGroup) {
        val background = sharedPref.getInt("background", 0)
        if (background != 0) keyboardView.setBackgroundColor(background)
        val text = sharedPref.getInt("text", 0)
        val key = sharedPref.getInt("key", 0)
        val numberkey = sharedPref.getInt("numberkey", 0)
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is Button -> {
                    child.setOnClickListener {
                        if (vibrationIsActive) vibrateKey()
                        onKey(child)
                    }
                    if (text != 0) child.setTextColor(text)
                    if (child.tag == "number") {
                        if (numberkey != 0) child.backgroundTintList = ColorStateList.valueOf(numberkey)
                    } else if (key != 0) {
                        child.backgroundTintList = ColorStateList.valueOf(key)
                    }
                    val extra = longPressChars[child.text.toString()]
                    if (extra != null) {
                        child.setOnLongClickListener {
                            if (vibrationIsActive) vibrateKey()
                            typeText(extra)
                            true
                        }
                    } else if (child.tag == "delete") {
                        val threshold = 24 * resources.displayMetrics.density
                        var startX = 0f
                        var swiped = false
                        child.setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    v.isPressed = true
                                    if (vibrationIsActive) vibrateKey()
                                    startX = event.x
                                    swiped = false
                                    stopDeleting()
                                    handler.postDelayed(deleteRunnable, 400L)
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    if (!swiped && startX - event.x > threshold) {
                                        swiped = true
                                        stopDeleting()
                                        deleteLastWord()
                                    }
                                }
                                MotionEvent.ACTION_UP -> {
                                    v.isPressed = false
                                    if (!swiped && repeatCount == 0) deleteOnce()
                                    stopDeleting()
                                }
                                MotionEvent.ACTION_CANCEL -> {
                                    v.isPressed = false
                                    stopDeleting()
                                }
                            }
                            true
                        }
                    } else if (child.tag == "shift") {
                        child.setOnLongClickListener {
                            allCaps = !allCaps
                            isShifted = allCaps
                            child.setText(if (allCaps) "⇪" else "⇧")
                            for (key in letterKeys) {
                                val char = key.text.first()
                                key.text = (if (allCaps) char.uppercaseChar() else char.lowercaseChar()).toString()
                            }
                            true
                        }
                    } else if (child.tag == "space") {
                        child.setOnTouchListener(SpaceCursorTouchListener(this))
                    }
                    if (child.tag == null) letterKeys.add(child)
                }
                is TextView -> if (text != 0) child.setTextColor(text)
                is ViewGroup -> {
                    if (background != 0) child.setBackgroundColor(background)
                    setupKeys(child)
                }
            }
        }
    }

    private fun vibrateKey() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        val time = sharedPref.getFloat("vibtime", 60.0f).toLong()
        vibrator.vibrate(
            android.os.VibrationEffect.createOneShot(time, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }

    private fun onKey(key: Button) {
        val input = currentInputConnection ?: return

        if (flash) flashKey(key)

        when (key.tag) {
            "shift" -> {
                setShift(!isShifted)
                allCaps = false
                key.text = "⇧"
            }
            "delete" -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            "space" -> input.commitText(" ", 1)
            "language" -> switchLanguage(if (language == "de") "en" else "de")
            "numbers" -> {
                val numberview = keyboardView.findViewById<LinearLayout>(R.id.numberview)
                if (!numberview.isVisible) {
                    setLayout("numbers")
                    key.text = "AB"
                } else {
                    setLayout(currentLayout)
                    key.text = "12"
                }
            }
            "enter" -> {
                if (!sendDefaultEditorAction(true)) input.commitText("\n", 1)
            }
            "tab" -> {
                input.commitText("    ", 1)
            }
            else -> {
                if (tags.contains(key.text) && input.getTextBeforeCursor(1, 0)?.toString() == " " && suggestionsOn) {
                    input.beginBatchEdit()
                    input.deleteSurroundingText(1, 0)
                    input.commitText(key.text, 1)
                    input.commitText(" ", 1)
                    input.endBatchEdit()
                } else {
                    input.commitText(key.text, 1)
                }
                if (isShifted && !allCaps) setShift(false)
            }
        }
    }

    private fun typeText(text: String) {
        val output = if (isShifted) text.first().uppercaseChar().toString() else text
        currentInputConnection?.commitText(output, 1)
        if (isShifted) setShift(false)
    }

    private fun showPunctuation(anchor: View) {
        val bar = LinearLayout(anchor.context).apply {
            setBackgroundResource(R.color.background)
            elevation = 8f
        }
        val popup = PopupWindow(bar, WRAP_CONTENT, WRAP_CONTENT).apply {
            isOutsideTouchable = true
        }

        val width = (40 * anchor.resources.displayMetrics.density).toInt()
        val inflater = LayoutInflater.from(anchor.context)
        val input = currentInputConnection ?: return

        for (symbol in listOf(",", "?", "!", ":", "/", "\\")) {
            val key = inflater.inflate(R.layout.popout_key, bar, false) as MaterialButton
            key.text = symbol
            key.layoutParams = LinearLayout.LayoutParams(width, anchor.height)
            key.setOnClickListener {
                if (tags.contains(key.text) && input.getTextBeforeCursor(1, 0)?.toString() == " " && suggestionsOn) {
                    input.beginBatchEdit()
                    input.deleteSurroundingText(1, 0)
                    input.commitText(key.text, 1)
                    input.commitText(" ", 1)
                    input.endBatchEdit()
                } else {
                    input.commitText(key.text, 1)
                }
            }
            bar.addView(key)
        }
        val cancel = inflater.inflate(R.layout.popout_key, bar, false) as MaterialButton
        cancel.text = "X"
        cancel.setOnClickListener {
            popup.dismiss()
        }
        val cancelcolor = sharedPref.getInt("background", 0)
        val canceltextcolor = sharedPref.getInt("key", 0)
        if (cancelcolor == 0) {
            cancel.setBackgroundColor(ContextCompat.getColor(this, R.color.background))
        } else {
            cancel.setBackgroundColor(cancelcolor)
        }
        if (canceltextcolor == 0) {
            cancel.setTextColor(ContextCompat.getColor(this, R.color.black))
        } else {
            cancel.setTextColor(canceltextcolor)
        }
        cancel.layoutParams = LinearLayout.LayoutParams(width, anchor.height)
        bar.addView(cancel)

        bar.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        popup.showAsDropDown(
            anchor,
            (anchor.width - bar.measuredWidth) / 2,
            -(anchor.height + bar.measuredHeight)
        )
    }

    private fun setShift(shifted: Boolean) {
        isShifted = shifted
        allCaps = false
        for (key in letterKeys) {
            val char = key.text.first()
            key.text = (if (shifted) char.uppercaseChar() else char.lowercaseChar()).toString()
        }
    }

    private fun switchLanguage(lang: String) {
        language = lang
        engine = null
        loading = true
        refresh()
        loadJob?.cancel()
        loadJob = scope.launch {
            engine = try {
                withContext(Dispatchers.IO) {
                    DictionaryLoader().loadEngine(this@KeyboardService, lang)
                }
            } catch (e: IOException) {
                Log.e("Jeyboard", "Dictionary for $lang is missing!", e)
                null
            }
            loading = false
            refresh()
        }
    }

    private fun refresh() {
        if (!::slots.isInitialized) return
        suggestJob?.cancel()
        slots.forEach { it.text = "" }
        isReplacement = false
        if (!suggestionsOn) return

        val before = currentInputConnection?.getTextBeforeCursor(60, 0)?.toString() ?: return

        val lastPart = before.takeLastWhile { !it.isWhitespace() }
        val match = shortcuts.firstOrNull { it.name.equals(lastPart, ignoreCase = true) }

        if (match != null) {
            isReplacement = true
            typed = lastPart
            slots[1].text = match.text
            return
        } else if (lastPart.startsWith("/date")) {
            val pattern = if (language == "de") "dd.MM.yyyy" else "MM.dd.yyyy"
            isReplacement = true
            typed = lastPart
            slots[1].text = LocalDate.now().format(DateTimeFormatter.ofPattern(pattern))
            return
        } else if (lastPart.startsWith("/time")) {
            isReplacement = true
            typed = lastPart
            val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            slots[1].text = LocalTime.now().format(timeFormatter)

            return
        }

        if (loading) {
            slots[1].text = if (language == "de") "Laden..." else "loading..."
            return
        }

        val tokens = before.split(Regex("[^\\p{L}\\p{M}'’]+"))
        typed = tokens.last()
        val previous = tokens.getOrNull(tokens.size - 2)?.ifEmpty { null }
        val current = engine ?: return
        val word = typed

        suggestJob = scope.launch {
            val result = withContext(Dispatchers.Default) { current.suggest(word, previous) }
            slots.forEachIndexed { i, slot -> slot.text = result.getOrElse(i) { "" } }
        }
    }

    private fun pick(word: String) {
        if (word.isEmpty()) return
        if (!isReplacement && loading) return

        currentInputConnection?.apply {
            beginBatchEdit()
            deleteSurroundingText(typed.length, 0)
            commitText("$word ", 1)
            endBatchEdit()
        }
    }

    private fun suggestionsAllowed(info: EditorInfo): Boolean {
        val type = info.inputType
        val cls = type and InputType.TYPE_MASK_CLASS
        val variation = type and InputType.TYPE_MASK_VARIATION
        if (cls != InputType.TYPE_CLASS_TEXT) return false

        val noSuggestions = type and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS != 0
        if (noSuggestions && variation != InputType.TYPE_TEXT_VARIATION_URI) return false

        return variation !in listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )
    }

    private fun deleteOnce() {
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    private fun stopDeleting() {
        handler.removeCallbacks(deleteRunnable)
        repeatCount = 0
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopDeleting()
        super.onFinishInputView(finishingInput)
    }

    private fun flashKey(key: Button) {
        keyAnimators.remove(key)?.cancel()
        val original = originalTints.getOrPut(key) { key.backgroundTintList }
        val randomColor = Color.rgb(Random.nextInt(256), Random.nextInt(256), Random.nextInt(256))

        keyAnimators[key] = ValueAnimator.ofArgb(original?.defaultColor ?: Color.GRAY, randomColor).apply {
            duration = sharedPref.getFloat("fadeTime", 250f).toLong()
            repeatMode = ValueAnimator.REVERSE
            repeatCount = 1
            addUpdateListener {
                key.backgroundTintList = ColorStateList.valueOf(it.animatedValue as Int)
            }
            doOnEnd { key.backgroundTintList = original }
            start()
        }
    }
}