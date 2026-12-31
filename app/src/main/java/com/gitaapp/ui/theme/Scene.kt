package com.gitaapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.gitaapp.data.model.AppTheme

/** Text on the bright tiles and on [Scene.vivid], in light and dark mode alike. */
val Ink = Color(0xFF1A1530)

/** Bright tile colours. All of them carry [Ink] text. */
private val Tiles = listOf(
    Color(0xFFFFD43D), Color(0xFFFF8F70), Color(0xFFBDEEE0),
    Color(0xFFFFC9DC), Color(0xFFCFE0FF), Color(0xFFDCCFFF)
)
fun tileColor(index: Int): Color = Tiles[index.mod(Tiles.size)]

/** Colours of the painted landscape. Every app theme has its own; dark mode turns it into night. */
@Immutable
data class Scene(
    val skyTop: Color,
    val skyBottom: Color,
    val orb: Color,
    val far: Color,
    val mid: Color,
    val deep: Color,
    val onSky: Color,
    val vivid: Color,
    val isNight: Boolean
) {
    /** The book page of the recite screen and the text on it. */
    val paper: Color get() = if (isNight) Color(0xFF1C1B2C) else Color(0xFFFFF7E3)
    val onPaper: Color get() = if (isNight) Color(0xFFF4EAD3) else Color(0xFF2C1A10)
}

val LocalScene = staticCompositionLocalOf { sceneFor(AppTheme.SAFFRON, dark = false, hour = 7) }

private class Land(val far: Long, val mid: Long, val deep: Long, val vivid: Long)

private fun land(theme: AppTheme) = when (theme) {
    AppTheme.SAFFRON      -> Land(0xFFE98A63, 0xFF3F9088, 0xFF0D5C63, 0xFFFF9D1E)
    AppTheme.LOTUS        -> Land(0xFFF08FA6, 0xFFA23E6E, 0xFF6B1D4E, 0xFFFF8DB1)
    AppTheme.KRISHNA      -> Land(0xFF7FA0F0, 0xFF3D56C5, 0xFF1B2A78, 0xFF86ABFF)
    AppTheme.TULSI        -> Land(0xFF8CC084, 0xFF2F8557, 0xFF0F4D33, 0xFF8BD975)
    AppTheme.SAFFRON_DARK -> Land(0xFF7CC5CF, 0xFF1F8299, 0xFF0B4A5E, 0xFF5AD3DF)
    AppTheme.RUDRA        -> Land(0xFFB98BE0, 0xFF6A3FB0, 0xFF3A1B6B, 0xFFC9A0FF)
}

fun sceneFor(theme: AppTheme, dark: Boolean, hour: Int): Scene {
    val land = land(theme)
    val far = Color(land.far); val mid = Color(land.mid); val deep = Color(land.deep)
    if (dark) {
        val night = Color(0xFF0A0E26)
        return Scene(
            skyTop = night, skyBottom = lerp(deep, Color(0xFF39407E), 0.45f), orb = Color(0xFFF5F0DC),
            far = lerp(far, night, 0.62f), mid = lerp(mid, night, 0.55f), deep = lerp(deep, night, 0.45f),
            onSky = Color.White, vivid = Color(land.vivid), isNight = true
        )
    }
    val (top, bottom) = when (hour) {
        in 5..9   -> Color(0xFFFFDD94) to Color(0xFFF9AE78) // sunrise
        in 10..16 -> Color(0xFFB9E6F2) to Color(0xFFFFF0C9) // day
        else      -> Color(0xFFFFBC82) to Color(0xFFF58A93) // sunset
    }
    return Scene(
        skyTop = top, skyBottom = bottom, orb = Color(0xFFFFF6D8), far = far, mid = mid, deep = deep,
        onSky = Color(0xFF2A1430), vivid = Color(land.vivid), isNight = false
    )
}
