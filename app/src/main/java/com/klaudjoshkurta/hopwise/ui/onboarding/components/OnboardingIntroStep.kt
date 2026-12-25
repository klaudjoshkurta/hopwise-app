package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingStep
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerGreen
import com.klaudjoshkurta.hopwise.ui.theme.StickerPink
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue

private data class Feature(@param:DrawableRes val icon: Int, @param:StringRes val title: Int, @param:StringRes val body: Int)

private val Features = listOf(
    Feature(R.drawable.ic_marker_map_pin, R.string.onboarding_feature_places_title, R.string.onboarding_feature_places_body),
    Feature(R.drawable.ic_list_todo, R.string.onboarding_feature_nearby_title, R.string.onboarding_feature_nearby_body),
    Feature(R.drawable.ic_marker_star, R.string.onboarding_feature_general_title, R.string.onboarding_feature_general_body),
)

/**
 * The first onboarding step: a cluster of sticker markers on a warm yellow card (with the step
 * dots), a bold welcome, three things Hopwise does, and "Get started" pinned at the bottom.
 */
@Composable
fun OnboardingIntroStep(onNext: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    Column(
        modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(colors.secondaryContainer, MaterialTheme.shapes.extraLarge),
            ) {
                OnboardingStepDots(
                    current = OnboardingStep.Intro,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(spacing.xl),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.Center).padding(top = spacing.md),
                ) {
                    HopwiseStickerIcon(
                        icon = "heart",
                        stickerColor = StickerGreen,
                        iconSize = 36.dp,
                        borderWidth = 6.dp,
                        shadowBlur = 2.5.dp,
                        modifier = Modifier.offset(y = 10.dp),
                    )
                    HopwiseStickerIcon(
                        icon = "map-pin",
                        stickerColor = StickerSkyBlue,
                        iconSize = 52.dp,
                        borderWidth = 8.dp,
                        shadowBlur = 3.dp,
                        modifier = Modifier.offset(y = (-6).dp),
                    )
                    HopwiseStickerIcon(
                        icon = "star",
                        stickerColor = StickerPink,
                        iconSize = 36.dp,
                        borderWidth = 6.dp,
                        shadowBlur = 2.5.dp,
                        modifier = Modifier.offset(y = 10.dp),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.onboarding_intro_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(spacing.sm))
            Text(
                text = stringResource(R.string.onboarding_intro_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(spacing.xxl))
            Features.forEach { feature ->
                FeatureRow(feature)
                Spacer(Modifier.height(spacing.lg))
            }
        }
        OnboardingButton(
            text = stringResource(R.string.onboarding_get_started),
            onClick = onNext,
            modifier = Modifier.padding(start = spacing.xl, end = spacing.xl, top = spacing.sm, bottom = spacing.xl),
        )
    }
}

@Composable
private fun FeatureRow(feature: Feature, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .background(colors.primaryContainer, MaterialTheme.shapes.medium),
        ) {
            Icon(
                painter = painterResource(feature.icon),
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(spacing.lg))
        Column(Modifier.weight(1f)) {
            Text(stringResource(feature.title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(feature.body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}
