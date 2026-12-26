package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseLargeTopBar
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.marker.PlaceSearchSection
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

/**
 * Dedicated full-screen page to assign a saved place or a newly pinned location to a general
 * (location-less) todo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignTodoLocationScreen(
    todoId: String,
    onBack: () -> Unit,
    onCreatePlaceForTodo: (todoId: String, todoTitle: String, point: GeoPoint?, suggestedName: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AssignTodoLocationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val todo by remember(todoId) { viewModel.observeTodo(todoId) }
        .collectAsStateWithLifecycle(initialValue = null)

    val permission = rememberLocationPermissionState()
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose { }
    }
    val canUseCurrentLocation = permission.status == LocationPermissionStatus.Granted
    LaunchedEffect(canUseCurrentLocation) {
        if (canUseCurrentLocation) viewModel.loadLocation()
    }
    LaunchedEffect(uiState.assigned) {
        if (uiState.assigned) onBack()
    }

    val spacing = HopwiseTheme.spacing
    val userLocation = uiState.userLocation
    val sortedMarkers = remember(uiState.markers, userLocation) {
        if (userLocation != null) {
            uiState.markers.sortedBy { userLocation.distanceTo(GeoPoint(it.latitude, it.longitude)) }
        } else {
            uiState.markers
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseLargeTopBar(
                title = stringResource(R.string.assign_location_title),
                scrollBehavior = scrollBehavior,
                onBack = onBack,
                backEnabled = !uiState.assigning,
            )
        },
    ) { padding ->
        val currentTodo = todo
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                top = spacing.sm,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + spacing.xxl,
            ),
        ) {
            if (currentTodo != null) {
                item(key = "todo_preview") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.xxl)
                            .padding(bottom = spacing.xl),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = spacing.lg, vertical = 14.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_list_todo),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(spacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = currentTodo.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (currentTodo.notes.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = currentTodo.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.failed) {
                item(key = "error") {
                    Text(
                        text = stringResource(R.string.assign_location_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = spacing.xxl, vertical = spacing.sm),
                    )
                }
            }

            item(key = "new_place_header") {
                Text(
                    text = stringResource(R.string.assign_location_new_place),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = spacing.xxl)
                        .padding(bottom = 10.dp)
                        .semantics { heading() },
                )
            }

            item(key = "place_search") {
                PlaceSearchSection(
                    bias = userLocation,
                    onSearch = viewModel::searchPlaces,
                    onSelect = { result ->
                        val active = currentTodo ?: return@PlaceSearchSection
                        onCreatePlaceForTodo(
                            active.id,
                            active.title,
                            GeoPoint(result.latitude, result.longitude),
                            result.name,
                        )
                    },
                    maxResultsHeight = 240.dp,
                    modifier = Modifier.padding(horizontal = spacing.xxl),
                )
            }

            if (canUseCurrentLocation) {
                item(key = "use_here") {
                    Surface(
                        onClick = {
                            val active = currentTodo ?: return@Surface
                            onCreatePlaceForTodo(active.id, active.title, userLocation, null)
                        },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.xxl)
                            .padding(top = spacing.md),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = spacing.lg, vertical = 14.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_locate_fixed),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(spacing.md))
                            Text(
                                text = stringResource(R.string.assign_location_use_here),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_right),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (sortedMarkers.isNotEmpty()) {
                item(key = "saved_places_header") {
                    Text(
                        text = stringResource(R.string.assign_location_saved_places),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = spacing.xxl, end = spacing.xxl, top = spacing.xxl, bottom = spacing.sm)
                            .semantics { heading() },
                    )
                }
                itemsIndexed(sortedMarkers, key = { _, marker -> marker.id }) { index, marker ->
                    if (index > 0) DashedDivider()
                    val distanceMeters = userLocation
                        ?.distanceTo(GeoPoint(marker.latitude, marker.longitude))
                        ?.roundToInt()
                    SavedPlacePickerRow(
                        marker = marker,
                        distanceMeters = distanceMeters,
                        enabled = !uiState.assigning,
                        onClick = { viewModel.assignToMarker(todoId = todoId, markerId = marker.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedPlacePickerRow(
    marker: SavedMarker,
    distanceMeters: Int?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val spacing = HopwiseTheme.spacing
    val openCount = marker.todos.count { !it.done }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = spacing.xxl, vertical = 14.dp),
    ) {
        HopwiseStickerIcon(
            icon = marker.icon,
            stickerColor = Color(marker.color),
            iconSize = 22.dp,
            borderWidth = 4.dp,
            shadowBlur = 1.5.dp,
        )
        Spacer(Modifier.width(spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = marker.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitleParts = buildList {
                if (distanceMeters != null) add(distanceText(distanceMeters))
                if (openCount > 0) {
                    add(pluralStringResource(R.plurals.marker_open_todos, openCount, openCount))
                }
            }
            if (subtitleParts.isNotEmpty()) {
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(spacing.sm))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
