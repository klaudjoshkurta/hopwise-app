package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileForm
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * The final onboarding step: header, the shared [ProfileForm] (avatar preview, name, avatar
 * grid), and "Done" pinned above the keyboard/navigation bar.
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
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingStepScaffold(
        modifier = modifier,
        title = stringResource(R.string.profile_create_title),
        body = stringResource(R.string.profile_create_body),
        bottomBar = {
            OnboardingButton(
                text = stringResource(R.string.profile_done),
                onClick = onFinish,
                enabled = canFinish,
            )
        },
    ) {
        ProfileForm(
            name = name,
            onNameChange = onNameChange,
            avatarId = avatarId,
            avatarChoices = avatarChoices,
            onAvatarSelected = onAvatarSelected,
            onShuffleAvatars = onShuffleAvatars,
        )
    }
}

@Preview(name = "Profile Step Light")
@Composable
private fun OnboardingProfileStepPreview() {
    HopwiseTheme(darkTheme = false) {
        OnboardingProfileStep(
            name = "Alex",
            onNameChange = {},
            avatarId = "seed1",
            avatarChoices = List(8) { "seed${it + 1}" },
            onAvatarSelected = {},
            onShuffleAvatars = {},
            canFinish = true,
            onFinish = {},
        )
    }
}
