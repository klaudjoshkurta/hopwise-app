package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R

/**
 * Progress indicator across the active onboarding steps: the current step expands into a pill,
 * completed steps stay softly tinted, and upcoming steps remain muted.
 */
@Composable
fun OnboardingStepDots(
    currentIndex: Int,
    stepCount: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.onboarding_step, currentIndex + 1, stepCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        repeat(stepCount) { index ->
            val isCurrent = index == currentIndex
            val isCompleted = index < currentIndex
            val width by animateDpAsState(
                targetValue = if (isCurrent) 28.dp else 8.dp,
                label = "stepDotWidth",
            )
            val color by animateColorAsState(
                targetValue = when {
                    isCurrent -> colors.primary
                    isCompleted -> colors.primary.copy(alpha = 0.35f)
                    else -> colors.outlineVariant
                },
                label = "stepDotColor",
            )
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .background(color, CircleShape),
            )
        }
    }
}
