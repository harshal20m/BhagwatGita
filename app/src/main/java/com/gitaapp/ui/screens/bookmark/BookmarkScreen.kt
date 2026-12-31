package com.gitaapp.ui.screens.bookmark

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.gitaapp.R
import com.gitaapp.data.model.Bookmark
import com.gitaapp.data.model.cleanSanskrit
import kotlinx.coroutines.launch
import com.gitaapp.ui.components.*
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.tileColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkScreen(
    onVerseClick: (Int, Int) -> Unit,
    viewModel: BookmarkViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope    = rememberCoroutineScope()
    val removed  = stringResource(R.string.bookmark_removed)
    val undo     = stringResource(R.string.action_undo)
    fun remove(verseId: String) {
        viewModel.removeBookmark(verseId)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(removed, undo, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                viewModel.restoreBookmark(verseId)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle(stringResource(R.string.nav_bookmarks), Modifier.padding(horizontal = 20.dp))
        when (val state = uiState) {
            is BookmarkUiState.Loading -> Unit
            is BookmarkUiState.Empty -> EmptyState(
                Icons.Default.Bookmark, stringResource(R.string.bookmark_empty_title),
                stringResource(R.string.bookmark_empty_subtitle), Modifier.fillMaxSize()
            )
            is BookmarkUiState.Success -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = pillNavSpace()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.bookmarks, key = { it.verseId }) { bookmark ->
                    SwipeToDeleteBookmark(
                        bookmark = bookmark,
                        onClick  = { onVerseClick(bookmark.chapterNumber, bookmark.verseNumber) },
                        onDelete = { remove(bookmark.verseId) }
                    )
                }
            }
        }
    }
    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = pillNavSpace() - 16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteBookmark(bookmark: Bookmark, onClick: () -> Unit, onDelete: () -> Unit) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { it == SwipeToDismissBoxValue.EndToStart }
    )
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SwipeToDismissBoxValue.EndToStart) onDelete()
    }
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val color by animateColorAsState(
                targetValue = if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart)
                    MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                label = "swipeBg"
            )
            val sc by animateFloatAsState(
                targetValue = if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) 1f else 0.75f,
                label = "swipeScale"
            )
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).background(color).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, stringResource(R.string.bookmark_remove), tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.scale(sc))
            }
        },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true
    ) {
        BookmarkCard(bookmark, onClick, onDelete)
    }
}

@Composable
private fun BookmarkCard(bookmark: Bookmark, onClick: () -> Unit, onDelete: () -> Unit) {
    TileCard(tileColor(bookmark.chapterNumber - 1), Modifier.fillMaxWidth(), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(bookmark.verseId, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(bookmark.chapterName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatDate(bookmark.bookmarkedAt, LocalConfiguration.current.locales[0]), style = MaterialTheme.typography.labelSmall)
            }
            BookmarkIconButton(isBookmarked = true, onClick = onDelete, Modifier.offset(x = 10.dp), activeColor = Ink)
        }
        Spacer(Modifier.height(6.dp))
        Text(cleanSanskrit(bookmark.sanskritText), style = MaterialTheme.typography.titleMedium,
            maxLines = 3, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Text(bookmark.translation, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

private fun formatDate(ts: Long, locale: Locale): String = SimpleDateFormat("d MMM", locale).format(Date(ts))
