package com.gitaapp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.gitaapp.ui.theme.LocalScene
import com.gitaapp.ui.theme.Scene
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

/** Krishna driving Arjuna's chariot, drawn on a 186 x 100 grid with the ground at y = 100. */
internal object Chariot {
    const val WIDTH = 186f
    const val HEIGHT = 100f
    val wheel = Offset(58f, 84f)

    val silhouette = path(
        "M22 58C24 72 30 80 42 80H84C94 80 99 72 101 60L92 58C90 65 87 68 80 68H42C36 68 32 64 31 56Z" +
        "M24 37C34 20 46 14 57 13C68 14 80 20 90 37C78 32 68 30 57 30C46 30 36 32 24 37Z" +
        "M32 34H35V68H32ZM79 34H82V68H79ZM55.8 0H58.2V16H55.8Z" +
        "M46 45A5 5 0 1 1 56 45A5 5 0 1 1 46 45ZM44 68C43 58 46 52 51 52C56 52 59 58 58 68Z" +
        "M87 44A4.8 4.8 0 1 1 96.6 44A4.8 4.8 0 1 1 87 44ZM85 66C84 56 87 50 92 50C95 50 97 52 98 55L110 57L109.5 60L98 60L98 66Z" +
        "M116 60C120 53 130 55 138 56C146 56 150 50 154 42C156 37 160 33 164 32L165 27L169 32C174 35 178 40 181 46" +
        "C182 49 179 52 176 51L168 48C167 55 165 62 160 67C162 70 168 71 176 71L186 78L183 81L174 76C166 77 158 76 152 73" +
        "C144 75 136 75 130 73C128 80 122 84 114 87L108 95L104 92L110 83C115 80 117 76 117 72C114 69 114 64 116 60Z" +
        "M156 70C158 78 164 82 171 85L174 95L170 96L166 88C158 85 152 80 149 73Z" +
        "M124 72C126 80 132 85 131 92L127 100L123 98L126 91C123 86 117 80 117 72Z" +
        "M118 59C108 55 100 60 96 72C103 65 110 65 117 66ZM163 30C154 32 149 41 146 53C152 49 158 42 165 33Z"
    )
    val reins = path("M92 66L150 62M108 58L172 47")
    val bow = path("M41 44C32 50 32 64 41 70")
    val flag = path("M58 1C66 -3 72 5 82 1C79 6 79 9 82 14C72 17 66 10 58 14Z")
    val feather = path("M95 38C97 33 101 32 103 34C102 38 99 40 95 40Z")
}

internal fun DrawScope.drawChariot(x: Float, ground: Float, scale: Float, wheelAngle: Float, body: Color, hub: Color) {
    withTransform({
        translate(x, ground - Chariot.HEIGHT * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        drawPath(Chariot.silhouette, body)
        drawPath(Chariot.reins, body, style = Stroke(1.6f))
        drawPath(Chariot.bow, body, style = Stroke(2f))
        drawPath(Chariot.flag, Color(0xFFD1335B))
        drawPath(Chariot.feather, Color(0xFF26B5A3))
        drawCircle(body, 16f, Chariot.wheel, style = Stroke(4.5f))
        rotate(wheelAngle, Chariot.wheel) {
            repeat(8) { i ->
                val a = i * PI.toFloat() / 4
                drawLine(body, Chariot.wheel, Chariot.wheel + Offset(cos(a), sin(a)) * 14f, 2f)
            }
        }
        drawCircle(hub, 4f, Chariot.wheel)
    }
}

/** A rolling ridge that fills everything below it. [y] is its left height as a share of the canvas. */
internal fun DrawScope.ridge(y: Float, wave: Float): Path = Path().apply {
    val w = size.width; val h = size.height; val top = h * y; val d = w * wave
    moveTo(0f, top)
    cubicTo(w * 0.22f, top - d, w * 0.38f, top - d * 0.6f, w * 0.52f, top)
    cubicTo(w * 0.68f, top + d * 0.6f, w * 0.84f, top + d * 0.1f, w, top - d * 0.5f)
    lineTo(w, h); lineTo(0f, h); close()
}

/**
 * The battlefield of Kurukshetra: sky, sun or moon, war banners and hills, with the chariot rolling
 * in the first time it's shown.
 */
@Composable
fun SceneArt(modifier: Modifier = Modifier) {
    val scene = LocalScene.current
    var arrived by rememberSaveable { mutableStateOf(false) }
    val drive = remember { Animatable(if (arrived) 1f else 0f) }
    LaunchedEffect(Unit) {
        drive.animateTo(1f, tween(1_600, delayMillis = 150, easing = FastOutSlowInEasing))
        arrived = true
    }
    Canvas(modifier.clipToBounds()) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(scene.skyTop, scene.skyBottom)))
        drawSky(scene)
        drawBanners(scene)
        drawPath(ridge(0.66f, 0.13f), scene.far)
        drawPath(ridge(0.80f, 0.08f), scene.mid)
        val scale = w * 0.44f / Chariot.WIDTH
        val start = -Chariot.WIDTH * scale
        val x = start + (w * 0.10f - start) * drive.value
        val turn = (x - start) / (16f * scale) * (180f / PI.toFloat())
        drawChariot(x, h * 0.785f, scale, turn,
            body = if (scene.isNight) Color(0xFF05070F) else Color(0xFF0B2B30), hub = scene.vivid)
        drawPath(ridge(0.93f, -0.05f), scene.deep)
    }
}

