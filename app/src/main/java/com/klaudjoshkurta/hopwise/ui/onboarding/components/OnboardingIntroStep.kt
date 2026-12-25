package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerGreen
import com.klaudjoshkurta.hopwise.ui.theme.StickerPink
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue

private enum class FeatureTint { Blue, Yellow, Coral }

private data class Feature(
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    val tint: FeatureTint,
)

private val Features = listOf(
    Feature(
        icon = R.drawable.ic_marker_map_pin,
        title = R.string.onboarding_feature_places_title,
        body = R.string.onboarding_feature_places_body,
        tint = FeatureTint.Blue,
    ),
    Feature(
        icon = R.drawable.ic_list_todo,
        title = R.string.onboarding_feature_nearby_title,
        body = R.string.onboarding_feature_nearby_body,
        tint = FeatureTint.Yellow,
    ),
    Feature(
        icon = R.drawable.ic_marker_star,
        title = R.string.onboarding_feature_general_title,
        body = R.string.onboarding_feature_general_body,
        tint = FeatureTint.Coral,
    ),
)

/**
 * The first onboarding step: a warm yellow hero card with Hopwise's signature die-cut stickers,
 * a welcome header, three feature highlights in a grouped card, and "Get started" pinned below.
 */
@Composable
fun OnboardingIntroStep(
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    OnboardingStepScaffold(
        modifier = modifier,
        title = stringResource(R.string.onboarding_intro_title),
        body = stringResource(R.string.onboarding_intro_body),
        hero = {
            OnboardingHeroCard(
                containerColor = colors.secondaryContainer,
                accentColor = colors.secondary,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HopwiseStickerIcon(
                        icon = "heart",
                        stickerColor = StickerGreen,
                        iconSize = 34.dp,
                        borderWidth = 6.dp,
                        shadowBlur = 2.5.dp,
                        modifier = Modifier.offset(y = 10.dp),
                    )
                    HopwiseStickerIcon(
                        icon = "map-pin",
                        stickerColor = StickerSkyBlue,
                        iconSize = 50.dp,
                        borderWidth = 8.dp,
                        shadowBlur = 3.dp,
                        modifier = Modifier.offset(y = (-6).dp),
                    )
                    HopwiseStickerIcon(
                        icon = "star",
                        stickerColor = StickerPink,
                        iconSize = 34.dp,
                        borderWidth = 6.dp,
                        shadowBlur = 2.5.dp,
                        modifier = Modifier.offset(y = 10.dp),
                    )
                }
            }
        },
        bottomBar = {
            OnboardingButton(
                text = stringResource(R.string.onboarding_get_started),
                onClick = onNext,
            )
        },
    ) {
        OnboardingGroupedCard {
            Features.forEachIndexed { index, feature ->
                if (index > 0) OnboardingRowDivider()
                val tileContainer = when (feature.tint) {
                    FeatureTint.Blue -> colors.primaryContainer
                    FeatureTint.Yellow -> colors.secondaryContainer
                    FeatureTint.Coral -> colors.tertiaryContainer
                }
                val tileContent = when (feature.tint) {
                    FeatureTint.Blue -> colors.onPrimaryContainer
                    FeatureTint.Yellow -> colors.onSecondaryContainer
                    FeatureTint.Coral -> colors.onTertiaryContainer
                }
                OnboardingInfoRow(
                    icon = feature.icon,
                    title = stringResource(feature.title),
                    body = stringResource(feature.body),
                    tileContainer = tileContainer,
                    tileContent = tileContent,
                )
            }
        }
    }
}

@Preview(name = "Intro Step Light")
@Composable
private fun OnboardingIntroStepPreview() {
    HopwiseTheme(darkTheme = false) {
        OnboardingIntroStep(onNext = {})
    }
}
