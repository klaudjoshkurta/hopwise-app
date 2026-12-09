package com.klaudjoshkurta.hopwise.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberContainedSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.icon.HopwiseIcons
import com.klaudjoshkurta.hopwise.ui.search.components.SearchResults

/**
 * Focused search, Material 3 style: on phones it fills the screen. The contained search bar keeps
 * its pill shape at the top (back arrow, query, clear). Before typing it lists recent stops;
 * results then sit underneath, grouped into lines and stops. Back, either the arrow or the system
 * gesture, leaves the screen.
 */
@Composable
fun SearchScreen(
    onOpenStop: (stopCode: String) -> Unit,
    onOpenLine: (lineCode: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The field owns the text; the ViewModel only hears about changes (and restores it on return).
    val textFieldState = rememberTextFieldState(viewModel.query.value)
    // Opens already expanded: this screen *is* the focused search.
    val searchBarState = rememberContainedSearchBarState(initialValue = SearchBarValue.Expanded)
    val focusManager = LocalFocusManager.current

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect(viewModel::onQueryChange)
    }
    // The bar handles system back by collapsing; collapsed means we're done here.
    LaunchedEffect(searchBarState) {
        snapshotFlow { searchBarState.currentValue }.collect { value ->
            if (value == SearchBarValue.Collapsed) onBack()
        }
    }

    // White behind the search view, so nothing flashes while it opens or closes.
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))

    val colors = SearchBarDefaults.containedColors(state = searchBarState)
    ExpandedFullScreenContainedSearchBar(
        state = searchBarState,
        colors = colors,
        inputField = {
            SearchBarDefaults.InputField(
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                // Results already update as you type; Enter just hides the keyboard.
                onSearch = { focusManager.clearFocus() },
                colors = colors.inputFieldColors,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(HopwiseIcons.ArrowLeft), contentDescription = stringResource(R.string.cd_back))
                    }
                },
                trailingIcon = {
                    if (textFieldState.text.isNotEmpty()) {
                        IconButton(onClick = { textFieldState.clearText() }) {
                            Icon(painterResource(HopwiseIcons.X), contentDescription = stringResource(R.string.search_clear))
                        }
                    }
                },
            )
        },
    ) {
        SearchResults(
            state = state,
            onOpenStop = { code ->
                // Remember it for the recent list before leaving.
                viewModel.onStopOpened(code)
                onOpenStop(code)
            },
            onOpenLine = onOpenLine,
            onClearRecent = viewModel::onClearRecentStops,
        )
    }
}
