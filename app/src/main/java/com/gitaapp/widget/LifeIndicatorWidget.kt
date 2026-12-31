package com.gitaapp.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.gitaapp.GitaActivity
import com.gitaapp.GitaApplication
import com.gitaapp.R
import kotlinx.coroutines.flow.first

/** The age as part of a whole life. GitaApplication redraws it when the profile or the look changes. */
class LifeIndicatorWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = (context.applicationContext as GitaApplication).preferencesManager.widgetSettings
        val saved = settings.first()
        provideContent {
            val current by settings.collectAsState(saved)
            val local = context.inLanguage(current.language.code)
            val span = current.lifeSpan()
            val description = if (span == null) local.getString(R.string.life_widget_no_date)
                else local.getString(R.string.life_widget_age, span.years, span.months) + ", " +
                    local.getString(R.string.life_widget_share, span.maxYears, span.percent)
            Image(
                ImageProvider(WidgetArt(local).life(LocalSize.current, current, span)),
                "${local.getString(R.string.life_widget_title)}: $description",
                GlanceModifier.fillMaxSize().rounded().clickable(actionStartActivity(GitaActivity.intent(context, null))),
                ContentScale.FillBounds
            )
        }
    }
}

class LifeIndicatorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = LifeIndicatorWidget()
}
