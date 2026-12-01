package dev.mayurjain.pocketledger.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Colours Material 3 has no slot for: money in, money out, and "careful". */
@Immutable
data class LedgerColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val track: Color,
)

private val LightLedger = LedgerColors(
    income = Color(0xFF15803D),
    expense = Color(0xFFDC2626),
    warning = Color(0xFFD97706),
    track = Color(0xFFE9E5F5),
)

private val DarkLedger = LedgerColors(
    income = Color(0xFF4ADE80),
    expense = Color(0xFFF87171),
    warning = Color(0xFFFBBF24),
    track = Color(0xFF332E4A),
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedger }

private val LightScheme = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Pink,
    onSecondary = Color.White,
    // Selected chips, segmented buttons and the nav indicator use this: keep it in the violet family.
    secondaryContainer = Color(0xFFEDE4FF),
    onSecondaryContainer = Color(0xFF3B0F8C),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECE8F6),
    onSurfaceVariant = Color(0xFF5B5670),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1EDFA),
    surfaceContainerHigh = Color(0xFFEBE6F7),
    outline = Color(0xFFCAC4DA),
    outlineVariant = Color(0xFFE3DEEF),
)

private val DarkScheme = darkColorScheme(
    primary = VioletLight,
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE4FF),
    secondary = PinkLight,
    onSecondary = Color(0xFF500724),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFFEDE4FF),
    background = Ink,
    onBackground = Color(0xFFEDEAF7),
    surface = Ink,
    onSurface = Color(0xFFEDEAF7),
    surfaceVariant = InkCard,
    onSurfaceVariant = Color(0xFFB8B2CC),
    surfaceContainerLowest = InkSoft,
    surfaceContainerLow = InkSoft,
    surfaceContainer = InkSoft,
    surfaceContainerHigh = InkCard,
    outline = Color(0xFF5B5670),
    outlineVariant = Color(0xFF3A3550),
)

private val LedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun PocketLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLedgerColors provides if (darkTheme) DarkLedger else LightLedger) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = LedgerTypography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}

object LedgerTheme {
    val colors: LedgerColors
        @Composable get() = LocalLedgerColors.current
}
