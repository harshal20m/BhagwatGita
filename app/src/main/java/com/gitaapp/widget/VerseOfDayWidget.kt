package com.gitaapp.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.gitaapp.GitaActivity
import com.gitaapp.GitaApplication
import com.gitaapp.R
import com.gitaapp.data.model.AppLanguage
import com.gitaapp.data.model.VerseWidgetLook
import com.gitaapp.data.model.WidgetSettings
import com.gitaapp.data.model.cleanSanskrit
import com.gitaapp.data.model.cleanTranslation
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.sceneFor
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime

class VerseOfDayWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = (context.applicationContext as GitaApplication).preferencesManager.widgetSettings
        val saved = settings.first()
        provideContent {
            val current by settings.collectAsState(saved)
            Content(context, current)
        }
    }

    @Composable
    private fun Content(context: Context, settings: WidgetSettings) {
        val state = currentState<Preferences>()
        val local = context.inLanguage(settings.language.code)
        val hindi = settings.language == AppLanguage.HINDI
        val face = VerseFace(
            ref = state[KEY_VERSE_REF],
            sanskrit = state[KEY_SANSKRIT] ?: "श्रीमद्भगवद्गीता",
            translation = (if (hindi) state[KEY_TRANSLATION_HI] else state[KEY_TRANSLATION_EN]).orEmpty()
        )
        val now = LocalDateTime.now()

        Box(GlanceModifier.fillMaxSize().rounded().clickable(actionStartActivity(GitaActivity.intent(context, face.ref)))) {
            Image(
                ImageProvider(WidgetArt(local).verse(LocalSize.current, settings, face, now)),
                "${local.getString(R.string.widget_header)} ${face.ref.orEmpty()}. ${face.sanskrit} ${face.translation}",
                GlanceModifier.fillMaxSize(), ContentScale.FillBounds
            )
            if (face.ref == null) return@Box
            val onFeather = settings.verseLook == VerseWidgetLook.FEATHER
            val scene = sceneFor(settings.theme, dark = now.hour !in 5..19, hour = now.hour)
            val color = when (settings.verseLook) {
                VerseWidgetLook.SUNRISE -> scene.onSky
                VerseWidgetLook.BOOK    -> if (scene.isNight) scene.vivid else scene.deep
                VerseWidgetLook.FEATHER -> Ink
            }
            // The places that WidgetArt leaves free.
            Box(GlanceModifier.fillMaxSize(), if (onFeather) Alignment.BottomStart else Alignment.TopEnd) {
                Row(when (settings.verseLook) {
                    VerseWidgetLook.SUNRISE -> GlanceModifier.padding(top = 8.dp, end = 6.dp)
                    VerseWidgetLook.BOOK    -> GlanceModifier.padding(top = 12.dp, end = 14.dp)
                    VerseWidgetLook.FEATHER -> GlanceModifier.padding(bottom = 11.dp, start = FeatherButtonsStart)
                }) {
                    val saved = state[KEY_IS_BOOKMARKED] == true
                    WidgetButton(
                        if (saved) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline,
                        local.getString(if (saved) R.string.bookmark_remove else R.string.bookmark_add), color, actionRunCallback<ToggleBookmarkAction>()
                    )
                    WidgetButton(R.drawable.ic_refresh, local.getString(R.string.widget_new_verse), color, actionRunCallback<RefreshVerseAction>())
                }
            }
        }
    }

    @Composable
    private fun WidgetButton(icon: Int, label: String, color: Color, onClick: Action) = Image(
        ImageProvider(icon), label, colorFilter = ColorFilter.tint(ColorProvider(day = color, night = color)),
        modifier = GlanceModifier.clickable(onClick).size(ButtonSize).padding(10.dp)
    )

    companion object {
        val KEY_VERSE_REF      = stringPreferencesKey("verse_ref")
        val KEY_SANSKRIT       = stringPreferencesKey("sanskrit")
        val KEY_TRANSLATION_EN = stringPreferencesKey("translation_en")
        val KEY_TRANSLATION_HI = stringPreferencesKey("translation_hi")
        val KEY_IS_BOOKMARKED  = booleanPreferencesKey("is_bookmarked")
        val KEY_UPDATE_DAY     = longPreferencesKey("update_day")
    }
}

/** Newer Androids cut the corners themselves; on older ones [WidgetArt] leaves them empty. */
internal fun GlanceModifier.rounded() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) cornerRadius(24.dp) else this

class VerseOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = VerseOfDayWidget()

    // Also runs every three hours (see verse_widget_info): the sky follows the day, and every day has its own verse.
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
        context: Context, verseRef: String, sanskrit: String,
        translationEn: String, translationHi: String,
        isBookmarked: Boolean, updateDay: Long
    ) = edit(context) {
        it[VerseOfDayWidget.KEY_VERSE_REF]      = verseRef
        it[VerseOfDayWidget.KEY_SANSKRIT]       = cleanSanskrit(sanskrit)
        it[VerseOfDayWidget.KEY_TRANSLATION_EN] = cleanTranslation(translationEn)
        it[VerseOfDayWidget.KEY_TRANSLATION_HI] = cleanTranslation(translationHi)
        it[VerseOfDayWidget.KEY_IS_BOOKMARKED]  = isBookmarked
        it[VerseOfDayWidget.KEY_UPDATE_DAY]     = updateDay
    }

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
