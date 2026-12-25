package com.klaudjoshkurta.hopwise.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standard 4dp-grid spacing tokens exposed through [HopwiseTheme.spacing] and [LocalSpacing].
 */
@Immutable
data class HopwiseSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val xxxl: Dp = 32.dp,
)

val LocalSpacing = staticCompositionLocalOf { HopwiseSpacing() }
