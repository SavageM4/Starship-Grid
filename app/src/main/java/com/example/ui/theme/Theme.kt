package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlueprintRetroColorScheme = lightColorScheme(
    primary = VoidBlack,
    onPrimary = PureWhite,
    primaryContainer = PanelMid,
    onPrimaryContainer = VoidBlack,
    secondary = SilverBright,
    onSecondary = PureWhite,
    secondaryContainer = PanelElevated,
    onSecondaryContainer = VoidBlack,
    tertiary = SteelMid,
    onTertiary = PureWhite,
    background = SpaceCharcoal,
    onBackground = VoidBlack,
    surface = PanelDark,
    onSurface = VoidBlack,
    surfaceVariant = PanelMid,
    onSurfaceVariant = SilverBright,
    outline = SilverBright,
    outlineVariant = GridLine,
    error = VoidBlack,
    onError = PureWhite
)

private val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun StarshipGridTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlueprintRetroColorScheme,
        typography = Typography,
        shapes = RetroShapes,
        content = content
    )
}
