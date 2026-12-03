package zm.konza.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KonzaExtendedColors(
    val copper: Color,
    val onCopper: Color,
    val copperContainer: Color,
    val onCopperContainer: Color,
    val verifiedGreen: Color,
    val verifiedContainer: Color,
    val warningAmber: Color,
    val warningContainer: Color,
    val dangerContainer: Color,
    val cardBorder: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val guaranteeBackground: Color,
    val guaranteeText: Color
)

private val LightExtendedColors = KonzaExtendedColors(
    copper = KonzaCopper,
    onCopper = Color.White,
    copperContainer = KonzaCopperSoft,
    onCopperContainer = Color(0xFF6B2D07),
    verifiedGreen = StatusVerifiedGreen,
    verifiedContainer = KonzaForestSoft,
    warningAmber = StatusPendingAmber,
    warningContainer = Color(0xFFFEF3C7),
    dangerContainer = StatusDangerSoft,
    cardBorder = LightOutline,
    shimmerBase = Color(0xFFE7E4DC),
    shimmerHighlight = Color(0xFFF5F3ED),
    guaranteeBackground = KonzaForestTint,
    guaranteeText = KonzaForest
)

private val DarkExtendedColors = KonzaExtendedColors(
    copper = DarkCopper,
    onCopper = DarkOnCopper,
    copperContainer = KonzaCopperDarkSurface,
    onCopperContainer = Color(0xFFFED7AA),
    verifiedGreen = DarkPrimary,
    verifiedContainer = Color(0xFF123B22),
    warningAmber = Color(0xFFFBBF24),
    warningContainer = Color(0xFF3E2907),
    dangerContainer = StatusDangerDarkSurface,
    cardBorder = DarkOutline,
    shimmerBase = Color(0xFF1F2B24),
    shimmerHighlight = Color(0xFF2B3A31),
    guaranteeBackground = Color(0xFF132D1D),
    guaranteeText = Color(0xFF86EFAC)
)

val LocalKonzaColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = KonzaForest,
    onPrimary = Color.White,
    primaryContainer = KonzaForestSoft,
    onPrimaryContainer = KonzaForestDark,
    secondary = KonzaCopper,
    onSecondary = Color.White,
    secondaryContainer = KonzaCopperSoft,
    onSecondaryContainer = Color(0xFF6B2D07),
    tertiary = KonzaCopperBright,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE7E3D8),
    error = StatusDangerCrimson,
    onError = Color.White,
    errorContainer = StatusDangerSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkCopper,
    onSecondary = DarkOnCopper,
    secondaryContainer = KonzaCopperDarkSurface,
    onSecondaryContainer = Color(0xFFFED7AA),
    tertiary = KonzaCopperBright,
    onTertiary = Color.Black,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF28372E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = StatusDangerDarkSurface,
    onErrorContainer = Color(0xFFFECACA)
)

val KonzaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object KonzaTheme {
    val extendedColors: KonzaExtendedColors
        @Composable
        get() = LocalKonzaColors.current
}

@Composable
fun KonzaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalKonzaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KonzaTypography,
            shapes = KonzaShapes,
            content = content
        )
    }
}
