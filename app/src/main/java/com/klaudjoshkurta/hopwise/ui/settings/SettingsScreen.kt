package com.klaudjoshkurta.hopwise.ui.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppRadioRow
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppText
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.designsystem.component.SectionHeader
import com.klaudjoshkurta.hopwise.designsystem.component.SkeletonList
import com.klaudjoshkurta.hopwise.designsystem.component.TextEmphasis
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage

@Composable
fun SettingsScreen(onBack: (() -> Unit)? = null, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    SettingsContent(state, versionName, viewModel::onSelectLanguage, onBack = onBack)
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    versionName: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    AppScreen(modifier = modifier, topBar = {
        AppTopBar(stringResource(R.string.nav_settings), onBack = onBack, backContentDescription = stringResource(R.string.cd_back))
    }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item { SectionHeader(stringResource(R.string.settings_language)) }
            when (state) {
                SettingsUiState.Loading -> item { SkeletonList(stringResource(R.string.loading), rows = 3) }
                is SettingsUiState.Content -> item {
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
            item { SectionHeader(stringResource(R.string.settings_about)) }
            val about = listOf(
                R.string.about_body,
                R.string.about_data_source,
            )
            items(about) { res ->
                AppText(stringResource(res), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
            }
            item {
                AppText(
                    stringResource(R.string.about_version, versionName),
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    TextEmphasis.Secondary,
                )
            }
        }
    }
}

private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.language_system
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.GREEK -> R.string.language_greek
}
