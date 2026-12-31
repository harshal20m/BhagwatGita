package com.gitaapp.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.RelativeSizeSpan
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.gitaapp.R
import com.gitaapp.data.model.LifeSpan
import com.gitaapp.data.model.LifeWidgetLook
import com.gitaapp.data.model.VerseWidgetLook
import com.gitaapp.data.model.WidgetSettings
import com.gitaapp.ui.components.Chariot
import com.gitaapp.ui.components.drawChariot
import com.gitaapp.ui.components.drawSky
import com.gitaapp.ui.components.ridge
import com.gitaapp.ui.theme.Ink
import com.gitaapp.ui.theme.Scene
import com.gitaapp.ui.theme.sceneFor
import com.gitaapp.ui.theme.tileColor
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** The verse shown on a widget, already cleaned and in the reader's language. */
data class VerseFace(val ref: String?, val sanskrit: String, val translation: String)

/** Where the two buttons of the verse widget sit; the picture leaves this place free. */
internal val ButtonSize = 40.dp
private val PillWidth = 112.dp
internal val FeatherButtonsStart = 16.dp + PillWidth + 4.dp

internal fun Context.inLanguage(code: String): Context =
    createConfigurationContext(Configuration(resources.configuration).apply { setLocale(Locale(code)) })

/**
 * Paints the widgets. Widgets can't use the app's fonts or drawings themselves, so each one is a picture with
 * the buttons on top. The picker in the profile shows the same pictures. [context] decides the language.
 */
class WidgetArt(private val context: Context) {
    private val baloo = font(R.font.baloo2)
    private val sans = font(R.font.noto_sans_regular)

    private fun font(id: Int) = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT
    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    fun verse(size: DpSize, settings: WidgetSettings, face: VerseFace, now: LocalDateTime = LocalDateTime.now()) = paint(size) {
        val scene = sceneFor(settings.theme, dark = now.hour !in 5..19, hour = now.hour)
        when (settings.verseLook) {
            VerseWidgetLook.SUNRISE -> sunrise(scene, face)
            VerseWidgetLook.BOOK    -> bookPage(scene, face)
            VerseWidgetLook.FEATHER -> featherTile(scene, face)
        }
    }

    fun life(size: DpSize, settings: WidgetSettings, span: LifeSpan?, now: LocalDateTime = LocalDateTime.now()) = paint(size) {
        val day = sceneFor(settings.theme, dark = false, hour = 7)
        val name = settings.profile.name.trim().ifEmpty { string(R.string.life_widget_title) }
        when (settings.lifeLook) {
            LifeWidgetLook.SUN_PATH     -> sunPath(day, name, span, settings.maxYears)
            LifeWidgetLook.CHARIOT_ROAD -> chariotRoad(day, name, span, settings.maxYears)
            LifeWidgetLook.TIME_WHEEL   -> timeWheel(name, span, settings.maxYears, now)
        }
    }

    // ── Verse ─────────────────────────────────────────────────────────────────

    private fun title(face: VerseFace) = string(R.string.widget_header) + face.ref?.let { " · $it" }.orEmpty()

    private fun DrawScope.verseTitle(face: VerseFace, color: Color, width: Float) =
        text(title(face), 16.dp.toPx(), 8.dp.toPx(), width, ButtonSize.toPx(), 13f, 11f, color, baloo, middle = true, lines = 1)

