package com.gitaapp.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gitaapp.R
import com.gitaapp.data.model.FontSize
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene

/** One-of-many choice in a rounded track; the chosen one lights up. */
@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, onSelect: (T) -> Unit, item: @Composable (Int, T) -> Unit) {
    val scene = LocalScene.current
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(18.dp))
        .padding(4.dp).selectableGroup()) {
        options.forEachIndexed { i, option ->
            val isSelected = option == selected
            val fill by animateColorAsState(if (isSelected) scene.vivid else scene.vivid.copy(alpha = 0f), tween(200), label = "fill")
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(fill)
                    .selectable(isSelected, role = Role.RadioButton) { onSelect(option) }.padding(horizontal = 6.dp),
                Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides if (isSelected) Ink else MaterialTheme.colorScheme.onSurfaceVariant) {
                    item(i, option)
                }
            }
        }
    }
}

@Composable
fun <T> Segments(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) =
    ChoiceRow(options, selected, onSelect) { _, option ->
        Text(label(option), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

@Composable
fun FontSizePicker(selected: FontSize, onSelect: (FontSize) -> Unit) {
    Column {
        Text(stringResource(R.string.setting_font_size), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        ChoiceRow(FontSize.entries, selected, onSelect) { i, size ->
            val name = stringResource(when (size) {
                FontSize.SMALL       -> R.string.font_size_small
                FontSize.MEDIUM      -> R.string.font_size_medium
                FontSize.LARGE       -> R.string.font_size_large
                FontSize.EXTRA_LARGE -> R.string.font_size_extra_large
            })
            Text("A", style = MaterialTheme.typography.titleSmall.copy(fontSize = (14 + 4 * i).sp, lineHeight = 32.sp),
                modifier = Modifier.semantics { contentDescription = name })
        }
    }
}

@Composable
fun SwitchRow(title: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked, onCheckedChange = null, colors = SwitchDefaults.colors(
            checkedThumbColor = Ink, checkedTrackColor = LocalScene.current.vivid))
    }
}
