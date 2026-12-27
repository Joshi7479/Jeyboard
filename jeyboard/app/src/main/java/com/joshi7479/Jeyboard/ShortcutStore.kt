package com.joshi7479.Jeyboard

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class Shortcut(val name: String, val text: String)

object ShortcutStore {
    private const val KEY = "shortcuts"

    fun load(prefs: SharedPreferences): MutableList<Shortcut> {
        val json = prefs.getString(KEY, null)
            ?: return mutableListOf(Shortcut("/test", "Test"))

        val array = JSONArray(json)
        return MutableList(array.length()) { i ->
            val obj = array.getJSONObject(i)
            Shortcut(obj.getString("name"), obj.getString("text"))
        }
    }

    fun save(prefs: SharedPreferences, shortcuts: List<Shortcut>) {
        val array = JSONArray()
        shortcuts.forEach {
            array.put(JSONObject().put("name", it.name).put("text", it.text))
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }
}