package com.klaudjoshkurta.hopwise.ui.stop.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.AmenityStatus
import com.klaudjoshkurta.hopwise.domain.model.AmenitySummary
import com.klaudjoshkurta.hopwise.domain.model.StopAlert
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.ui.stop.CommunityMessage
import com.klaudjoshkurta.hopwise.ui.stop.StopCommunityUiState
import kotlin.math.roundToInt

/**
 * Modal bottom sheet for anonymously voting on stop amenities and reporting or reacting to
 * short-lived live stop alerts. Contains no free-text inputs.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StopReportSheet(
    state: StopCommunityUiState,
    onDismiss: () -> Unit,
    onVoteAmenity: (StopAmenity, Boolean) -> Unit,
    onSubmitIssue: (StopIssue) -> Unit,
    onReactToAlert: (reportId: String, action: AlertAction) -> Unit,
    onMessageShown: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }
    var alertsSectionY by remember { mutableIntStateOf(0) }

    val messageText = state.message?.text()
    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null && messageText != null) {
            snackbarHostState.currentSnackbarData?.dismiss()
            val duration = if (message == CommunityMessage.THANKS) {
                SnackbarDuration.Short
            } else {
                SnackbarDuration.Long
            }
            snackbarHostState.showSnackbar(message = messageText, duration = duration)
            onMessageShown()
        }
    }

    LaunchedEffect(state.scrollToAlerts, alertsSectionY) {
        if (state.scrollToAlerts && alertsSectionY > 0) {
            scrollState.animateScrollTo(alertsSectionY)
        }
    }

    val amenitiesByType = state.info?.amenities?.associateBy { it.amenity }.orEmpty()
    val orderedAmenities = StopAmenity.entries.map { amenity ->
        amenitiesByType[amenity] ?: AmenitySummary(
            amenity = amenity,
            yesCount = 0,
            noCount = 0,
            status = AmenityStatus.UNKNOWN,
            myVote = null,
        )
    }
    val activeAlerts = state.info?.activeAlerts.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.community_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_x),
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.community_amenities_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )

                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    orderedAmenities.forEach { summary ->
                        AmenityVoteRow(
                            summary = summary,
                            onVote = { value -> onVoteAmenity(summary.amenity, value) },
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(20.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            alertsSectionY = coords.positionInParent().y.roundToInt()
                        },
                ) {
                    Text(
                        text = stringResource(R.string.community_issues_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() },
                    )

                    Spacer(Modifier.height(12.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StopIssue.entries.forEach { issue ->
                            IssueReportChip(
                                issue = issue,
                                enabled = !state.isSubmitting,
                                onClick = { onSubmitIssue(issue) },
                            )
                        }
                    }

                    if (activeAlerts.isNotEmpty()) {
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.community_active_alerts_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activeAlerts.forEach { alert ->
                                ActiveAlertCard(
                                    alert = alert,
                                    isSubmitting = state.isSubmitting,
                                    onReact = { action -> onReactToAlert(alert.id, action) },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(48.dp))
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun AmenityVoteRow(
    summary: AmenitySummary,
    onVote: (Boolean) -> Unit,
) {
    val amenityLabel = summary.amenity.positiveLabel()
    val yesLabel = stringResource(R.string.community_yes)
    val noLabel = stringResource(R.string.community_no)
    val yesDescription = stringResource(R.string.cd_amenity_vote, amenityLabel, yesLabel)
    val noDescription = stringResource(R.string.cd_amenity_vote, amenityLabel, noLabel)
    val stackVertically = LocalDensity.current.fontScale >= 1.3f

    val segmentedChoice: @Composable () -> Unit = {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            SegmentedButton(
                selected = summary.myVote == true,
                onClick = { onVote(true) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = yesDescription },
                label = { Text(yesLabel) },
            )
            SegmentedButton(
                selected = summary.myVote == false,
                onClick = { onVote(false) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = noDescription },
                label = { Text(noLabel) },
            )
        }
    }

    if (stackVertically) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = amenityLabel,
                style = MaterialTheme.typography.bodyLarge,
            )
            segmentedChoice()
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = amenityLabel,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            segmentedChoice()
        }
    }
}

@Composable
private fun IssueReportChip(
    issue: StopIssue,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = issue.label()
    val description = stringResource(R.string.cd_report_issue, label)

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveAlertCard(
    alert: StopAlert,
    isSubmitting: Boolean,
    onReact: (AlertAction) -> Unit,
) {
    val issueLabel = alert.issue.label()
    val confirmations = pluralStringResource(R.plurals.alert_confirmations, alert.confirmCount, alert.confirmCount)
    val confirmedByMe = alert.myAction == AlertAction.CONFIRM
    val resolvedByMe = alert.myAction == AlertAction.RESOLVE

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = issueLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = confirmations,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AlertReactionButton(
                    label = stringResource(R.string.alert_still_there),
                    selected = confirmedByMe,
                    enabled = !confirmedByMe && !isSubmitting,
                    onClick = { onReact(AlertAction.CONFIRM) },
                )
                AlertReactionButton(
                    label = stringResource(R.string.alert_resolved),
                    selected = resolvedByMe,
                    enabled = !resolvedByMe && !isSubmitting,
                    onClick = { onReact(AlertAction.RESOLVE) },
                )
            }
        }
    }
}

@Composable
private fun AlertReactionButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(
            onClick = onClick,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
                disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                disabledContentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(label)
        }
    }
}
