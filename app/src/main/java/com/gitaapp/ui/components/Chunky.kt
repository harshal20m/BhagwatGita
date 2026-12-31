package com.gitaapp.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene

/** The look of a raised key: a face on a darker edge. It sinks while [source] is pressed. */
@Composable
fun ChunkyFace(
    source: InteractionSource,
    modifier: Modifier = Modifier,
    color: Color = LocalScene.current.vivid,
    contentColor: Color = Ink,
    shape: Shape = RoundedCornerShape(24.dp),
    depth: Dp = 6.dp,
    faceModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pressed by source.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) depth else 0.dp, spring(stiffness = Spring.StiffnessHigh), label = "press")
    Box(modifier, propagateMinConstraints = true) {
        Box(Modifier.matchParentSize().padding(top = depth).background(lerp(color, Color.Black, 0.36f), shape))
        Box(
            Modifier.padding(bottom = depth).offset { IntOffset(0, drop.roundToPx()) }
                .clip(shape).background(color).then(faceModifier),
            contentAlignment = Alignment.Center
        ) { CompositionLocalProvider(LocalContentColor provides contentColor) { content() } }
    }
}

/** A raised card that can be pressed. */
@Composable
fun Chunky(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalScene.current.vivid,
    contentColor: Color = Ink,
    shape: Shape = RoundedCornerShape(24.dp),
    depth: Dp = 6.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    ChunkyFace(
        source, modifier.alpha(if (enabled) 1f else 0.4f), color, contentColor, shape, depth,
        Modifier.clickable(source, LocalIndication.current, enabled, role = Role.Button, onClick = onClick), content
    )
}

@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    color: Color = LocalScene.current.vivid,
    contentColor: Color = Ink
) {
    Chunky(onClick, modifier, color, contentColor, RoundedCornerShape(18.dp), 5.dp, enabled) {
        ButtonLabel(text, icon)
    }
}

/** Text and icon of a button, also for faces that are only part of a larger tappable card. */
@Composable
fun ButtonLabel(text: String, icon: ImageVector?, modifier: Modifier = Modifier) {
    Row(
        modifier.heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        if (icon != null) Icon(icon, null, Modifier.size(20.dp))
    }
}

/** White text and icons on a dark face. */
@Composable
fun CompositionLocalWhite(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalContentColor provides Color.White, content = content)

/** A flat, brightly coloured tile with dark text. See [com.gitaapp.ui.theme.tileColor]. */
@Composable
fun TileCard(
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val colors = CardDefaults.cardColors(containerColor = color, contentColor = Ink)
    val body: @Composable ColumnScope.() -> Unit = { Column(Modifier.padding(18.dp), content = content) }
    if (onClick != null) Card(onClick, modifier, shape = shape, colors = colors, content = body)
    else Card(modifier, shape, colors, content = body)
}
