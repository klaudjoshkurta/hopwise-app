package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingStep

private data class Feature(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val body: Int)

private val Features = listOf(
    Feature(R.drawable.ic_bus, R.string.onboarding_feature_live_title, R.string.onboarding_feature_live_body),
    Feature(R.drawable.ic_location, R.string.onboarding_feature_map_title, R.string.onboarding_feature_map_body),
    Feature(R.drawable.ic_star, R.string.onboarding_feature_favorites_title, R.string.onboarding_feature_favorites_body),
)

/**
 * The first onboarding step: the bus on a big yellow card (with the step dots), a bold welcome,
 * three things Hopwise does, and "Get started" pinned at the bottom. The middle scrolls on short
 * screens.
 */
@Composable
fun OnboardingIntroStep(onNext: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(colors.secondaryContainer, RoundedCornerShape(32.dp)),
            ) {
                OnboardingStepDots(
                    current = OnboardingStep.Intro,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(20.dp),
                )
                Image(
                    painter = painterResource(R.drawable.img_onboarding_bus),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(200.dp),
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.onboarding_intro_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_intro_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Features.forEach { feature ->
                FeatureRow(feature)
                Spacer(Modifier.height(16.dp))
            }
        }
        OnboardingButton(
            text = stringResource(R.string.onboarding_get_started),
            onClick = onNext,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        )
    }
}

/** An icon on a soft blue square, a title, and one line of explanation. */
@Composable
private fun FeatureRow(feature: Feature, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .background(colors.primaryContainer, RoundedCornerShape(16.dp)),
        ) {
            Icon(
                painter = painterResource(feature.icon),
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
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
