package com.gitaapp.core.repository

import android.content.Context
import com.gitaapp.data.model.HindiChapter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hindi summaries, explanations and word meanings, read from the assets one chapter at a time.
 * They are not in the database, so the texts can change without touching bookmarks and progress.
 */
@Singleton
class HindiContent @Inject constructor(@ApplicationContext private val context: Context) {
    private val loaded = ConcurrentHashMap<Int, HindiChapter>()

    suspend fun chapter(number: Int): HindiChapter = loaded[number] ?: withContext(Dispatchers.IO) {
        val text = context.assets.open("hindi/$number.json").bufferedReader().use { it.readText() }
        Json.decodeFromString<HindiChapter>(text).also { loaded[number] = it }
    }
}