    /** The painted battlefield; the hills make room for the length of the verse. */
    private fun DrawScope.sunrise(scene: Scene, face: VerseFace) {
        val side = 16.dp.toPx(); val top = 44.dp.toPx(); val inner = size.width - 2 * side
        val verse = fitVerse(face.sanskrit, inner, (size.height - top) * if (isShort) 0.72f else 0.5f, 19f, scene.onSky)
        val written = side + (0 until verse.lineCount).maxOf { verse.getLineRight(it) } + 8.dp.toPx()
        // The chariot drives below the last line, or beside it when that one is short.
        val scale = min(size.width * 0.17f, 72.dp.toPx()) / Chariot.WIDTH; val chariot = size.width * 0.79f
        val beside = side + verse.getLineRight(verse.lineCount - 1) + 4.dp.toPx() < chariot
        val room = if (beside) 17.dp.toPx() else Chariot.HEIGHT * scale + 1.dp.toPx()
        val ground = (top + verse.height + room).coerceIn(size.height * 0.58f, size.height * if (isShort) 0.92f else 0.84f)
        drawRect(Brush.verticalGradient(listOf(scene.skyTop, scene.skyBottom)))
        // Behind white letters the moon is only a shimmer, and a star must never look like a dot of the script.
        drawSky(if (scene.isNight) scene.copy(orb = scene.orb.copy(alpha = 0.3f)) else scene) {
            it.y < top || it.x < written && it.y < top + verse.height
        }
        drawPath(ridge((ground - 14.dp.toPx()) / size.height, 0.045f), scene.far)
        if (!isShort || beside) drawChariot(chariot, ground + 2.dp.toPx(), scale, 0f,
            body = if (scene.isNight) Color(0xFF05070F) else Color(0xFF0B2B30), hub = scene.vivid)
        drawPath(ridge(ground / size.height, 0.02f), scene.deep)
        verseTitle(face, scene.onSky, size.width - side - 2 * ButtonSize.toPx() - 12.dp.toPx())
        draw(verse, side, top)
        val below = ground + 8.dp.toPx()
        if (!isShort) text(face.translation, side, below, inner, size.height - below - 7.dp.toPx(), 14f, 12f, Color.White, sans)
    }

    /** A page of the recite mode. */
    private fun DrawScope.bookPage(scene: Scene, face: VerseFace) {
        drawRect(scene.deep)
        fun frame(inset: Dp, radius: Dp, color: Color, line: Dp? = null) = drawRoundRect(
            color, Offset(inset.toPx(), inset.toPx()), Size(size.width - 2 * inset.toPx(), size.height - 2 * inset.toPx()),
            CornerRadius(radius.toPx()), style = line?.let { Stroke(it.toPx()) } ?: androidx.compose.ui.graphics.drawscope.Fill)
        frame(7.dp, 18.dp, scene.paper)
        frame(11.dp, 14.dp, scene.vivid, 1.6.dp)
        frame(14.dp, 11.dp, scene.vivid, 0.7.dp)
        val quiet = if (scene.isNight) scene.vivid else scene.deep
        face.ref?.let { text("॥ $it ॥", 24.dp.toPx(), 12.dp.toPx(), 90.dp.toPx(), ButtonSize.toPx(), 13f, 11f, quiet, baloo, middle = true, lines = 1) }
        text("ॐ", 0f, 12.dp.toPx(), size.width, ButtonSize.toPx(), 22f, 18f, quiet, baloo, Layout.Alignment.ALIGN_CENTER, middle = true, lines = 1)

        val side = 24.dp.toPx(); val inner = size.width - 2 * side; val top = 48.dp.toPx()
        val room = size.height - top - 18.dp.toPx(); val gap = 5.dp.toPx()
        val verse = fitVerse(face.sanskrit, inner, if (isShort) room else room * 0.62f, 18f, scene.onPaper, Layout.Alignment.ALIGN_CENTER)
        if (isShort) return draw(verse, side, top + (room - verse.height) / 2)
        val meaning = fit(face.translation, inner, room - verse.height - gap, 14f, 12f, scene.onPaper.copy(alpha = 0.78f), sans, Layout.Alignment.ALIGN_CENTER)
        val start = top + ((room - verse.height - gap - meaning.height) / 2).coerceAtLeast(0f)
        draw(verse, side, start)
        draw(meaning, side, start + verse.height + gap)
    }

