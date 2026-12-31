package com.gitaapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.LocalScene

@Immutable
data class PillNavItem(val label: String, val selectedIcon: ImageVector, val icon: ImageVector)

private val BarHeight = 64.dp
private val BarMargin = 16.dp

/** Room that scrolling screens leave at the end, so the floating bar never hides their last item. */
@Composable
fun pillNavSpace(): Dp =
    BarHeight + BarMargin * 2 + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** Hides the bar while the page scrolls down. It returns on scrolling up or when the page comes to rest. */
@Stable
class PillNavState {
    var isVisible by mutableStateOf(true)
    val scrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < -6f) isVisible = false else if (available.y > 6f) isVisible = true
            return Offset.Zero
        }
        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            isVisible = true
            return Velocity.Zero
        }
    }
}

/** Floating pill whose highlight slides to the chosen tab, where the label unfolds and the icon pops. */
@Composable
fun PillNavBar(items: List<PillNavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scene = LocalScene.current
    BoxWithConstraints(
        modifier.navigationBarsPadding().padding(horizontal = 28.dp, vertical = BarMargin)
            .widthIn(max = 380.dp).fillMaxWidth().height(BarHeight)
            .shadow(16.dp, CircleShape)
            .background(if (scene.isNight) Color(0xFF2E2B3A) else Ink, CircleShape)
            .padding(6.dp)
    ) {
        val small = 56.dp
        val wide  = maxWidth - small * (items.size - 1)
        val slide by animateDpAsState(small * selected, spring(dampingRatio = 0.75f, stiffness = 360f), label = "slide")
        Box(Modifier.offset { IntOffset(slide.roundToPx(), 0) }.width(wide).fillMaxHeight().background(scene.vivid, CircleShape))
        Row(Modifier.selectableGroup()) {
            items.forEachIndexed { index, item ->
                PillTab(item, index == selected, if (index == selected) wide else small) { onSelect(index) }
            }
        }
    }
}

@Composable
private fun PillTab(item: PillNavItem, isSelected: Boolean, targetWidth: Dp, onClick: () -> Unit) {
    val width by animateDpAsState(targetWidth, spring(dampingRatio = 0.85f, stiffness = 360f), label = "width")
    val tint  by animateColorAsState(if (isSelected) Ink else Color(0xFFCFC9E3), tween(180), label = "tint")
    val pop = remember { Animatable(1f) }
    LaunchedEffect(isSelected) {
        if (isSelected) {
            pop.snapTo(0.65f)
            pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 420f))
        }
    }
    Row(
        Modifier.width(width).fillMaxHeight()
            .selectable(isSelected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (isSelected) item.selectedIcon else item.icon, if (isSelected) null else item.label,
            Modifier.size(24.dp).scale(pop.value), tint)
        AnimatedVisibility(isSelected,
            enter = fadeIn(tween(200, delayMillis = 60)) + expandHorizontally(spring(stiffness = 360f)),
            exit  = fadeOut(tween(70)) + shrinkHorizontally(tween(120))) {
            Text(item.label, Modifier.padding(start = 8.dp), Ink, style = MaterialTheme.typography.titleSmall,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}
