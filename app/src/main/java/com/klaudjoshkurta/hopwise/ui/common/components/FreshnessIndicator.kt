package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.utils.agoText

/**
 * Shows how fresh cached data is: the offline banner when the last refresh failed for lack of
 * connection, otherwise a quiet "Updated X ago" line.
 */
@Composable
fun FreshnessIndicator(lastUpdatedMillis: Long?, isOffline: Boolean, modifier: Modifier = Modifier) {
    WithCurrentTime { now ->
        when {
            isOffline && lastUpdatedMillis != null ->
                OfflineBanner(stringResource(R.string.offline_updated_ago, agoText(lastUpdatedMillis, now)), modifier)
            isOffline -> OfflineBanner(stringResource(R.string.offline_no_data), modifier)
            lastUpdatedMillis != null -> AppText(
                text = stringResource(R.string.updated_ago, agoText(lastUpdatedMillis, now)),
                emphasis = TextEmphasis.Secondary,
                modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
    }
}
