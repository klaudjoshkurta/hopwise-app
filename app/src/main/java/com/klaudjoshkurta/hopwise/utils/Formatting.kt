package com.klaudjoshkurta.hopwise.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.klaudjoshkurta.hopwise.R

@Composable
fun distanceText(meters: Int): String =
    if (meters < 1_000) stringResource(R.string.distance_meters, meters)
    else stringResource(
        R.string.distance_kilometers,
        String.format(LocalConfiguration.current.locales[0], "%.1f", meters / 1_000.0),
    )
