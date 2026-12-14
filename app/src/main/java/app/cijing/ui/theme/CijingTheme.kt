package app.cijing.ui.theme

import android.os.Build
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
import androidx.compose.animation.core.FastOutSlowInEasing

/**
 * All visual tokens live here so the product can be restyled in one place.
 * Surfaces are true white and true black. The accent is one blue; the dark
 * value is the same hue lifted for text on black. Launcher blue is
 * res/values/colors.xml and should stay in step with [CijingPalette.accent].
 *
 * Type is the platform sans. On Android that is Roboto for Latin and the
 * system CJK face (Noto Sans SC / the OEM CJK font) for Chinese. The font is
 * not bundled.
 */
object CijingPalette {
    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)
    val ink = Color(0xFF1D1D1F)
    val inkSecondary = Color(0xFF6E6E73)
    val inkTertiary = Color(0xFF8E8E93)
    val hairline = Color(0xFFE6E6E8)
    val sunken = Color(0xFFF2F2F4)
    val accent = Color(0xFF0B57D0)
    val onAccent = Color(0xFFFFFFFF)
    val danger = Color(0xFFB42318)

    val darkInk = Color(0xFFF5F5F7)
    val darkSecondary = Color(0xFFA1A1A6)
    val darkTertiary = Color(0xFF8D8D93)
    val darkHairline = Color(0xFF2C2C2E)
    val darkSunken = Color(0xFF1C1C1E)
    val darkAccent = Color(0xFF8AB4FF)
    val darkOnAccent = Color(0xFF04122E)
}

@Immutable
data class CijingColors(
    val bg: Color,
    val ink: Color,
    val secondary: Color,
    val tertiary: Color,
    val hairline: Color,
    val sunken: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val dark: Boolean,
)

val LightColors = CijingColors(
    bg = CijingPalette.white,
    ink = CijingPalette.ink,
    secondary = CijingPalette.inkSecondary,
    tertiary = CijingPalette.inkTertiary,
    hairline = CijingPalette.hairline,
    sunken = CijingPalette.sunken,
    accent = CijingPalette.accent,
    onAccent = CijingPalette.onAccent,
    danger = CijingPalette.danger,
    dark = false,
)

val DarkColors = CijingColors(
    bg = CijingPalette.black,
    ink = CijingPalette.darkInk,
    secondary = CijingPalette.darkSecondary,
    tertiary = CijingPalette.darkTertiary,
    hairline = CijingPalette.darkHairline,
    sunken = CijingPalette.darkSunken,
    accent = CijingPalette.darkAccent,
    onAccent = CijingPalette.darkOnAccent,
    danger = Color(0xFFFFB4AB),
    dark = true,
)

object CijingSpace {
    val s4: Dp = 4.dp
    val s8: Dp = 8.dp
    val s12: Dp = 12.dp
    val s16: Dp = 16.dp
    val s24: Dp = 24.dp
    val s32: Dp = 32.dp
    val s48: Dp = 48.dp
    val maxWidth: Dp = 720.dp
}

object CijingMotion {
    const val fast = 120
    const val content = 180
    val easing = FastOutSlowInEasing
}

private val Sans = FontFamily.SansSerif

val CijingTypography = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
)

val LocalCijingColors = staticCompositionLocalOf { LightColors }

@Composable
fun CijingTheme(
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
    CompositionLocalProvider(LocalCijingColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = CijingTypography, content = content)
    }
}
