package com.gitaapp.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.gitaapp.ui.screens.bookmark.BookmarkScreen
import com.gitaapp.ui.screens.chapter.ChapterScreen
import com.gitaapp.ui.screens.home.HomeScreen
import com.gitaapp.ui.screens.profile.ProfileScreen
import com.gitaapp.ui.screens.recite.ReciteScreen
import com.gitaapp.ui.screens.search.SearchScreen
import com.gitaapp.ui.screens.verse.VerseScreen
import com.gitaapp.ui.screens.verse.VerseTab

sealed class Screen(val route: String) {
    data object Home      : Screen("home")
    data object Bookmarks : Screen("bookmarks")
    data object Search    : Screen("search")
    data object Profile   : Screen("profile")

    data object Chapter : Screen("chapter/{chapterNumber}") {
        fun createRoute(n: Int) = "chapter/$n"
        const val ARG_CHAPTER_NUMBER = "chapterNumber"
    }
    data object Verse : Screen("verse/{chapterNumber}/{verseNumber}") {
        fun createRoute(c: Int, v: Int) = "verse/$c/$v"
        const val ARG_CHAPTER_NUMBER = "chapterNumber"
        const val ARG_VERSE_NUMBER   = "verseNumber"
    }
    /** Chapter 0 goes on from where reciting stopped. */
    data object Recite : Screen("recite/{chapterNumber}") {
        fun createRoute(n: Int = 0) = "recite/$n"
        const val ARG_CHAPTER_NUMBER = "chapterNumber"
    }
}

/** Switches the main tab, keeping each tab's own scroll position. */
fun NavHostController.openTab(tab: Screen) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** +1 when [to] is a later verse than [from], -1 when it is an earlier one. */
private fun direction(from: NavBackStackEntry, to: NavBackStackEntry): Int {
    fun position(entry: NavBackStackEntry) =
        (entry.arguments?.getInt(Screen.Verse.ARG_CHAPTER_NUMBER) ?: 0) * 1000 +
            (entry.arguments?.getInt(Screen.Verse.ARG_VERSE_NUMBER) ?: 0)
    return if (position(to) >= position(from)) 1 else -1
}

private fun NavBackStackEntry.isVerse() = destination.route == Screen.Verse.route

@Composable
fun GitaNavGraph(navController: NavHostController, modifier: Modifier = Modifier) {
    // Kept here so the chosen tab stays put while moving from verse to verse.
    var verseTab by rememberSaveable { mutableStateOf(VerseTab.TRANSLATION) }

    NavHost(
        navController = navController, startDestination = Screen.Home.route, modifier = modifier,
        enterTransition    = { fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.96f) },
        exitTransition     = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(240)) },
        popExitTransition  = { fadeOut(tween(160)) + scaleOut(tween(200), targetScale = 0.96f) }
    ) {

        composable(Screen.Home.route) {
            HomeScreen(
                onChapterClick    = { navController.navigate(Screen.Chapter.createRoute(it)) },
                onVerseClick      = { c, v -> navController.navigate(Screen.Verse.createRoute(c, v)) },
                onSavedClick      = { navController.openTab(Screen.Bookmarks) },
                onReciteClick     = { navController.navigate(Screen.Recite.createRoute()) }
            )
        }
        composable(Screen.Bookmarks.route) {
            BookmarkScreen(onVerseClick = { c, v -> navController.navigate(Screen.Verse.createRoute(c, v)) })
        }
        composable(Screen.Search.route) {
            SearchScreen(onVerseClick = { c, v -> navController.navigate(Screen.Verse.createRoute(c, v)) })
        }
        composable(Screen.Profile.route) {
            ProfileScreen()
        }
        composable(
            Screen.Chapter.route,
            arguments = listOf(navArgument(Screen.Chapter.ARG_CHAPTER_NUMBER) { type = NavType.IntType })
        ) {
            ChapterScreen(
                onVerseClick  = { c, v -> navController.navigate(Screen.Verse.createRoute(c, v)) },
                onReciteClick = { navController.navigate(Screen.Recite.createRoute(it)) },
                onNavigateUp  = { navController.navigateUp() }
            )
        }
        composable(
            Screen.Recite.route,
            arguments = listOf(navArgument(Screen.Recite.ARG_CHAPTER_NUMBER) { type = NavType.IntType })
        ) {
            ReciteScreen(onNavigateUp = { navController.navigateUp() })
        }
        composable(
            Screen.Verse.route,
            arguments = listOf(
                navArgument(Screen.Verse.ARG_CHAPTER_NUMBER) { type = NavType.IntType },
                navArgument(Screen.Verse.ARG_VERSE_NUMBER)   { type = NavType.IntType }
            ),
            // Verses slide past like pages.
            enterTransition = {
                if (initialState.isVerse()) slideInHorizontally(tween(320)) { it * direction(initialState, targetState) } else null
            },
            exitTransition = {
                if (targetState.isVerse()) slideOutHorizontally(tween(320)) { -it * direction(initialState, targetState) } else null
            }
        ) {
            VerseScreen(
                selectedTab        = verseTab,
                onSelectTab        = { verseTab = it },
                onNavigateUp       = { navController.navigateUp() },
                onNavigateToChapter = { c ->
                    navController.navigate(Screen.Chapter.createRoute(c)) {
                        popUpTo(Screen.Chapter.createRoute(c)) { inclusive = true }
                    }
                },
                onNavigateToVerse  = { c, v ->
                    navController.navigate(Screen.Verse.createRoute(c, v)) {
                        popUpTo(Screen.Verse.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
