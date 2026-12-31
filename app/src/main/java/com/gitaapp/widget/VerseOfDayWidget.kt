package com.gitaapp.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.gitaapp.GitaApplication
import com.gitaapp.MainActivity
import com.gitaapp.R
import com.gitaapp.data.model.cleanSanskrit
import com.gitaapp.data.model.cleanTranslation
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.tileColor

// The same mint tile as the verse of the day in the app, in light and dark mode.
private val Background = same(tileColor(2))
private val OnTile     = same(Ink)
private val Muted      = same(Ink.copy(alpha = 0.82f))
private fun same(color: Color) = ColorProvider(day = color, night = color)

class VerseOfDayWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content() }
    }

    @Composable
    private fun Content() {
        val state = currentState<Preferences>()
        val hindi = state[KEY_LANGUAGE] == "HINDI"
        val ref = state[KEY_VERSE_REF]
        val translation = (if (hindi) state[KEY_TRANSLATION_HI] else state[KEY_TRANSLATION_EN]).orEmpty()

        Column(
            GlanceModifier.fillMaxSize().background(Background).cornerRadius(24.dp)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (hindi) "आज का श्लोक" else "Verse of the Day") + (ref?.let { " · $it" } ?: ""),
                    maxLines = 1,
                    style = TextStyle(color = OnTile, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.defaultWeight()
                )
                if (ref != null) {
                    WidgetButton(
                        if (state[KEY_IS_BOOKMARKED] == true) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline,
                        if (hindi) "बुकमार्क" else "Bookmark",
                        GlanceModifier.clickable(actionRunCallback<ToggleBookmarkAction>())
                    )
                }
                WidgetButton(
                    R.drawable.ic_refresh, if (hindi) "नया श्लोक" else "New verse",
                    GlanceModifier.clickable(actionRunCallback<RefreshVerseAction>())
                )
            }
            Column(GlanceModifier.fillMaxWidth().padding(end = 8.dp)) {
                Text(
                    state[KEY_SANSKRIT] ?: "🕉 श्रीमद्भगवद्गीता", maxLines = 3,
                    style = TextStyle(color = OnTile, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(translation, maxLines = 5, style = TextStyle(color = Muted, fontSize = 13.sp))
            }
        }
    }

    @Composable
    private fun WidgetButton(icon: Int, label: String, modifier: GlanceModifier) {
        Image(
            ImageProvider(icon), label, colorFilter = ColorFilter.tint(OnTile),
            modifier = modifier.size(40.dp).padding(10.dp)
        )
    }

    companion object {
        val KEY_VERSE_REF      = stringPreferencesKey("verse_ref")
        val KEY_CHAPTER_NAME   = stringPreferencesKey("chapter_name")
        val KEY_SANSKRIT       = stringPreferencesKey("sanskrit")
        val KEY_TRANSLATION_EN = stringPreferencesKey("translation_en")
        val KEY_TRANSLATION_HI = stringPreferencesKey("translation_hi")
        val KEY_LANGUAGE       = stringPreferencesKey("language")
        val KEY_IS_BOOKMARKED  = booleanPreferencesKey("is_bookmarked")
        val KEY_UPDATE_DAY     = longPreferencesKey("update_day")
    }
}

class VerseOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = VerseOfDayWidget()

    // Fills a newly placed widget straight away instead of on the next app launch.
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        (context.applicationContext as? GitaApplication)?.refreshWidget()
    }
}

class RefreshVerseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        (context.applicationContext as? GitaApplication)?.refreshWidget(force = true)
    }
}

class ToggleBookmarkAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        (context.applicationContext as? GitaApplication)?.toggleWidgetBookmark()
    }
}

object VerseOfDayWidgetUpdater {
    suspend fun update(
        context: Context, verseRef: String, chapterName: String, sanskrit: String,
        translationEn: String, translationHi: String, language: String,
        isBookmarked: Boolean, updateDay: Long
    ) = edit(context) {
        it[VerseOfDayWidget.KEY_VERSE_REF]      = verseRef
        it[VerseOfDayWidget.KEY_CHAPTER_NAME]   = chapterName
        it[VerseOfDayWidget.KEY_SANSKRIT]       = cleanSanskrit(sanskrit)
        it[VerseOfDayWidget.KEY_TRANSLATION_EN] = cleanTranslation(translationEn)
        it[VerseOfDayWidget.KEY_TRANSLATION_HI] = cleanTranslation(translationHi)
        it[VerseOfDayWidget.KEY_LANGUAGE]       = language
        it[VerseOfDayWidget.KEY_IS_BOOKMARKED]  = isBookmarked
        it[VerseOfDayWidget.KEY_UPDATE_DAY]     = updateDay
    }

    suspend fun updateLanguage(context: Context, language: String) =
        edit(context) { it[VerseOfDayWidget.KEY_LANGUAGE] = language }

    private suspend fun edit(context: Context, change: (MutablePreferences) -> Unit) {
        val ids = GlanceAppWidgetManager(context).getGlanceIds(VerseOfDayWidget::class.java)
        if (ids.isEmpty()) return
        ids.forEach { id ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { state ->
                state.toMutablePreferences().also(change)
            }
        }
        VerseOfDayWidget().updateAll(context)
    }
}
