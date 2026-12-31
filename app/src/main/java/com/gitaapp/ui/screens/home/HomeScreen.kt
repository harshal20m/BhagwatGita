package com.gitaapp.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitaapp.R
import com.gitaapp.data.model.AppLanguage
import com.gitaapp.data.model.Chapter
import com.gitaapp.data.model.DayMark
import com.gitaapp.data.model.Verse
import com.gitaapp.data.model.cleanSanskrit
import com.gitaapp.data.model.cleanTranslation
import com.gitaapp.ui.components.*
import com.gitaapp.ui.screens.update.UpdateCard
import com.gitaapp.ui.screens.update.UpdateViewModel
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene
import com.gitaapp.ui.theme.tileColor
import kotlinx.coroutines.launch
import java.time.format.TextStyle

private val Side = Modifier.padding(horizontal = 20.dp)

@Composable
fun HomeScreen(
    onChapterClick: (Int) -> Unit,
    onVerseClick: (Int, Int) -> Unit,
    onSavedClick: () -> Unit,
    onReciteClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    updates: UpdateViewModel = hiltViewModel()
) {
    val update        by updates.state.collectAsStateWithLifecycle()
    val uiState       by viewModel.uiState.collectAsStateWithLifecycle()
    val verseOfTheDay by viewModel.verseOfTheDay.collectAsStateWithLifecycle()
    val isHindi   = uiState.language == AppLanguage.HINDI
    val hasUpdate = update.update != null && !update.isPutOff
    val chapters  = (uiState.chaptersState as? ChaptersState.Success)?.chapters.orEmpty()
    val last      = uiState.lastReadProgress
    val current   = chapters.firstOrNull { it.number == (last?.chapterNumber ?: 1) }
    val listState = rememberLazyListState()
    val scope     = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item(key = "top") {
                Top(uiState.userName) {
                    if (current != null) HeroCard(current, last?.lastReadVerseNumber, isHindi) {
                        onVerseClick(current.number, last?.lastReadVerseNumber ?: 1)
                    }
                }
            }
            if (hasUpdate) item(key = "update") {
                UpdateCard(update, updates.updater, isHindi, Side.padding(top = 14.dp), onLater = updates.updater::putOff)
            }
            if (chapters.isNotEmpty()) {
                item(key = "streak") { StreakCard(uiState.streak, uiState.week, Side.padding(top = 14.dp)) }
                item(key = "tiles") {
                    Row(Side.padding(top = 14.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        NumberTile("${(uiState.overallProgress * 100).toInt()}%", stringResource(R.string.home_gita_read),
                            Icons.Default.WbSunny, tileColor(0), Modifier.weight(1f)) {
                            // The path starts after the last item above it.
                            val above = listOf(true, hasUpdate, true, true, true, verseOfTheDay != null).count { it }
                            scope.launch { listState.animateScrollToItem(above) }
                        }
                        NumberTile("${uiState.savedCount}", stringResource(R.string.nav_saved),
                            Icons.Default.Bookmark, tileColor(1), Modifier.weight(1f), onSavedClick)
                    }
                }
            }
            if (chapters.isNotEmpty()) item(key = "recite") {
                ReciteTile(uiState.recitePlace, Side.padding(top = 14.dp), onReciteClick)
            }
            if (chapters.isNotEmpty()) verseOfTheDay?.let { verse ->
                item(key = "votd") {
                    VerseOfTheDayTile(verse, isHindi, viewModel::refreshVerseOfTheDay, Side.padding(top = 14.dp)) {
                        onVerseClick(verse.chapterNumber, verse.verseNumber)
                    }
                }
            }
            when (val st = uiState.chaptersState) {
                is ChaptersState.Success -> {
                    item(key = "path_title") { PathTitle() }
                    itemsIndexed(st.chapters, key = { _, it -> it.number }) { index, chapter ->
                        PathStop(chapter, index, st.chapters.size, (current?.number ?: 1) - 1, isHindi) { onChapterClick(chapter.number) }
                    }
                    item(key = "path_end") {
                        Spacer(Modifier.fillMaxWidth().height(pillNavSpace()).background(LocalScene.current.deep))
                    }
                }
                is ChaptersState.Loading -> items(4, key = { "sh_$it" }) { ChapterCardShimmer(Side.padding(top = 14.dp)) }
                is ChaptersState.Error -> item {
                    EmptyState(Icons.Default.Warning, stringResource(R.string.error_load_chapters), st.message)
                }
            }
        }

        // Keeps the clock and battery readable once the sky has scrolled away.
        val skyEnd = with(LocalDensity.current) { 240.dp.roundToPx() }
        val scrolled by remember { derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > skyEnd
        } }
        AnimatedVisibility(scrolled, enter = fadeIn(), exit = fadeOut()) {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f)))
        }
    }
}

