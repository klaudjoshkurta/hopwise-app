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
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingIntroStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingLocationStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingProfileStep
import com.klaudjoshkurta.hopwise.ui.profile.ProfileViewModel

/**
 * First launch: a short intro, then the location permission (allow or skip), then a local-only
 * profile (name and avatar). Steps slide in from the side they come from; system back returns to
 * the previous step. Uses the same [ProfileViewModel] as "Edit profile", so no onboarding-specific
 * ViewModel is needed.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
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
                    name = viewModel.name,
                    onNameChange = viewModel::onNameChange,
                    avatarId = viewModel.avatarId,
                    avatarChoices = viewModel.avatarChoices,
                    onAvatarSelected = viewModel::onAvatarSelected,
                    onShuffleAvatars = viewModel::onShuffleAvatars,
                    canFinish = viewModel.canSave,
                    onBack = { step = OnboardingStep.Location },
                    onFinish = { viewModel.save(onFinished) },
                )
            }
        }
    }
}
