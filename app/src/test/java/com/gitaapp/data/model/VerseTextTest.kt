package com.gitaapp.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VerseTextTest {

    @Test fun translationLosesItsNumberAndLineBreaks() {
        assertEquals("Dhritarashtra said What did", cleanTranslation("1.1 Dhritarashtra said  What\ndid"))
        assertEquals("अर्जुन ने कहा", cleanTranslation("।।1.28 1.29।।अर्जुन ने कहा"))
    }

    @Test fun hindiQuestionMarksThatAskNothingAreCommas() {
        assertEquals("कर्म में तुम्हारा अधिकार है, फल में कभी नहीं।", cleanTranslation("कर्म में तुम्हारा अधिकार है? फल में कभी नहीं।"))
        assertEquals("दुःख क्या होगा ? जिस समय, हे कौन्तेय।", cleanTranslation("दुःख क्या होगा ? जिस समय, हे कौन्तेय।"))
        assertEquals("कर्म क्या है? इसलिये, उठो।", cleanTranslation("कर्म क्या है? इसलिये, उठो।"))
        assertEquals("जिस समय, हे कौन्तेय, तुम।", cleanTranslation("जिस समय? हे कौन्तेय? तुम।"))
        assertEquals("What did they do, O Sanjaya?", cleanTranslation("1.1 What did they do, O Sanjaya?"))
    }

    @Test fun sanskritLosesItsTrailingNumber() {
        assertEquals("क ।\nख ॥", cleanSanskrit("क |\nख ||२-१४||"))
    }

    @Test fun transliterationKeepsItsLines() {
        assertEquals("a b\nc d", cleanTransliteration("a b .\nc d ||2-14||"))
        assertEquals("tumulo’bhyanunādayan", cleanTransliteration("tumulo.abhyanunādayan (lo vyanu)||1-19||"))
    }

    @Test fun wordsAndCommentaryAreSeparated() {
        val raw = "2.14 तु indeed? शीत cold? heat and pain? भारत O Bharata.Commentary -- Cold? heat? come. Why? Because."
        assertEquals(
            listOf(WordMeaning("तु", "indeed"), WordMeaning("शीत", "cold, heat and pain"), WordMeaning("भारत", "O Bharata")),
            parseWordMeanings(raw)
        )
        assertEquals("Cold, heat, come. Why? Because.", englishCommentary(raw))
        assertNull(englishCommentary("2.1 तु indeed."))
    }

    @Test fun strayTextsOfTheSourceAreLeftOut() {
        assertEquals("क ।\nख ॥", cleanSanskrit("क | (or ग)\nख (var घ) ||२-१४||"))
        assertEquals(listOf(WordMeaning("उवाच", "said")), parseWordMeanings("2.1 उवाच said.No Commentary."))
        assertEquals(listOf(WordMeaning("तु", "indeed")), parseWordMeanings("English Commentary By Swami Sivananda2.17 तु indeed.Commentary Brahman"))
        assertEquals(listOf(WordMeaning("चापम्", "bow")), parseWordMeanings("1.47 चापम् bow.Thus in the Upanishads of the glorious Gita? ends"))
        assertEquals(listOf(WordMeaning("न", "not"), WordMeaning("च", "and")), parseWordMeanings("2.23 न not, ,च and?"))
        assertEquals(emptyList<WordMeaning>(), parseWordMeanings("Swami Sivananda did not comment on this sloka"))
    }

    @Test fun searchPreviewIsCutBetweenWords() {
        val text = (1..40).joinToString(" ") { "शब्द$it" }
        assertEquals("…शब्द16 शब्द17 शब्द18 शब्द19 शब्द20 शब्द21 शब्द22 शब्द23 शब्द24 शब्द25 शब्द26 शब्द27 शब्द28…", searchPreview(text, "शब्द20"))
        assertEquals("a short text", searchPreview("a short text", "SHORT"))
        assertEquals("a short text", searchPreview("a short text", "missing"))
        val long = "क".repeat(200)
        assertEquals(long, searchPreview(long, "क".repeat(50)))
        assertEquals("start ${"x".repeat(100)}…", searchPreview("start ${"x".repeat(100)} ${"y".repeat(60)} end", "missing"))
    }

    /** Every bundled verse must come out readable, not only the examples above. */
    @Test fun allBundledVersesAreClean() {
        val verses = Json.parseToJsonElement(File("src/main/assets/gita_verses.json").readText()).jsonArray.map { it.jsonObject }
        fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content
        assertEquals(701, verses.size)
        val problems = verses.flatMap { v ->
            val id = "${v.text("chapter_number")}.${v.text("verse_number")}"
            buildList {
                for (key in listOf("translation", "commentary")) {
                    val text = cleanTranslation(v.text(key))
                    if (text.isBlank() || text.first().isDigit() || text.first() == '।') add("$id $key: ${text.take(30)}")
                }
                val sanskrit = cleanSanskrit(v.text("sanskrit_text"))
                if (sanskrit.isBlank() || '|' in sanskrit) add("$id sanskrit: ${sanskrit.takeLast(30)}")
                if (cleanTransliteration(v.text("transliteration")).let { it.isBlank() || "||" in it }) add("$id transliteration")
                if (parseWordMeanings(v.text("word_meanings")).any { (_, meaning) ->
                        '?' in meaning || meaning.length > 150 || Regex("[\u0900-\u097F]|[Cc]ommentar|Upanishads").containsMatchIn(meaning)
                    }) add("$id words: ${parseWordMeanings(v.text("word_meanings")).maxBy { it.meaning.length }}")
            }
        }
        assertTrue("${problems.size}: ${problems.take(15)}", problems.isEmpty())
    }
}
