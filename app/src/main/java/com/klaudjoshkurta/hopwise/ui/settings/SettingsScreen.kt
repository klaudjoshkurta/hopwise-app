package com.klaudjoshkurta.hopwise.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.SkeletonList
import com.klaudjoshkurta.hopwise.ui.settings.components.SettingsLanguageOption
import com.klaudjoshkurta.hopwise.ui.settings.components.SettingsSection
import com.klaudjoshkurta.hopwise.ui.settings.components.SettingsThemeOption

/**
 * Appearance and language. The theme is three tiles side by side (follow the system, light, dark);
 * languages are a card of rows with a check mark on the chosen one. Changes are saved straight
 * away and applied app-wide by MainActivity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    // The bar stays the same colour whether or not the content is scrolled under it.
    val barColors = TopAppBarDefaults.largeTopAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surface,
    )

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_settings), modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = stringResource(R.string.cd_back))
                        }
                    }
                },
                colors = barColors,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        when (val current = state) {
            SettingsUiState.Loading -> SkeletonList(stringResource(R.string.loading), Modifier.padding(padding), rows = 3)
            is SettingsUiState.Content -> Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding(),
            ) {
                SettingsSection(
                    title = stringResource(R.string.settings_appearance),
                    description = stringResource(R.string.settings_appearance_description),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            SettingsThemeOption(
                                icon = mode.iconRes(),
                                label = stringResource(mode.labelRes()),
                                selected = current.themeMode == mode,
                                onClick = { viewModel.onSelectThemeMode(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                SettingsSection(
                    title = stringResource(R.string.settings_language),
                    description = stringResource(R.string.settings_language_description),
                ) {
                    val shape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
                            .selectableGroup(),
                    ) {
                        AppLanguage.entries.forEachIndexed { index, language ->
                            if (index > 0) DashedDivider()
                            SettingsLanguageOption(
                                label = stringResource(language.labelRes()),
                                selected = current.language == language,
                                onClick = { viewModel.onSelectLanguage(language) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The label shown for each theme option. */
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** The icon on each theme tile. */
@DrawableRes
private fun ThemeMode.iconRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.drawable.ic_smartphone
    ThemeMode.LIGHT -> R.drawable.ic_sun
    ThemeMode.DARK -> R.drawable.ic_moon
}

/** The label shown for each language option. */
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.GREEK -> R.string.language_greek
}
