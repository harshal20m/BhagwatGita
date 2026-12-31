package com.gitaapp.ui.screens.profile

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitaapp.core.di.PreferencesManager
import com.gitaapp.data.model.*
import com.gitaapp.notification.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class ProfileUiState(
    val profile: UserProfile = UserProfile(),
    val prefs: ReadingPreferences = ReadingPreferences(),
    val theme: AppTheme = AppTheme.SAFFRON,
    val widgets: WidgetSettings = WidgetSettings()
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val preferences: PreferencesManager,
    private val reminders: NotificationScheduler
) : ViewModel() {

    /** Null until saved settings have loaded, so defaults never flash on screen. */
    val uiState: StateFlow<ProfileUiState?> = combine(
        preferences.userProfile, preferences.readingPreferences, preferences.appTheme, preferences.widgetSettings
    ) { profile, prefs, theme, widgets -> ProfileUiState(profile, prefs, theme, widgets) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Runs one or more [PreferencesManager] setters. */
    fun update(change: suspend PreferencesManager.() -> Unit) {
        viewModelScope.launch { preferences.change() }
    }

    fun saveProfile(name: String, day: Int, month: Int, year: Int) = update {
        val current = userProfile.first()
        saveProfile(name.trim(), day, month, year, current.birthHour, current.birthMinute)
    }

    fun setReminder(enabled: Boolean) = update {
        setDailyReminder(enabled)
        val prefs = readingPreferences.first()
        if (enabled) reminders.schedule(prefs.reminderHour, prefs.reminderMinute) else reminders.cancel()
    }

    fun setReminderTime(hour: Int, minute: Int) = update {
        setReminderTime(hour, minute)
        reminders.schedule(hour, minute)
    }
}
