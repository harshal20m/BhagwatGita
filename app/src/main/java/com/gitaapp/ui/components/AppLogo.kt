package com.gitaapp.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import com.gitaapp.R

/**
 * The logos to choose from. Each one is an entry of the app list (an activity-alias in the manifest), and
 * exactly one of them is switched on. Android remembers which, so it's not stored anywhere else.
 */
enum class AppLogo(
    private val alias: String,
    @StringRes val label: Int,
    @DrawableRes val picture: Int,
    @DrawableRes val back: Int
) {
    // The alias keeps the name the app list has always used, so the icon stays on the home screen after an update.
    FEATHER("MainActivity", R.string.logo_feather, R.drawable.ic_logo_feather, R.drawable.ic_logo_feather_back),
    CHARIOT("LogoChariot", R.string.logo_chariot, R.drawable.ic_logo_chariot, R.drawable.ic_logo_chariot_back),
    WHEEL("LogoWheel", R.string.logo_wheel, R.drawable.ic_logo_wheel, R.drawable.ic_logo_wheel_back),
    KRISHNA("LogoKrishna", R.string.logo_krishna, R.drawable.ic_logo_krishna, R.drawable.ic_logo_krishna_back);

    private fun entry(context: Context) = ComponentName(context.packageName, "com.gitaapp.$alias")

    companion object {
        /** Chosen, but not switched on yet. */
        private var wanted: AppLogo? = null

        fun current(context: Context): AppLogo = wanted ?: shown(context)

        fun choose(logo: AppLogo) { wanted = logo }

        private fun shown(context: Context): AppLogo = entries.firstOrNull {
            it != FEATHER && context.packageManager.getComponentEnabledSetting(it.entry(context)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: FEATHER

        /**
         * Switches the chosen logo on. Android closes an app that was opened with an entry that gets switched off,
         * so this waits until the app is left.
         */
        fun applyChoice(context: Context) {
            val logo = wanted ?: return
            wanted = null
            if (logo == shown(context)) return
            // The new one first: without any entry the app would vanish from the phone for a moment.
            val changes = entries.sortedByDescending { it == logo }.map {
                it.entry(context) to if (it == logo) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val manager = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.setComponentEnabledSettings(changes.map { (entry, state) ->
                    PackageManager.ComponentEnabledSetting(entry, state, PackageManager.DONT_KILL_APP)
                })
            } else changes.forEach { (entry, state) ->
                manager.setComponentEnabledSetting(entry, state, PackageManager.DONT_KILL_APP)
            }
        }
    }
}

/** The logo as launchers show it: of the 108 parts of an icon only the middle 72 are visible. */
@Composable
fun LogoPicture(logo: AppLogo, modifier: Modifier = Modifier) {
    Box(modifier.clipToBounds()) {
        Image(painterResource(logo.back), null, Modifier.fillMaxSize().scale(1.5f))
        Image(painterResource(logo.picture), null, Modifier.fillMaxSize().scale(1.5f))
    }
}
