package com.klaudjoshkurta.hopwise.ui.about.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon

/**
 * A warm yellow card with Hopwise's pin sticker, name, [versionName] pill, and short description.
 */
@Composable
fun AboutHeader(versionName: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.secondaryContainer, RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        MarkerStickerIcon(
            icon = "map-pin",
            stickerColor = Color(0xFF75CCF4),
            iconSize = 56.dp,
            borderWidth = 9.dp,
            shadowBlur = 3.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSecondaryContainer,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.about_version, versionName),
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            modifier = Modifier
                .background(colors.surface, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.about_body),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSecondaryContainer,
            textAlign = TextAlign.Center,
        )
    }
}
