package com.gitaapp.data.model

import kotlinx.serialization.Serializable

/** What `assets/hindi/<chapter>.json` holds: the Hindi texts that the database only has in English. */
@Serializable
data class HindiChapter(val meaning: String, val summary: String, val verses: List<HindiVerse>)

/** [words] are pairs of a Sanskrit word and its Hindi meaning. */
@Serializable
data class HindiVerse(val explanation: String, private val words: List<List<String>>) {
    val wordMeanings: List<WordMeaning> get() = words.map { (word, meaning) -> WordMeaning(word, meaning) }
}
