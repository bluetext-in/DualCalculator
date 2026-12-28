package `in`.bluetext.dualcalculator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object DualCalcColors {
    val BrandPrimary = Color(0xFF006A60)
    val BrandPrimaryDark = Color(0xFF005048)
    val BrandOnPrimary = Color(0xFFFFFFFF)
    val BrandSecondary = Color(0xFF6750A4)

    val SurfaceBg = Color(0xFFF7FBF8)
    val PaneBg = Color(0xFFEBF5F0)
    val PaneBgInactive = Color(0xFFF1F6F3)
    val PaneBorderInactive = Color(0xFFC8D8D2)
    val DisplayBg = Color(0xFFE6F4EE)

    val TextPrimary = Color(0xFF14211E)
    val TextSecondary = Color(0xFF3F524C)
    val TextError = Color(0xFFB3261E)

    val KeyDigitBg = Color(0xFFECEAE6)
    val KeyOpBg = Color(0xFFD4EAE2)
    val KeyOpText = Color(0xFF003733)
    val KeyActionBg = Color(0xFFFFAEA6)
    val KeyActionText = Color(0xFF410E0B)
    val KeyEqualsBg = Color(0xFF006A60)
    val KeyEqualsText = Color(0xFFFFFFFF)

    val VarChipBg = Color(0xFFD4EAE2)
    val VarChipEmptyBg = Color(0xFFE5ECE9)
    val StoActiveBg = Color(0xFFD8C8FF)
}

private val LightColorScheme = lightColorScheme(
    primary = DualCalcColors.BrandPrimary,
    onPrimary = DualCalcColors.BrandOnPrimary,
    primaryContainer = DualCalcColors.KeyOpBg,
    onPrimaryContainer = DualCalcColors.KeyOpText,
    secondary = DualCalcColors.BrandSecondary,
    onSecondary = Color.White,
    secondaryContainer = DualCalcColors.StoActiveBg,
    onSecondaryContainer = Color(0xFF21005D),
    background = DualCalcColors.SurfaceBg,
    onBackground = DualCalcColors.TextPrimary,
    surface = DualCalcColors.SurfaceBg,
    onSurface = DualCalcColors.TextPrimary,
    surfaceVariant = DualCalcColors.PaneBg,
    onSurfaceVariant = DualCalcColors.TextSecondary,
    error = DualCalcColors.TextError,
    errorContainer = DualCalcColors.KeyActionBg,
    onErrorContainer = DualCalcColors.KeyActionText,
    outline = DualCalcColors.PaneBorderInactive
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF52DBCC),
    onPrimary = Color(0xFF003732),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF74F8E8),
    secondary = Color(0xFFD0BCFF),
    onSecondary = Color(0xFF381E72),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE4E1),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE4E1),
    surfaceVariant = Color(0xFF1A2522),
    onSurfaceVariant = Color(0xFFBEC9C5),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF3F4946)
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
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = ExpressiveShapes,
        content = content
    )
}
