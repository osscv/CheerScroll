package net.dkly.cheerscroll.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CheerScrollColors = darkColorScheme(
    primary = Amber,
    onPrimary = AmberInk,
    primaryContainer = AmberDim,
    onPrimaryContainer = Amber,
    secondary = Amber,
    onSecondary = AmberInk,
    secondaryContainer = AmberDim,
    onSecondaryContainer = Amber,
    tertiary = Pink,
    background = Ink,
    onBackground = Paper,
    surface = InkRaised,
    onSurface = Paper,
    surfaceVariant = InkControl,
    onSurfaceVariant = PaperMuted,
    surfaceContainerLow = InkRaised,
    surfaceContainer = InkCard,
    surfaceContainerHigh = InkCard,
    surfaceContainerHighest = InkControl,
    outline = InkLineStrong,
    outlineVariant = InkLine,
    error = Alert,
    onError = AlertInk,
)

@Composable
fun CheerScrollTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CheerScrollColors, typography = Typography, content = content)
}
