package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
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

/** Outer size of the round action buttons inside the Home sheet header pill. */
val HomeSheetActionSize = 40.dp

/**
 * The user's round avatar shown inside the Home sheet header pill. When [onClick] is null, the
 * enclosing header row handles the click and accessibility semantics.
 */
@Composable
fun HomeAvatarButton(
    avatarId: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val description = stringResource(R.string.cd_menu)
    val interactive = if (onClick != null) {
        Modifier
            .clickable(onClick = onClick, role = Role.Button)
            .semantics { contentDescription = description }
    } else {
        Modifier
    }
    ProfileAvatarImage(
        avatarId = avatarId,
        size = HomeSheetActionSize,
        modifier = modifier
            .clip(CircleShape)
            .then(interactive),
    )
}
