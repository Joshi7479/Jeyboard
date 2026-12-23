package com.joshi7479.Jeyboard.dictionary

import android.content.Context
import com.joshi7479.Jeyboard.suggest.SuggestionEngine
import com.joshi7479.Jeyboard.suggest.Word

class DictionaryLoader {
    fun loadEngine(context: Context, lang: String): SuggestionEngine {
        fun <T> read(name: String, block: (Sequence<List<String>>) -> T): T =
            context.assets.open(name).bufferedReader().useLines { lines ->
                block(lines.map { it.split('\t') })
            }

        val words = read("$lang.tsv") { rows -> rows.map { Word(it[0], it[1].toLong()) }.toList() }
        val bigrams = HashMap<String, HashMap<String, Long>>()
        read("${lang}_bigrams.tsv") { rows ->
            rows.forEach { bigrams.getOrPut(it[0].lowercase()) { HashMap() }[it[1]] = it[2].toLong() }
        }
        return SuggestionEngine(words, bigrams)
    }
}