package com.gitaapp.ui.screens.recite

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitaapp.R
import com.gitaapp.data.model.*
import com.gitaapp.ui.components.*
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene
import com.gitaapp.ui.theme.NotoSerif
import com.gitaapp.ui.theme.tileColor
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

private const val CHAPTER_COUNT = 18
private val PageMargin = 12.dp
private val PagePadding = 18.dp
private val ShlokaGap = 22.dp

/**
 * A chapter laid out as a book. Block 0 is the opening, block n is shloka n, and the last one is the
 * closing sentence. [pages] says which blocks stand on each page.
 */
@Immutable
private class Book(
    val chapter: Chapter, val blocks: List<AnnotatedString>, val style: TextStyle, val pages: List<IntRange>, val firstPage: Int
) {
    /** The shlokas on a page, or null when it only has the opening or closing. */
    fun versesOn(page: Int): IntRange? =
        pages[page].let { maxOf(it.first, 1)..minOf(it.last, blocks.size - 2) }.takeUnless { it.isEmpty() }
}

/** Only the shlokas, on pages that turn like a book, for reciting without anything in between. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReciteScreen(onNavigateUp: () -> Unit, viewModel: ReciteViewModel = hiltViewModel()) {
    val state    by viewModel.uiState.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    var book         by remember { mutableStateOf<Book?>(null) }
    var showOptions  by remember { mutableStateOf(false) }
    var showChapters by remember { mutableStateOf(false) }
    val scene = LocalScene.current
    val pager = book?.let { key(it) { rememberPagerState(it.firstPage) { it.pages.size } } }

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(Modifier.fillMaxSize().background(scene.deep)) {
        CenterAlignedTopAppBar(
            title = {
                state?.let {
                    Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = stringResource(R.string.recite_choose_chapter)) {
                        showChapters = true
                    }.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${it.chapter.number}. ${it.chapter.displayName(it.isHindi)}", Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                }
            },
            navigationIcon = {
                IconButton(onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
            },
            actions = {
                IconButton({ showOptions = true }) { Icon(Icons.Default.FormatSize, stringResource(R.string.reading_options)) }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent,
                titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White)
        )

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            state?.let { LayOut(it, constraints.maxWidth, constraints.maxHeight, { viewModel.place }) { laidOut -> book = laidOut } }
            val open = book
            if (open != null && pager != null) {
                LaunchedEffect(open, pager) {
                    snapshotFlow { pager.settledPage }.collect { viewModel.onPage(open.chapter.number, open.pages[it].first) }
                }
                HorizontalPager(pager, Modifier.fillMaxSize()) { page -> Page(open, page, pager) }
            }
        }

        BottomBar(book, pager, onChapters = { showChapters = true }, onOpen = viewModel::openChapter)
    }

    val current = state ?: return
    if (showOptions) ModalBottomSheet({ showOptions = false }) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.reading_options), style = MaterialTheme.typography.titleLarge)
            FontSizePicker(current.fontSize, viewModel::setFontSize)
            SwitchRow(stringResource(R.string.recite_transliteration), null, current.showTransliteration, viewModel::setTransliteration)
        }
    }
    if (showChapters) ModalBottomSheet({ showChapters = false }) {
        Text(stringResource(R.string.recite_choose_chapter), style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            items(chapters, key = { it.number }) { chapter ->
                val isOpen = chapter.number == current.chapter.number
                Row(Modifier.fillMaxWidth().clickable {
                    showChapters = false
                    if (!isOpen) viewModel.openChapter(chapter.number)
                }.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill("${chapter.number}", color = tileColor(chapter.number - 1), contentColor = Ink)
                    Spacer(Modifier.width(14.dp))
                    Text(chapter.displayName(current.isHindi), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                        color = if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

private fun Chapter.displayName(isHindi: Boolean) = if (isHindi) nameSanskrit else nameTransliterated

/** Measures the chapter and hands over a new [Book] whenever its text, text size or page size changes. */
@Composable
private fun LayOut(state: ReciteUiState, width: Int, height: Int, place: () -> Int, onReady: (Book) -> Unit) {
    val scene    = LocalScene.current
    val accent   = if (scene.isNight) scene.vivid else scene.deep
    val scale    = state.fontSize.scale
    val style    = MaterialTheme.typography.titleLarge.copy(
        fontSize = 20.sp * scale, lineHeight = 34.sp * scale, color = scene.onPaper,
        textAlign = TextAlign.Center, lineBreak = LineBreak.Heading)
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density  = LocalDensity.current
    val texts    = remember(state.verses) { state.verses.map { it.sanskritText } }

    LaunchedEffect(state.chapter.number, texts, state.showTransliteration, style, width, height, density) {
        val blocks = buildList {
            add(opening(state.chapter, accent, scale))
            state.verses.forEach { add(shloka(it, state.showTransliteration, accent, scale)) }
            add(closing(state.chapter, accent, scale))
        }
        val pages = with(density) {
            val inset = (PageMargin + PagePadding).roundToPx() * 2
            val textWidth = Constraints(maxWidth = (width - inset).coerceAtLeast(1))
            val heights = blocks.map { block ->
                yield() // lets the screen draw while a long chapter is measured
                measurer.measure(block, style, constraints = textWidth).size.height
            }
            fillPages(heights, height - inset, ShlokaGap.roundToPx())
        }
        onReady(Book(state.chapter, blocks, style, pages, pages.indexOfLast { it.first <= place() }.coerceAtLeast(0)))
    }
}

