package com.klaudjoshkurta.hopwise.ui.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuDivider
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuGroup
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuItem
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuItemTint
import com.klaudjoshkurta.hopwise.ui.menu.components.MenuProfileCard

/**
 * The menu, opened from the avatar on Home: a tinted profile card (tap it to edit the profile),
 * then Lines, Settings and About grouped in a rounded card.
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.cd_menu), modifier = Modifier.semantics { heading() })
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            MenuProfileCard(profile = profile, onEditProfile = onEditProfile)
            Spacer(Modifier.height(20.dp))
            MenuGroup {
                MenuItem(
                    icon = R.drawable.ic_bus_front,
                    label = stringResource(R.string.nav_lines),
                    subtitle = stringResource(R.string.menu_lines_subtitle),
                    tint = MenuItemTint.Yellow,
                    onClick = onOpenLines,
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
                    tint = MenuItemTint.Coral,
                    onClick = onOpenAbout,
                )
            }
        }
    }
}
