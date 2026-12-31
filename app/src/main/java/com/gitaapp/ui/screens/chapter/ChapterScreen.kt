package com.gitaapp.ui.screens.chapter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitaapp.R
import com.gitaapp.data.model.Chapter
import com.gitaapp.data.model.Verse
import com.gitaapp.data.model.cleanSanskrit
import com.gitaapp.data.model.cleanTranslation
import com.gitaapp.ui.components.*
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene
import com.gitaapp.ui.theme.tileColor
import kotlin.math.roundToInt

private val Side = Modifier.padding(horizontal = 20.dp)

private val Chapter.lastReadVerse get() = (readingProgressPercent * verseCount).roundToInt()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterScreen(
    onVerseClick: (Int, Int) -> Unit,
    onReciteClick: (Int) -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: ChapterViewModel = hiltViewModel()
) {
    val uiState      by viewModel.uiState.collectAsStateWithLifecycle()
    val sanskritOnly by viewModel.showOnlyVerses.collectAsStateWithLifecycle()
    var showPicker   by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    (uiState as? ChapterUiState.Success)?.let {
                        Text("${stringResource(R.string.label_chapter)} ${it.chapter.number}",
                            style = MaterialTheme.typography.titleMedium)
                    }
                },
                navigationIcon = {
                    IconButton(onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LocalScene.current.deep, scrolledContainerColor = LocalScene.current.deep,
                    titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is ChapterUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            is ChapterUiState.Error -> EmptyState(Icons.Default.Warning, stringResource(R.string.error_load_verses), state.message,
                Modifier.fillMaxSize().padding(padding))
            is ChapterUiState.Success -> {
                val chapter = state.chapter
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "hero") {
                        ChapterHero(chapter, state.meaning, state.isHindi,
                            onRead = { onVerseClick(chapter.number, chapter.lastReadVerse.coerceAtLeast(1)) },
                            onRecite = { onReciteClick(chapter.number) })
                    }
                    item(key = "summary") {
                        Text(state.summary, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Side)
                    }
                    item(key = "tools") {
                        Row(Side, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = { showPicker = true },
                                label = { Text(stringResource(R.string.chapter_go_to_verse)) },
                                leadingIcon = { Icon(Icons.Default.GridView, null, Modifier.size(18.dp)) })
                            FilterChip(selected = sanskritOnly, onClick = viewModel::toggleReadMode,
                                label = { Text(stringResource(R.string.chapter_sanskrit_only)) },
                                leadingIcon = if (sanskritOnly) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                                } else null)
                        }
                    }
                    items(state.verses, key = { it.id }) { verse ->
                        VerseCard(verse, state.isHindi, sanskritOnly,
                            onClick    = { onVerseClick(verse.chapterNumber, verse.verseNumber) },
                            onBookmark = { viewModel.toggleBookmark(verse.id) })
                    }
                }
                if (showPicker) VersePicker(chapter, onDismiss = { showPicker = false }) {
                    showPicker = false
                    onVerseClick(chapter.number, it)
                }
            }
        }
    }
}

@Composable
private fun ChapterHero(chapter: Chapter, meaning: String, isHindi: Boolean, onRead: () -> Unit, onRecite: () -> Unit) {
    SceneHeader {
        Column(Side.padding(top = 4.dp, bottom = 24.dp)) {
            Text(if (isHindi) chapter.nameSanskrit else chapter.nameTransliterated, style = MaterialTheme.typography.displaySmall)
            if (!isHindi) Text(chapter.nameSanskrit, style = MaterialTheme.typography.titleLarge)
            Text(meaning, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChunkyProgress(chapter.readingProgressPercent, Modifier.weight(1f), track = Color.White.copy(alpha = 0.22f))
                Spacer(Modifier.width(12.dp))
                Text("${chapter.lastReadVerse} / ${chapter.verseCount}", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(18.dp))
            ChunkyButton(
                if (chapter.isStarted) stringResource(R.string.action_continue_at, chapter.lastReadVerse) else stringResource(R.string.action_start),
                onRead, Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.ArrowForward)
            Spacer(Modifier.height(10.dp))
            ChunkyButton(stringResource(R.string.recite_start), onRecite, Modifier.fillMaxWidth(),
                Icons.AutoMirrored.Filled.MenuBook, color = Color.White)
        }
    }
}

@Composable
private fun VerseCard(verse: Verse, isHindi: Boolean, sanskritOnly: Boolean, onClick: () -> Unit, onBookmark: () -> Unit) {
    GitaCard(Side, onClick) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(verse.id, color = tileColor(verse.verseNumber - 1), contentColor = Ink)
                Spacer(Modifier.weight(1f))
                BookmarkIconButton(verse.isBookmarked, onBookmark, Modifier.offset(x = 12.dp))
            }
            Text(cleanSanskrit(verse.sanskritText), style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp))
            if (!sanskritOnly) {
                Spacer(Modifier.height(8.dp))
                Text(cleanTranslation(if (isHindi) verse.translationHi else verse.translation),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VersePicker(chapter: Chapter, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    ModalBottomSheet(onDismiss) {
        Text(stringResource(R.string.chapter_go_to_verse), style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp))
        LazyVerticalGrid(
            GridCells.Adaptive(52.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chapter.verseCount) { index ->
                val verse = index + 1
                val read = verse <= chapter.lastReadVerse
                Box(
                    Modifier.height(48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (read) LocalScene.current.vivid else MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable { onPick(verse) },
                    Alignment.Center
                ) {
                    Text("$verse", style = MaterialTheme.typography.labelLarge,
                        color = if (read) Ink else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
