package com.klaudjoshkurta.hopwise.ui.search

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.search.components.SearchField
import com.klaudjoshkurta.hopwise.ui.search.components.SearchResults

/**
 * Search for stops and lines. A back button and the rounded query field sit at the top; the field
 * is focused on open so the keyboard is ready. Before typing, the recently opened stops show (or a
 * hint); results then appear underneath, lines first, then stops.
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
    val query by viewModel.query.collectAsStateWithLifecycle()
    // The field owns the text; the ViewModel only hears about changes (and restores it on return).
    // rememberTextFieldState only reads its initial value once, so later query changes don't reset it.
    val textFieldState = rememberTextFieldState(query)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect(viewModel::onQueryChange)
    }
    // Ready to type straight away, unless coming back to a search that already has text.
    LaunchedEffect(Unit) {
        if (textFieldState.text.isEmpty()) focusRequester.requestFocus()
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = stringResource(R.string.cd_back))
                }
                SearchField(
                    state = textFieldState,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                )
            }
        },
    ) { padding ->
        SearchResults(
            state = state,
            onOpenStop = { code ->
                // Remember it for the recent list before leaving.
                viewModel.onStopOpened(code)
                onOpenStop(code)
            },
            onOpenLine = onOpenLine,
            onClearRecent = viewModel::onClearRecentStops,
            modifier = Modifier.padding(top = padding.calculateTopPadding()),
        )
    }
}
