package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileAvatarImage

/** Outer size of the round action buttons inside the Home sheet header. */
val HomeSheetActionSize = 40.dp

private val AvatarBorder = 1.dp

/**
 * The user's avatar inside the Home sheet header. Opens the menu (profile, todos, settings, about).
 */
@Composable
fun HomeAvatarButton(avatarId: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_menu)
    ProfileAvatarImage(
        avatarId = avatarId,
        size = HomeSheetActionSize - AvatarBorder * 2,
        modifier = modifier
            .border(AvatarBorder, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(AvatarBorder)
            .clip(CircleShape)
            .clickable(onClick = onClick, role = Role.Button)
            .semantics { contentDescription = description },
    )
}
