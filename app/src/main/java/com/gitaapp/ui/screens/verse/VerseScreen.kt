package com.gitaapp.ui.screens.verse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitaapp.R
import com.gitaapp.data.model.*
import com.gitaapp.ui.components.*
import com.gitaapp.ui.theme.LocalScene
import com.gitaapp.ui.theme.NotoSerif

enum class VerseTab(val label: Int) {
    TRANSLATION(R.string.tab_translation),
    WORDS(R.string.tab_words),
    COMMENTARY(R.string.tab_commentary)
}

private const val CHAPTER_COUNT = 18

private fun TextStyle.scaled(scale: Float) = copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseScreen(
    selectedTab: VerseTab,
    onSelectTab: (VerseTab) -> Unit,
    onNavigateUp: () -> Unit,
    onNavigateToChapter: (Int) -> Unit,
    onNavigateToVerse: (Int, Int) -> Unit,
    viewModel: VerseViewModel = hiltViewModel()
) {
    val uiState     by viewModel.uiState.collectAsStateWithLifecycle()
    val countdown   by viewModel.autoNextCountdown.collectAsStateWithLifecycle()
    var showOptions by remember { mutableStateOf(false) }
    val success = uiState as? VerseUiState.Success

    LaunchedEffect(Unit) {
        viewModel.navigateToVerse.collect { (c, v) -> onNavigateToVerse(c, v) }
    }

    Scaffold(
        topBar = {
            val scene = LocalScene.current
            Column(Modifier.background(scene.deep)) {
                CenterAlignedTopAppBar(
                    title = {
                        if (success != null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(success.chapterName, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.verse_label, success.verse.id),
                                style = MaterialTheme.typography.labelMedium, color = scene.vivid)
                        }
                    },
                    navigationIcon = {
                        IconButton(onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        IconButton({ showOptions = true }) {
                            Icon(Icons.Default.FormatSize, stringResource(R.string.reading_options))
                        }
                        BookmarkIconButton(success?.verse?.isBookmarked ?: false, viewModel::toggleBookmark,
                            activeColor = scene.vivid, idleColor = Color.White)
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent,
                        titleContentColor = Color.White, navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White)
                )
                if (success != null) ChunkyProgress(success.verse.verseNumber.toFloat() / success.totalVersesInChapter,
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp), track = Color.White.copy(alpha = 0.22f))
            }
        },
        bottomBar = {
            if (success != null) VerseNavBar(
                verse = success.verse.verseNumber, total = success.totalVersesInChapter,
                chapter = success.verse.chapterNumber, countdown = countdown,
                onChapter = { onNavigateToChapter(success.verse.chapterNumber) },
                onGo = onNavigateToVerse
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is VerseUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                CircularProgressIndicator()
            }
            is VerseUiState.Error -> EmptyState(Icons.Default.Warning, stringResource(R.string.error_load_verse), state.message,
                Modifier.fillMaxSize().padding(padding))
            is VerseUiState.Success -> {
                VerseContent(state, selectedTab, onSelectTab, Modifier.padding(padding))
                if (showOptions) ReadingOptions(
                    prefs = state.preferences, onDismiss = { showOptions = false },
                    onFontSize = viewModel::setFontSize,
                    onTransliteration = viewModel::setShowTransliteration,
                    onFocusMode = viewModel::toggleFocusMode
                )
            }
        }
    }
}

@Composable
private fun VerseContent(
    state: VerseUiState.Success, selectedTab: VerseTab, onSelectTab: (VerseTab) -> Unit, modifier: Modifier
) {
    val prefs = state.preferences
    val verse = state.verse
    val scale = prefs.fontSize.scale
    val hindi = state.hindi
    val words = remember(verse.wordMeanings, hindi) { hindi?.wordMeanings ?: parseWordMeanings(verse.wordMeanings) }

    val tabs = VerseTab.entries.filter {
        when (it) {
            VerseTab.TRANSLATION -> true
            VerseTab.WORDS       -> !prefs.focusModeEnabled && prefs.showWordMeanings && words.isNotEmpty()
            VerseTab.COMMENTARY  -> !prefs.focusModeEnabled && prefs.showCommentary
        }
    }
    val tab = if (selectedTab in tabs) selectedTab else VerseTab.TRANSLATION

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SceneHeader {
            SelectionContainer {
                Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ॐ", style = MaterialTheme.typography.headlineMedium, color = LocalScene.current.vivid)
                    Spacer(Modifier.height(8.dp))
                    Text(cleanSanskrit(verse.sanskritText), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 36.sp).scaled(scale))
                    if (prefs.showTransliteration && !prefs.focusModeEnabled) {
                        Spacer(Modifier.height(16.dp))
                        Text(cleanTransliteration(verse.transliteration), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSerif, fontStyle = FontStyle.Italic).scaled(scale),
                            color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (tabs.size > 1) Segments(tabs, tab, { stringResource(it.label) }, onSelectTab)

        val body = MaterialTheme.typography.bodyLarge.scaled(scale)
        SelectionContainer {
            when (tab) {
                VerseTab.TRANSLATION -> Text(cleanTranslation(if (hindi != null) verse.translationHi else verse.translation), style = body)
                VerseTab.WORDS -> WordList(words, body)
                VerseTab.COMMENTARY -> if (hindi != null) Text(hindi.explanation, style = body)
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(remember(verse.wordMeanings) { englishCommentary(verse.wordMeanings) }
                        ?: stringResource(R.string.commentary_none), style = body)
                    SectionTitle(stringResource(R.string.commentary_hindi))
                    Text(cleanTranslation(verse.commentary), style = body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        }
    }
}

@Composable
private fun WordList(words: List<WordMeaning>, style: TextStyle) {
    Column {
        words.forEach { (word, meaning) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (word.isNotEmpty()) Text(word, style = style, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Text(meaning, style = style, modifier = Modifier.weight(1.2f))
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun VerseNavBar(
    verse: Int, total: Int, chapter: Int, countdown: Int?, onChapter: () -> Unit, onGo: (Int, Int) -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Chunky({ onGo(chapter, verse - 1) }, Modifier.size(54.dp, 53.dp), enabled = verse > 1,
                color = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(18.dp), depth = 5.dp) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.verse_prev))
            }
            TextButton(onChapter, Modifier.weight(1f)) {
                Text("$verse / $total", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            val lastVerse = verse >= total
            ChunkyButton(
                text = stringResource(if (lastVerse) R.string.chapter_next else R.string.action_next) +
                    if (countdown != null && !lastVerse) " · $countdown" else "",
                onClick = { if (lastVerse) onGo(chapter + 1, 1) else onGo(chapter, verse + 1) },
                enabled = !lastVerse || chapter < CHAPTER_COUNT,
                icon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingOptions(
    prefs: ReadingPreferences, onDismiss: () -> Unit, onFontSize: (FontSize) -> Unit,
    onTransliteration: (Boolean) -> Unit, onFocusMode: () -> Unit
) {
    ModalBottomSheet(onDismiss) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.reading_options), style = MaterialTheme.typography.titleLarge)
            FontSizePicker(prefs.fontSize, onFontSize)
            SwitchRow(stringResource(R.string.setting_transliteration), null, prefs.showTransliteration, onTransliteration)
            SwitchRow(stringResource(R.string.setting_focus_mode), stringResource(R.string.setting_focus_mode_desc),
                prefs.focusModeEnabled) { onFocusMode() }
        }
    }
}
