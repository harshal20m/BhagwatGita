package com.gitaapp.data.model

import kotlinx.serialization.Serializable

/** A published version of the app that is newer than the installed one. */
@Serializable
data class AppUpdate(
    val version: String,
    val url: String,
    val size: Long,
    val sha256: String? = null,
    val newsEn: List<String> = emptyList(),
    val newsHi: List<String> = emptyList()
) {
    fun news(isHindi: Boolean): List<String> = (if (isHindi) newsHi else newsEn).ifEmpty { newsEn + newsHi }
}

/** Compares versions like "v2.3.1" and "2.10" number by number. */
fun isNewerVersion(version: String, than: String): Boolean {
    fun numbers(text: String) = Regex("""\d+""").findAll(text).map { it.value.toIntOrNull() ?: 0 }.toList()
    val a = numbers(version); val b = numbers(than)
    for (i in 0 until maxOf(a.size, b.size)) {
        val difference = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
        if (difference != 0) return difference > 0
    }
    return false
}

/** The "- " points of release notes as plain text, in one of the two languages. */
fun releaseNews(notes: String, isHindi: Boolean): List<String> = notes.lines().map { it.trim() }
    .filter { it.startsWith("- ") || it.startsWith("* ") }
    .map { it.drop(2).replace("**", "").replace("`", "").trim() }
    .filter { point ->
        val hindi = point.count { it in '\u0900'..'\u097F' }
        val latin = point.count { it in 'a'..'z' || it in 'A'..'Z' }
        point.isNotEmpty() && (hindi > latin) == isHindi
    }
