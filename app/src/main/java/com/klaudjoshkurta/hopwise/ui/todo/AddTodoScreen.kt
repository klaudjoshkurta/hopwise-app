package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseLargeTopBar
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePrimaryButton
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.marker.PlaceSearchSection
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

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
    val uiState by vm.uiState.collectAsStateWithLifecycle()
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

    val userLocation = uiState.userLocation
    val sortedMarkers = remember(uiState.markers, userLocation) {
        if (userLocation != null) {
            uiState.markers.sortedBy { userLocation.distanceTo(GeoPoint(it.latitude, it.longitude)) }
        } else {
            uiState.markers
        }
    }

    LaunchedEffect(Unit) { titleFocus.requestFocus() }
    LaunchedEffect(uiState.saved) { if (uiState.saved) onBack() }

    val spacing = HopwiseTheme.spacing
    val todoTitle = titleState.text.toString().trim()
    val todoNotes = notesState.text.toString().trim()
    val isNewPlaceFlow = target is TodoAttachmentTarget.Here || target is TodoAttachmentTarget.PickedSearchResult
    val canSubmit = todoTitle.isNotEmpty() && !uiState.saving && target != TodoAttachmentTarget.SearchPlace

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

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseLargeTopBar(
                title = stringResource(R.string.marker_todos_add_title),
                scrollBehavior = scrollBehavior,
                onBack = onBack,
                backEnabled = !uiState.saving,
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = spacing.xl, vertical = spacing.md),
                ) {
                    HopwisePrimaryButton(
                        text = stringResource(
                            if (isNewPlaceFlow) R.string.quick_add_continue else R.string.marker_todos_save,
                        ),
                        onClick = submit,
                        enabled = canSubmit,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = spacing.xl),
        ) {
            Text(
                text = stringResource(R.string.marker_todos_title_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = spacing.xxl),
            )
            Spacer(Modifier.height(spacing.sm))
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
                    .padding(horizontal = spacing.xxl)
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
                modifier = Modifier.padding(horizontal = spacing.xxl),
            )
            Spacer(Modifier.height(10.dp))

            TodoAttachmentRow(
                target = target,
                sortedMarkers = sortedMarkers,
                userLocation = userLocation,
                canUseCurrentLocation = canUseCurrentLocation,
                onSelectTarget = { target = it },
            )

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
                    modifier = Modifier.padding(start = spacing.xxl, end = spacing.xxl, top = 14.dp),
                )
            }

            Spacer(Modifier.height(spacing.xxl))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = spacing.xxl),
            )
            Spacer(Modifier.height(spacing.xl))

            Text(
                text = stringResource(R.string.marker_todos_notes_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = spacing.xxl),
            )
            Spacer(Modifier.height(spacing.sm))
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
                    .padding(horizontal = spacing.xxl)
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

            if (uiState.failed) {
                Spacer(Modifier.height(spacing.lg))
                Text(
                    text = stringResource(R.string.marker_todos_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = spacing.xxl),
                )
            }
        }
    }
}
