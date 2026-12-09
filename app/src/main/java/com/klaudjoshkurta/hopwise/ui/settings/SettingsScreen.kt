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

/**
 * Appearance (light, dark or follow the system) and language, each as a group of radio rows.
 * Changes are saved straight away and applied app-wide by MainActivity.
 */
@Composable
fun SettingsScreen(
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AppScreen(modifier = modifier, topBar = {
        AppTopBar(stringResource(R.string.nav_settings), onBack = onBack, backContentDescription = stringResource(R.string.cd_back))
    }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            when (val current = state) {
                SettingsUiState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
                is SettingsUiState.Content -> {
                    item { SectionHeader(stringResource(R.string.settings_appearance)) }
                    item {
                        Column(Modifier.selectableGroup()) {
                            ThemeMode.entries.forEach { mode ->
                                AppRadioRow(
                                    text = stringResource(mode.labelRes()),
                                    selected = current.themeMode == mode,
                                    onClick = { viewModel.onSelectThemeMode(mode) },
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
}

/** The label shown for each theme option. */
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** The label shown for each language option. */
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.GREEK -> R.string.language_greek
}
