package com.klaudjoshkurta.hopwise.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppRadioRow
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode

/** Appearance (light, dark or auto) and language. About now has its own screen. */
@Composable
fun SettingsScreen(onBack: (() -> Unit)? = null, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(state, viewModel::onSelectLanguage, viewModel::onSelectThemeMode, onBack = onBack)
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    AppScreen(modifier = modifier, topBar = {
        AppTopBar(stringResource(R.string.nav_settings), onBack = onBack, backContentDescription = stringResource(R.string.cd_back))
    }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            when (state) {
                SettingsUiState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
                is SettingsUiState.Content -> {
                    item { SectionHeader(stringResource(R.string.settings_appearance)) }
                    item {
                        Column(Modifier.selectableGroup()) {
                            ThemeMode.entries.forEach { mode ->
                                AppRadioRow(
                                    text = stringResource(mode.labelRes()),
                                    selected = state.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                )
                            }
                        }
                    }
                    item { SectionHeader(stringResource(R.string.settings_language)) }
                    item {
                        Column(Modifier.selectableGroup()) {
                            AppLanguage.entries.forEach { language ->
                                AppRadioRow(
                                    text = stringResource(language.labelRes()),
                                    selected = state.language == language,
                                    onClick = { onSelectLanguage(language) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.GREEK -> R.string.language_greek
}
