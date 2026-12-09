package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.AppIconButton
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingStep
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileForm

/**
 * The last onboarding step: create the local profile with the shared [ProfileForm]. "Done" is
 * enabled once [canFinish] (a non-blank name, not already saving).
 */
@Composable
fun OnboardingProfileStep(
    name: String,
    onNameChange: (String) -> Unit,
    avatarId: String,
    avatarChoices: List<String>,
    onAvatarSelected: (String) -> Unit,
    onShuffleAvatars: () -> Unit,
    canFinish: Boolean,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
    ) {
        AppIconButton(
            icon = R.drawable.ic_arrow_left,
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
                avatarChoices = avatarChoices,
                onAvatarSelected = onAvatarSelected,
                onShuffleAvatars = onShuffleAvatars,
            )
            Spacer(Modifier.height(24.dp))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            OnboardingStepDots(current = OnboardingStep.Profile)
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
