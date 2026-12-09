package com.klaudjoshkurta.hopwise.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppIconButton
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.profile.ProfileForm
import com.klaudjoshkurta.hopwise.ui.profile.ProfileViewModel

private const val STEP_INTRO = 0
private const val STEP_PROFILE = 1
private const val STEP_COUNT = 2

/** First launch: a short intro, then a local-only profile (name and avatar). */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableIntStateOf(STEP_INTRO) }
    BackHandler(enabled = step == STEP_PROFILE) { step = STEP_INTRO }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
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
                STEP_INTRO -> IntroStep(onNext = { step = STEP_PROFILE })
                else -> ProfileStep(
                    name = viewModel.name,
                    onNameChange = viewModel::onNameChange,
                    avatarId = viewModel.avatarId,
                    onAvatarSelected = viewModel::onAvatarSelected,
                    canFinish = viewModel.canSave,
                    onBack = { step = STEP_INTRO },
                    onFinish = { viewModel.save(onFinished) },
                )
            }
        }
    }
}

@Composable
private fun IntroStep(onNext: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Image(
            painter = painterResource(R.drawable.img_onboarding_bus),
            contentDescription = null,
            modifier = Modifier.size(240.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.onboarding_intro_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_intro_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        StepDots(current = STEP_INTRO)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.onboarding_get_started))
        }
    }
}

@Composable
private fun ProfileStep(
    name: String,
    onNameChange: (String) -> Unit,
    avatarId: String,
    onAvatarSelected: (String) -> Unit,
    canFinish: Boolean,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
    ) {
        AppIconButton(
            icon = HopwiseIcons.Back,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBack,
            modifier = Modifier.padding(4.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_create_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.profile_create_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            ProfileForm(
                name = name,
                onNameChange = onNameChange,
                avatarId = avatarId,
                onAvatarSelected = onAvatarSelected,
            )
            Spacer(Modifier.height(24.dp))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            StepDots(current = STEP_PROFILE)
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onFinish,
                enabled = canFinish,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(stringResource(R.string.profile_done))
            }
        }
    }
}

/** Which step we're on, as dots. Read out as "Step 1 of 2". */
@Composable
private fun StepDots(current: Int) {
    val description = stringResource(R.string.onboarding_step, current + 1, STEP_COUNT)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        repeat(STEP_COUNT) { index ->
            val active = index == current
            Box(
                Modifier
                    .height(8.dp)
                    .width(if (active) 24.dp else 8.dp)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
            )
        }
    }
}
