package com.joshi7479.Jeyboard

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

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
    }
}


