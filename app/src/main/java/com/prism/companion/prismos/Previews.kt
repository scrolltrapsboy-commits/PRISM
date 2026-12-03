package com.prism.companion.prismos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prism.companion.designsystem.*
import com.prism.companion.storage.BootDesign
import com.prism.companion.storage.WatchFaceDesign
import java.util.Calendar
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val BootAnimationStyles = listOf(
    "Sequential Appearance", "Letters One by One", "Pop-Forming Text", "Blur-to-Clear Reveal",
    "Bouncing Letters", "Particle Formation", "Smooth Fade & Reveal", "Samsung-Inspired Seq",
)
val BootFonts = listOf("Wix Madefor Display", "Instrument Sans", "Spline Sans Mono")
val BootThemes = listOf("White Glass", "Silver", "Obsidian")

fun bootThemeColors(theme: String): Pair<Color, Color> = when (theme) {
    "Silver" -> Color(0xFFE5E5E7) to Color(0xFF171717)
    "Obsidian" -> Color(0xFF0C0C0E) to Color(0xFFF5F5F7)
    else -> Color(0xFFFFFFFF) to Color(0xFF171717)
}

private fun hash(i: Int, k: Int): Float = (((i * 37 + k * 17 + 11) % 7) - 3) / 3f

/** Local, on-phone animation preview. Nothing here is transferred to a watch. */
@Composable
fun BootAnimationPreview(d: BootDesign, playKey: Int, playing: Boolean, bezel: Dp, modifier: Modifier = Modifier) {
    val (bg, fg) = bootThemeColors(d.theme)
    val progress = remember { Animatable(0f) }
    var lastKey by remember { mutableIntStateOf(-1) }
    LaunchedEffect(playKey, playing, d.speed, d.animation) {
        if (lastKey != playKey) { progress.snapTo(0f); lastKey = playKey }
        if (playing && progress.value < 1f) {
            progress.animateTo(1f, tween(((1f - progress.value) * 2400f / d.speed).toInt().coerceAtLeast(1), easing = LinearEasing))
        }
    }
    val text = d.text.ifEmpty { " " }
    val n = text.length
    val avail = bezel.value * 0.72f
    var fs = d.sizePx.toFloat()
    val cw = fs * 0.62f + d.spacingPx
    if (n * cw > avail) fs = ((avail / n - d.spacingPx) / 0.62f).coerceAtLeast(8f)
    val p = progress.value
    val wholeBlur = if (d.animation == "Blur-to-Clear Reveal") ((1f - p) * 14f).dp else 0.dp
    val arrangement = when (d.align) { "L" -> Arrangement.Start; "R" -> Arrangement.End; else -> Arrangement.Center }
    Box(modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = bezel * 0.12f).blur(wholeBlur),
            horizontalArrangement = Arrangement.spacedBy(d.spacingPx.dp, when (d.align) { "L" -> Alignment.Start; "R" -> Alignment.End; else -> Alignment.CenterHorizontally }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            text.forEachIndexed { i, ch ->
                val l = (p * (n + 1) - i).coerceIn(0f, 1f)
                var a = 1f; var sc = 1f; var ty = 0f; var tx = 0f
                when (d.animation) {
                    "Sequential Appearance" -> { a = l; ty = (1 - l) * 6f }
                    "Letters One by One" -> a = if (l > 0f) 1f else 0f
                    "Pop-Forming Text" -> { a = l; sc = l + 0.3f * sin(PI * l).toFloat() }
                    "Blur-to-Clear Reveal" -> a = p
                    "Bouncing Letters" -> { a = minOf(1f, l * 3f); ty = -(1 - l) * 30f * abs(cos(l * PI * 3).toFloat()) }
                    "Particle Formation" -> { a = l; tx = (1 - l) * hash(i, 0) * 40f; ty = (1 - l) * hash(i, 1) * 40f }
                    "Smooth Fade & Reveal" -> { a = p; sc = 0.96f + 0.04f * p }
                    else -> { a = l; ty = (1 - l) * 14f; sc = 0.9f + 0.1f * l }
                }
                Text(
                    ch.toString(), color = fg,
                    style = TextStyle(fontFamily = Fonts.byName(d.font), fontSize = fs.sp, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.graphicsLayer { alpha = a; scaleX = sc; scaleY = sc; translationX = tx * density; translationY = ty * density },
                )
            }
        }
    }
}

@Composable
fun LiveWatchFacePreview(design: WatchFaceDesign, heartRateText: String, batteryText: String, bezel: Dp, backgroundBitmap: Bitmap? = null) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(design.showSeconds) {
        while (true) {
            now = Date()
            delay(if (design.showSeconds) 1_000L else 20_000L)
        }
    }
    WatchFacePreview(design, now, heartRateText, batteryText, bezel, backgroundBitmap = backgroundBitmap)
}

