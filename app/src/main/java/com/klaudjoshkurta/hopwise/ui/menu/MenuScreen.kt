package com.klaudjoshkurta.hopwise.ui.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseTopBar
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuDivider
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuGroup
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuItem
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuItemTint
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuProfileCard
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * The menu, opened from the avatar on Home: a tinted profile card (tap it to edit the profile),
 * then Todos, Tips & Tricks, Settings and About grouped in a rounded card.
 */
@Composable
fun MenuScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenTodos: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MenuViewModel = hiltViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val spacing = HopwiseTheme.spacing

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseTopBar(
                title = stringResource(R.string.cd_menu),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = spacing.xl, vertical = spacing.sm),
        ) {
            MenuProfileCard(profile = profile, onEditProfile = onEditProfile)
            Spacer(Modifier.height(spacing.xl))
            MenuGroup {
                MenuItem(
                    icon = R.drawable.ic_list_todo,
                    label = stringResource(R.string.nav_todos),
                    subtitle = stringResource(R.string.menu_todos_subtitle),
                    tint = MenuItemTint.Yellow,
                    onClick = onOpenTodos,
                )
                MenuDivider()
                MenuItem(
                    icon = R.drawable.ic_lightbulb,
                    label = stringResource(R.string.nav_tips_tricks),
                    subtitle = stringResource(R.string.menu_tips_subtitle),
                    tint = MenuItemTint.Coral,
                    onClick = onOpenTips,
                )
                MenuDivider()
                MenuItem(
                    icon = R.drawable.ic_settings,
                    label = stringResource(R.string.nav_settings),
                    subtitle = stringResource(R.string.menu_settings_subtitle),
                    tint = MenuItemTint.Blue,
                    onClick = onOpenSettings,
                )
                MenuDivider()
                MenuItem(
                    icon = R.drawable.ic_info,
                    label = stringResource(R.string.nav_about),
                    subtitle = stringResource(R.string.menu_about_subtitle),
                    tint = MenuItemTint.Neutral,
                    onClick = onOpenAbout,
                )
            }
        }
    }
}
