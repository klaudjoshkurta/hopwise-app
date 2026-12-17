package com.klaudjoshkurta.hopwise.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.klaudjoshkurta.hopwise.BuildConfig
import com.klaudjoshkurta.hopwise.ui.helper.GoogleIdTokenResult
import com.klaudjoshkurta.hopwise.ui.helper.requestGoogleIdToken
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.isFinished) {
        if (state.isFinished) onFinished()
    }

    OnboardingContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onAvatarSelected = viewModel::onAvatarSelected,
        onShuffleAvatars = viewModel::shuffleAvatars,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onEmailSubmit = viewModel::onEmailSubmit,
        onModeChange = viewModel::onModeChange,
        onGoogleClick = {
            scope.launch {
                when (val result = requestGoogleIdToken(context, BuildConfig.GOOGLE_WEB_CLIENT_ID)) {
                    is GoogleIdTokenResult.Success -> viewModel.onGoogleIdToken(result.idToken, result.rawNonce)
                    GoogleIdTokenResult.Cancelled -> Unit
                    is GoogleIdTokenResult.Failure -> viewModel.onGoogleFailed(result.message)
                }
            }
        },
    )
}

@Composable
private fun OnboardingContent(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onAvatarSelected: (String) -> Unit,
    onShuffleAvatars: () -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onEmailSubmit: () -> Unit,
    onModeChange: (AuthMode) -> Unit,
    onGoogleClick: () -> Unit,
) {
    val isSignUp = state.mode == AuthMode.SignUp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = if (isSignUp) "Create your profile" else "Welcome back",
            style = MaterialTheme.typography.headlineMedium,
        )

        if (isSignUp) {
            Text("Pick an avatar", style = MaterialTheme.typography.titleMedium)
            AvatarChoices(
                options = state.avatarOptions,
                selectedSeed = state.avatarSeed,
                enabled = !state.isLoading,
                onSelect = onAvatarSelected,
            )
            TextButton(
                onClick = onShuffleAvatars,
                enabled = !state.isLoading,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Shuffle avatars") }

            OutlinedTextField(
                value = state.displayName,
                onValueChange = onNameChange,
                label = { Text("Your name") },
                singleLine = true,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            enabled = !state.isLoading,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onEmailSubmit() }),
            supportingText = { if (isSignUp) Text("At least 6 characters") },
            modifier = Modifier.fillMaxWidth(),
        )

        state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.infoMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        Button(
            onClick = onEmailSubmit,
            enabled = state.canSubmitEmail,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(if (isSignUp) "Create account with email" else "Log in with email")
            }
        }
        OutlinedButton(
            onClick = onGoogleClick,
            enabled = state.canUseGoogle,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Continue with Google")
        }
        TextButton(
            onClick = { onModeChange(if (isSignUp) AuthMode.LogIn else AuthMode.SignUp) },
            enabled = !state.isLoading,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(if (isSignUp) "I already have an account" else "New here? Create a profile")
        }
    }
}

@Composable
private fun AvatarChoices(
    options: List<AvatarOption>,
    selectedSeed: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option.seed == selectedSeed
            AsyncImage(
                model = option.url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable(enabled = enabled, role = Role.RadioButton) { onSelect(option.seed) }
                    .semantics {
                        contentDescription = "Avatar ${index + 1}"
                        selected = isSelected
                    },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingContentPreview() {
    HopwiseTheme {
        OnboardingContent(
            state = OnboardingUiState(
                mode = AuthMode.SignUp,
                displayName = "Alex",
                avatarSeed = "avatar-1",
                avatarOptions = List(6) { index ->
                    val seed = "avatar-${index + 1}"
                    AvatarOption(seed = seed, url = "")
                },
                email = "alex@example.com",
                password = "password123",
            ),
            onNameChange = {},
            onAvatarSelected = {},
            onShuffleAvatars = {},
            onEmailChange = {},
            onPasswordChange = {},
            onEmailSubmit = {},
            onModeChange = {},
            onGoogleClick = {},
        )
    }
}