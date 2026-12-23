package com.joshi7479.Jeyboard.suggest

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln

fun normalize(s: String): String =
    Normalizer.normalize(s.lowercase(Locale.ROOT).replace("ß", "ss"), Normalizer.Form.NFD)
        .replace(Regex("[\\p{M}'’]"), "")

class Word(val text: String, val freq: Long) {
    val key = normalize(text)
}

fun isOneTypo(a: String, b: String): Boolean {
    if (a == b || abs(a.length - b.length) > 1) return false
    val i = a.commonPrefixWith(b).length
    return when {
        a.length > b.length -> a.substring(i + 1) == b.substring(i)
        a.length < b.length -> a.substring(i) == b.substring(i + 1)
        else -> a.substring(i + 1) == b.substring(i + 1) ||
                (i + 1 < a.length && a[i] == b[i + 1] && a[i + 1] == b[i] &&
                        a.substring(i + 2) == b.substring(i + 2))
    }
}

class SuggestionEngine(
    words: List<Word>,
    private val bigrams: Map<String, Map<String, Long>>
) {
    private val sorted = words.sortedBy { it.key }

    private fun completions(prefix: String): Sequence<Word> {
        val start = -sorted.binarySearch { if (it.key < prefix) -1 else 1 } - 1
        return (start until sorted.size).asSequence()
            .map { sorted[it] }
            .takeWhile { it.key.startsWith(prefix) }
    }

    fun suggest(typed: String, previous: String?): List<String> {
        val next = previous?.let { bigrams[it.lowercase()] }.orEmpty()
        if (typed.isEmpty()) {
            return next.entries.sortedByDescending { it.value }.map { it.key }.take(3)
        }
        val key = normalize(typed)
        if (key.isEmpty()) return emptyList()

        val scored = completions(key).map { it to 0.0 }.toMutableList()
        if (key.length >= 3) {
            sorted.filter { !it.key.startsWith(key) && isOneTypo(key, it.key) }
                .forEach { scored += it to -4.0 }
        }
        return scored
            .sortedByDescending { (w, penalty) ->
                ln(w.freq.toDouble()) + penalty + ln(1.0 + (next[w.text] ?: 0L))
            }
            .map { (w, _) ->
                if (typed.first().isUpperCase()) w.text.replaceFirstChar { it.uppercase() } else w.text
            }
            .distinctBy { it.lowercase() }
            .take(3)
    }
}