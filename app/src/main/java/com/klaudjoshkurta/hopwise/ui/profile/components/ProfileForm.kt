package com.klaudjoshkurta.hopwise.ui.profile.components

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.profile.Avatars

private const val AVATARS_PER_ROW = 4

/** Name field and avatar picker, shared by onboarding and "Edit profile". */
@Composable
fun ProfileForm(
    name: String,
    onNameChange: (String) -> Unit,
    avatarId: String,
    onAvatarSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Column(modifier) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.profile_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.profile_avatar_label),
            style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(12.dp))
        ProfileAvatarPicker(selectedId = avatarId, onSelect = onAvatarSelected)
    }
}

/** Avatars in rows of four; the selected one gets a ring. Works as a radio group for TalkBack. */
@Composable
private fun ProfileAvatarPicker(selectedId: String, onSelect: (String) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.selectableGroup(),
    ) {
        Avatars.chunked(AVATARS_PER_ROW).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { index, avatar ->
                    val selected = avatar.id == selectedId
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
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(avatar.id) })
                            .semantics { contentDescription = description },
                    ) {
                        ProfileAvatarImage(avatarId = avatar.id, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
