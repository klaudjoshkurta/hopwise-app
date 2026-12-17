package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.AmenityStatus
import com.klaudjoshkurta.hopwise.domain.model.AmenitySummary
import com.klaudjoshkurta.hopwise.domain.model.StopAlert
import com.klaudjoshkurta.hopwise.ui.stop.StopCommunityUiState

/**
 * Compact community stop amenities, active live alerts, and report trigger shown directly under
 * [StopHeader] and above [StopArrivals]. Independent from arrival loading/errors.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StopCommunitySection(
    state: StopCommunityUiState,
    isStopOffline: Boolean,
    onOpenReportSheet: () -> Unit,
    onOpenAlerts: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offline = state.isOffline || isStopOffline
    val info = state.info

    if (info == null && !offline && !state.loadFailed) return

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 16.dp, bottom = 8.dp),
    ) {
        if (info != null) {
            info.activeAlerts.forEach { alert ->
                ActiveAlertBanner(alert = alert, onClick = onOpenAlerts)
            }

            val visibleAmenities = info.amenities.filter { it.status != AmenityStatus.UNKNOWN }
            if (visibleAmenities.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    visibleAmenities.forEach { summary ->
                        AmenityChip(summary = summary)
                    }
                }
            }
        }

        when {
            offline -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    ReportStopButton(enabled = false, onClick = {})
                    Text(
                        text = stringResource(R.string.community_offline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            info != null -> {
                ReportStopButton(enabled = true, onClick = onOpenReportSheet)
            }
            else -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.community_load_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveAlertBanner(
    alert: StopAlert,
    onClick: () -> Unit,
) {
    val issueLabel = alert.issue.label()
    val confirmations = pluralStringResource(R.plurals.alert_confirmations, alert.confirmCount, alert.confirmCount)
    val bannerText = stringResource(R.string.alert_banner_format, issueLabel, confirmations)
    val description = stringResource(R.string.cd_alert_open_sheet, issueLabel, confirmations)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = bannerText,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun AmenityChip(summary: AmenitySummary) {
    val label = when (summary.status) {
        AmenityStatus.CONFIRMED_YES -> summary.amenity.positiveLabel()
        AmenityStatus.CONFIRMED_NO -> summary.amenity.negativeLabel()
        AmenityStatus.UNVERIFIED_YES -> stringResource(R.string.amenity_one_report, summary.amenity.positiveLabel())
        AmenityStatus.UNVERIFIED_NO -> stringResource(R.string.amenity_one_report, summary.amenity.negativeLabel())
        AmenityStatus.CONTESTED -> stringResource(R.string.amenity_contested, summary.amenity.positiveLabel())
        AmenityStatus.UNKNOWN -> return
    }

    val containerColor = when (summary.status) {
        AmenityStatus.CONFIRMED_YES -> MaterialTheme.colorScheme.primaryContainer
        AmenityStatus.CONFIRMED_NO, AmenityStatus.CONTESTED -> MaterialTheme.colorScheme.surfaceContainerHigh
        AmenityStatus.UNVERIFIED_YES, AmenityStatus.UNVERIFIED_NO -> MaterialTheme.colorScheme.surfaceContainerLow
        AmenityStatus.UNKNOWN -> return
    }

    val contentColor = when (summary.status) {
        AmenityStatus.CONFIRMED_YES -> MaterialTheme.colorScheme.onPrimaryContainer
        AmenityStatus.UNVERIFIED_YES -> MaterialTheme.colorScheme.onSurface
        AmenityStatus.CONFIRMED_NO, AmenityStatus.UNVERIFIED_NO, AmenityStatus.CONTESTED ->
            MaterialTheme.colorScheme.onSurfaceVariant
        AmenityStatus.UNKNOWN -> return
    }

    val border = when (summary.status) {
        AmenityStatus.UNVERIFIED_YES, AmenityStatus.UNVERIFIED_NO ->
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> null
    }

    val iconRes = when (summary.status) {
        AmenityStatus.CONFIRMED_YES -> R.drawable.ic_check
        AmenityStatus.CONFIRMED_NO -> R.drawable.ic_x
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                textDecoration = if (summary.status == AmenityStatus.CONFIRMED_NO) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                },
            )
        }
    }
}

@Composable
private fun ReportStopButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(text = stringResource(R.string.community_report_button))
    }
}
