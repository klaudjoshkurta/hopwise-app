package com.klaudjoshkurta.hopwise.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingIntroStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingLocationStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingProfileStep

/**
 * First launch: a short intro, then the location permission (allow or skip), then a local-only
 * profile (name and avatar). Backed by its own dedicated [OnboardingViewModel].
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableStateOf(OnboardingStep.Intro) }
    BackHandler(enabled = step != OnboardingStep.Intro) { step = OnboardingStep.entries[step.ordinal - 1] }
    // Whatever the user answers in the system dialog, move on to the profile.
    val permission = rememberLocationPermissionState { step = OnboardingStep.Profile }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState > initialState
                slideInHorizontally { if (forward) it else -it } togetherWith
                    slideOutHorizontally { if (forward) -it else it }
            },
            label = "onboardingStep",
        ) { current ->
            when (current) {
                OnboardingStep.Intro -> OnboardingIntroStep(onNext = { step = OnboardingStep.Location })
                OnboardingStep.Location -> OnboardingLocationStep(
                    permission = permission,
                    onBack = { step = OnboardingStep.Intro },
                    onNext = { step = OnboardingStep.Profile },
                )
                OnboardingStep.Profile -> OnboardingProfileStep(
                    name = uiState.name,
                    onNameChange = viewModel::onNameChange,
                    avatarId = uiState.avatarId,
                    avatarChoices = uiState.avatarChoices,
                    onAvatarSelected = viewModel::onAvatarSelected,
                    onShuffleAvatars = viewModel::onShuffleAvatars,
                    canFinish = uiState.canFinish,
                    onBack = { step = OnboardingStep.Location },
                    onFinish = { viewModel.finish(onFinished) },
                )
            }
        }
    }
}
