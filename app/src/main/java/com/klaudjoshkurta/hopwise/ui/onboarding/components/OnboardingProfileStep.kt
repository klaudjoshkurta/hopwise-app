package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.AppIconButton
import com.klaudjoshkurta.hopwise.ui.onboarding.OnboardingStep
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileForm

/**
 * The last onboarding step: back and the step dots on top, a bold title, the shared
 * [ProfileForm], and "Done" pinned at the bottom (above the keyboard). "Done" is enabled once
 * [canFinish] (a non-blank name, not already saving).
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 20.dp, top = 4.dp),
        ) {
            AppIconButton(
                icon = R.drawable.ic_arrow_left,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            OnboardingStepDots(current = OnboardingStep.Profile)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.profile_create_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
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
        OnboardingButton(
            text = stringResource(R.string.profile_done),
            onClick = onFinish,
            enabled = canFinish,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
        )
    }
}
