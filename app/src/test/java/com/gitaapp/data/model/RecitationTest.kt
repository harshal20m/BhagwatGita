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

class RecitationTest {

    @Test fun pagesAreFilledInOrder() {
        assertEquals(listOf(0..1, 2..3, 4..4), fillPages(listOf(40, 50, 60, 30, 60), pageHeight = 100, gap = 10))
        assertEquals("a shloka taller than the page gets its own", listOf(0..0, 1..1, 2..2), fillPages(listOf(10, 500, 10), 100, 10))
        assertEquals(emptyList<IntRange>(), fillPages(emptyList(), 100, 10))
    }

    @Test fun chapterOpensAndClosesWithJoinedVowels() {
        assertEquals("अथ प्रथमोऽध्यायः", chapterOpening(1))
        assertTrue(chapterClosing(1, "अर्जुनविषादयोग").endsWith("श्रीकृष्णार्जुनसंवादेऽर्जुनविषादयोगो नाम प्रथमोऽध्यायः ॥"))
        assertTrue(chapterClosing(8, "अक्षरब्रह्मयोग").endsWith("संवादेऽक्षरब्रह्मयोगो नामाष्टमोऽध्यायः ॥"))
        assertTrue(chapterClosing(11, "विश्वरूपदर्शनयोग").endsWith("संवादे विश्वरूपदर्शनयोगो नामैकादशोऽध्यायः ॥"))
    }

    /** Every shloka ends with its own number, has nothing but Sanskrit in it, and names its speaker on a line of its own. */
    @Test fun allShlokasAreReadyToRecite() {
        var speakers = 0
        val problems = Json.parseToJsonElement(File("src/main/assets/gita_verses.json").readText()).jsonArray.mapNotNull { v ->
            fun number(key: String) = v.jsonObject.getValue(key).jsonPrimitive.int
            val lines = reciteLines(v.jsonObject.getValue("sanskrit_text").jsonPrimitive.content, number("verse_number"))
            speakers += lines.count(::isSpeakerLine)
            val text = lines.joinToString("\n")
            val end = Regex("""[^।॥\s] ॥ ([०-९]+) ॥$""").find(text)
            val isGood = end != null && end.groupValues[1].map { it - '०' }.joinToString("").toInt() == number("verse_number") &&
                lines.none { it.isBlank() } && !Regex("[A-Za-z0-9|()]").containsMatchIn(text)
            "${number("chapter_number")}.${number("verse_number")}: $text".takeUnless { isGood }
        }
        assertTrue("${problems.size}: ${problems.take(5)}", problems.isEmpty())
        assertEquals(60, speakers)
    }
}
