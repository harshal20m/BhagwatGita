package com.gitaapp.ui.screens.recite

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitaapp.core.di.PreferencesManager
import com.gitaapp.core.repository.GitaRepository
import com.gitaapp.data.model.AppLanguage
import com.gitaapp.data.model.Chapter
import com.gitaapp.data.model.FontSize
import com.gitaapp.data.model.Verse
import com.gitaapp.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class ReciteUiState(
    val chapter: Chapter,
    val verses: List<Verse>,
    val isHindi: Boolean,
    val fontSize: FontSize,
    val showTransliteration: Boolean
)

@HiltViewModel
class ReciteViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    repository: GitaRepository,
    private val preferences: PreferencesManager
) : ViewModel() {

    private val chapterNumber = MutableStateFlow<Int?>(null)

    /** Verse at the top of the open page: 0 is the opening of the chapter. Kept apart from the reading progress. */
    var place = 0
        private set

    val chapters: StateFlow<List<Chapter>> =
        repository.observeAllChapters().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ReciteUiState?> = chapterNumber.filterNotNull().flatMapLatest { number ->
        combine(
            repository.observeChapter(number).filterNotNull(),
            repository.observeVersesForChapter(number).filter { it.isNotEmpty() },
            preferences.readingPreferences,
            preferences.reciteTransliteration
        ) { chapter, verses, prefs, transliteration ->
            ReciteUiState(chapter, verses, prefs.language == AppLanguage.HINDI, prefs.fontSize, transliteration)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            val saved = preferences.recitePlace.first()
            val asked = savedState.get<Int>(Screen.Recite.ARG_CHAPTER_NUMBER) ?: 0
            // After the system closed the app in the background, go on from the saved place.
            savedState[Screen.Recite.ARG_CHAPTER_NUMBER] = 0
            if (saved != null && (asked == 0 || asked == saved.first)) openChapter(saved.first, saved.second)
            else openChapter(asked.coerceAtLeast(1))
            preferences.recordReadingDay()
        }
    }

    /** Opens a chapter at its beginning, or at the page with the verse [at]. */
    fun openChapter(number: Int, at: Int = 0) {
        place = at
        chapterNumber.value = number
    }

    fun onPage(chapter: Int, firstVerse: Int) {
        if (chapter != chapterNumber.value) return
        place = firstVerse
        viewModelScope.launch { preferences.setRecitePlace(chapter, firstVerse) }
    }

    fun setFontSize(size: FontSize) { viewModelScope.launch { preferences.setFontSize(size) } }

    fun setTransliteration(show: Boolean) { viewModelScope.launch { preferences.setReciteTransliteration(show) } }
}