private fun opening(chapter: Chapter, accent: Color, scale: Float) = buildAnnotatedString {
    withStyle(ParagraphStyle(lineHeight = 56.sp * scale)) { withStyle(SpanStyle(accent, 40.sp * scale)) { append("ॐ") } }
    append("श्रीपरमात्मने नमः\n${chapterOpening(chapter.number)}")
    withStyle(ParagraphStyle(lineHeight = 42.sp * scale)) { withStyle(SpanStyle(accent, 27.sp * scale)) { append(chapter.nameSanskrit) } }
}

private fun shloka(verse: Verse, transliteration: Boolean, accent: Color, scale: Float) = buildAnnotatedString {
    reciteLines(verse.sanskritText, verse.verseNumber).forEachIndexed { i, line ->
        if (i > 0) append('\n')
        if (isSpeakerLine(line)) withStyle(SpanStyle(accent, 18.sp * scale)) { append(line) } else append(line)
    }
    if (transliteration) withStyle(ParagraphStyle(lineHeight = 23.sp * scale)) {
        withStyle(SpanStyle(fontSize = 15.sp * scale, fontFamily = NotoSerif, fontStyle = FontStyle.Italic)) {
            append(cleanTransliteration(verse.transliteration))
        }
    }
}

private fun closing(chapter: Chapter, accent: Color, scale: Float) = buildAnnotatedString {
    withStyle(SpanStyle(accent, 18.sp * scale)) { append(chapterClosing(chapter.number, chapter.nameSanskrit)) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Page(book: Book, page: Int, pager: PagerState) {
    val scene = LocalScene.current
    val shape = RoundedCornerShape(14.dp)
    // 0 lies open, 1 has been turned over to the left, -1 still lies underneath.
    fun turn() = (pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
    Box(
        Modifier.zIndex(-page.toFloat()).fillMaxSize()
            .graphicsLayer {
                // The page stays in its place and swings around its left edge instead of sliding away.
                val turn = turn()
                translationX = turn * size.width
                if (turn > 0f) {
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    cameraDistance = 45f * density
                    rotationY = -90f * turn
                }
            }
            .padding(PageMargin).clip(shape).background(scene.paper)
            .drawWithContent {
                val line = scene.vivid.copy(alpha = 0.75f)
                listOf(6.dp to 1.5.dp, 10.dp to 0.75.dp).forEach { (edge, width) ->
                    val e = edge.toPx()
                    drawRoundRect(line, Offset(e, e), Size(size.width - 2 * e, size.height - 2 * e),
                        CornerRadius(14.dp.toPx() - e / 2), Stroke(width.toPx()))
                }
                drawContent()
                val turn = turn()
                if (turn != 0f) drawRect(Color.Black.copy(alpha = 0.22f * if (turn > 0f) turn else -turn))
            }
            .padding(PagePadding)
    ) {
        // Scrolls only when a single shloka is taller than the page: a small screen with very large text.
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(ShlokaGap, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            book.pages[page].forEach { BasicText(book.blocks[it], Modifier.fillMaxWidth(), book.style) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomBar(book: Book?, pager: PagerState?, onChapters: () -> Unit, onOpen: (Int, Int) -> Unit) {
    val scope = rememberCoroutineScope()
    val page  = pager?.currentPage ?: 0
    val number = book?.chapter?.number ?: 1
    val isLast = book != null && page >= book.pages.lastIndex
    fun turnTo(target: Int) { pager?.let { scope.launch { it.animateScrollToPage(target) } } }

    Surface(color = MaterialTheme.colorScheme.background) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Chunky({ if (page > 0) turnTo(page - 1) else onOpen(number - 1, Int.MAX_VALUE) }, Modifier.size(54.dp, 53.dp),
                enabled = book != null && (page > 0 || number > 1),
                color = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(18.dp), depth = 5.dp) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.recite_page_prev))
            }
            TextButton(onChapters, Modifier.weight(1f)) {
                val verses = book?.versesOn(page)
                Text(when {
                    book == null   -> ""
                    verses == null -> "ॐ"
                    verses.first == verses.last -> "${verses.first} / ${book.chapter.verseCount}"
                    else -> "${verses.first}–${verses.last} / ${book.chapter.verseCount}"
                }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
            ChunkyButton(
                text = stringResource(if (isLast) R.string.chapter_next else R.string.action_next),
                onClick = { if (isLast) onOpen(number + 1, 0) else turnTo(page + 1) },
                enabled = book != null && (!isLast || number < CHAPTER_COUNT),
                icon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
    }
}
