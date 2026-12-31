package com.gitaapp.ui.screens.search

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.gitaapp.R
import com.gitaapp.data.model.SearchResult
import com.gitaapp.ui.components.*
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.tileColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onVerseClick: (Int, Int) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query   by viewModel.query.collectAsStateWithLifecycle()
    val history by viewModel.searchHistory.collectAsStateWithLifecycle()
    val kb = LocalSoftwareKeyboardController.current

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        ScreenTitle(stringResource(R.string.nav_search), Modifier.padding(horizontal = 20.dp))

        TextField(
            value = query, onValueChange = viewModel::onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            placeholder = { Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(viewModel::clearQuery) {
                    Icon(Icons.Default.Clear, stringResource(R.string.search_clear))
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { kb?.hide(); viewModel.onSearchSubmit(query) }),
            shape  = RoundedCornerShape(20.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor   = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor   = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            textStyle = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(8.dp))

        // ── Results / history ─────────────────────────────────────────────
        AnimatedContent(
            targetState = uiState,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "searchContent"
        ) { state ->
            when (state) {
                SearchUiState.Idle -> IdleContent(
                    history  = history,
                    onSearch = viewModel::onHistoryItemClick,
                    onRemove = viewModel::removeHistoryItem,
                    onClear  = viewModel::clearHistory
                )
                SearchUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                }
                SearchUiState.Empty -> EmptyState(Icons.Default.Search, stringResource(R.string.search_empty_title),
                    stringResource(R.string.search_empty_subtitle),
                    modifier = Modifier.fillMaxSize())
                is SearchUiState.Success -> ResultsList(state.results, query, onVerseClick,
                    onSubmit = { viewModel.onSearchSubmit(query) })
                is SearchUiState.Error   -> EmptyState(Icons.Default.Warning, stringResource(R.string.search_error), state.message,
                    modifier = Modifier.fillMaxSize())
            }
        }
    }
}

// ── Before searching: suggestions and recent searches ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdleContent(
    history: List<String>, onSearch: (String) -> Unit, onRemove: (String) -> Unit, onClear: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = pillNavSpace())) {
        item(key = "suggestions") {
            SectionTitle(stringResource(R.string.search_try))
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stringArrayResource(R.array.search_suggestions).forEachIndexed { index, term ->
                    Chunky({ onSearch(term) }, color = tileColor(index), shape = RoundedCornerShape(16.dp), depth = 4.dp) {
                        ButtonLabel(term, null)
                    }
                }
            }
        }
        if (history.isNotEmpty()) {
            item(key = "history_title") {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(stringResource(R.string.search_recent), Modifier.weight(1f))
                    TextButton(onClear) { Text(stringResource(R.string.search_history_clear)) }
                }
            }
            items(history, key = { "history_$it" }) { term ->
                Row(Modifier.fillMaxWidth().clickable { onSearch(term) }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.History, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Text(term, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    IconButton({ onRemove(term) }) {
                        Icon(Icons.Default.Close, stringResource(R.string.search_clear), Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ── Results list ──────────────────────────────────────────────────────────────

@Composable
private fun ResultsList(
    results: List<SearchResult>, query: String,
    onVerseClick: (Int, Int) -> Unit, onSubmit: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = pillNavSpace()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "count") {
            Text(stringResource(R.string.search_results_count, results.size),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp))
        }
        items(items = results, key = { it.verseId }) { result ->
            ResultCard(result = result, query = query,
                onClick = { onVerseClick(result.chapterNumber, result.verseNumber); onSubmit() })
        }
    }
}

@Composable
private fun ResultCard(result: SearchResult, query: String, onClick: () -> Unit) {
    GitaCard(onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Pill(stringResource(R.string.verse_label, result.verseId), color = tileColor(result.chapterNumber - 1), contentColor = Ink)
            Spacer(Modifier.height(8.dp))
            HighlightedText(result.matchHighlight, query,
                MaterialTheme.typography.bodyLarge, MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun HighlightedText(
    text: String, query: String,
    style: androidx.compose.ui.text.TextStyle,
    color: androidx.compose.ui.graphics.Color
) {
    val highlight = MaterialTheme.colorScheme.primary
    val annotated = remember(text, query) {
        buildAnnotatedString {
            if (query.isBlank()) { append(text); return@buildAnnotatedString }
            var idx = 0
            val lo = text.lowercase(); val lq = query.lowercase()
            while (idx < text.length) {
                val m = lo.indexOf(lq, idx)
                if (m == -1) { append(text.substring(idx)); break }
                append(text.substring(idx, m))
                withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.SemiBold,
                    background = highlight.copy(alpha = 0.12f))) {
                    append(text.substring(m, m + query.length))
                }
                idx = m + query.length
            }
        }
    }
    Text(annotated, style = style, color = color, maxLines = 4, overflow = TextOverflow.Ellipsis)
}