private fun Chapter.displayName(isHindi: Boolean) = if (isHindi) nameSanskrit else nameTransliterated

/** The painted battlefield with the greeting in its sky; [hero] overlaps its lower edge. */
@Composable
private fun Top(name: String, hero: @Composable () -> Unit) {
    val scene = LocalScene.current
    val fontScale = LocalDensity.current.fontScale
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val height = statusBar + 296.dp + 70.dp * (fontScale - 1f).coerceIn(0f, 1f)
    Box {
        SceneArt(Modifier.fillMaxWidth().height(height))
        Column(Side.padding(top = statusBar + 18.dp)) {
            Text(
                if (name.isBlank()) stringResource(R.string.home_greeting) else stringResource(R.string.home_greeting_name, name),
                style = MaterialTheme.typography.titleMedium, color = scene.onSky, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, color = scene.onSky,
                modifier = Modifier.semantics { heading() })
        }
        Box(Side.padding(top = height - 34.dp)) { hero() }
    }
}

/** The one main action on the screen: start, or pick up where you left off. */
@Composable
private fun HeroCard(chapter: Chapter, verse: Int?, isHindi: Boolean, onClick: () -> Unit) {
    Chunky(onClick, Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), depth = 7.dp) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(stringResource(if (verse == null) R.string.home_start_title else R.string.home_continue_reading),
                style = MaterialTheme.typography.titleSmall)
            Text(chapter.displayName(isHindi), style = MaterialTheme.typography.headlineMedium)
            Text("${stringResource(R.string.label_chapter)} ${chapter.number} · ${stringResource(R.string.label_verse)} ${verse ?: 1}",
                style = MaterialTheme.typography.titleSmall)
            if (verse != null) ChunkyProgress(chapter.readingProgressPercent, Modifier.padding(top = 12.dp),
                color = Ink, track = Ink.copy(alpha = 0.18f))
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().background(Ink, RoundedCornerShape(18.dp)), Alignment.Center) {
                CompositionLocalWhite {
                    ButtonLabel(stringResource(if (verse == null) R.string.action_start else R.string.action_continue),
                        Icons.AutoMirrored.Filled.ArrowForward)
                }
            }
        }
    }
}

/** Days in a row, and which days of this week had some reading. */
@Composable
private fun StreakCard(streak: Int, week: List<DayMark>, modifier: Modifier) {
    val vivid  = LocalScene.current.vivid
    val locale = LocalConfiguration.current.locales[0]
    GitaCard(modifier) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocalFireDepartment, null, Modifier.size(28.dp),
                    tint = if (streak > 0) Color(0xFFFF6B3D) else MaterialTheme.colorScheme.outline)
                Spacer(Modifier.width(10.dp))
                Text(if (streak > 0) pluralStringResource(R.plurals.home_streak, streak, streak) else stringResource(R.string.home_streak_start),
                    style = if (streak > 0) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { day ->
                    val shape = RoundedCornerShape(12.dp)
                    val fill  = if (day.isRead) vivid else MaterialTheme.colorScheme.surfaceContainerHighest
                    Box(
                        Modifier.weight(1f).heightIn(min = 42.dp)
                            .then(if (day.isToday) Modifier.background(MaterialTheme.colorScheme.onSurface, shape).padding(2.5.dp) else Modifier)
                            .background(fill, RoundedCornerShape(if (day.isToday) 10.dp else 12.dp)),
                        Alignment.Center
                    ) {
                        Text(day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale), style = MaterialTheme.typography.titleSmall,
                            color = if (day.isRead) Ink else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberTile(number: String, label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    TileCard(color, modifier.fillMaxHeight(), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(icon, null, Modifier.size(22.dp))
        }
        Text(number, style = MaterialTheme.typography.displayMedium, maxLines = 1)
    }
}

/** Opens the book of shlokas where it was closed. */
@Composable
private fun ReciteTile(place: Pair<Int, Int>?, modifier: Modifier, onClick: () -> Unit) {
    TileCard(tileColor(5), modifier.fillMaxWidth(), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.MenuBook, null, Modifier.size(34.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.recite_title), style = MaterialTheme.typography.titleLarge)
                Text(if (place == null) stringResource(R.string.recite_desc)
                     else "${stringResource(R.string.label_chapter)} ${place.first} · ${stringResource(R.string.label_verse)} ${place.second.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(22.dp))
        }
    }
}

@Composable
private fun VerseOfTheDayTile(verse: Verse, isHindi: Boolean, onRefresh: () -> Unit, modifier: Modifier, onClick: () -> Unit) {
    TileCard(tileColor(2), modifier.fillMaxWidth(), onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.home_verse_of_the_day), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            IconButton(onRefresh, Modifier.offset(x = 10.dp, y = (-6).dp)) {
                Icon(Icons.Default.Refresh, stringResource(R.string.home_refresh_verse), Modifier.size(22.dp))
            }
        }
        Text(cleanSanskrit(verse.sanskritText), style = MaterialTheme.typography.titleMedium.copy(lineHeight = MaterialTheme.typography.titleLarge.lineHeight))
        Spacer(Modifier.height(10.dp))
        Text(cleanTranslation(if (isHindi) verse.translationHi else verse.translation),
            style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        Pill(stringResource(R.string.verse_label, verse.id), color = Ink, contentColor = Color.White)
    }
}

