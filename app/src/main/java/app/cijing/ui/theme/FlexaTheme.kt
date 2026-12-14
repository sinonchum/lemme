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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Single source of visual tokens. Surfaces stay true white and true black.
 * Language and tone colors are flat identity colors, not gradients.
 * Launcher ink is res/values/colors.xml and should match [FlexaPalette.ink].
 *
 * Type is the platform sans. Chinese uses the device CJK face.
 */
object FlexaPalette {
    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)
    val ink = Color(0xFF141414)
    val inkSecondary = Color(0xFF5C5C60)
    val inkTertiary = Color(0xFF8A8A8E)
    val hairline = Color(0xFFE4E4E7)
    val sunken = Color(0xFFF4F4F5)
    val accent = Color(0xFF0B57D0)
    val onAccent = Color(0xFFFFFFFF)
    val danger = Color(0xFFB42318)

    val langZh = Color(0xFFB42318)
    val langEn = Color(0xFF0B57D0)
    val langFr = Color(0xFF0F6E56)
    val tone1 = Color(0xFFC2410C)
    val tone2 = Color(0xFF0F766E)
    val tone3 = Color(0xFF1D4ED8)
    val tone4 = Color(0xFF9F1239)

    val darkInk = Color(0xFFF4F4F5)
    val darkSecondary = Color(0xFFA1A1AA)
    val darkTertiary = Color(0xFF71717A)
    val darkHairline = Color(0xFF2A2A2E)
    val darkSunken = Color(0xFF161618)
    val darkAccent = Color(0xFF8AB4FF)
    val darkOnAccent = Color(0xFF04122E)
    val darkLangZh = Color(0xFFFFB4AB)
    val darkLangEn = Color(0xFF8AB4FF)
    val darkLangFr = Color(0xFF5EEAD4)
    val darkTone1 = Color(0xFFFDBA74)
    val darkTone2 = Color(0xFF5EEAD4)
    val darkTone3 = Color(0xFF93C5FD)
    val darkTone4 = Color(0xFFFDA4AF)
}

@Immutable
data class FlexaColors(
    val bg: Color,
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
    fun tone(number: Int): Color = when (number) {
        1 -> tone1
        2 -> tone2
        3 -> tone3
        4 -> tone4
        else -> secondary
    }

    fun language(code: String): Color = when (code) {
        "zh" -> langZh
        "fr" -> langFr
        else -> langEn
    }
}

val LightColors = FlexaColors(
    bg = FlexaPalette.white,
    ink = FlexaPalette.ink,
    secondary = FlexaPalette.inkSecondary,
    tertiary = FlexaPalette.inkTertiary,
    hairline = FlexaPalette.hairline,
    sunken = FlexaPalette.sunken,
    accent = FlexaPalette.accent,
    onAccent = FlexaPalette.onAccent,
    danger = FlexaPalette.danger,
    langZh = FlexaPalette.langZh,
    langEn = FlexaPalette.langEn,
    langFr = FlexaPalette.langFr,
    tone1 = FlexaPalette.tone1,
    tone2 = FlexaPalette.tone2,
    tone3 = FlexaPalette.tone3,
    tone4 = FlexaPalette.tone4,
    dark = false,
)

val DarkColors = FlexaColors(
    bg = FlexaPalette.black,
    ink = FlexaPalette.darkInk,
    secondary = FlexaPalette.darkSecondary,
    tertiary = FlexaPalette.darkTertiary,
    hairline = FlexaPalette.darkHairline,
    sunken = FlexaPalette.darkSunken,
    accent = FlexaPalette.darkAccent,
    onAccent = FlexaPalette.darkOnAccent,
    danger = Color(0xFFFFB4AB),
    langZh = FlexaPalette.darkLangZh,
    langEn = FlexaPalette.darkLangEn,
    langFr = FlexaPalette.darkLangFr,
    tone1 = FlexaPalette.darkTone1,
    tone2 = FlexaPalette.darkTone2,
    tone3 = FlexaPalette.darkTone3,
    tone4 = FlexaPalette.darkTone4,
    dark = true,
)

object FlexaSpace {
    val s4: Dp = 4.dp
    val s8: Dp = 8.dp
    val s12: Dp = 12.dp
    val s16: Dp = 16.dp
    val s24: Dp = 24.dp
    val s32: Dp = 32.dp
    val s48: Dp = 48.dp
    val maxWidth: Dp = 720.dp
}

object FlexaMotion {
    const val fast = 120
    const val content = 180
    val easing = FastOutSlowInEasing
}

private val Sans = FontFamily.SansSerif

val FlexaTypography = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.6).sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
)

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
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.accent,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.bg,
            onSurface = colors.ink,
            onSurfaceVariant = colors.secondary,
            outline = colors.hairline,
            error = colors.danger,
            surfaceContainer = colors.sunken,
            surfaceContainerLow = colors.bg,
            surfaceContainerHigh = colors.sunken,
            surfaceContainerLowest = colors.bg,
            surfaceContainerHighest = colors.sunken,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.accent,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.bg,
            onSurface = colors.ink,
            onSurfaceVariant = colors.secondary,
            outline = colors.hairline,
            error = colors.danger,
            surfaceContainer = colors.sunken,
            surfaceContainerLow = colors.bg,
            surfaceContainerHigh = colors.sunken,
            surfaceContainerLowest = colors.bg,
            surfaceContainerHighest = colors.sunken,
        )
    }
    CompositionLocalProvider(LocalFlexaColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = FlexaTypography, content = content)
    }
}
