package com.joshi7479.Jeyboard

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Debug
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {
    private val sharedPref: SharedPreferences by lazy {
        getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnEnable).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<Button>(R.id.btnSelect).setOnClickListener {
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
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

}


