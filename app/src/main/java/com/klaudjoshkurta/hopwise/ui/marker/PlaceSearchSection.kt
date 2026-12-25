package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

private val SEARCH_DEBOUNCE = 350.milliseconds

private sealed interface PlaceSearchUiState {
    data object Idle : PlaceSearchUiState
    data object TooShort : PlaceSearchUiState
    data object Loading : PlaceSearchUiState
    data class Results(val items: List<PlaceSearchResult>) : PlaceSearchUiState
    data object Error : PlaceSearchUiState
}

/**
 * Reusable debounced Photon place/address search box with inline results list.
 * Used in both the Quick Add Todo sheet and the Add Place screen.
 */
@Composable
fun PlaceSearchSection(
    bias: GeoPoint?,
    onSearch: suspend (query: String, bias: GeoPoint?) -> DataResult<List<PlaceSearchResult>>,
    onSelect: (PlaceSearchResult) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    maxResultsHeight: Dp = 220.dp,
) {
    val queryState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    var searchState by remember { mutableStateOf<PlaceSearchUiState>(PlaceSearchUiState.Idle) }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(autoFocus) {
        if (autoFocus) focusRequester.requestFocus()
    }

    val query = queryState.text.toString().trim()
    LaunchedEffect(query, bias, retryNonce) {
        when {
            query.isEmpty() -> searchState = PlaceSearchUiState.Idle
            query.length < SearchPlacesUseCase.MIN_QUERY_LENGTH -> searchState = PlaceSearchUiState.TooShort
            else -> {
                delay(SEARCH_DEBOUNCE)
                searchState = PlaceSearchUiState.Loading
                searchState = when (val result = onSearch(query, bias)) {
                    is DataResult.Success -> PlaceSearchUiState.Results(result.data)
                    is DataResult.Failure -> PlaceSearchUiState.Error
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            state = queryState,
            inputTransformation = InputTransformation.maxLengthTrim(120),
            lineLimits = TextFieldLineLimits.SingleLine,
            placeholder = {
                Text(
                    text = stringResource(R.string.place_search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                when {
                    searchState is PlaceSearchUiState.Loading -> CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    queryState.text.isNotEmpty() -> IconButton(onClick = { queryState.clearText() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_x),
                            contentDescription = stringResource(R.string.place_search_clear),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Search,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        )

        val spacing = HopwiseTheme.spacing
        when (val current = searchState) {
            PlaceSearchUiState.Idle -> Unit
            PlaceSearchUiState.TooShort -> {
                Text(
                    text = stringResource(R.string.place_search_min_chars),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = spacing.xs, top = spacing.sm),
                )
            }
            PlaceSearchUiState.Loading -> Unit
            PlaceSearchUiState.Error -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = spacing.xs, top = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.place_search_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { retryNonce++ }) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
            is PlaceSearchUiState.Results -> {
                if (current.items.isEmpty()) {
                    Text(
                        text = stringResource(R.string.place_search_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = spacing.xs, top = spacing.sm),
                    )
                } else {
                    Spacer(Modifier.height(spacing.sm))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxResultsHeight),
                        ) {
                            itemsIndexed(
                                items = current.items,
                                key = { index, item -> "${item.latitude}_${item.longitude}_$index" },
                            ) { index, item ->
                                if (index > 0) DashedDivider()
                                PlaceSearchResultRow(
                                    result = item,
                                    onClick = { onSelect(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceSearchResultRow(
    result: PlaceSearchResult,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_marker_map_pin),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = result.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (result.subtitle.isNotBlank()) {
                Text(
                    text = result.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
