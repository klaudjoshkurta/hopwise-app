package com.klaudjoshkurta.hopwise.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.consent.ConsentStepContent
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingIntroStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingLocationStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingProfileStep
import com.klaudjoshkurta.hopwise.ui.onboarding.components.OnboardingTopBar

/**
 * First launch flow: Welcome intro first, then Location permission, then Privacy consent (when
 * still needed), then the local-only Profile. A single persistent [OnboardingTopBar] stays
 * anchored while step content slides horizontally beneath it.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    includeConsent: Boolean = true,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val steps = remember(includeConsent) {
        if (includeConsent) {
            listOf(
                OnboardingStep.Intro,
                OnboardingStep.Location,
                OnboardingStep.Consent,
                OnboardingStep.Profile,
            )
        } else {
            listOf(
                OnboardingStep.Intro,
                OnboardingStep.Location,
                OnboardingStep.Profile,
            )
        }
    }
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeIndex]

    val goNext: () -> Unit = {
        if (safeIndex < steps.lastIndex) stepIndex = safeIndex + 1
    }
    val goBack: () -> Unit = {
        if (safeIndex > 0) stepIndex = safeIndex - 1
    }

    BackHandler(enabled = safeIndex > 0, onBack = goBack)

    // Whatever the user answers in the system location dialog, advance to the next step.
    val permission = rememberLocationPermissionState {
        if (steps[stepIndex.coerceIn(0, steps.lastIndex)] == OnboardingStep.Location) {
            goNext()
        }
    }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize()) {
            OnboardingTopBar(
                stepIndex = safeIndex,
                stepCount = steps.size,
                showBack = safeIndex > 0,
                onBack = goBack,
            )
            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val spec = tween<androidx.compose.ui.unit.IntOffset>(
                        durationMillis = STEP_TRANSITION_MILLIS,
                        easing = FastOutSlowInEasing,
                    )
                    val fadeSpec = tween<Float>(
                        durationMillis = STEP_TRANSITION_MILLIS,
                        easing = FastOutSlowInEasing,
                    )
                    (slideInHorizontally(spec) { if (forward) it else -it } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(spec) { if (forward) -it / 3 else it / 3 } + fadeOut(fadeSpec))
                },
                label = "onboardingStep",
            ) { step ->
                when (step) {
                    OnboardingStep.Intro -> OnboardingIntroStep(onNext = goNext)
                    OnboardingStep.Location -> OnboardingLocationStep(
                        permission = permission,
                        onNext = goNext,
                    )
                    OnboardingStep.Consent -> ConsentStepContent(
                        usageStatistics = uiState.usageStatistics,
                        onUsageStatisticsChange = viewModel::onUsageStatisticsChange,
                        crashReports = uiState.crashReports,
                        onCrashReportsChange = viewModel::onCrashReportsChange,
                        enabled = !uiState.isSavingConsent,
                        onSave = {
                            viewModel.saveConsent(
                                usageStatistics = uiState.usageStatistics,
                                crashReports = uiState.crashReports,
                                onSaved = goNext,
                            )
                        },
                        onRejectAll = {
                            viewModel.saveConsent(
                                usageStatistics = false,
                                crashReports = false,
                                onSaved = goNext,
                            )
                        },
                        onAcceptAll = {
                            viewModel.saveConsent(
                                usageStatistics = true,
                                crashReports = true,
                                onSaved = goNext,
                            )
                        },
                    )
                    OnboardingStep.Profile -> OnboardingProfileStep(
                        name = uiState.name,
                        onNameChange = viewModel::onNameChange,
                        avatarId = uiState.avatarId,
                        avatarChoices = uiState.avatarChoices,
                        onAvatarSelected = viewModel::onAvatarSelected,
                        onShuffleAvatars = viewModel::onShuffleAvatars,
                        canFinish = uiState.canFinish,
                        onFinish = { viewModel.finish(onFinished) },
                    )
                }
            }
        }
    }
}

private const val STEP_TRANSITION_MILLIS = 300
