package com.klaudjoshkurta.hopwise.ui.about.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue

/**
 * A warm yellow card with Hopwise's pin sticker, name, [versionName] pill, and short description.
 */
@Composable
fun AboutHeader(versionName: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.secondaryContainer, MaterialTheme.shapes.extraLarge)
            .padding(horizontal = spacing.xxl, vertical = 28.dp),
    ) {
        HopwiseStickerIcon(
            icon = "map-pin",
            stickerColor = StickerSkyBlue,
            iconSize = 56.dp,
            borderWidth = 9.dp,
            shadowBlur = 3.dp,
        )
        Spacer(Modifier.height(spacing.md))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSecondaryContainer,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(spacing.sm))
        Text(
            text = stringResource(R.string.about_version, versionName),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            modifier = Modifier
                .background(colors.surface, CircleShape)
                .padding(horizontal = spacing.md, vertical = spacing.xs),
        )
        Spacer(Modifier.height(spacing.lg))
        Text(
            text = stringResource(R.string.about_body),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSecondaryContainer,
            textAlign = TextAlign.Center,
        )
    }
}
