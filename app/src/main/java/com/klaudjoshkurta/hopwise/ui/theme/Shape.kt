package com.klaudjoshkurta.hopwise.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 shape scale for Hopwise:
 * - [extraSmall] (8.dp): compact badges, skeleton blocks, attribution pills
 * - [small] (12.dp): icon tiles, marker name labels
 * - [medium] (16.dp): primary buttons, inputs, option tiles, compact cards
 * - [large] (24.dp): grouped settings/menu/credits cards
 * - [extraLarge] (28.dp): hero cards (About, onboarding)
 */
val HopwiseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
