package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.utils.arrivalContentDescription
import com.klaudjoshkurta.hopwise.utils.minutesText
import com.klaudjoshkurta.hopwise.utils.preferGreekNames

/** Arrivals this close are shown in the accent colour: the bus is about to pull in. */
private const val SOON_MINUTES = 2

/**
 * One arrival at a stop: the line number on a tinted block, where the bus is heading, and
 * the minutes left. Read by TalkBack as one sentence; tappable when [onClick] is set.
 */
@Composable
fun StopArrivalRow(arrival: Arrival, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val preferGreek = preferGreekNames()
    val description = arrivalContentDescription(arrival, preferGreek)
    val soon = arrival.minutesUntilArrival <= SOON_MINUTES
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick, role = Role.Button) else Modifier)
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .widthIn(min = 56.dp)
                .height(36.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp),
        ) {
            Text(
                text = arrival.lineId ?: "—",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = arrival.localizedRouteName(preferGreek).orEmpty(),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = minutesText(arrival.minutesUntilArrival),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (soon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
