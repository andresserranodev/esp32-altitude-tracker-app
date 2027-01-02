package com.puzzlebench.ai.altitudtracker.ui.theme

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import org.jetbrains.compose.resources.Font

// Colors, type, shapes and spacing come from the Stitch design in ../design/stitch.

private val LightColors = lightColorScheme(
    primary = Color(0xFF00465E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1B5E7A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF4C616D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE6F4),
    onSecondaryContainer = Color(0xFF1E333E),
    tertiary = Color(0xFF5F3700),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF7B4E17),
    onTertiaryContainer = Color.White,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFEDF3F7),
    onBackground = Color(0xFF111619),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF111619),
    surfaceDim = Color(0xFFD9E1E6),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F5F8),
    surfaceContainer = Color(0xFFE8EEF2),
    surfaceContainerHigh = Color(0xFFDFE7EC),
    surfaceContainerHighest = Color(0xFFD5DFE6),
    surfaceVariant = Color(0xFFDCE3E9),
    onSurfaceVariant = Color(0xFF3D474D),
    outline = Color(0xFF657178),
    outlineVariant = Color(0xFFC0C7CD),
    inverseSurface = Color(0xFF1E2428),
    inverseOnSurface = Color(0xFFEFF1F3),
    inversePrimary = Color(0xFF94CEEE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF94CEEE),
    onPrimary = Color(0xFF003548),
    primaryContainer = Color(0xFF1B5E7A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFB4CAD8),
    onSecondary = Color(0xFF1E333E),
    secondaryContainer = Color(0xFF374C57),
    onSecondaryContainer = Color(0xFFE2F3FF),
    tertiary = Color(0xFFF8BA7A),
    onTertiary = Color(0xFF492900),
    tertiaryContainer = Color(0xFF7B4E17),
    onTertiaryContainer = Color(0xFFFFEEE0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B1116),
    onBackground = Color(0xFFE8EEF2),
    surface = Color(0xFF0E151B),
    onSurface = Color(0xFFEBF1F5),
    surfaceDim = Color(0xFF0B1116),
    surfaceBright = Color(0xFF2A353D),
    surfaceContainerLowest = Color(0xFF080D11),
    surfaceContainerLow = Color(0xFF141D24),
    surfaceContainer = Color(0xFF1A242C),
    surfaceContainerHigh = Color(0xFF222E38),
    surfaceContainerHighest = Color(0xFF2B3945),
    surfaceVariant = Color(0xFF35434D),
    onSurfaceVariant = Color(0xFFC2CDD4),
    outline = Color(0xFF8A97A0),
    outlineVariant = Color(0xFF384650),
    inverseSurface = Color(0xFFE8EEF2),
    inverseOnSurface = Color(0xFF191C1E),
    inversePrimary = Color(0xFF00465E),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
private fun appTypography(): Typography {
    val inter = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )

    fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: Double = 0.0) = TextStyle(
        fontFamily = inter,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = weight,
        letterSpacing = letterSpacing.sp,
        fontFeatureSettings = "tnum", // digits of equal width, so live values do not jump
    )
    return Typography(
        displayLarge = style(72, 76, FontWeight.SemiBold, -1.5),
        headlineMedium = style(24, 32, FontWeight.SemiBold, -0.25),
        titleMedium = style(18, 24, FontWeight.SemiBold),
        bodyLarge = style(16, 24, FontWeight.Normal),
        bodyMedium = style(14, 20, FontWeight.Normal),
        labelLarge = style(14, 20, FontWeight.SemiBold, 0.1),
        labelMedium = style(12, 16, FontWeight.Normal, 0.25),
    )
}

/** Distances of the 8-point grid. */
object Spacing {
    val micro = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp

    /** Smallest height of anything that can be pressed, for use with gloves. */
    val touch = 56.dp
}

/** From this text size, the icon would leave too little width for the message next to it. */
const val LARGE_TEXT = 1.5f

private val LocalDarkTheme = staticCompositionLocalOf { false }

/** Whether the app is showing the dark theme, which can differ from the one of the phone. */
val isDarkTheme: Boolean
    @Composable get() = LocalDarkTheme.current

@Composable
fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = appTypography(),
            shapes = AppShapes,
            content = content,
        )
    }
}

/** [strong] is for icons and the ambient light; [container] is for the glass of the cards. */
data class LevelColors(val strong: Color, val onStrong: Color, val container: Color, val onContainer: Color)

/** Colors of the requirement: green, blue, yellow, orange and red. */
@Composable
fun levelColors(level: AlertLevel?): LevelColors {
    val dark = isDarkTheme
    return when (level) {
        AlertLevel.OK -> LevelColors(
            Color(0xFF15803D),
            Color.White,
            if (dark) Color(0xFF0F3822) else Color(0xFFDCFCE7),
            if (dark) Color(0xFFBBF7D0) else Color(0xFF14532D),
        )

        AlertLevel.INFO -> LevelColors(
            Color(0xFF0369A1),
            Color.White,
            if (dark) Color(0xFF0C354F) else Color(0xFFE0F2FE),
            if (dark) Color(0xFFBAE6FD) else Color(0xFF0C4A6E),
        )

        AlertLevel.CAUTION -> LevelColors(
            Color(0xFFEAB308),
            Color(0xFF1C1917),
            if (dark) Color(0xFF3F2E07) else Color(0xFFFEF9C3),
            if (dark) Color(0xFFFEF08A) else Color(0xFF713F12),
        )

        AlertLevel.HIGH_RISK -> LevelColors(
            Color(0xFFC2410C),
            Color.White,
            if (dark) Color(0xFF4A1E08) else Color(0xFFFFEDD5),
            if (dark) Color(0xFFFED7AA) else Color(0xFF7C2D12),
        )

        AlertLevel.CRITICAL -> LevelColors(
            Color(0xFFB91C1C),
            Color.White,
            if (dark) Color(0xFF4C1014) else Color(0xFFFEE2E2),
            if (dark) Color(0xFFFECACA) else Color(0xFF7F1D1D),
        )

        null -> with(MaterialTheme.colorScheme) {
            LevelColors(secondary, onSecondary, secondaryContainer, onSecondaryContainer)
        }
    }
}
