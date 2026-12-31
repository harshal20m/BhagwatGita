package com.gitaapp.ui.screens.profile

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.gitaapp.R
import com.gitaapp.data.model.LifeSpan
import com.gitaapp.data.model.LifeWidgetLook
import com.gitaapp.data.model.VerseWidgetLook
import com.gitaapp.data.model.WidgetSettings
import com.gitaapp.ui.components.AppLogo
import com.gitaapp.ui.components.ChunkyButton
import com.gitaapp.ui.components.LogoPicture
import com.gitaapp.widget.LifeIndicatorWidgetReceiver
import com.gitaapp.widget.VerseFace
import com.gitaapp.widget.VerseOfDayWidgetReceiver
import com.gitaapp.widget.WidgetArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SAMPLE_VERSE = "कर्मण्येवाधिकारस्ते मा फलेषु कदाचन ।\nमा कर्मफलहेतुर्भूर्मा ते सङ्गोऽस्त्वकर्मणि ॥"
private val WidgetSize = DpSize(320.dp, 178.dp)

/** Logo and widget looks, shown as pictures to choose from. */
@Composable
fun LooksCard(settings: WidgetSettings, onVerseLook: (VerseWidgetLook) -> Unit, onLifeLook: (LifeWidgetLook) -> Unit) = SettingsCard {
    SettingLabel(stringResource(R.string.setting_logo))
    LogoPicker()
    Spacer(Modifier.height(8.dp))

    val translation = stringResource(R.string.widget_sample_translation)
    SettingLabel(stringResource(R.string.setting_verse_widget))
    WidgetPicker(VerseWidgetLook.entries, settings.verseLook, settings, onVerseLook, VerseOfDayWidgetReceiver::class.java, {
        stringResource(when (it) {
            VerseWidgetLook.SUNRISE -> R.string.look_sunrise
            VerseWidgetLook.BOOK    -> R.string.look_book
            VerseWidgetLook.FEATHER -> R.string.look_feather
        })
    }) { look -> verse(WidgetSize, settings.copy(verseLook = look), VerseFace("2.47", SAMPLE_VERSE, translation)) }
    Spacer(Modifier.height(8.dp))

    SettingLabel(stringResource(R.string.setting_life_widget))
    WidgetPicker(LifeWidgetLook.entries, settings.lifeLook, settings, onLifeLook, LifeIndicatorWidgetReceiver::class.java, {
        stringResource(when (it) {
            LifeWidgetLook.SUN_PATH     -> R.string.look_sun_path
            LifeWidgetLook.CHARIOT_ROAD -> R.string.look_chariot_road
            LifeWidgetLook.TIME_WHEEL   -> R.string.look_time_wheel
        })
    }) { look -> life(WidgetSize, settings.copy(lifeLook = look), settings.lifeSpan() ?: LifeSpan(26, 4, settings.maxYears)) }
}

@Composable
private fun LogoPicker() {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf(AppLogo.current(context)) }
    Row(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(6.dp)) {
        AppLogo.entries.forEach { logo ->
            Option(logo == chosen, stringResource(logo.label), Modifier.weight(1f), onClick = {
                chosen = logo
                AppLogo.choose(logo)
            }) { LogoPicture(logo, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp))) }
        }
    }
    Text(stringResource(R.string.setting_logo_desc), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> WidgetPicker(
    looks: List<T>, selected: T, settings: WidgetSettings, onSelect: (T) -> Unit, receiver: Class<*>,
    name: @Composable (T) -> String, picture: WidgetArt.(T) -> Bitmap
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(), Arrangement.spacedBy(6.dp)) {
        looks.forEach { look ->
            val bitmap by produceState<Bitmap?>(null, settings, context) {
                value = withContext(Dispatchers.Default) { WidgetArt(context).picture(look) }
            }
            Option(look == selected, name(look), Modifier.width(248.dp), onClick = { onSelect(look) }) {
                Box(Modifier.fillMaxWidth().aspectRatio(WidgetSize.width / WidgetSize.height)) {
                    bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) }
                }
            }
        }
    }
    if (manager.isRequestPinAppWidgetSupported) ChunkyButton(
        stringResource(R.string.widget_add), { manager.requestPinAppWidget(ComponentName(context.packageName, receiver.name), null, null) },
        Modifier.fillMaxWidth(), Icons.Default.Add
    )
}

/** A picture with its name; the chosen one has a frame. */
@Composable
private fun Option(selected: Boolean, name: String, modifier: Modifier, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.clip(shape).border(3.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        picture()
        Spacer(Modifier.height(4.dp))
        Text(name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1)
    }
}
