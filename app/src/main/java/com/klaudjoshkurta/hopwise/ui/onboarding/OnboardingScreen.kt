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
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingIntroStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingProfileStep
import com.klaudjoshkurta.hopwise.ui.profile.ProfileViewModel

/**
 * First launch: a short intro, then a local-only profile (name and avatar). Steps slide in from
 * the side they come from; system back on the profile step returns to the intro. Uses the same
 * [ProfileViewModel] as "Edit profile", so no onboarding-specific ViewModel is needed.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.Intro) }
    BackHandler(enabled = step == OnboardingStep.Profile) { step = OnboardingStep.Intro }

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
                OnboardingStep.Intro -> OnboardingIntroStep(onNext = { step = OnboardingStep.Profile })
                OnboardingStep.Profile -> OnboardingProfileStep(
                    name = viewModel.name,
                    onNameChange = viewModel::onNameChange,
                    avatarId = viewModel.avatarId,
                    avatarChoices = viewModel.avatarChoices,
                    onAvatarSelected = viewModel::onAvatarSelected,
                    onShuffleAvatars = viewModel::onShuffleAvatars,
                    canFinish = viewModel.canSave,
                    onBack = { step = OnboardingStep.Intro },
                    onFinish = { viewModel.save(onFinished) },
                )
            }
        }
    }
}
