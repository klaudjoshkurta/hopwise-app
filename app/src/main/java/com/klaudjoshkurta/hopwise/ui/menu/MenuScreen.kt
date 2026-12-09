package com.klaudjoshkurta.hopwise.ui.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuDivider
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuItem
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuItemTint
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuProfileHeader

/**
 * The menu, opened from the avatar on Home: who you are (with "Edit profile"), then links to
 * Lines, Settings and About.
 */
@Composable
fun MenuScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenLines: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MenuViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()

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
            MenuProfileHeader(profile, onEditProfile)
            Spacer(Modifier.height(16.dp))
            MenuItem(
                icon = HopwiseIcons.BusFront,
                label = stringResource(R.string.nav_lines),
                subtitle = stringResource(R.string.menu_lines_subtitle),
                tint = MenuItemTint.Yellow,
                onClick = onOpenLines,
            )
            MenuDivider()
            MenuItem(
                icon = HopwiseIcons.Settings,
                label = stringResource(R.string.nav_settings),
                subtitle = stringResource(R.string.menu_settings_subtitle),
                tint = MenuItemTint.Blue,
                onClick = onOpenSettings,
            )
            MenuDivider()
            MenuItem(
                icon = HopwiseIcons.Info,
                label = stringResource(R.string.nav_about),
                subtitle = stringResource(R.string.menu_about_subtitle),
                tint = MenuItemTint.Coral,
                onClick = onOpenAbout,
            )
        }
    }
}