/** Sun, or moon and stars. No star is drawn where [covered] says that something is written. */
internal fun DrawScope.drawSky(scene: Scene, covered: (Offset) -> Boolean = { false }) {
    val w = size.width; val h = size.height
    val center = Offset(w * 0.82f, h * 0.5f); val r = w * 0.105f
    if (scene.isNight) {
        listOf(0.08f to 0.10f, 0.2f to 0.3f, 0.36f to 0.12f, 0.47f to 0.36f, 0.6f to 0.09f, 0.7f to 0.24f,
            0.9f to 0.13f, 0.95f to 0.34f, 0.07f to 0.45f, 0.55f to 0.5f).forEachIndexed { i, (x, y) ->
            val at = Offset(w * x, h * y)
            if (!covered(at)) drawCircle(scene.orb.copy(alpha = 0.45f + 0.18f * (i % 3)), w * (0.0028f + 0.0016f * (i % 3)), at)
        }
        val moon = Path().apply { addOval(Rect(center, r)) }
        val bite = Path().apply { addOval(Rect(center + Offset(r * 0.5f, -r * 0.25f), r * 0.9f)) }
        drawPath(Path.combine(PathOperation.Difference, moon, bite), scene.orb)
    } else {
        drawCircle(scene.orb.copy(alpha = 0.35f), r * 1.6f, center)
        drawCircle(scene.orb, r, center)
    }
}

/** War banners standing along the far ridge. */
private fun DrawScope.drawBanners(scene: Scene) {
    val w = size.width; val h = size.height
    listOf(0.50f to 0.12f, 0.58f to 0.17f, 0.665f to 0.11f, 0.93f to 0.15f).forEachIndexed { i, (x, tall) ->
        val top = h * (0.68f - tall); val left = w * x
        drawLine(scene.mid, Offset(left, top), Offset(left, h * 0.74f), w * 0.006f)
        drawPath(Path().apply {
            moveTo(left, top); lineTo(left + w * 0.052f, top + h * 0.018f); lineTo(left, top + h * 0.05f); close()
        }, if (i % 2 == 0) scene.vivid else scene.mid)
    }
}

/** Hills leading from the page background into the chapter path. */
@Composable
fun HillsEdge(below: Color, modifier: Modifier = Modifier) {
    val scene = LocalScene.current
    Canvas(modifier.clipToBounds()) {
        drawPath(ridge(0.42f, 0.09f), scene.far)
        drawPath(ridge(0.80f, -0.07f), below)
    }
}

/**
 * Coloured top of the reading screens. It ends in the rounded upper edge of the page below, which
 * has to use the normal background colour.
 */
@Composable
fun SceneHeader(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scene = LocalScene.current
    Column(
        modifier.fillMaxWidth().clipToBounds().drawBehind {
            drawRect(scene.deep)
            drawCircle(scene.mid.copy(alpha = 0.45f), size.width * 0.095f, Offset(size.width * 0.88f, size.width * 0.105f))
            drawPath(ridge(0.72f, 0.12f), scene.mid.copy(alpha = 0.4f))
        }
    ) {
        CompositionLocalWhite { content() }
        Spacer(Modifier.fillMaxWidth().height(30.dp)
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)))
    }
}

/** A theme's landscape in miniature, for the theme picker. */
@Composable
fun SceneSwatch(scene: Scene, modifier: Modifier = Modifier) {
    Canvas(modifier.clipToBounds()) {
        drawRect(Brush.verticalGradient(listOf(scene.skyTop, scene.skyBottom)))
        drawCircle(scene.orb, size.width * 0.13f, Offset(size.width * 0.68f, size.height * 0.27f))
        drawPath(ridge(0.52f, 0.16f), scene.vivid)
        drawPath(ridge(0.68f, -0.1f), scene.mid)
        drawPath(ridge(0.86f, 0.1f), scene.deep)
    }
}
