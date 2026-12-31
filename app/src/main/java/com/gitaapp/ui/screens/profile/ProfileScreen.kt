package com.gitaapp.ui.screens.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gitaapp.BuildConfig
import com.gitaapp.R
import com.gitaapp.data.model.*
import com.gitaapp.ui.components.*
import com.gitaapp.ui.screens.update.UpdateCard
import com.gitaapp.ui.screens.update.UpdateCheck
import com.gitaapp.ui.screens.update.UpdateViewModel
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene
import com.gitaapp.ui.theme.sceneFor
import com.gitaapp.update.UpdateState
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = hiltViewModel(), updates: UpdateViewModel = hiltViewModel()) {
    val update by updates.state.collectAsStateWithLifecycle()
    val loaded by viewModel.uiState.collectAsStateWithLifecycle()
    val state   = loaded ?: return
    val prefs   = state.prefs
    val profile = state.profile
    val isHindi = prefs.language == AppLanguage.HINDI
    var editing by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = pillNavSpace()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle(stringResource(R.string.profile_title)) }
        item { ProfileCard(profile) { editing = true } }
        if (profile.isSetup) {
            if (prefs.showLifeIndicator) item { LifeCard(profile, prefs) }
            item { RashiCard(profile, isHindi) { index -> viewModel.update { setManualRashi(index) } } }
        }

        item { SectionTitle(stringResource(R.string.section_appearance)) }
        item {
            SettingsCard {
                SettingLabel(stringResource(R.string.setting_language))
                Segments(AppLanguage.entries, prefs.language, { it.displayName }) { viewModel.update { setLanguage(it) } }
                SettingLabel(stringResource(R.string.setting_theme_mode))
                Segments(ThemeMode.entries, prefs.themeMode, { if (isHindi) it.labelHi else it.labelEn }) {
                    viewModel.update { setThemeMode(it) }
                }
                SettingLabel(stringResource(R.string.setting_app_theme))
                ThemePicker(state.theme, isHindi) { viewModel.update { setAppTheme(it) } }
            }
        }

        item { SectionTitle(stringResource(R.string.section_home_screen)) }
        item {
            LooksCard(state.widgets, { viewModel.update { setVerseWidgetLook(it) } }, { viewModel.update { setLifeWidgetLook(it) } })
        }

        item { SectionTitle(stringResource(R.string.section_reading)) }
        item {
            SettingsCard {
                FontSizePicker(prefs.fontSize) { viewModel.update { setFontSize(it) } }
                SwitchRow(stringResource(R.string.setting_transliteration), null, prefs.showTransliteration) {
                    viewModel.update { setShowTransliteration(it) }
                }
                SwitchRow(stringResource(R.string.setting_word_meanings), null, prefs.showWordMeanings) {
                    viewModel.update { setShowWordMeanings(it) }
                }
                SwitchRow(stringResource(R.string.setting_commentary), null, prefs.showCommentary) {
                    viewModel.update { setShowCommentary(it) }
                }
                SwitchRow(stringResource(R.string.setting_focus_mode), stringResource(R.string.setting_focus_mode_desc),
                    prefs.focusModeEnabled) { viewModel.update { setFocusMode(it) } }
                SwitchRow(stringResource(R.string.setting_auto_next), stringResource(R.string.setting_auto_next_desc),
                    prefs.autoNextEnabled) { viewModel.update { setAutoNext(it) } }
                if (prefs.autoNextEnabled) ValueSlider(prefs.autoNextIntervalSeconds, 5..60, 5,
                    { stringResource(R.string.setting_auto_next_interval, it) }) { viewModel.update { setAutoNextInterval(it) } }
            }
        }

        item { SectionTitle(stringResource(R.string.section_notifications)) }
        item { ReminderCard(prefs, viewModel::setReminder, viewModel::setReminderTime) }

        item { SectionTitle(stringResource(R.string.section_life)) }
        item {
            SettingsCard {
                SwitchRow(stringResource(R.string.setting_life), stringResource(R.string.setting_life_desc),
                    prefs.showLifeIndicator) { viewModel.update { setShowLifeIndicator(it) } }
                if (prefs.showLifeIndicator) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LifeChip(R.string.life_days, prefs.showLifeDays) { viewModel.update { setShowLifeDays(it) } }
                        LifeChip(R.string.life_months, prefs.showLifeMonths) { viewModel.update { setShowLifeMonths(it) } }
                        LifeChip(R.string.life_years, prefs.showLifeYears) { viewModel.update { setShowLifeYears(it) } }
                    }
                    ValueSlider(prefs.lifeIndicatorMaxYears, 60..120, 10,
                        { stringResource(R.string.life_max_years, it) }) { viewModel.update { setLifeMaxYears(it) } }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.section_about)) }
        if (update.update != null) item { UpdateCard(update, updates.updater, isHindi) }
        item { AboutCard(update, updates.updater::checkNow) }
    }

    if (editing) EditProfileDialog(profile, { editing = false }) { name, d, m, y ->
        viewModel.saveProfile(name, d, m, y)
        editing = false
    }
}

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) = GitaCard {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
internal fun SettingLabel(text: String) = Text(text, style = MaterialTheme.typography.titleSmall)

@Composable
private fun LifeChip(label: Int, selected: Boolean, onChange: (Boolean) -> Unit) =
    FilterChip(selected, { onChange(!selected) }, { Text(stringResource(label)) })

/** Saves only when the finger lifts, not on every step of the drag. */
@Composable
private fun ValueSlider(value: Int, range: IntRange, step: Int, label: @Composable (Int) -> String, onChange: (Int) -> Unit) {
    var position by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column {
        Text(label(position.roundToInt()), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(position, { position = it }, valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1, onValueChangeFinished = { onChange(position.roundToInt()) })
    }
}

@Composable
private fun ProfileCard(profile: UserProfile, onEdit: () -> Unit) {
    Chunky(onEdit, Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), depth = 7.dp) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(68.dp).clip(RoundedCornerShape(24.dp)).background(Ink), Alignment.Center) {
                Text(profile.name.trim().take(1).uppercase().ifEmpty { "ॐ" }, style = MaterialTheme.typography.displaySmall, color = Color.White)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(if (profile.isSetup && profile.name.isNotBlank()) profile.name else stringResource(R.string.profile_setup_title),
                    style = MaterialTheme.typography.titleLarge)
                Text(
                    if (profile.isSetup) stringResource(R.string.profile_age, profile.age) +
                        " · ${profile.dobDay}/${profile.dobMonth}/${profile.dobYear}"
                    else stringResource(R.string.profile_setup_desc),
                    style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.Edit, stringResource(R.string.profile_edit))
        }
    }
}

