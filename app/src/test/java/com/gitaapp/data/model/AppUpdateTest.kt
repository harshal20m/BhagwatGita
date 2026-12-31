package com.gitaapp.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {

    @Test fun versionsAreComparedAsNumbers() {
        assertTrue(isNewerVersion("v2.3.2", "2.3.1"))
        assertTrue(isNewerVersion("2.10.0", "2.9.9"))
        assertTrue(isNewerVersion("v3", "2.9.9"))
        assertTrue(isNewerVersion("2.3.1", "2.3"))
    }

    @Test fun sameOrOlderVersionsAreNoUpdate() {
        assertFalse(isNewerVersion("v2.3.1", "2.3.1"))
        assertFalse(isNewerVersion("2.3", "2.3.0"))
        assertFalse(isNewerVersion("v2.2.9", "2.3.0"))
        assertFalse(isNewerVersion("latest", "2.3.0"))
    }

    @Test fun newsComeInOneLanguage() {
        val notes = """
            ### What's new
            - **New logo**, and you can choose
            - **श्लोक पाठ:** only the shlokas, like a book
            * Bugs fixed

            ### नया क्या है
            - **नया लोगो**, और चुनाव आपका

            Download `BhagwatGita.apk` below - and open it.
        """.trimIndent()
        assertEquals(listOf("New logo, and you can choose", "श्लोक पाठ: only the shlokas, like a book", "Bugs fixed"), releaseNews(notes, isHindi = false))
        assertEquals(listOf("नया लोगो, और चुनाव आपका"), releaseNews(notes, isHindi = true))
        assertEquals(emptyList<String>(), releaseNews("", isHindi = true))
    }

    @Test fun missingLanguageFallsBackToTheOther() {
        assertEquals(listOf("New"), AppUpdate("1.0", "", 1, newsEn = listOf("New")).news(isHindi = true))
    }
}