    /** A raised saffron tile with Krishna's feather and a button that opens the verse. */
    private fun DrawScope.featherTile(scene: Scene, face: VerseFace) {
        val edge = 6.dp.toPx(); val low = size.height - edge
        val side = 16.dp.toPx(); val top = (if (isShort) 12.dp else 42.dp).toPx(); val pill = 34.dp.toPx(); val pillTop = low - 8.dp.toPx() - pill
        raised(scene.vivid, edge) {
            var r = min(size.width * 0.25f, low * 0.44f); var center = Offset(size.width - r * 0.8f, low * 0.62f)
            // On a narrow widget the stem would grow into the buttons, so the whole feather stays above them.
            if (center.x - r * 0.5f < (FeatherButtonsStart + ButtonSize * 2).toPx()) {
                r = min(r, pillTop / 2.3f); center = Offset(size.width - r * 0.8f, pillTop - r * 1.2f)
            }
            drawCircle(lerp(scene.vivid, Color.White, 0.28f), r, center)
            val feather = ResourcesCompat.getDrawable(context.resources, R.drawable.ic_feather, null)!!
            val k = r * 2.05f / 60f
            rotate(20f, center) {
                drawIntoCanvas {
                    feather.setBounds((center.x - 30 * k).roundToInt(), (center.y - 34 * k).roundToInt(),
                        (center.x + 30 * k).roundToInt(), (center.y + 38 * k).roundToInt())
                    feather.draw(it.nativeCanvas)
                }
            }
        }
        if (!isShort) text(title(face), side, 6.dp.toPx(), size.width * 0.8f, 36.dp.toPx(), 13f, 11f, Ink, baloo, middle = true, lines = 1)
        draw(fitVerse(face.sanskrit, size.width * 0.63f - side, pillTop - top - 4.dp.toPx(), 18f, Ink), side, top)
        drawRoundRect(Ink, Offset(side, pillTop), Size(PillWidth.toPx(), pill), CornerRadius(pill / 2))
        text(string(R.string.widget_read), side + 10.dp.toPx(), pillTop, (PillWidth - 20.dp).toPx(), pill, 14f, 8f, Color.White, baloo,
            Layout.Alignment.ALIGN_CENTER, middle = true, lines = 1)
    }

    /** Two rows of the home screen on a small phone: no room for verse and translation. */
    private val DrawScope.isShort get() = size.height < 145.dp.toPx()

