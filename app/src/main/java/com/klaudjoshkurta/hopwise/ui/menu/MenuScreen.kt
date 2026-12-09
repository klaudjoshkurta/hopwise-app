package com.klaudjoshkurta.hopwise.ui.menu

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.ui.profile.AvatarImage
import com.klaudjoshkurta.hopwise.ui.stops.DashedDivider

/** The menu: who you are (with "Edit profile"), then links to Lines, Settings and About. */
@Composable
fun MenuScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenLines: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: MenuViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    MenuContent(profile, onBack, onEditProfile, onOpenLines, onOpenSettings, onOpenAbout)
}

@Composable
fun MenuContent(
    profile: UserProfile?,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenLines: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScreen(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.cd_menu),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            ProfileHeader(profile, onEditProfile)
            Spacer(Modifier.height(16.dp))
            MenuItem(
                icon = HopwiseIcons.BusFront,
                label = stringResource(R.string.nav_lines),
                subtitle = stringResource(R.string.menu_lines_subtitle),
                tint = MenuTint.Yellow,
                onClick = onOpenLines,
            )
            MenuDivider()
            MenuItem(
                icon = HopwiseIcons.Settings,
                label = stringResource(R.string.nav_settings),
                subtitle = stringResource(R.string.menu_settings_subtitle),
                tint = MenuTint.Blue,
                onClick = onOpenSettings,
            )
            MenuDivider()
            MenuItem(
                icon = HopwiseIcons.Info,
                label = stringResource(R.string.nav_about),
                subtitle = stringResource(R.string.menu_about_subtitle),
                tint = MenuTint.Coral,
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun ProfileHeader(profile: UserProfile?, onEditProfile: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        AvatarImage(avatarId = profile?.avatarId, size = 96.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = profile?.name.orEmpty(),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onEditProfile, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
            Icon(
                painter = painterResource(HopwiseIcons.Pencil),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.profile_edit))
        }
    }
}

/** Which palette colour a menu icon sits on. */
private enum class MenuTint { Yellow, Blue, Coral }

/** Edge to edge, 2dp, dashed: only ever placed between items. */
@Composable
private fun MenuDivider() {
    DashedDivider(thickness = 2.dp, inset = 0.dp)
}

/** An icon on a soft coloured square, a title with a one-line subtitle, and a chevron. */
@Composable
private fun MenuItem(
    @DrawableRes icon: Int,
    label: String,
    subtitle: String,
    tint: MenuTint,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (tint) {
        MenuTint.Yellow -> colors.secondaryContainer to colors.onSecondaryContainer
        MenuTint.Blue -> colors.primaryContainer to colors.onPrimaryContainer
        MenuTint.Coral -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(container, RoundedCornerShape(14.dp)),
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            painter = painterResource(HopwiseIcons.ChevronRight),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
