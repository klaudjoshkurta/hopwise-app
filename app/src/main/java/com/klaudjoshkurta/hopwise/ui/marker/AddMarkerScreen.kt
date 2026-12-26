package com.klaudjoshkurta.hopwise.ui.marker

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseLargeTopBar
import com.klaudjoshkurta.hopwise.ui.common.components.HopwisePrimaryButton
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import kotlinx.coroutines.flow.flowOf

private enum class AddMarkerStep { Name, Appearance }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMarkerScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit = onBack,
    initialPoint: GeoPoint? = null,
    editMarkerId: String? = null,
    initialName: String? = null,
    initialIcon: String? = null,
    initialColor: Int? = null,
    initialTodoTitle: String? = null,
    initialTodoNotes: String = "",
    moveGeneralTodoId: String? = null,
    vm: MarkerViewModel = hiltViewModel(),
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val isEditing = editMarkerId != null
    val existingMarker by remember(editMarkerId) {
        if (editMarkerId != null) vm.observeMarker(editMarkerId) else flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    var step by rememberSaveable { mutableStateOf(AddMarkerStep.Name) }
    val nameState = rememberTextFieldState(initialText = if (isEditing) "" else initialName.orEmpty())
    var icon by rememberSaveable { mutableStateOf(if (isEditing) "map-pin" else initialIcon ?: "map-pin") }
    var color by rememberSaveable { mutableIntStateOf(if (isEditing) DEFAULT_MARKER_COLOR else initialColor ?: DEFAULT_MARKER_COLOR) }
    var seeded by rememberSaveable(editMarkerId) { mutableStateOf(false) }

    // Optional place selected via Photon search on Step 1.
    var pickedLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var pickedLon by rememberSaveable { mutableStateOf<Double?>(null) }
    var pickedPlaceLabel by rememberSaveable { mutableStateOf<String?>(null) }
    val pickedSearchPoint = if (pickedLat != null && pickedLon != null) {
        GeoPoint(pickedLat!!, pickedLon!!)
    } else {
        null
    }

    // Updated coordinates when the user drags the pin on the map while editing.
    var editedLat by rememberSaveable(editMarkerId) { mutableStateOf<Double?>(null) }
    var editedLon by rememberSaveable(editMarkerId) { mutableStateOf<Double?>(null) }
    val editedPoint = if (editedLat != null && editedLon != null) {
        GeoPoint(editedLat!!, editedLon!!)
    } else {
        null
    }

    LaunchedEffect(existingMarker) {
        val marker = existingMarker ?: return@LaunchedEffect
        if (!seeded) {
            seeded = true
            nameState.setTextAndPlaceCursorAtEnd(marker.name)
            icon = marker.icon
            color = marker.color
        }
    }

    val permission = rememberLocationPermissionState()
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose { }
    }
    val granted = permission.status == LocationPermissionStatus.Granted
    val fixedPoint = editedPoint
        ?: pickedSearchPoint
        ?: initialPoint
        ?: existingMarker?.let { GeoPoint(it.latitude, it.longitude) }
    val hasExplicitPoint = editedPoint != null || pickedSearchPoint != null || initialPoint != null || isEditing
    LaunchedEffect(granted, hasExplicitPoint) {
        if (!hasExplicitPoint && granted && uiState.position == null) vm.locate()
    }
    LaunchedEffect(uiState.saved) { if (uiState.saved) onSaved() }

    val handleBack = {
        if (!uiState.saving) {
            when (step) {
                AddMarkerStep.Name -> onBack()
                AddMarkerStep.Appearance -> step = AddMarkerStep.Name
            }
        }
    }
    BackHandler(enabled = step == AddMarkerStep.Appearance) { handleBack() }

    val context = LocalContext.current
    val spacing = HopwiseTheme.spacing
    val point = fixedPoint ?: (uiState.position as? DataResult.Success)?.data
    val searchBias = initialPoint ?: (uiState.position as? DataResult.Success)?.data
    val name = nameState.text.toString()
    val canContinue = name.isNotBlank()
    val canSave = canContinue && point != null && (hasExplicitPoint || granted) && !uiState.saving

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseLargeTopBar(
                title = stringResource(if (isEditing) R.string.marker_edit else R.string.marker_add),
                scrollBehavior = scrollBehavior,
                onBack = handleBack,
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
                    when (step) {
                        AddMarkerStep.Name -> HopwisePrimaryButton(
                            text = stringResource(R.string.onboarding_continue),
                            onClick = { step = AddMarkerStep.Appearance },
                            enabled = canContinue,
                        )
                        AddMarkerStep.Appearance -> HopwisePrimaryButton(
                            text = stringResource(R.string.marker_save),
                            onClick = {
                                if (editMarkerId != null) {
                                    vm.update(editMarkerId, name, icon, color, editedPoint)
                                } else {
                                    vm.save(name, icon, color, point, initialTodoTitle, initialTodoNotes, moveGeneralTodoId)
                                }
                            },
                            enabled = canSave,
                        )
                    }
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                slideInHorizontally { if (forward) it else -it } togetherWith
                    slideOutHorizontally { if (forward) -it else it }
            },
            label = "addMarkerStep",
            modifier = Modifier.fillMaxSize().padding(padding),
        ) { currentStep ->
            when (currentStep) {
                AddMarkerStep.Name -> MarkerNameStep(
                    nameState = nameState,
                    initialTodoTitle = initialTodoTitle,
                    showPlaceSearch = !isEditing && initialPoint == null,
                    pickedPlaceLabel = pickedPlaceLabel,
                    searchBias = searchBias,
                    onSearchPlaces = vm::searchPlaces,
                    onSelectSearchResult = { result ->
                        pickedLat = result.latitude
                        pickedLon = result.longitude
                        pickedPlaceLabel = result.name
                        if (nameState.text.isBlank()) {
                            nameState.setTextAndPlaceCursorAtEnd(result.name)
                        }
                    },
                    onClearPickedPlace = {
                        pickedLat = null
                        pickedLon = null
                        pickedPlaceLabel = null
                    },
                    onNext = { if (nameState.text.isNotBlank()) step = AddMarkerStep.Appearance },
                    modifier = Modifier.fillMaxSize(),
                )
                AddMarkerStep.Appearance -> {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val wide = maxWidth > maxHeight && maxWidth >= 540.dp
                        val previewWeight = if (maxHeight < 450.dp) 0.55f else 1f
                        if (wide) {
                            Row {
                                MarkerPreviewMap(
                                    point = point,
                                    positionResult = uiState.position,
                                    name = name,
                                    icon = icon,
                                    color = color,
                                    isEditing = isEditing,
                                    hasMovedPin = editedPoint != null,
                                    hasExplicitPoint = hasExplicitPoint,
                                    permission = permission,
                                    onOpenSettings = context::openAppSettings,
                                    onRetryLocate = vm::locate,
                                    onPinMoved = { moved ->
                                        editedLat = moved.latitude
                                        editedLon = moved.longitude
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                MarkerAppearancePicker(
                                    selectedColor = color,
                                    selectedIcon = icon,
                                    failed = uiState.failed,
                                    onSelectColor = { color = it },
                                    onSelectIcon = { icon = it },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                        } else {
                            Column {
                                MarkerPreviewMap(
                                    point = point,
                                    positionResult = uiState.position,
                                    name = name,
                                    icon = icon,
                                    color = color,
                                    isEditing = isEditing,
                                    hasMovedPin = editedPoint != null,
                                    hasExplicitPoint = hasExplicitPoint,
                                    permission = permission,
                                    onOpenSettings = context::openAppSettings,
                                    onRetryLocate = vm::locate,
                                    onPinMoved = { moved ->
                                        editedLat = moved.latitude
                                        editedLon = moved.longitude
                                    },
                                    modifier = Modifier.weight(previewWeight).fillMaxWidth(),
                                )
                                MarkerAppearancePicker(
                                    selectedColor = color,
                                    selectedIcon = icon,
                                    failed = uiState.failed,
                                    onSelectColor = { color = it },
                                    onSelectIcon = { icon = it },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
