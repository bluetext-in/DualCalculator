package `in`.bluetext.dualcalculator.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Fallback lavender / violet / pink palette matching the Material 3 Expressive
 * calculator theme. On Android 12+ with dynamicColor = true, system Material You
 * wallpaper colors automatically take precedence.
 */
object DualCalcColors {
    val BrandPrimary = Color(0xFF6750A4)
    val BrandPrimaryDark = Color(0xFF4F378B)
    val BrandOnPrimary = Color(0xFFFFFFFF)
    val BrandSecondary = Color(0xFF5D4696)

    val SurfaceBg = Color(0xFFF6F2FF)
    val KeypadTray = Color(0xFFD1BFFD)
    val DisplayBg = Color(0xFFEDE6FF)
    val PaneBg = Color(0xFFE7DFFF)
    val PaneBgInactive = Color(0xFFEDE7FB)
    val PaneBorderInactive = Color(0xFFCAC0E0)

    val TextPrimary = Color(0xFF1D192B)
    val TextSecondary = Color(0xFF4A3D6B)
    val TextError = Color(0xFFB3261E)

    val KeyDigitBg = Color(0xFFFFFFFF)
    val KeyDigitText = Color(0xFF1C1B1F)
    val KeyOpBg = Color(0xFFBFA8F2)
    val KeyOpText = Color(0xFF28194E)
    val KeyActionBg = Color(0xFFEAE3FE)
    val KeyActionText = Color(0xFF1F1635)
    val KeyEqualsBg = Color(0xFFFFB2F2)
    val KeyEqualsText = Color(0xFF310D2C)
    val SciIconColor = Color(0xFF4F3D7E)
    val TouchIndicator = Color(0xFF6750A4)

    val VarChipBg = Color(0xFFE7DFFF)
    val VarChipEmptyBg = Color(0xFFF0EBFF)
    val StoActiveBg = Color(0xFFFFB2F2)
}

private val LightColorScheme = lightColorScheme(
    primary = DualCalcColors.BrandPrimary,
    onPrimary = DualCalcColors.BrandOnPrimary,
    primaryContainer = DualCalcColors.KeypadTray,
    onPrimaryContainer = DualCalcColors.KeyOpText,
    secondary = DualCalcColors.BrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = DualCalcColors.KeyOpBg,
    onSecondaryContainer = DualCalcColors.KeyOpText,
    tertiary = Color(0xFFB0439F),
    onTertiary = Color.White,
    tertiaryContainer = DualCalcColors.KeyEqualsBg,
    onTertiaryContainer = DualCalcColors.KeyEqualsText,
    background = DualCalcColors.SurfaceBg,
    onBackground = DualCalcColors.TextPrimary,
    surface = DualCalcColors.SurfaceBg,
    onSurface = DualCalcColors.TextPrimary,
    surfaceVariant = DualCalcColors.PaneBg,
    onSurfaceVariant = DualCalcColors.TextSecondary,
    surfaceContainerLowest = DualCalcColors.KeyDigitBg,
    surfaceContainerLow = DualCalcColors.DisplayBg,
    surfaceContainer = DualCalcColors.PaneBg,
    surfaceContainerHigh = DualCalcColors.KeyActionBg,
    surfaceContainerHighest = DualCalcColors.KeypadTray,
    error = DualCalcColors.TextError,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = DualCalcColors.PaneBorderInactive
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF2D2345),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4B397A),
    onSecondaryContainer = Color(0xFFEADDFF),
    tertiary = Color(0xFFFFA9EE),
    onTertiary = Color(0xFF4A1243),
    tertiaryContainer = Color(0xFF7A2E6E),
    onTertiaryContainer = Color(0xFFFFD7F6),
    background = Color(0xFF131118),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF131118),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF221C30),
    onSurfaceVariant = Color(0xFFCAC4D4),
    surfaceContainerLowest = Color(0xFF1E192A),
    surfaceContainerLow = Color(0xFF1C1826),
    surfaceContainer = Color(0xFF241E33),
    surfaceContainerHigh = Color(0xFF332A4B),
    surfaceContainerHighest = Color(0xFF3D3259),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF4A4259)
)

/**
 * Tight, bold Material 3 Expressive typography with crisp negative tracking.
 */
private val ExpressiveTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 62.sp,
        lineHeight = 66.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-2.0).sp
    ),
    displayMedium = TextStyle(
        fontSize = 44.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.4).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.1).sp
    )
)

private val ExpressiveShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DualCalcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ExpressiveTypography,
        shapes = ExpressiveShapes,
        content = content
    )
}
