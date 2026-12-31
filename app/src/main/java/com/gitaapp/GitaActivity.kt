package com.gitaapp

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gitaapp.core.di.PreferencesManager
import com.gitaapp.data.model.ThemeMode
import com.gitaapp.ui.navigation.GitaNavGraph
import com.gitaapp.ui.components.AppLogo
import com.gitaapp.ui.components.PillNavBar
import com.gitaapp.ui.components.PillNavItem
import com.gitaapp.ui.components.PillNavState
import com.gitaapp.ui.navigation.Screen
import com.gitaapp.ui.navigation.openTab
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.gitaapp.data.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import java.util.Locale
import com.gitaapp.ui.theme.GitaAppTheme
import com.gitaapp.ui.theme.LocalScene
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class GitaActivity : ComponentActivity() {

    /** The verse to show, like "2.47", when a widget or the daily reminder opened the app. */
    private val verseToOpen = MutableStateFlow<String?>(null)

    @Inject lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash stays until language and theme are known, so the app never opens in the wrong ones.
        var isReady = false
        installSplashScreen().setKeepOnScreenCondition { !isReady }
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) verseToOpen.value = intent.getStringExtra(EXTRA_VERSE)
        enableEdgeToEdge()
        setContent {
            val settings by remember { combine(preferencesManager.readingPreferences, preferencesManager.appTheme, ::Pair) }
                .collectAsStateWithLifecycle(null)
            val (prefs, appTheme) = settings ?: return@setContent
            SideEffect { isReady = true }
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.LIGHT  -> false
                ThemeMode.DARK   -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            GitaAppTheme(darkTheme = darkTheme, appTheme = appTheme) {
                val context = LocalContext.current
                val configuration = LocalConfiguration.current
                
                val localizedContext = remember(prefs.language.code, context) {
                    val config = Configuration(configuration)
                    config.setLocale(Locale(prefs.language.code))
                    val localized = context.createConfigurationContext(config)
                    object : ContextWrapper(context) {
                        override fun getResources() = localized.resources
                        override fun getAssets() = localized.assets
                    }
                }
                
                // Sheets and dialogs are windows of their own and take their language from the activity itself.
                LaunchedEffect(localizedContext) { this@GitaActivity.useLanguage(prefs.language.code) }

                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides localizedContext.resources.configuration
                ) {
                    GitaApp(verseToOpen)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) AppLogo.applyChoice(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_VERSE)?.let { verseToOpen.value = it }
    }

    companion object {
        private const val EXTRA_VERSE = "verse"

        /** Opens the app, or brings it back, at the verse called [ref]. */
        fun intent(context: Context, ref: String?): Intent = Intent(context, GitaActivity::class.java)
            .putExtra(EXTRA_VERSE, ref)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}

@Suppress("DEPRECATION") // The alternative restarts the activity on every change of language.
private fun Activity.useLanguage(code: String) {
    val config = Configuration(resources.configuration).apply { setLocale(Locale(code)) }
    resources.updateConfiguration(config, resources.displayMetrics)
}

// ── Root composable ───────────────────────────────────────────────────────────

private val Tabs = listOf(Screen.Home, Screen.Search, Screen.Bookmarks, Screen.Profile)
private val DarkTopRoutes = listOf(Screen.Chapter.route, Screen.Verse.route, Screen.Recite.route)

@Composable
private fun GitaApp(verseToOpen: MutableStateFlow<String?>) {
    val navController = rememberNavController()
    val verse by verseToOpen.collectAsStateWithLifecycle()
    LaunchedEffect(verse) {
        val (c, v) = verse?.split('.')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 2 } ?: return@LaunchedEffect
        verseToOpen.value = null
        navController.navigate(Screen.Verse.createRoute(c, v)) { popUpTo(Screen.Verse.route) { inclusive = true } }
    }
    val backEntry     by navController.currentBackStackEntryAsState()
    val currentRoute  = backEntry?.destination?.route
    val pillState     = remember { PillNavState() }
    val selected      = Tabs.indexOfFirst { it.route == currentRoute }

    // The reading screens have a dark top in every theme, so the clock and battery turn white there.
    val darkTop = LocalScene.current.isNight || currentRoute in DarkTopRoutes
    val view = LocalView.current
    LaunchedEffect(darkTop) {
        WindowCompat.getInsetsController((view.context as Activity).window, view).isAppearanceLightStatusBars = !darkTop
    }
    LaunchedEffect(currentRoute) { pillState.isVisible = true }

    // Stays on the last tab while the bar slides away towards a reading screen.
    var lastTab by remember { mutableIntStateOf(0) }
    if (selected >= 0) SideEffect { lastTab = selected }

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().nestedScroll(pillState.scrollConnection)) {
            GitaNavGraph(navController, Modifier.fillMaxSize())
            AnimatedVisibility(
                visible  = selected >= 0 && pillState.isVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter    = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 380f)) { it } + fadeIn(),
                exit     = slideOutVertically(tween(220)) { it } + fadeOut(tween(220))
            ) {
                PillNavBar(
                    items = listOf(
                        PillNavItem(stringResource(R.string.nav_home),    Icons.Filled.Home,     Icons.Outlined.Home),
                        PillNavItem(stringResource(R.string.nav_search),  Icons.Filled.Search,   Icons.Outlined.Search),
                        PillNavItem(stringResource(R.string.nav_saved),   Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
                        PillNavItem(stringResource(R.string.nav_profile), Icons.Filled.Person,   Icons.Outlined.Person)
                    ),
                    selected = if (selected >= 0) selected else lastTab,
                    onSelect = { navController.openTab(Tabs[it]) }
                )
            }
        }
    }
}