// ── Life journey ──────────────────────────────────────────────────────────────

@Composable
private fun LifeCard(profile: UserProfile, prefs: ReadingPreferences) {
    val today = Calendar.getInstance()
    GitaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.section_life), style = MaterialTheme.typography.titleMedium)
            if (prefs.showLifeDays) DotGrid(stringResource(R.string.life_days),
                today.get(Calendar.DAY_OF_MONTH), today.getActualMaximum(Calendar.DAY_OF_MONTH), 16)
            if (prefs.showLifeMonths) DotGrid(stringResource(R.string.life_months), profile.elapsedMonthsInCurrentYear, 12, 16)
            if (prefs.showLifeYears) DotGrid(stringResource(R.string.life_years), profile.age, prefs.lifeIndicatorMaxYears, 16, milestones = true)
        }
    }
}

@Composable
private fun DotGrid(label: String, done: Int, total: Int, columns: Int, milestones: Boolean = false) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Row {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text("$done / $total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        val filled = LocalScene.current.vivid
        val empty  = MaterialTheme.colorScheme.surfaceContainerHighest
        val ring   = MaterialTheme.colorScheme.outline
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            (1..total).chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { n ->
                        val mark = if (milestones && n % 25 == 0) Modifier.border(2.dp, ring, CircleShape) else Modifier
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                            .background(if (n <= done) filled else empty).then(mark))
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ── Rashi ─────────────────────────────────────────────────────────────────────

@Composable
private fun RashiCard(profile: UserProfile, isHindi: Boolean, onChoose: (Int?) -> Unit) {
    var byName   by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    val rashi = if (byName) profile.namRashi else profile.vedicRashi
    GitaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.rashi_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (!byName) IconButton({ choosing = true }) {
                    Icon(Icons.Default.Edit, stringResource(R.string.rashi_choose), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            Segments(listOf(false, true), byName,
                { stringResource(if (it) R.string.rashi_tab_name else R.string.rashi_tab_birth) }) { byName = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rashi.symbol, style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(if (isHindi) rashi.nameSanskrit else "${rashi.nameEnglish} · ${rashi.nameSanskrit}",
                        style = MaterialTheme.typography.titleMedium)
                    Text(if (isHindi) "${rashi.elementHi} · ${rashi.rulingPlanetHi} · ${rashi.qualityHi}"
                         else "${rashi.elementEn} · ${rashi.rulingPlanetEn} · ${rashi.qualityEn}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(if (isHindi) rashi.descriptionHi else rashi.descriptionEn, style = MaterialTheme.typography.bodyMedium)
            Text("${stringResource(R.string.rashi_lucky_number)}: ${rashi.luckyNumber}  ·  " +
                "${stringResource(R.string.rashi_lucky_color)}: ${if (isHindi) rashi.luckyColorHi else rashi.luckyColorEn}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (choosing) AlertDialog(
        onDismissRequest = { choosing = false },
        title = { Text(stringResource(R.string.rashi_choose)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                (listOf<Int?>(null) + RashiInfo.ALL.indices).forEach { index ->
                    val item = index?.let { RashiInfo.ALL[it] }
                    val selected = index == profile.manualRashiIndex
                    Row(Modifier.fillMaxWidth().selectable(selected) { onChoose(index); choosing = false }
                        .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected, null)
                        Spacer(Modifier.width(12.dp))
                        Text(when {
                            item == null -> stringResource(R.string.rashi_auto)
                            isHindi      -> item.nameSanskrit
                            else         -> "${item.nameEnglish} · ${item.nameSanskrit}"
                        })
                    }
                }
            }
        },
        confirmButton = { TextButton({ choosing = false }) { Text(stringResource(R.string.action_cancel)) } }
    )
}

// ── Theme, reminder, about ────────────────────────────────────────────────────

@Composable
private fun ThemePicker(selected: AppTheme, isHindi: Boolean, onSelect: (AppTheme) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppTheme.entries.forEach { theme ->
                val name = if (isHindi) theme.labelHi else theme.labelEn
                val isSelected = theme == selected
                SceneSwatch(
                    sceneFor(theme, dark = false, hour = 7),
                    Modifier.size(48.dp).clip(CircleShape)
                        .border(3.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .selectable(isSelected) { onSelect(theme) }.padding(6.dp).clip(CircleShape)
                        .semantics { contentDescription = name }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(if (isHindi) selected.labelHi else selected.labelEn, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderCard(prefs: ReadingPreferences, onToggle: (Boolean) -> Unit, onTime: (Int, Int) -> Unit) {
    val context = LocalContext.current
    var denied  by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) onToggle(true)
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_daily_reminder), stringResource(R.string.setting_daily_reminder_desc),
            prefs.dailyReminderEnabled) { on ->
            val needsPermission = on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needsPermission) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else onToggle(on)
        }
        if (denied) Text(stringResource(R.string.reminder_permission_denied),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        if (prefs.dailyReminderEnabled) Row(
            Modifier.fillMaxWidth().clickable { picking = true }.padding(vertical = 12.dp)
        ) {
            Text(stringResource(R.string.setting_reminder_time), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(String.format(Locale.US, "%02d:%02d", prefs.reminderHour, prefs.reminderMinute),
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
    if (picking) {
        val time = rememberTimePickerState(prefs.reminderHour, prefs.reminderMinute)
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(stringResource(R.string.dialog_set_reminder_title)) },
            text = { TimePicker(time) },
            confirmButton = {
                TextButton({ onTime(time.hour, time.minute); picking = false }) { Text(stringResource(R.string.action_set)) }
            },
            dismissButton = { TextButton({ picking = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun AboutCard(update: UpdateState, onCheck: () -> Unit) {
    GitaCard {
        Column(Modifier.fillMaxWidth().padding(20.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            Text(stringResource(R.string.app_name_sanskrit), style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary)
            listOf(R.string.app_creator, R.string.app_info_verses, R.string.app_developer,
                R.string.app_developer_handle, R.string.app_version, R.string.app_sources).forEach {
                Text(stringResource(it, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
            if (update.update == null) UpdateCheck(update.step, onCheck)
        }
    }
}

// ── Edit profile ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileDialog(profile: UserProfile, onDismiss: () -> Unit, onSave: (String, Int, Int, Int) -> Unit) {
    // The Material date picker works in UTC.
    fun utc() = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    var name    by remember { mutableStateOf(profile.name) }
    var picking by remember { mutableStateOf(false) }
    val date = rememberDatePickerState(
        initialSelectedDateMillis = if (!profile.isSetup) null else utc().apply {
            clear(); set(profile.dobYear, profile.dobMonth - 1, profile.dobDay)
        }.timeInMillis,
        yearRange = 1900..Calendar.getInstance().get(Calendar.YEAR),
        initialDisplayMode = DisplayMode.Input,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= System.currentTimeMillis()
        }
    )
    val chosen = date.selectedDateMillis?.let { utc().apply { timeInMillis = it } }

    if (picking) DatePickerDialog(
        onDismissRequest = { picking = false },
        confirmButton = {
            TextButton({ picking = false }, enabled = chosen != null) { Text(stringResource(R.string.action_set)) }
        }
    ) { DatePicker(date) }
    else AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.profile_setup_name)) }, singleLine = true)
                OutlinedButton({ picking = true }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.profile_setup_dob) + (chosen?.let {
                        ": ${it.get(Calendar.DAY_OF_MONTH)}/${it.get(Calendar.MONTH) + 1}/${it.get(Calendar.YEAR)}" } ?: ""))
                }
            }
        },
        confirmButton = {
            Button({ chosen?.let { onSave(name, it.get(Calendar.DAY_OF_MONTH), it.get(Calendar.MONTH) + 1, it.get(Calendar.YEAR)) } },
                enabled = name.isNotBlank() && chosen != null) { Text(stringResource(R.string.profile_save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.profile_cancel)) } }
    )
}
