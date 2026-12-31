package com.gitaapp.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HindiChapterTest {

    private val latin = Regex("[A-Za-z]")

    /** Hindi mode must have every text, for every verse, without English in between. */
    @Test fun everyVerseHasItsHindiTexts() {
        val counts = Json.parseToJsonElement(File("src/main/assets/gita_chapters.json").readText()).jsonArray
            .map { it.jsonObject.getValue("verse_count").jsonPrimitive.int }
        assertEquals(18, counts.size)
        val problems = counts.flatMapIndexed { i, count ->
            val chapter = Json.decodeFromString<HindiChapter>(File("src/main/assets/hindi/${i + 1}.json").readText())
            buildList {
                if (chapter.verses.size != count) add("${i + 1}: ${chapter.verses.size} of $count verses")
                if (listOf(chapter.meaning, chapter.summary).any { it.isBlank() || latin in it }) add("${i + 1}: summary")
                chapter.verses.forEachIndexed { v, verse ->
                    if (verse.explanation.length < 30 || latin in verse.explanation) add("${i + 1}.${v + 1}: explanation")
                    if (verse.wordMeanings.size < 4 || verse.wordMeanings.any { it.word.isBlank() || it.meaning.isBlank() || latin in "${it.word}${it.meaning}" })
                        add("${i + 1}.${v + 1}: words")
                }
            }
        }
        assertTrue(problems.toString(), problems.isEmpty())
    }
}
