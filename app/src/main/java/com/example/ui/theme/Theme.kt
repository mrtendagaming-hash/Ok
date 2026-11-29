package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DeadWorldColorScheme = darkColorScheme(
    primary = SupplyGold,
    onPrimary = BunkerObsidian,
    primaryContainer = SupplyGoldDeep,
    onPrimaryContainer = SupplyGold,
    secondary = MossSage,
    onSecondary = BunkerObsidian,
    secondaryContainer = MossSageDeep,
    onSecondaryContainer = MossSage,
    tertiary = TriageCrimson,
    onTertiary = WarmBone,
    tertiaryContainer = TriageCrimsonDeep,
    onTertiaryContainer = ColorTokens.TriageSoft,
    background = BunkerObsidian,
    onBackground = WarmBone,
    surface = BunkerDeepSlate,
    onSurface = WarmBone,
    surfaceVariant = BunkerSurface,
    onSurfaceVariant = MutedLichen,
    surfaceContainerLow = BunkerDeepSlate,
    surfaceContainer = BunkerSurface,
    surfaceContainerHigh = BunkerSurfaceElevated,
    outline = BunkerBorder,
    outlineVariant = BunkerBorder.copy(alpha = 0.55f),
    error = TriageCrimson,
    onError = WarmBone
)

private object ColorTokens {
    val TriageSoft = androidx.compose.ui.graphics.Color(0xFFFFB4B0)
}

private val DeadWorldShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DeadWorldRisingTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeadWorldColorScheme,
        typography = Typography,
        shapes = DeadWorldShapes,
        content = content
    )
}