    /**
     * The verse as large as it fits, either in its own lines or, as in most books, with the quarters of a long
     * verse in pairs on one line. Quarters that aren't the end of a half don't end in a danda.
     */
    private fun DrawScope.fitVerse(verse: String, width: Float, height: Float, max: Float, color: Color,
                                   align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout {
        val paired = verse.replace("-\n", "").replace(Regex("(?<![।॥])\n"), " ")
        // A whole verse is worth more than large letters, also for people who set large text.
        val min = (if (isShort) 9.5f else 11f) / fontScale.coerceAtLeast(1f)
        return listOf(verse, paired).map { fit(it, width, height, max, min, color, baloo, align, keepLines = true) }
            .maxBy { if (it.text.toString().let { shown -> shown == verse || shown == paired }) it.paint.textSize else 0f }
    }

    // ── Life ──────────────────────────────────────────────────────────────────

    /** Sizes of the life widgets follow the smaller side, in parts of a 320 x 178 widget. */
    private val DrawScope.unit get() = min(size.width / 320f, size.height / 178f)

    private fun share(span: LifeSpan) = string(R.string.life_widget_share, span.maxYears, span.percent)

    /** Numbers large, the words between them small. */
    private fun age(span: LifeSpan): CharSequence {
        val text = string(R.string.life_widget_age, span.years, span.months)
        return SpannableString(text).apply {
            // Whole words at a time: Hindi letters that belong together fall apart when each has its own size.
            Regex("\\D+").findAll(text).forEach {
                setSpan(RelativeSizeSpan(0.56f), it.range.first, it.range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    /** One life as one day: the sun stands where you are now. */
    private fun DrawScope.sunPath(scene: Scene, name: String, span: LifeSpan?, maxYears: Int) {
        val u = unit; val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(scene.skyTop, scene.skyBottom)))
        val rx = min(w / 2 - 34 * u, 150 * u); val base = h * 0.72f; val ry = base - 26 * u
        fun point(t: Float) = (PI * (1 - t)).let { Offset(w / 2 + rx * cos(it).toFloat(), base - ry * sin(it).toFloat()) }
        fun arc(to: Float) = Path().apply { for (i in 0..48) point(to * i / 48).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        drawPath(arc(1f), Color.White.copy(alpha = 0.8f), style = Stroke(4 * u, cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 10 * u))))
        if (span != null) {
            drawPath(arc(span.fraction), Color(0xFFE0305E), style = Stroke(5 * u, cap = StrokeCap.Round))
            val sun = point(span.fraction)
            drawCircle(scene.orb.copy(alpha = 0.55f), 23 * u, sun)
            drawCircle(Color(0xFFFFF9E6), 15 * u, sun)
        }
        drawPath(ridge(0.75f, 0.045f), scene.mid)
        drawPath(ridge(0.84f, 0.03f), scene.deep)
        val room = 2 * rx - 74 * u; val left = w / 2 - room / 2
        label(name, left, h * 0.30f, room, 14 * u, scene.onSky, Layout.Alignment.ALIGN_CENTER)
        if (span != null) label(age(span), left, h * 0.41f, room, 34 * u, scene.onSky, Layout.Alignment.ALIGN_CENTER)
        else label(string(R.string.life_widget_no_date), left, h * 0.44f, room, 15 * u, scene.onSky, Layout.Alignment.ALIGN_CENTER, lines = 2)
        val y = h - max(24 * u, 23.dp.toPx()); val pad = 16.dp.toPx()
        label(string(R.string.life_widget_birth), pad, y, w / 3, 12.5f * u, Color.White)
        label("$maxYears", w * 2 / 3 - pad, y, w / 3, 12.5f * u, Color.White, Layout.Alignment.ALIGN_OPPOSITE)
        if (span != null && w > 220.dp.toPx()) label(share(span), w * 0.2f, y, w * 0.6f, 12.5f * u, Color.White, Layout.Alignment.ALIGN_CENTER)
    }

    /** A milestone for every ten years, and the chariot between two of them. */
    private fun DrawScope.chariotRoad(scene: Scene, name: String, span: LifeSpan?, maxYears: Int) {
        val u = unit; val w = size.width; val h = size.height
        val light = lerp(scene.mid, Color.White, 0.72f)
        drawRect(scene.deep)
        drawPath(ridge(0.82f, 0.05f), lerp(scene.deep, Color.Black, 0.2f))
        val stones = maxYears / 10; val step = (w - 26 * u) / (stones + 0.45f); val r = min(step * 0.4f, 14 * u)
        fun point(tens: Float) = Offset(8 * u + step * (tens + 0.1f), h * 0.74f + 8 * u * sin(tens * 1.3f))
        drawPath(Path().apply { for (i in 0..stones * 10) point(i / 10f).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } },
            light.copy(alpha = 0.7f), style = Stroke(3 * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 9 * u))))
        val here = span?.let { it.fraction * stones }
        for (i in 1..stones) {
            val at = point(i.toFloat()); val passed = here != null && i <= here
            val face = if (passed) scene.vivid else scene.mid
            drawCircle(lerp(face, Color.Black, 0.36f), r, at + Offset(0f, 3 * u))
            drawCircle(face, r, at)
            if (r > 7.dp.toPx()) label("${i * 10}", at.x - r, at.y - r * 0.82f, 2 * r, r * 0.95f, if (passed) Ink else Color.White, Layout.Alignment.ALIGN_CENTER, tiny = true)
        }
        if (here != null) {
            val at = point(here); val scale = min(w * 0.25f, 84 * u) / Chariot.WIDTH
            drawChariot((at.x - 0.4f * Chariot.WIDTH * scale).coerceIn(4 * u, w - Chariot.WIDTH * scale - 4 * u),
                at.y - r - 1 * u, scale, 0f, Color(0xFFFFF3DC), scene.vivid)
        }
        // The age stands on the side the chariot isn't on.
        val pad = 16.dp.toPx(); val right = if (here != null && here > stones * 0.45f) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE
        val below = 11 * u + label(name, pad, 11 * u, w * 0.5f, 14 * u, light) * 0.94f
        if (span != null) {
            val top = if (right == Layout.Alignment.ALIGN_NORMAL || w < 220.dp.toPx()) below else 25 * u
            val height = label(age(span), pad, top, w - 2 * pad, 30 * u, Color.White, right)
            label(share(span), pad, top + height * 0.84f, w - 2 * pad, 13 * u, light, right)
        } else label(string(R.string.life_widget_no_date), pad, below, w - 2 * pad, 15 * u, Color.White, lines = 2)
    }

    /** A spoke for every year. A narrow widget shows only the wheel. */
    private fun DrawScope.timeWheel(name: String, span: LifeSpan?, maxYears: Int, now: LocalDateTime) {
        val tile = tileColor(5); val u = unit; val w = size.width; val h = size.height
        drawRect(tile)
        val wide = w > h * 1.45f
        val r = min(h, if (wide) w * 0.5f else w) * 0.43f; val center = Offset(if (wide) r * 1.16f + 8 * u else w / 2, h / 2)
        repeat(maxYears) { i ->
            val passed = span != null && i < span.years
            rotate(i * 360f / maxYears, center) {
                drawLine(if (passed) Color(0xFF5A35B8) else Ink.copy(alpha = 0.2f), center - Offset(0f, r * if (i % 10 == 0) 1f else 0.92f),
                    center - Offset(0f, r * 0.72f), r * PI.toFloat() * 0.95f / maxYears, StrokeCap.Round)
            }
        }
        drawCircle(Color.White.copy(alpha = 0.55f), r * 0.62f, center)
        val middle = Layout.Alignment.ALIGN_CENTER
        label(span?.years?.toString() ?: "ॐ", center.x - r * 0.6f, center.y - r * if (span == null) 0.46f else 0.56f, r * 1.2f, r * 0.56f, Ink, middle)
        if (span != null) label(string(R.string.life_years), center.x - r * 0.6f, center.y + r * 0.17f, r * 1.2f, r * 0.2f, Ink, middle)
        if (!wide) return
        val left = center.x + r * 1.18f; val room = w - left - 16 * u
        label(name, left, h * 0.10f, room, 14 * u, Ink)
        if (span == null) {
            label(string(R.string.life_widget_no_date), left, h * 0.30f, room, 15 * u, Ink, lines = 3)
            return
        }
        label(share(span), left, h * 0.21f, room, 17 * u, Ink)
        val date = now.toLocalDate()
        listOf(Triple(R.string.life_widget_year, date.dayOfYear.toFloat() / date.lengthOfYear(), Color(0xFFE0305E)),
            Triple(R.string.life_widget_month, date.dayOfMonth.toFloat() / date.lengthOfMonth(), Color(0xFFFF9D1E))).forEachIndexed { i, (name, part, color) ->
            val y = h * (0.45f + 0.25f * i); val thick = 9 * u
            val bar = y + label(string(name), left, y, room, 12.5f * u, Ink) * 0.98f
            drawRoundRect(Ink.copy(alpha = 0.14f), Offset(left, bar), Size(room, thick), CornerRadius(thick / 2))
            drawRoundRect(color, Offset(left, bar), Size((room * part).coerceAtLeast(thick), thick), CornerRadius(thick / 2))
        }
    }

    // ── Tools ─────────────────────────────────────────────────────────────────

    private fun paint(size: DpSize, content: DrawScope.() -> Unit): Bitmap {
        val metrics = context.resources.displayMetrics
        val width = (size.width.value * metrics.density).roundToInt().coerceAtLeast(1)
        val height = (size.height.value * metrics.density).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val density = Density(metrics.density, context.resources.configuration.fontScale.coerceIn(0.9f, 1.4f))
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), Size(width.toFloat(), height.toFloat())) {
            content()
            // Android before 12 doesn't round widgets itself. Erasing the corners is smoother than clipping.
            drawPath(Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(this@draw.size.toRect())
                addRoundRect(RoundRect(this@draw.size.toRect(), CornerRadius(24.dp.toPx())))
            }, Color.Black, blendMode = BlendMode.Clear)
        }
        return bitmap
    }

    /** A tile standing on its darker edge. */
    private fun DrawScope.raised(color: Color, edge: Float, content: DrawScope.() -> Unit) {
        content.let { drawRect(color); it() }
        drawPath(Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(size.toRect())
            addRoundRect(RoundRect(size.toRect().copy(bottom = size.height - edge), CornerRadius(24.dp.toPx())))
        }, lerp(color, Color.Black, 0.4f))
    }

    private fun paintFor(sizePx: Float, color: Color, face: Typeface) = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        if (face === baloo) fontVariationSettings = "'wght' 700"
        textSize = sizePx
        this.color = color.toArgb()
    }

    private fun lay(text: CharSequence, paint: TextPaint, width: Float, align: Layout.Alignment, lines: Int = Int.MAX_VALUE) =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.roundToInt().coerceAtLeast(1))
            .setAlignment(align).setIncludePad(false).setLineSpacing(0f, if (paint.typeface === baloo) 0.9f else 1f).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()

    /**
     * The largest text between [min] and [max] sp that fits. With [keepLines] a smaller size is better than
     * a verse line that breaks. What doesn't fit even at [min] ends in dots.
     */
    private fun DrawScope.fit(
        text: CharSequence, width: Float, height: Float, max: Float, min: Float, color: Color, face: Typeface,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, keepLines: Boolean = false, lines: Int = Int.MAX_VALUE
    ): StaticLayout {
        val hardLines = text.count { it == '\n' } + 1
        fun at(sp: Float) = lay(text, paintFor(sp * density * fontScale, color, face), width, align)
        val sizes = generateSequence(max) { it - 0.5f }.takeWhile { it >= min }.toList()
        fun StaticLayout.fits() = this.height <= height && lineCount <= lines
        if (keepLines) sizes.forEach { sp -> at(sp).let { if (it.fits() && it.lineCount == hardLines) return it } }
        sizes.forEach { sp -> at(sp).let { if (it.fits()) return it } }
        val smallest = at(min)
        val visible = (0 until smallest.lineCount).count { smallest.getLineBottom(it) <= height }.coerceIn(1, lines)
        return lay(text, paintFor(min * density * fontScale, color, face), width, align, visible)
    }

    private fun DrawScope.draw(layout: StaticLayout, x: Float, y: Float) = drawIntoCanvas {
        it.nativeCanvas.save()
        it.nativeCanvas.translate(x, y)
        layout.draw(it.nativeCanvas)
        it.nativeCanvas.restore()
    }

    private fun DrawScope.text(
        text: CharSequence, x: Float, y: Float, width: Float, height: Float, max: Float, min: Float, color: Color, face: Typeface,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, middle: Boolean = false, keepLines: Boolean = false, lines: Int = Int.MAX_VALUE
    ) {
        val layout = fit(text, width, height, max, min, color, face, align, keepLines, lines)
        if (layout.height <= height * 1.15f) draw(layout, x, if (middle) y + (height - layout.height) / 2 else y)
    }

    /** Text of a size in pixels that shrinks when the line is too long for [width], but stays readable unless [tiny]. Returns its height. */
    private fun DrawScope.label(
        text: CharSequence, x: Float, y: Float, width: Float, sizePx: Float, color: Color,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, lines: Int = 1, tiny: Boolean = false
    ): Int {
        var px = if (tiny) sizePx else max(sizePx, 10.dp.toPx())
        while (px > sizePx * 0.55f && lay(text, paintFor(px, color, baloo), width, align).lineCount > lines) px *= 0.94f
        return lay(text, paintFor(px, color, baloo), width, align, lines).also { draw(it, x, y) }.height
    }
}
