package com.klaudjoshkurta.hopwise.ui.consent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.consent.components.ConsentSwitchRow
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * Asked before anything is collected: on first launch, and again whenever the privacy policy
 * version changes. Two separate opt-ins (usage statistics, crash reports), both off to start.
 * "Reject all" and "Accept all" look exactly alike; whatever is chosen, every feature works.
 */
@Composable
fun ConsentScreen(
    modifier: Modifier = Modifier,
    viewModel: ConsentViewModel = hiltViewModel(),
) {
    var usageStatistics by rememberSaveable { mutableStateOf(false) }
    var crashReports by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val privacyUrl = stringResource(R.string.privacy_policy_url)
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing

    Surface(modifier.fillMaxSize(), color = colors.surface) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .background(colors.primaryContainer, CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_info),
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.height(spacing.xl))
                Text(
                    text = stringResource(R.string.consent_title),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(spacing.sm))
                Text(
                    text = stringResource(R.string.consent_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(spacing.xl))
                val shape = MaterialTheme.shapes.medium
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.surfaceContainerLow, shape),
                ) {
                    ConsentSwitchRow(
                        title = stringResource(R.string.consent_usage_title),
                        description = stringResource(R.string.consent_usage_body),
                        checked = usageStatistics,
                        onCheckedChange = { usageStatistics = it },
                    )
                    DashedDivider()
                    ConsentSwitchRow(
                        title = stringResource(R.string.consent_crash_title),
                        description = stringResource(R.string.consent_crash_body),
                        checked = crashReports,
                        onCheckedChange = { crashReports = it },
                    )
                }
                Spacer(Modifier.height(spacing.md))
                Text(
                    text = stringResource(R.string.consent_no_effect),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                TextButton(onClick = { uriHandler.openUri(privacyUrl) }) {
                    Text(stringResource(R.string.consent_privacy_link), style = MaterialTheme.typography.titleSmall)
                }
            }
            Column(Modifier.padding(start = spacing.xl, end = spacing.xl, top = spacing.sm, bottom = spacing.md)) {
                OutlinedButton(
                    onClick = { viewModel.save(usageStatistics, crashReports) },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Text(stringResource(R.string.consent_save), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(spacing.sm))
                // Same component, colours and size for both: neither answer is nudged.
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), modifier = Modifier.fillMaxWidth()) {
                    ConsentChoiceButton(
                        text = stringResource(R.string.consent_reject_all),
                        onClick = { viewModel.save(usageStatistics = false, crashReports = false) },
                        modifier = Modifier.weight(1f),
                    )
                    ConsentChoiceButton(
                        text = stringResource(R.string.consent_accept_all),
                        onClick = { viewModel.save(usageStatistics = true, crashReports = true) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsentChoiceButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.height(56.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
