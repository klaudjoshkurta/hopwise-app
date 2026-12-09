package com.klaudjoshkurta.hopwise.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileForm

/**
 * "Edit profile", opened from the menu: change the name or avatar picked during onboarding. Save
 * stays disabled while the name is blank, and goes back once the profile is stored.
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    AppScreen(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.profile_edit),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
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
                name = viewModel.name,
                onNameChange = viewModel::onNameChange,
                avatarId = viewModel.avatarId,
                onAvatarSelected = viewModel::onAvatarSelected,
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            )
            Button(
                onClick = { viewModel.save(onBack) },
                enabled = viewModel.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.profile_save))
            }
        }
    }
}
