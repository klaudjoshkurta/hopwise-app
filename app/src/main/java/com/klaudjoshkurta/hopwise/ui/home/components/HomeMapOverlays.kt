package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R

/** Where the attribution links: OpenStreetMap asks for its copyright page. */
private const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

/**
 * "© OpenFreeMap © OpenStreetMap", which the map tiles' licences require on screen. Tapping it opens
 * OpenStreetMap's copyright page.
 */
@Composable
fun HomeMapAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.map_attribution),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .clickable(role = Role.Button) { uriHandler.openUri(OSM_COPYRIGHT_URL) }
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
