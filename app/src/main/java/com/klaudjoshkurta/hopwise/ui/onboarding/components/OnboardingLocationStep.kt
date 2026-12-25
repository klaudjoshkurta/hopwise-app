package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionState
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseIconButton
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingStep
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * The middle onboarding step: why Hopwise wants location, on a blue card with a large pin.
 */
@Composable
fun OnboardingLocationStep(
    permission: LocationPermissionState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    val granted = permission.status == LocationPermissionStatus.Granted
    val canAsk = !granted && permission.status != LocationPermissionStatus.PermanentlyDenied
    Column(
        modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.xs, end = spacing.xl, top = spacing.xs),
        ) {
            HopwiseIconButton(
                icon = R.drawable.ic_arrow_left,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            OnboardingStepDots(current = OnboardingStep.Location)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.sm),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(colors.primaryContainer, MaterialTheme.shapes.extraLarge),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(132.dp)
                        .background(colors.surface.copy(alpha = 0.6f), CircleShape),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(88.dp)
                            .background(colors.primary, CircleShape),
                    ) {
                        Icon(
                            painter = painterResource(if (granted) R.drawable.ic_check else R.drawable.ic_marker_map_pin),
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.onboarding_location_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(spacing.sm))
            Text(
                text = stringResource(R.string.onboarding_location_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(spacing.xxl))
            LocationPoint(R.drawable.ic_smartphone, stringResource(R.string.onboarding_location_point_open))
            Spacer(Modifier.height(spacing.md))
            LocationPoint(R.drawable.ic_settings, stringResource(R.string.onboarding_location_point_settings))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = spacing.xl, end = spacing.xl, top = spacing.sm, bottom = spacing.md),
        ) {
            if (canAsk) {
                OnboardingButton(
                    text = stringResource(R.string.onboarding_location_allow),
                    onClick = permission::request,
                )
                TextButton(onClick = onNext, modifier = Modifier.padding(top = spacing.xs)) {
                    Text(stringResource(R.string.onboarding_location_skip), style = MaterialTheme.typography.titleSmall)
                }
            } else {
                OnboardingButton(
                    text = stringResource(R.string.onboarding_continue),
                    onClick = onNext,
                    modifier = Modifier.padding(bottom = spacing.sm),
                )
            }
        }
    }
}

@Composable
private fun LocationPoint(@DrawableRes icon: Int, text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .background(colors.surfaceContainerHigh, CircleShape),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(HopwiseTheme.spacing.md))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
