package com.klaudjoshkurta.hopwise.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePrimaryButton
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseTopBar
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileForm
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * "Edit profile", opened from the menu: a back-only top bar over the profile form (avatar preview,
 * name, avatar grid with shuffle), and a Save button pinned to the bottom.
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = HopwiseTheme.spacing

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseTopBar(
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding(),
        ) {
            ProfileForm(
                name = uiState.name,
                onNameChange = viewModel::onNameChange,
                avatarId = uiState.avatarId,
                avatarChoices = uiState.avatarChoices,
                onAvatarSelected = viewModel::onAvatarSelected,
                onShuffleAvatars = viewModel::onShuffleAvatars,
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl, vertical = spacing.sm),
            )
            HopwisePrimaryButton(
                text = stringResource(R.string.profile_save),
                onClick = { viewModel.save(onBack) },
                enabled = uiState.canSave,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(spacing.xl),
            )
        }
    }
}
