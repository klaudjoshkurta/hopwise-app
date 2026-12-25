package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePrimaryButton

/** The full-width button at the bottom of each onboarding step, delegating to [HopwisePrimaryButton]. */
@Composable
fun OnboardingButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    HopwisePrimaryButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
}
