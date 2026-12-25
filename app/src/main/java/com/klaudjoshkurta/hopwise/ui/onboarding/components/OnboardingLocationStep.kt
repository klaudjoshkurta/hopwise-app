package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionState
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerYellow

/**
 * The location onboarding step: a sky-blue hero card with concentric radar rings and Hopwise's
 * pin sticker, grouped reassurance points, and "Allow location" / "Not now" pinned below.
 */
@Composable
fun OnboardingLocationStep(
    permission: LocationPermissionState,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val granted = permission.status == LocationPermissionStatus.Granted
    val canAsk = !granted && permission.status != LocationPermissionStatus.PermanentlyDenied
    OnboardingLocationStepContent(
        granted = granted,
        canAsk = canAsk,
        onAllowLocation = permission::request,
        onNext = onNext,
        modifier = modifier,
    )
}

@Composable
internal fun OnboardingLocationStepContent(
    granted: Boolean,
    canAsk: Boolean,
    onAllowLocation: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    OnboardingStepScaffold(
        modifier = modifier,
        title = stringResource(R.string.onboarding_location_title),
        body = stringResource(R.string.onboarding_location_body),
        hero = {
            OnboardingHeroCard(
                containerColor = colors.primaryContainer,
                accentColor = colors.primary,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(124.dp)
                        .background(colors.surface.copy(alpha = 0.45f), CircleShape),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .background(colors.surface.copy(alpha = 0.72f), CircleShape),
                    ) {
                        HopwiseStickerIcon(
                            icon = "map-pin",
                            stickerColor = StickerYellow,
                            iconSize = 46.dp,
                            borderWidth = 7.dp,
                            shadowBlur = 3.dp,
                        )
                    }
                    if (granted) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(30.dp)
                                .background(colors.primary, CircleShape)
                                .border(2.dp, colors.surface, CircleShape),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (canAsk) {
                OnboardingButton(
                    text = stringResource(R.string.onboarding_location_allow),
                    onClick = onAllowLocation,
                )
                TextButton(
                    onClick = onNext,
                    modifier = Modifier.padding(top = spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_location_skip),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            } else {
                OnboardingButton(
                    text = stringResource(R.string.onboarding_continue),
                    onClick = onNext,
                )
            }
        },
    ) {
        OnboardingGroupedCard {
            OnboardingInfoRow(
                icon = R.drawable.ic_smartphone,
                title = stringResource(R.string.onboarding_location_point_open_title),
                body = stringResource(R.string.onboarding_location_point_open),
                tileContainer = colors.primaryContainer,
                tileContent = colors.onPrimaryContainer,
            )
            OnboardingRowDivider()
            OnboardingInfoRow(
                icon = R.drawable.ic_settings,
                title = stringResource(R.string.onboarding_location_point_settings_title),
                body = stringResource(R.string.onboarding_location_point_settings),
                tileContainer = colors.secondaryContainer,
                tileContent = colors.onSecondaryContainer,
            )
        }
    }
}

@Preview(name = "Location Step Light")
@Composable
private fun OnboardingLocationStepPreview() {
    HopwiseTheme(darkTheme = false) {
        OnboardingLocationStepContent(
            granted = false,
            canAsk = true,
            onAllowLocation = {},
            onNext = {},
        )
    }
}
