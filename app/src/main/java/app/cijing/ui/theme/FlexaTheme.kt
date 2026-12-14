package app.cijing.ui.theme

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cijing.R

/**
 * Tokens from the owner's Flexa dictionary UI spec.
 * Light and dark each have ink, paper, soft, muted, line, link, error.
 * Latin headwords and examples use Gelasio (Georgia metrics). CJK stays the system face.
 * Radius 12 for fields and buttons, 6 for small tags. Touch target 44. No shadows.
 */
object FlexaPalette {
    val ink = Color(0xFF102344)
    val paper = Color(0xFFFFFFFF)
    val soft = Color(0xFFF0F4FA)
    val muted = Color(0xFF596980)
    val line = Color(0xFFDCE3ED)
    val link = Color(0xFF2854B4)
    val error = Color(0xFFAA3040)

    val darkInk = Color(0xFFF3F6FF)
    val darkPaper = Color(0xFF102344)
    val darkSoft = Color(0xFF1B345A)
    val darkMuted = Color(0xFFB7C7E0)
    val darkLine = Color(0xFF344B6C)
    val darkLink = Color(0xFF99BCFF)
    val darkError = Color(0xFFFFB0B9)

    val mark = Color(0xFF99BCFF)
}

@Immutable
data class FlexaColors(
    val bg: Color,
    val card: Color,
    val hero: Color,
    val onHero: Color,
    val heroMuted: Color,
    val tint: Color,
    val ink: Color,
    val secondary: Color,
    val tertiary: Color,
    val hairline: Color,
    val sunken: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val langZh: Color,
    val langEn: Color,
    val langFr: Color,
    val tone1: Color,
    val tone2: Color,
    val tone3: Color,
    val tone4: Color,
    val dark: Boolean,
) {
    fun tone(number: Int): Color = secondary

    fun language(code: String): Color = accent
}

val LightColors = FlexaColors(
    bg = FlexaPalette.paper,
    card = FlexaPalette.paper,
    hero = FlexaPalette.ink,
    onHero = FlexaPalette.paper,
    heroMuted = FlexaPalette.muted,
    tint = FlexaPalette.soft,
    ink = FlexaPalette.ink,
    secondary = FlexaPalette.muted,
    tertiary = FlexaPalette.muted,
    hairline = FlexaPalette.line,
    sunken = FlexaPalette.soft,
    accent = FlexaPalette.link,
    onAccent = FlexaPalette.paper,
    danger = FlexaPalette.error,
    langZh = FlexaPalette.link,
    langEn = FlexaPalette.link,
    langFr = FlexaPalette.link,
    tone1 = FlexaPalette.link,
    tone2 = FlexaPalette.link,
    tone3 = FlexaPalette.link,
    tone4 = FlexaPalette.link,
    dark = false,
)

val DarkColors = FlexaColors(
    bg = FlexaPalette.darkPaper,
    card = FlexaPalette.darkPaper,
    hero = FlexaPalette.darkInk,
    onHero = FlexaPalette.darkPaper,
    heroMuted = FlexaPalette.darkMuted,
    tint = FlexaPalette.darkSoft,
    ink = FlexaPalette.darkInk,
    secondary = FlexaPalette.darkMuted,
    tertiary = FlexaPalette.darkMuted,
    hairline = FlexaPalette.darkLine,
    sunken = FlexaPalette.darkSoft,
    accent = FlexaPalette.darkLink,
    onAccent = FlexaPalette.darkPaper,
    danger = FlexaPalette.darkError,
    langZh = FlexaPalette.darkLink,
    langEn = FlexaPalette.darkLink,
    langFr = FlexaPalette.darkLink,
    tone1 = FlexaPalette.darkLink,
    tone2 = FlexaPalette.darkLink,
    tone3 = FlexaPalette.darkLink,
    tone4 = FlexaPalette.darkLink,
    dark = true,
)

object FlexaSpace {
    val s4: Dp = 4.dp
    val s8: Dp = 8.dp
    val s12: Dp = 12.dp
    val s16: Dp = 16.dp
    val s20: Dp = 20.dp
    val s24: Dp = 24.dp
    val s32: Dp = 32.dp
    val s48: Dp = 48.dp
    val maxWidth: Dp = 720.dp
    val touch: Dp = 44.dp
    val radius: Dp = 12.dp
    val radiusTag: Dp = 6.dp
}

object FlexaMotion {
    const val fast = 120
    const val content = 180
    const val flip = 420
    val easing = FastOutSlowInEasing
}

private fun gelasio(weight: Int, italic: Boolean = false) = Font(
    if (italic) R.font.gelasio_italic else R.font.gelasio,
    weight = FontWeight(weight),
    style = if (italic) FontStyle.Italic else FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val FlexaSerif = FontFamily(
    gelasio(400),
    gelasio(700),
    gelasio(400, italic = true),
    gelasio(700, italic = true),
)

private val Sans = FontFamily.SansSerif

val FlexaTypography = Typography(
    displaySmall = TextStyle(fontFamily = FlexaSerif, fontWeight = FontWeight.Normal, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-1.4).sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = FlexaSerif, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
)

val ExampleStyle = TextStyle(fontFamily = FlexaSerif, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 28.sp)
val TagStyle = TextStyle(fontFamily = FlexaSerif, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 26.sp)

val LocalFlexaColors = staticCompositionLocalOf { LightColors }

@Composable
fun FlexaTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamicAccent: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val base = if (dark) DarkColors else LightColors
    val accent = if (dynamicAccent && Build.VERSION.SDK_INT >= 31) {
        val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dynamic.primary
    } else {
        base.accent
    }
    val colors = base.copy(accent = accent)
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.hero,
            onPrimary = colors.onHero,
            secondary = colors.accent,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.bg,
            onSurface = colors.ink,
            onSurfaceVariant = colors.secondary,
            outline = colors.hairline,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.hero,
            onPrimary = colors.onHero,
            secondary = colors.accent,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.bg,
            onSurface = colors.ink,
            onSurfaceVariant = colors.secondary,
            outline = colors.hairline,
            error = colors.danger,
        )
    }
    CompositionLocalProvider(LocalFlexaColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = FlexaTypography, content = content)
    }
}
