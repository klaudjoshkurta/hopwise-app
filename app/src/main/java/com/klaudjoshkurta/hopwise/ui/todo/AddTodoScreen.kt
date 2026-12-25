package com.klaudjoshkurta.hopwise.ui.todo

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon
import com.klaudjoshkurta.hopwise.ui.marker.PlaceSearchSection
import com.klaudjoshkurta.hopwise.utils.distanceText
import kotlin.math.roundToInt

private sealed interface TodoAttachmentTarget {
    data object General : TodoAttachmentTarget
    data class ExistingPlace(val markerId: String) : TodoAttachmentTarget
    data object Here : TodoAttachmentTarget
    data object SearchPlace : TodoAttachmentTarget
    data class PickedSearchResult(val result: PlaceSearchResult) : TodoAttachmentTarget
}

/**
 * Dedicated full-screen New Todo page.
 * Focuses the todo text field on open, with a location attachment row directly below (existing
 * saved places sorted nearest first, plus General, Here, and Search place) and optional notes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTodoScreen(
    markerId: String?,
    searchBias: GeoPoint?,
    onBack: () -> Unit,
    onConfirmNewPlace: (todoTitle: String, todoNotes: String, point: GeoPoint?, suggestedName: String?) -> Unit,
    vm: AddTodoViewModel = hiltViewModel(),
) {
    val markers by vm.markers.collectAsStateWithLifecycle()
    val permission = rememberLocationPermissionState()
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose { }
    }
    val canUseCurrentLocation = permission.status == LocationPermissionStatus.Granted
    LaunchedEffect(canUseCurrentLocation) {
        if (canUseCurrentLocation) vm.loadLocation()
    }

    val titleState = rememberTextFieldState()
    val notesState = rememberTextFieldState()
    val titleFocus = remember { FocusRequester() }
    val notesFocus = remember { FocusRequester() }

    var target by remember(markerId) {
        mutableStateOf<TodoAttachmentTarget>(
            if (markerId != null) TodoAttachmentTarget.ExistingPlace(markerId)
            else TodoAttachmentTarget.General,
        )
    }

    val userLocation = vm.userLocation
    val sortedMarkers = remember(markers, userLocation) {
        if (userLocation != null) {
            markers.sortedBy { userLocation.distanceTo(GeoPoint(it.latitude, it.longitude)) }
        } else {
            markers
        }
    }

    LaunchedEffect(Unit) { titleFocus.requestFocus() }
    LaunchedEffect(vm.saved) { if (vm.saved) onBack() }

    val todoTitle = titleState.text.toString().trim()
    val todoNotes = notesState.text.toString().trim()
    val isNewPlaceFlow = target is TodoAttachmentTarget.Here || target is TodoAttachmentTarget.PickedSearchResult
    val canSubmit = todoTitle.isNotEmpty() && !vm.saving && target != TodoAttachmentTarget.SearchPlace

    val submit: () -> Unit = {
        if (canSubmit) {
            when (val current = target) {
                TodoAttachmentTarget.General -> vm.save(todoTitle, todoNotes, targetMarkerId = null)
                is TodoAttachmentTarget.ExistingPlace -> vm.save(todoTitle, todoNotes, targetMarkerId = current.markerId)
                TodoAttachmentTarget.Here -> onConfirmNewPlace(todoTitle, todoNotes, userLocation, null)
                is TodoAttachmentTarget.PickedSearchResult -> {
                    val result = current.result
                    onConfirmNewPlace(
                        todoTitle,
                        todoNotes,
                        GeoPoint(result.latitude, result.longitude),
                        result.name,
                    )
                }
                TodoAttachmentTarget.SearchPlace -> Unit
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.marker_todos_add_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !vm.saving) {
                        Icon(painterResource(R.drawable.ic_arrow_left), stringResource(R.string.cd_back))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Button(
                        onClick = submit,
                        enabled = canSubmit,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (isNewPlaceFlow) R.string.quick_add_continue else R.string.marker_todos_save,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.marker_todos_title_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(8.dp))
            BasicTextField(
                state = titleState,
                inputTransformation = InputTransformation.maxLengthTrim(120),
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                onKeyboardAction = { notesFocus.requestFocus() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .focusRequester(titleFocus),
                decorator = { innerTextField ->
                    Box(Modifier.fillMaxWidth()) {
                        if (titleState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.marker_todos_input_placeholder),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            )
                        }
                        innerTextField()
                    }
                },
            )

            Spacer(Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.quick_add_attach_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item(key = "action_general") {
                    AttachmentActionChip(
                        icon = R.drawable.ic_list_todo,
                        label = stringResource(R.string.quick_add_general),
                        selected = target is TodoAttachmentTarget.General,
                        onClick = { target = TodoAttachmentTarget.General },
                    )
                }
                if (canUseCurrentLocation) {
                    item(key = "action_here") {
                        AttachmentActionChip(
                            icon = R.drawable.ic_locate_fixed,
                            label = stringResource(R.string.quick_add_here),
                            selected = target is TodoAttachmentTarget.Here,
                            onClick = { target = TodoAttachmentTarget.Here },
                        )
                    }
                }
                item(key = "action_search") {
                    val pickedName = (target as? TodoAttachmentTarget.PickedSearchResult)?.result?.name
                    AttachmentActionChip(
                        icon = R.drawable.ic_search,
                        label = pickedName ?: stringResource(R.string.quick_add_search_place),
                        selected = target is TodoAttachmentTarget.SearchPlace ||
                            target is TodoAttachmentTarget.PickedSearchResult,
                        onClick = { target = TodoAttachmentTarget.SearchPlace },
                    )
                }
                items(sortedMarkers, key = { it.id }) { marker ->
                    val distanceMeters = userLocation
                        ?.distanceTo(GeoPoint(marker.latitude, marker.longitude))
                        ?.roundToInt()
                    AttachmentPlaceChip(
                        marker = marker,
                        distanceMeters = distanceMeters,
                        selected = (target as? TodoAttachmentTarget.ExistingPlace)?.markerId == marker.id,
                        onClick = { target = TodoAttachmentTarget.ExistingPlace(marker.id) },
                    )
                }
            }

            AnimatedVisibility(visible = target is TodoAttachmentTarget.SearchPlace) {
                PlaceSearchSection(
                    bias = searchBias ?: userLocation,
                    onSearch = vm::searchPlaces,
                    autoFocus = true,
                    maxResultsHeight = 220.dp,
                    onSelect = { result ->
                        if (todoTitle.isNotEmpty()) {
                            onConfirmNewPlace(
                                todoTitle,
                                todoNotes,
                                GeoPoint(result.latitude, result.longitude),
                                result.name,
                            )
                        } else {
                            target = TodoAttachmentTarget.PickedSearchResult(result)
                            titleFocus.requestFocus()
                        }
                    },
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.marker_todos_notes_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(8.dp))
            BasicTextField(
                state = notesState,
                inputTransformation = InputTransformation.maxLengthTrim(300),
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 8),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Default,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .focusRequester(notesFocus),
                decorator = { innerTextField ->
                    Box(Modifier.fillMaxWidth()) {
                        if (notesState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.marker_todos_notes_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            )
                        }
                        innerTextField()
                    }
                },
            )

            if (vm.failed) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.marker_todos_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun AttachmentActionChip(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AttachmentPlaceChip(
    marker: SavedMarker,
    distanceMeters: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        ) {
            MarkerStickerIcon(
                icon = marker.icon,
                stickerColor = Color(marker.color),
                iconSize = 18.dp,
                borderWidth = 3.dp,
                shadowBlur = 1.dp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = marker.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (distanceMeters != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = distanceText(distanceMeters),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            }
        }
    }
}
