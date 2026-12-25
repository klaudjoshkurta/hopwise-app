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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.klaudjoshkurta.hopwise.ui.common.components.AppIconButton
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingStep

/**
 * The middle onboarding step: why Hopwise wants location, on a blue card with a large pin.
 * "Allow location" shows the system dialog (the screen moves on once the user answers); "Not now"
 * skips it. If location is already allowed, or Android won't show the dialog again, there's just
 * "Continue". Home still asks later if it's skipped here.
 */
@Composable
fun OnboardingLocationStep(
    permission: LocationPermissionState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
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
                .padding(start = 4.dp, end = 20.dp, top = 4.dp),
        ) {
            AppIconButton(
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(colors.primaryContainer, RoundedCornerShape(32.dp)),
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
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_location_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            LocationPoint(R.drawable.ic_smartphone, stringResource(R.string.onboarding_location_point_open))
            Spacer(Modifier.height(12.dp))
            LocationPoint(R.drawable.ic_settings, stringResource(R.string.onboarding_location_point_settings))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
        ) {
            if (canAsk) {
                OnboardingButton(
                    text = stringResource(R.string.onboarding_location_allow),
                    onClick = permission::request,
                )
                TextButton(onClick = onNext, modifier = Modifier.padding(top = 4.dp)) {
                    Text(stringResource(R.string.onboarding_location_skip), style = MaterialTheme.typography.titleSmall)
                }
            } else {
                OnboardingButton(
                    text = stringResource(R.string.onboarding_continue),
                    onClick = onNext,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

/** A small icon in a soft disc next to one reassuring sentence. */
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
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
