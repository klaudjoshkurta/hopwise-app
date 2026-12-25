package com.klaudjoshkurta.hopwise.ui.consent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.consent.components.ConsentSwitchRow
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingGroupedCard
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingHeroCard
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingStepScaffold
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerMint

/**
 * Standalone privacy consent screen shown to existing users when the privacy policy version
 * changes. First-launch users see the same [ConsentStepContent] as part of onboarding after
 * the intro and location steps.
 */
@Composable
fun ConsentScreen(
    modifier: Modifier = Modifier,
    viewModel: ConsentViewModel = hiltViewModel(),
) {
    var usageStatistics by rememberSaveable { mutableStateOf(false) }
    var crashReports by rememberSaveable { mutableStateOf(false) }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        ConsentStepContent(
            usageStatistics = usageStatistics,
            onUsageStatisticsChange = { usageStatistics = it },
            crashReports = crashReports,
            onCrashReportsChange = { crashReports = it },
            onSave = { viewModel.save(usageStatistics, crashReports) },
            onRejectAll = { viewModel.save(usageStatistics = false, crashReports = false) },
            onAcceptAll = { viewModel.save(usageStatistics = true, crashReports = true) },
            includeStatusBarPadding = true,
        )
    }
}

/**
 * Shared privacy consent UI used both inside onboarding and on standalone policy updates.
 * Two separate opt-ins (usage statistics, crash reports), both off by default; "Reject all"
 * and "Accept all" have identical visual prominence.
 */
@Composable
fun ConsentStepContent(
    usageStatistics: Boolean,
    onUsageStatisticsChange: (Boolean) -> Unit,
    crashReports: Boolean,
    onCrashReportsChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onRejectAll: () -> Unit,
    onAcceptAll: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    includeStatusBarPadding: Boolean = false,
) {
    val uriHandler = LocalUriHandler.current
    val privacyUrl = stringResource(R.string.privacy_policy_url)
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing

    OnboardingStepScaffold(
        modifier = modifier,
        title = stringResource(R.string.consent_title),
        body = stringResource(R.string.consent_body),
        includeStatusBarPadding = includeStatusBarPadding,
        hero = {
            OnboardingHeroCard(
                containerColor = colors.tertiaryContainer,
                accentColor = colors.tertiary,
            ) {
                HopwiseStickerIcon(
                    icon = "info",
                    stickerColor = StickerMint,
                    iconSize = 48.dp,
                    borderWidth = 8.dp,
                    shadowBlur = 3.dp,
                )
            }
        },
        bottomBar = {
            OutlinedButton(
                onClick = onSave,
                enabled = enabled,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.consent_save), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(spacing.sm))
            // Same component, colours and size for both: neither answer is nudged.
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ConsentChoiceButton(
                    text = stringResource(R.string.consent_reject_all),
                    onClick = onRejectAll,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                ConsentChoiceButton(
                    text = stringResource(R.string.consent_accept_all),
                    onClick = onAcceptAll,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) {
        OnboardingGroupedCard {
            ConsentSwitchRow(
                title = stringResource(R.string.consent_usage_title),
                description = stringResource(R.string.consent_usage_body),
                checked = usageStatistics,
                onCheckedChange = onUsageStatisticsChange,
            )
            DashedDivider()
            ConsentSwitchRow(
                title = stringResource(R.string.consent_crash_title),
                description = stringResource(R.string.consent_crash_body),
                checked = crashReports,
                onCheckedChange = onCrashReportsChange,
            )
            DashedDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = { uriHandler.openUri(privacyUrl) })
                    .padding(horizontal = spacing.lg),
            ) {
                Text(
                    text = stringResource(R.string.consent_privacy_link),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.primary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(spacing.md))
        Text(
            text = stringResource(R.string.consent_no_effect),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = spacing.xs),
        )
    }
}

@Composable
private fun ConsentChoiceButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.height(52.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview(name = "Consent Light")
@Composable
private fun ConsentStepLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ConsentStepContent(
                usageStatistics = false,
                onUsageStatisticsChange = {},
                crashReports = false,
                onCrashReportsChange = {},
                onSave = {},
                onRejectAll = {},
                onAcceptAll = {},
                includeStatusBarPadding = true,
            )
        }
    }
}

@Preview(name = "Consent Dark")
@Composable
private fun ConsentStepDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ConsentStepContent(
                usageStatistics = true,
                onUsageStatisticsChange = {},
                crashReports = false,
                onCrashReportsChange = {},
                onSave = {},
                onRejectAll = {},
                onAcceptAll = {},
                includeStatusBarPadding = true,
            )
        }
    }
}