// ── The path: 18 chapters as stops across the field ───────────────────────────

@Composable
private fun PathTitle() {
    val scene = LocalScene.current
    Column(Modifier.padding(top = 10.dp)) {
        HillsEdge(scene.deep, Modifier.fillMaxWidth().height(110.dp))
        Column(Modifier.fillMaxWidth().background(scene.deep).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
            Text(stringResource(R.string.home_path_title), style = MaterialTheme.typography.headlineMedium, color = Color.White,
                modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.home_all_chapters), style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

/** Where the stops stand across the width; the pattern repeats down the path. */
private val StopX = floatArrayOf(0.17f, 0.34f, 0.66f, 0.83f, 0.66f, 0.34f)
private fun stopX(index: Int) = StopX[index % StopX.size]

@Composable
private fun PathStop(chapter: Chapter, index: Int, count: Int, currentIndex: Int, isHindi: Boolean, onClick: () -> Unit) {
    val scene  = LocalScene.current
    val source = remember { MutableInteractionSource() }
    val isCurrent = index == currentIndex
    val isDone    = chapter.readingProgressPercent >= 1f
    val percent   = (chapter.readingProgressPercent * 100).toInt()
    val status    = if (isDone) stringResource(R.string.legend_read) else "$percent%"
    val rowHeight = 116.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)

    BoxWithConstraints(
        Modifier.fillMaxWidth().height(rowHeight).background(scene.deep)
            .drawBehind {
                clipRect {
                    fun x(i: Int) = size.width * stopX(i)
                    fun leg(from: Int, startY: Float) {
                        val half = size.height / 2
                        val curve = Path().apply {
                            moveTo(x(from), startY)
                            cubicTo(x(from), startY + half, x(from + 1), startY + half, x(from + 1), startY + size.height)
                        }
                        drawPath(curve, if (from < currentIndex) scene.vivid else Color.White.copy(alpha = 0.38f),
                            style = Stroke(7.dp.toPx(), cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 16.dp.toPx()))))
                    }
                    if (index > 0) leg(index - 1, -size.height / 2)
                    if (index < count - 1) leg(index, size.height / 2)
                }
            }
            .clickable(source, null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { stateDescription = status }
    ) {
        val node   = 80.dp
        val center = maxWidth * stopX(index)
        val labelOnRight = stopX(index) < 0.5f

        Box(Modifier.align(Alignment.CenterStart).offset(x = center - node / 2).size(node), Alignment.Center) {
            // A plain disc so the dots don't run through the gap between ring and button.
            Spacer(Modifier.fillMaxSize().background(scene.deep, CircleShape))
            if (chapter.readingProgressPercent > 0f && !isDone) ProgressRing(chapter.readingProgressPercent, Modifier.fillMaxSize(),
                scene.vivid, Color.White.copy(alpha = 0.2f), 5.dp) { }
            val face = when { isDone -> tileColor(0); isCurrent -> scene.vivid; else -> Color(0xFFFFF6E0) }
            ChunkyFace(source, Modifier.size(58.dp, 63.dp), face, shape = CircleShape, depth = 5.dp) {
                if (isDone) Icon(Icons.Default.Check, null, Modifier.size(30.dp))
                else Text("${chapter.number}", style = MaterialTheme.typography.headlineSmall)
            }
        }
        Column(
            Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(
                start = if (labelOnRight) center + node / 2 + 8.dp else 16.dp,
                end   = if (labelOnRight) 16.dp else maxWidth - center + node / 2 + 8.dp),
            horizontalAlignment = if (labelOnRight) Alignment.Start else Alignment.End
        ) {
            val align = if (labelOnRight) TextAlign.Start else TextAlign.End
            Text(chapter.displayName(isHindi), style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = align,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (isCurrent) Pill(stringResource(R.string.home_you_are_here), Modifier.padding(top = 4.dp), scene.vivid, Ink)
            else Text(stringResource(R.string.chapter_verses_count, chapter.verseCount), style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f), textAlign = align)
        }
    }
}
