package com.klaudjoshkurta.hopwise.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseLargeTopBar
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePrimaryButton
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileForm
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * "Edit profile", opened from the menu: a large title over the profile form (avatar preview, name,
 * avatar grid with shuffle), and a Save button pinned to the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val spacing = HopwiseTheme.spacing

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseLargeTopBar(
                title = stringResource(R.string.profile_edit),
                scrollBehavior = scrollBehavior,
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