@Composable
fun WatchFacePreview(f: WatchFaceDesign, now: Date, hrText: String, batteryText: String, bezel: Dp, modifier: Modifier = Modifier, backgroundBitmap: Bitmap? = null) {
    val c = Prism.colors
    val backgrounds = listOf(
        Color(0xFF050914), Color(0xFF090A18), Color(0xFF061A18), Color(0xFF111318),
        Color(0xFF180C22), Color(0xFF07121F), Color(0xFF1B1010), Color(0xFF080E19),
        Color(0xFF061B20), Color(0xFF05070D), Color(0xFF1A1018), Color(0xFF071522),
        Color(0xFF190B18), Color(0xFF171710), Color(0xFF0C1017), Color(0xFF1A0C18)
    )
    val bg = backgrounds.getOrElse(f.background.coerceIn(0, 15)) { Color(0xFF050914) }
    val ink = Color(0xFFF5F5F7)
    val cal = remember(now) { Calendar.getInstance().apply { time = now } }
    val hour = if (f.use24Hour) cal.get(Calendar.HOUR_OF_DAY) else ((cal.get(Calendar.HOUR) + 11) % 12) + 1
    val time = if (f.showSeconds) String.format("%02d:%02d:%02d", hour, cal.get(Calendar.MINUTE), cal.get(Calendar.SECOND))
        else String.format("%02d:%02d", hour, cal.get(Calendar.MINUTE))
    val accents = listOf(Color(0xFF171717), Color(0xFF4B72C2), Color(0xFF2E8067), Color(0xFF9A6AAB), Color(0xFFB06A43), Color(0xFF18A8B8), Color(0xFFE05D8C), Color(0xFF8A6CE0), Color(0xFF91A94C), Color(0xFFE0A12D))
    val accent = accents.getOrElse(f.accent) { accents.first() }
    Box(modifier.fillMaxSize().then(if (backgroundBitmap == null) Modifier.background(bg) else Modifier), contentAlignment = Alignment.Center) {
        if (backgroundBitmap != null) {
            Image(
                backgroundBitmap.asImageBitmap(),
                contentDescription = "Selected watch-face photo",
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = f.imageZoom.coerceIn(1f, 2.5f)
                    scaleY = f.imageZoom.coerceIn(1f, 2.5f)
                    translationX = size.width * f.imageOffsetX.coerceIn(-1f, 1f) * 0.25f
                    translationY = size.height * f.imageOffsetY.coerceIn(-1f, 1f) * 0.25f
                },
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix(floatArrayOf(
                        f.imageContrast * (0.213f + 0.787f * f.imageSaturation), f.imageContrast * (0.715f - 0.715f * f.imageSaturation), f.imageContrast * (0.072f - 0.072f * f.imageSaturation), 0f, (f.imageBrightness - 1f) * 255f + 128f * (1f - f.imageContrast),
                        f.imageContrast * (0.213f - 0.213f * f.imageSaturation), f.imageContrast * (0.715f + 0.285f * f.imageSaturation), f.imageContrast * (0.072f - 0.072f * f.imageSaturation), 0f, (f.imageBrightness - 1f) * 255f + 128f * (1f - f.imageContrast),
                        f.imageContrast * (0.213f - 0.213f * f.imageSaturation), f.imageContrast * (0.715f - 0.715f * f.imageSaturation), f.imageContrast * (0.072f + 0.928f * f.imageSaturation), 0f, (f.imageBrightness - 1f) * 255f + 128f * (1f - f.imageContrast),
                        0f, 0f, 0f, 1f, 0f
                    ))
                )
            )
        }
        when (f.style) {
            "Analog" -> {
                val tick = if (f.background >= 6) Color(0xFF777D88) else Color(0xFF888888)
                Canvas(Modifier.fillMaxSize().padding(bezel * 0.06f)) {
                    val r = size.minDimension / 2f; val ctr = center
                    for (k in 0 until 12) {
                        val a = k * 30 * PI / 180
                        drawLine(tick, Offset(ctr.x + (r * 0.86f) * sin(a).toFloat(), ctr.y - (r * 0.86f) * cos(a).toFloat()), Offset(ctr.x + r * 0.95f * sin(a).toFloat(), ctr.y - r * 0.95f * cos(a).toFloat()), strokeWidth = if (k % 3 == 0) 5f else 2f, cap = StrokeCap.Round)
                    }
                    val h = ((cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) * 30) * PI / 180
                    val m = cal.get(Calendar.MINUTE) * 6 * PI / 180
                    drawLine(accent, ctr, Offset(ctr.x + r * 0.5f * sin(h).toFloat(), ctr.y - r * 0.5f * cos(h).toFloat()), strokeWidth = 9f, cap = StrokeCap.Round)
                    drawLine(ink, ctr, Offset(ctr.x + r * 0.78f * sin(m).toFloat(), ctr.y - r * 0.78f * cos(m).toFloat()), strokeWidth = 6f, cap = StrokeCap.Round)
                    drawCircle(ink, 8f, ctr)
                }
                if (f.showTelemetry) Box(Modifier.fillMaxSize().padding(bottom = bezel * 0.2f), contentAlignment = Alignment.BottomCenter) { PText(cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0'), PrismType.MonoMd, c.onSurfaceVariant) }
            }
            "Minimal" -> PText(time, PrismType.HeadlineLg, accent)
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (f.showTelemetry) PText(String.format("%1\$ta · %1\$tb %1\$td", now).uppercase(), PrismType.MonoSm, c.onSurfaceVariant)
                PText(time, PrismType.DisplayLgMobile, accent)
                if (f.showTelemetry) PText("$hrText · $batteryText", PrismType.MonoSm, ink.copy(alpha = 0.72f))
            }
        }
    }
}
