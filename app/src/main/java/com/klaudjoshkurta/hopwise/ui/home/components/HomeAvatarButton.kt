package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.profile.components.ProfileAvatarImage

private val AvatarButtonSize = 44.dp

/**
 * The user's avatar in a white ring with a soft shadow, floating over the map. Opens the menu
 * (profile, lines, settings, about).
 */
@Composable
fun HomeAvatarButton(avatarId: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.cd_menu)
    ProfileAvatarImage(
        avatarId = avatarId,
        size = AvatarButtonSize,
        modifier = modifier
            .shadow(4.dp, CircleShape)
            .background(Color.White, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick, role = Role.Button)
            .semantics { contentDescription = description },
    )
}
