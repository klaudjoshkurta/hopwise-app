package com.klaudjoshkurta.hopwise.ui.profile.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R

private const val AVATARS_PER_ROW = 4

/** Size of the large preview of the chosen avatar at the top of the form. */
private val PreviewSize = 120.dp

/**
 * The profile form, shared by onboarding and "Edit profile": a large preview of the chosen avatar,
 * the name field, then a grid of [avatarChoices] with a shuffle button that offers new ones.
 */
@Composable
fun ProfileForm(
    name: String,
    onNameChange: (String) -> Unit,
    avatarId: String,
    avatarChoices: List<String>,
    onAvatarSelected: (String) -> Unit,
    onShuffleAvatars: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier) {
        Crossfade(
            targetState = avatarId,
            label = "avatarPreview",
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { id ->
            ProfileAvatarImage(
                avatarId = id,
                size = PreviewSize,
                modifier = Modifier
                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(6.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        TextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.profile_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = container,
                unfocusedContainerColor = container,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.profile_avatar_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            val shuffleDescription = stringResource(R.string.profile_shuffle_description)
            FilledTonalButton(
                onClick = onShuffleAvatars,
                modifier = Modifier.semantics { contentDescription = shuffleDescription },
            ) {
                Icon(painterResource(R.drawable.ic_shuffle), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.profile_shuffle))
            }
        }
        Spacer(Modifier.height(16.dp))
        ProfileAvatarPicker(choices = avatarChoices, selectedId = avatarId, onSelect = onAvatarSelected)
    }
}

/** Avatars in rows of four; the selected one gets a ring. Works as a radio group for TalkBack. */
@Composable
private fun ProfileAvatarPicker(choices: List<String>, selectedId: String, onSelect: (String) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.selectableGroup(),
    ) {
        choices.chunked(AVATARS_PER_ROW).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { index, seed ->
                    val selected = seed == selectedId
                    val number = rowIndex * AVATARS_PER_ROW + index + 1
                    val description = stringResource(R.string.cd_avatar, number)
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .border(
                                width = 3.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape,
                            )
                            .padding(5.dp)
                            .clip(CircleShape)
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(seed) })
                            .semantics { contentDescription = description },
                    ) {
                        ProfileAvatarImage(avatarId = seed, modifier = Modifier.fillMaxSize())
                    }
                }
                // Keep the last row's avatars the same size as the others.
                repeat(AVATARS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
