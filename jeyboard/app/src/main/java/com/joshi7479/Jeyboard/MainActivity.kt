package com.joshi7479.Jeyboard

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.slider.Slider


class MainActivity : AppCompatActivity() {
    private val sharedPref: SharedPreferences by lazy {
        getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
    }
    val shortcuts = mutableListOf<Shortcut>()
    private val hexRegex = Regex("^#?[0-9A-Fa-f]{6}$")
    @SuppressLint("UseKtx")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnEnable).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        shortcuts.addAll(ShortcutStore.load(sharedPref))

        findViewById<Button>(R.id.btnSelect).setOnClickListener {
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }

        findViewById<Button>(R.id.settings).setOnClickListener {
            findViewById<LinearLayout>(R.id.settings_layout).visibility = View.VISIBLE
            findViewById<LinearLayout>(R.id.main).visibility = View.GONE
        }

        findViewById<Button>(R.id.settingsdone).setOnClickListener {
            findViewById<LinearLayout>(R.id.settings_layout).visibility = View.GONE
            findViewById<LinearLayout>(R.id.main).visibility = View.VISIBLE
        }

        findViewById<Button>(R.id.qwerty).setOnClickListener {
            sharedPref.edit().putBoolean("use_device_settings", false).apply()
            sharedPref.edit().putString("layout", "qwerty").apply()
        }

        findViewById<Button>(R.id.qwertz).setOnClickListener {
            sharedPref.edit().putBoolean("use_device_settings", false).apply()
            sharedPref.edit().putString("layout", "qwertz").apply()
        }

        findViewById<Button>(R.id.reset).setOnClickListener {
            sharedPref.edit().putBoolean("use_device_settings", true).apply()
        }

        findViewById<Button>(R.id.de).setOnClickListener {
            sharedPref.edit().putBoolean("use_device_settings_for_lg", false).apply()
            sharedPref.edit().putString("suggestion_lg", "de").apply()
            Toast.makeText(this, "Textvorschläge auf Deutsch eingestellt", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.en).setOnClickListener {
            sharedPref.edit().putBoolean("use_device_settings_for_lg", false).apply()
            sharedPref.edit().putString("suggestion_lg", "en").apply()
            Toast.makeText(this, "Suggestion language set to English", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.reset_lg).setOnClickListener {
            sharedPref.edit().putBoolean("use_device_settings_for_lg", true).apply()
        }

        if (sharedPref.getBoolean("devmode", false)) {
            findViewById<Button>(R.id.devmode).setBackgroundColor(0xFF00F000.toInt())
        } else {
            findViewById<Button>(R.id.devmode).setBackgroundColor(0xFFF00000.toInt())
        }

        findViewById<Button>(R.id.devmode).setOnClickListener {
            if (!sharedPref.getBoolean("devmode", false)) {
                findViewById<EditText>(R.id.tryit).hideKeyboard()
                sharedPref.edit().putBoolean("devmode", true).apply()
                findViewById<Button>(R.id.devmode).setBackgroundColor(0xFF00F000.toInt())
                findViewById<EditText>(R.id.tryit).showKeyboard()
            } else {
                findViewById<EditText>(R.id.tryit).hideKeyboard()
                sharedPref.edit().putBoolean("devmode", false).apply()
                findViewById<Button>(R.id.devmode).setBackgroundColor(0xFFF00000.toInt())
                findViewById<EditText>(R.id.tryit).showKeyboard()
            }
        }

        if (sharedPref.getBoolean("vibmode", true)) {
            findViewById<Button>(R.id.vibmode).setBackgroundColor(0xFF00F000.toInt())
        } else {
            findViewById<Button>(R.id.vibmode).setBackgroundColor(0xFFF00000.toInt())
        }

        findViewById<Button>(R.id.vibmode).setOnClickListener {
            if (!sharedPref.getBoolean("vibmode", false)) {
                findViewById<EditText>(R.id.tryit).hideKeyboard()
                sharedPref.edit().putBoolean("vibmode", true).apply()
                findViewById<Button>(R.id.vibmode).setBackgroundColor(0xFF00F000.toInt())
                findViewById<EditText>(R.id.tryit).showKeyboard()
                Toast.makeText(this, "Vibrations are now activated", Toast.LENGTH_SHORT).show()
            } else {
                findViewById<EditText>(R.id.tryit).hideKeyboard()
                sharedPref.edit().putBoolean("vibmode", false).apply()
                findViewById<Button>(R.id.vibmode).setBackgroundColor(0xFFF00000.toInt())
                findViewById<EditText>(R.id.tryit).showKeyboard()
                Toast.makeText(this, "Vibrations are now deactivated", Toast.LENGTH_SHORT).show()
            }
        }

        if (sharedPref.getBoolean("suggestion", true)) {
            findViewById<Button>(R.id.suggestions).setBackgroundColor(0xFF00F000.toInt())
        } else {
            findViewById<Button>(R.id.suggestions).setBackgroundColor(0xFFF00000.toInt())
        }

        findViewById<Button>(R.id.suggestions).setOnClickListener {
            if (!sharedPref.getBoolean("suggestion", false)) {
                findViewById<EditText>(R.id.tryit).hideKeyboard()
                sharedPref.edit().putBoolean("suggestion", true).apply()
                findViewById<Button>(R.id.suggestions).setBackgroundColor(0xFF00F000.toInt())
                findViewById<EditText>(R.id.tryit).showKeyboard()
                Toast.makeText(this, "Suggestions are now activated", Toast.LENGTH_SHORT).show()
            } else {
                findViewById<EditText>(R.id.tryit).hideKeyboard()
                sharedPref.edit().putBoolean("suggestion", false).apply()
                findViewById<Button>(R.id.suggestions).setBackgroundColor(0xFFF00000.toInt())
                findViewById<EditText>(R.id.tryit).showKeyboard()
                Toast.makeText(this, "Suggestions are now deactivated", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.colors).setOnClickListener {
            findViewById<LinearLayout>(R.id.main).visibility = View.GONE
            findViewById<LinearLayout>(R.id.color_layout).visibility = View.VISIBLE
        }

        findViewById<Button>(R.id.shortcut).setOnClickListener {
            findViewById<LinearLayout>(R.id.settings_layout).visibility = View.GONE
            findViewById<LinearLayout>(R.id.shortcut_layout).visibility = View.VISIBLE
            renderShortcuts()
        }

        findViewById<Button>(R.id.shortcut_add).setOnClickListener {
            showEditDialog(null)
        }

        findViewById<Button>(R.id.shortcut_done).setOnClickListener {
            findViewById<LinearLayout>(R.id.settings_layout).visibility = View.VISIBLE
            findViewById<LinearLayout>(R.id.shortcut_layout).visibility = View.GONE
        }

        val keyhexInput = findViewById<EditText>(R.id.keyhexInput)
        val keycolorPreview = findViewById<View>(R.id.keycolorPreview)
        val numberkeyhexInput = findViewById<EditText>(R.id.numberkeyhexInput)
        val numberkeycolorPreview = findViewById<View>(R.id.numberkeycolorPreview)
        val backgroundhexInput = findViewById<EditText>(R.id.backgroundhexInput)
        val backgroundcolorPreview = findViewById<View>(R.id.backgroundcolorPreview)
        val texthexInput = findViewById<EditText>(R.id.texthexInput)
        val textcolorPreview = findViewById<View>(R.id.textcolorPreview)
        val slider = findViewById<Slider>(R.id.slider)

        slider.addOnChangeListener { slider, value, fromUser ->
            sharedPref.edit().putFloat("vibtime", value).apply()
        }

        keyhexInput.doAfterTextChanged { text ->
            val input = text.toString()

            if (hexRegex.matches(input)) {
                val color = Color.parseColor("#" + input.removePrefix("#"))
                keycolorPreview.setBackgroundColor(color)
                sharedPref.edit().putInt("key", color).apply()
                keyhexInput.error = null
            } else if (input.removePrefix("#").length >= 6) {
                keyhexInput.error = "Wrong Hexcode"
            } else {
                keyhexInput.error = null
            }
        }

        numberkeyhexInput.doAfterTextChanged { text ->
            val input = text.toString()

            if (hexRegex.matches(input)) {
                val color = Color.parseColor("#" + input.removePrefix("#"))
                numberkeycolorPreview.setBackgroundColor(color)
                sharedPref.edit().putInt("numberkey", color).apply()
                numberkeyhexInput.error = null
            } else if (input.removePrefix("#").length >= 6) {
                numberkeyhexInput.error = "Wrong Hexcode"
            } else {
                numberkeyhexInput.error = null
            }
        }

        backgroundhexInput.doAfterTextChanged { text ->
            val input = text.toString()

            if (hexRegex.matches(input)) {
                val color = Color.parseColor("#" + input.removePrefix("#"))
                backgroundcolorPreview.setBackgroundColor(color)
                sharedPref.edit().putInt("background", color).apply()
                backgroundhexInput.error = null
            } else if (input.removePrefix("#").length >= 6) {
                backgroundhexInput.error = "Wrong Hexcode"
            } else {
                backgroundhexInput.error = null
            }
        }

        texthexInput.doAfterTextChanged { text ->
            val input = text.toString()

            if (hexRegex.matches(input)) {
                val color = Color.parseColor("#" + input.removePrefix("#"))
                textcolorPreview.setBackgroundColor(color)
                sharedPref.edit().putInt("text", color).apply()
                texthexInput.error = null
            } else if (input.removePrefix("#").length >= 6) {
                texthexInput.error = "Wrong Hexcode"
            } else {
                texthexInput.error = null
            }
        }

        findViewById<Button>(R.id.done).setOnClickListener {
            findViewById<LinearLayout>(R.id.main).visibility = View.VISIBLE
            findViewById<LinearLayout>(R.id.color_layout).visibility = View.GONE
        }
    }

    fun View.showKeyboard(delayMillis: Long = 2000L) {
        requestFocus()
        postDelayed({
            ViewCompat.getWindowInsetsController(this)
                ?.show(WindowInsetsCompat.Type.ime())
        }, delayMillis)
    }

    fun View.hideKeyboard(delayMillis: Long = 500L) {
        postDelayed({
            ViewCompat.getWindowInsetsController(this)
                ?.hide(WindowInsetsCompat.Type.ime())
        }, delayMillis)
    }

    private fun renderShortcuts() {
        val container = findViewById<LinearLayout>(R.id.shortcut_list)
        container.removeAllViews()

        shortcuts.forEachIndexed { index, shortcut ->
            val row = layoutInflater.inflate(R.layout.shortcut, container, false)

            row.findViewById<TextView>(R.id.name).text = shortcut.name
            row.findViewById<TextView>(R.id.text).text = shortcut.text

            row.findViewById<Button>(R.id.edit).setOnClickListener {
                showEditDialog(index)
            }
            row.findViewById<Button>(R.id.delete).setOnClickListener {
                shortcuts.removeAt(index)
                ShortcutStore.save(sharedPref, shortcuts)
                renderShortcuts()
            }

            container.addView(row)
        }
    }

    private fun showEditDialog(index: Int?) {
        val current = index?.let { shortcuts[it] }

        val nameInput = EditText(this).apply {
            hint = getString(R.string.shortcut_hint)
            setText(current?.name ?: "")
        }
        val textInput = EditText(this).apply {
            hint = getString(R.string.shortcut_hint_two)
            setText(current?.text ?: "")
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(nameInput)
            addView(textInput)
        }

        AlertDialog.Builder(this)
            .setTitle(if (index == null) getString(R.string.new_shortcut) else getString(R.string.edit))
            .setView(layout)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                var name = nameInput.text.toString().trim()
                val text = textInput.text.toString()

                if (name.isEmpty() || text.isEmpty()) {
                    Toast.makeText(this, getString(R.string.both_fields), Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (!name.startsWith("/")) {
                    name = "/" + name
                }

                if (index == null) {
                    shortcuts.add(Shortcut(name, text))
                } else {
                    shortcuts[index] = Shortcut(name, text)
                }
                ShortcutStore.save(sharedPref, shortcuts)
                renderShortcuts()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

}


