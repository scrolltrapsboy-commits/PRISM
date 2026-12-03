package com.prism.companion.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Centralised White Liquid Glass tokens, transcribed from prism_os_white_liquid_glass_design_system.md.
 * Fonts: see Fonts below; the font files are not bundled (see README).
 */
@Immutable
data class PrismPalette(
    val dark: Boolean,
    val primary: Color, val onPrimary: Color, val primaryContainer: Color,
    val secondary: Color, val secondaryContainer: Color, val tertiary: Color,
    val error: Color, val errorContainer: Color, val onErrorContainer: Color,
    val background: Color, val surface: Color, val surfaceLowest: Color, val surfaceLow: Color,
    val surfaceContainer: Color, val surfaceHigh: Color, val surfaceHighest: Color,
    val onSurface: Color, val onSurfaceVariant: Color, val outline: Color, val outlineVariant: Color,
    val success: Color, val successContainer: Color, val onSuccessContainer: Color,
    val warning: Color, val warningContainer: Color, val onWarningContainer: Color,
    val glassBorder: Color, val silver: Color,
)

val LightPalette = PrismPalette(
    dark = false,
    primary = Color(0xFF171717), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFE5E5E7),
    secondary = Color(0xFF5F5E5E), secondaryContainer = Color(0xFFF3F3F4), tertiary = Color(0xFF474746),
    error = Color(0xFFBA1A1A), errorContainer = Color(0xFFFDECEC), onErrorContainer = Color(0xFF7A1111),
    background = Color(0xFFFFFFFF), surface = Color(0xFFFFFFFF), surfaceLowest = Color(0xFFFFFFFF),
    surfaceLow = Color(0xFFFAFAFA), surfaceContainer = Color(0xFFF5F5F7), surfaceHigh = Color(0xFFEFEFF1),
    surfaceHighest = Color(0xFFE5E5E7),
    onSurface = Color(0xFF171717), onSurfaceVariant = Color(0xFF666666),
    outline = Color(0xFF888888), outlineVariant = Color(0xFFE5E5E7),
    success = Color(0xFF2E6F4E), successContainer = Color(0xFFEBF5EF), onSuccessContainer = Color(0xFF1B4730),
    warning = Color(0xFF8C5E1A), warningContainer = Color(0xFFFAF2E6), onWarningContainer = Color(0xFF593A0D),
    glassBorder = Color(0xFFEAEAEB), silver = Color(0xFFE5E5E7),
)

val DarkPalette = PrismPalette(
    dark = true,
    primary = Color(0xFFF5F5F7), onPrimary = Color(0xFF171717), primaryContainer = Color(0xFF2C2C2E),
    secondary = Color(0xFFA1A1A6), secondaryContainer = Color(0xFF242426), tertiary = Color(0xFF8E8E93),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF5C1414), onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121214), surface = Color(0xFF121214), surfaceLowest = Color(0xFF0C0C0E),
    surfaceLow = Color(0xFF1A1A1C), surfaceContainer = Color(0xFF202023), surfaceHigh = Color(0xFF28282B),
    surfaceHighest = Color(0xFF323236),
    onSurface = Color(0xFFF5F5F7), onSurfaceVariant = Color(0xFFA1A1A6),
    outline = Color(0xFF78787D), outlineVariant = Color(0xFF2C2C2E),
    success = Color(0xFF7FC8A0), successContainer = Color(0xFF16301F), onSuccessContainer = Color(0xFFB7E4CB),
    warning = Color(0xFFE0B26A), warningContainer = Color(0xFF3A2A10), onWarningContainer = Color(0xFFF2D9A8),
    glassBorder = Color(0xFF2C2C2E), silver = Color(0xFF2C2C2E),
)

/** Font slots. Swap these three lines for FontFamily(Font(R.font.…)) once the OFL font files are added to res/font. */
object Fonts {
    val Display: FontFamily = FontFamily.SansSerif   // Wix Madefor Display
    val Body: FontFamily = FontFamily.SansSerif      // Instrument Sans
    val Mono: FontFamily = FontFamily.Monospace      // Spline Sans Mono

    fun byName(name: String): FontFamily = when (name) {
        "Spline Sans Mono" -> Mono
        "Instrument Sans" -> Body
        else -> Display
    }
}

object PrismType {
    private fun s(f: FontFamily, size: Int, w: Int, lh: Int, ls: Float) =
        TextStyle(fontFamily = f, fontSize = size.sp, fontWeight = FontWeight(w), lineHeight = lh.sp, letterSpacing = ls.sp)

    val DisplayLg = s(Fonts.Display, 40, 600, 44, -0.75f)
    val DisplayLgMobile = s(Fonts.Display, 32, 600, 36, -0.5f)
    val HeadlineLg = s(Fonts.Display, 28, 600, 34, -0.4f)
    val HeadlineMd = s(Fonts.Display, 22, 600, 28, -0.25f)
    val TitleLg = s(Fonts.Body, 18, 600, 24, -0.1f)
    val TitleMd = s(Fonts.Body, 16, 600, 22, 0f)
    val BodyLg = s(Fonts.Body, 16, 400, 24, 0f)
    val BodyMd = s(Fonts.Body, 14, 400, 20, 0f)
    val LabelLg = s(Fonts.Body, 14, 600, 18, 0.1f)
    val LabelMd = s(Fonts.Body, 12, 500, 16, 0.2f)
    val LabelSm = s(Fonts.Body, 11, 500, 14, 0.3f)
    val MonoMd = s(Fonts.Mono, 13, 500, 18, 0f).copy(fontFeatureSettings = "tnum")
    val MonoSm = s(Fonts.Mono, 11, 500, 14, 0.2f).copy(fontFeatureSettings = "tnum")
}

object Space {
    val Xs = 4.dp; val Sm = 8.dp; val Md = 12.dp; val Lg = 16.dp; val Xl = 24.dp; val Section = 32.dp
    val PageMargin = 20.dp
    val MaxContentWidth = 640.dp
}

object PrismShapes {
    val Sm = RoundedCornerShape(8.dp)
    val Default = RoundedCornerShape(12.dp)
    val Md = RoundedCornerShape(16.dp)
    val Lg = RoundedCornerShape(20.dp)
    val Xl = RoundedCornerShape(24.dp)
    val Full = RoundedCornerShape(percent = 50)
}

object Motion {
    const val StateMs = 120
    const val EnterMs = 280
    const val ExitMs = 180
    val StateEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EnterEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val ExitEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

/** User-tunable glass parameters (Appearance Studio). */
@Immutable
data class GlassTuning(val transparency: Float = 0.82f, val blurDp: Float = 24f, val brightness: Float = 0.9f)

val LocalPalette = staticCompositionLocalOf { LightPalette }
val LocalGlass = staticCompositionLocalOf { GlassTuning() }

object Prism {
    val colors: PrismPalette @Composable get() = LocalPalette.current
    val glass: GlassTuning @Composable get() = LocalGlass.current
}

@Composable
fun PrismTheme(dark: Boolean, glass: GlassTuning, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalPalette provides (if (dark) DarkPalette else LightPalette),
        LocalGlass provides glass,
        content = content,
    )
}
