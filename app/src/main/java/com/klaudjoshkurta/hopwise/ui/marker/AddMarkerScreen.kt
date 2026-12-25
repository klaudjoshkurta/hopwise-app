package com.klaudjoshkurta.hopwise.ui.marker

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.home.components.DARK_STYLE
import com.klaudjoshkurta.hopwise.ui.home.components.POSITRON_STYLE
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position
import kotlin.math.roundToInt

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
    val isEditing = editMarkerId != null
    val existingMarker by remember(editMarkerId) {
        if (editMarkerId != null) vm.observeMarker(editMarkerId) else kotlinx.coroutines.flow.flowOf(null)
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
        if (!hasExplicitPoint && granted && vm.position == null) vm.locate()
    }
    LaunchedEffect(vm.saved) { if (vm.saved) onSaved() }

    val handleBack = {
        if (!vm.saving) {
            when (step) {
                AddMarkerStep.Name -> onBack()
                AddMarkerStep.Appearance -> step = AddMarkerStep.Name
            }
        }
    }
    BackHandler(enabled = step == AddMarkerStep.Appearance) { handleBack() }

    val context = LocalContext.current
    val point = fixedPoint ?: (vm.position as? DataResult.Success)?.data
    val searchBias = initialPoint ?: (vm.position as? DataResult.Success)?.data
    val name = nameState.text.toString()
    val canContinue = name.isNotBlank()
    val canSave = canContinue && point != null && (hasExplicitPoint || granted) && !vm.saving

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isEditing) R.string.marker_edit else R.string.marker_add)) },
                navigationIcon = {
                    IconButton(onClick = handleBack, enabled = !vm.saving) {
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
                    when (step) {
                        AddMarkerStep.Name -> Button(
                            onClick = { step = AddMarkerStep.Appearance },
                            enabled = canContinue,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_continue),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        AddMarkerStep.Appearance -> Button(
                            onClick = {
                                if (editMarkerId != null) {
                                    vm.update(editMarkerId, name, icon, color, editedPoint)
                                } else {
                                    vm.save(name, icon, color, point, initialTodoTitle, initialTodoNotes, moveGeneralTodoId)
                                }
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.marker_save),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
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
                    val preview: @Composable (Modifier) -> Unit = { modifier ->
                        Box(modifier, contentAlignment = Alignment.Center) {
                            when {
                                !hasExplicitPoint && !granted -> {
                                    val settings = permission.status == LocationPermissionStatus.PermanentlyDenied
                                    Button(onClick = { if (settings) context.openAppSettings() else permission.request() }) {
                                        Text(stringResource(if (settings) R.string.nearby_open_settings else R.string.nearby_use_location))
                                    }
                                }
                                point != null -> {
                                    val initialCenter = remember(isEditing) {
                                        Position(latitude = point.latitude, longitude = point.longitude)
                                    }
                                    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                                    val map = rememberMapState(
                                        baseStyle = BaseStyle.Uri(if (dark) DARK_STYLE else POSITRON_STYLE),
                                        initialCameraPosition = CameraPosition(center = initialCenter, zoom = 16.0),
                                    ) {}
                                    val pinName = name.trim().ifEmpty { stringResource(R.string.marker_name) }
                                    MaplibreMap(
                                        modifier = Modifier.fillMaxSize(),
                                        state = map,
                                        interactions = if (isEditing) MapInteractions.Standard else MapInteractions.None,
                                        overlay = {
                                            include(MapOverlay.AttributionOnly)
                                            if (isEditing) {
                                                DraggableEditMarkerPin(
                                                    point = point,
                                                    name = pinName,
                                                    icon = icon,
                                                    color = Color(color),
                                                    mapState = map,
                                                    onMoved = { moved ->
                                                        editedLat = moved.latitude
                                                        editedLon = moved.longitude
                                                    },
                                                    modifier = Modifier.placedAt(
                                                        Position(latitude = point.latitude, longitude = point.longitude),
                                                        Alignment.BottomCenter,
                                                    ),
                                                )
                                            }
                                        },
                                    )
                                    if (map.style.loadState != StyleLoadState.Ready) {
                                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer)) {
                                            Text(
                                                "%.5f, %.5f".format(java.util.Locale.ROOT, point.latitude, point.longitude),
                                                Modifier.align(Alignment.BottomCenter).padding(10.dp),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                    // When adding (or before the edit map has a viewport), show the centered preview pin.
                                    if (!isEditing || map.viewport == null) {
                                        MarkerPin(
                                            name = pinName,
                                            icon = icon,
                                            color = Color(color),
                                            modifier = Modifier.layout { measurable, constraints ->
                                                val pin = measurable.measure(constraints)
                                                layout(pin.width, pin.height) {
                                                    pin.place(0, -minOf(pin.height / 2, (constraints.maxHeight - pin.height) / 2))
                                                }
                                            },
                                        )
                                    }
                                    if (isEditing) {
                                        AnimatedVisibility(
                                            visible = editedPoint == null,
                                            enter = fadeIn(),
                                            exit = fadeOut(),
                                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                shadowElevation = 3.dp,
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.marker_drag_to_move),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (!hasExplicitPoint && !permission.isPrecise) {
                                        Surface(Modifier.align(Alignment.TopStart).padding(10.dp), shape = CircleShape) {
                                            Text(
                                                stringResource(R.string.marker_approximate),
                                                Modifier.padding(8.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                                vm.position is DataResult.Failure -> Column(
                                    Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(stringResource(R.string.nearby_location_unavailable))
                                    TextButton(onClick = vm::locate) { Text(stringResource(R.string.retry)) }
                                }
                                else -> CircularProgressIndicator()
                            }
                        }
                    }

                    val picker: @Composable (Modifier) -> Unit = { modifier ->
                        Column(modifier.padding(horizontal = 18.dp)) {
                            if (vm.failed) {
                                Text(
                                    text = stringResource(R.string.marker_error),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            val unavailable = remember { mutableStateListOf<String>() }
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(52.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "color_header") {
                                    Text(
                                        text = stringResource(R.string.marker_color),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                                item(span = { GridItemSpan(maxLineSpan) }, key = "color_picker") {
                                    MarkerColorPicker(
                                        selectedColor = color,
                                        onSelect = { color = it },
                                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                                    )
                                }
                                item(span = { GridItemSpan(maxLineSpan) }, key = "icon_header") {
                                    Text(
                                        text = stringResource(R.string.marker_icon),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                items(markerIcons.filterNot { it in unavailable }, key = { it }) { item ->
                                    val selected = item == icon
                                    var ready by remember(item) { mutableStateOf(if (selected) true else null) }
                                    Surface(
                                        selected = selected,
                                        onClick = {
                                            if (ready == true) {
                                                icon = item
                                            }
                                        },
                                        color = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.height(56.dp).semantics { contentDescription = item.replace('-', ' ') },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (selected) {
                                                MarkerStickerIcon(
                                                    icon = item,
                                                    stickerColor = Color(color),
                                                    iconSize = 26.dp,
                                                    borderWidth = 4.5.dp,
                                                    shadowBlur = 2.dp,
                                                )
                                            } else {
                                                MarkerGlyph(item, LocalContentColor.current, Modifier.size(24.dp)) { loaded ->
                                                    ready = loaded
                                                    if (!loaded && item !in unavailable) unavailable.add(item)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (unavailable.isNotEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        TextButton(onClick = { unavailable.clear() }) {
                                            Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.marker_retry_icons))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        if (maxWidth > maxHeight && maxWidth >= 540.dp) {
                            Row {
                                preview(Modifier.weight(1f).fillMaxHeight())
                                picker(Modifier.weight(1f).fillMaxHeight())
                            }
                        } else {
                            Column {
                                preview(Modifier.weight(if (this@BoxWithConstraints.maxHeight < 450.dp) 0.55f else 1f).fillMaxWidth())
                                picker(Modifier.weight(1f).fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkerNameStep(
    nameState: TextFieldState,
    initialTodoTitle: String?,
    showPlaceSearch: Boolean,
    pickedPlaceLabel: String?,
    searchBias: GeoPoint?,
    onSearchPlaces: suspend (query: String, bias: GeoPoint?) -> DataResult<List<PlaceSearchResult>>,
    onSelectSearchResult: (PlaceSearchResult) -> Unit,
    onClearPickedPlace: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!initialTodoTitle.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = CircleShape,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.quick_add_first_todo_banner, initialTodoTitle),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = stringResource(R.string.marker_name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            state = nameState,
            inputTransformation = InputTransformation.maxLengthTrim(64),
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
            onKeyboardAction = { onNext() },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            decorator = { innerTextField ->
                Box(Modifier.fillMaxWidth()) {
                    if (nameState.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.marker_name_placeholder),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (showPlaceSearch) {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
            if (pickedPlaceLabel != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = CircleShape,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_marker_map_pin),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.place_search_selected, pickedPlaceLabel),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        IconButton(onClick = onClearPickedPlace, modifier = Modifier.size(32.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_x),
                                contentDescription = stringResource(R.string.place_search_clear),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            PlaceSearchSection(
                bias = searchBias,
                onSearch = onSearchPlaces,
                onSelect = onSelectSearchResult,
                maxResultsHeight = 240.dp,
            )
        }
    }
}

@Composable
private fun MarkerColorPicker(
    selectedColor: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(markerColors, key = { it.argb }) { (argb, labelRes) ->
            val selected = argb == selectedColor
            val label = stringResource(labelRes)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                    ) { onSelect(argb) }
                    .semantics { contentDescription = label },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(1.dp, InkBlack.copy(alpha = 0.14f), CircleShape),
                ) {
                    if (selected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = InkBlack,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Directly draggable marker pin used on the Edit Place map preview.
 * Keeps its geographic [placedAt] anchor fixed while dragging and translates visually via [offset]
 * to avoid pointer-input coordinate feedback loops, then unprojects the final screen drop point
 * into geographic coordinates on release.
 */
@Composable
private fun DraggableEditMarkerPin(
    point: GeoPoint,
    name: String,
    icon: String,
    color: Color,
    mapState: MapState,
    onMoved: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val latestPoint by rememberUpdatedState(point)
    val latestOnMoved by rememberUpdatedState(onMoved)

    var isDragging by remember { mutableStateOf(false) }
    var dragStartAnchor by remember { mutableStateOf<DpOffset?>(null) }
    var dragDeltaPx by remember { mutableStateOf(Offset.Zero) }
    val liftOffset by animateDpAsState(
        targetValue = if (isDragging) (-10).dp else 0.dp,
        label = "markerDragLift",
    )

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .pointerInput(mapState, density) {
                detectDragGestures(
                    onDragStart = {
                        val viewport = mapState.viewport ?: return@detectDragGestures
                        val start = viewport.screenLocationFromPosition(
                            Position(latitude = latestPoint.latitude, longitude = latestPoint.longitude),
                        ) ?: return@detectDragGestures
                        dragStartAnchor = start
                        dragDeltaPx = Offset.Zero
                        isDragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, dragAmount ->
                        val viewport = mapState.viewport
                        val start = dragStartAnchor
                        if (!isDragging || viewport == null || start == null) return@detectDragGestures
                        change.consume()
                        val nextDelta = dragDeltaPx + dragAmount
                        val margin = 8.dp
                        val clampedX = with(density) {
                            (start.x + nextDelta.x.toDp())
                                .coerceIn(margin, (viewport.size.width - margin).coerceAtLeast(margin))
                                .minus(start.x)
                                .toPx()
                        }
                        val clampedY = with(density) {
                            (start.y + nextDelta.y.toDp())
                                .coerceIn(margin, (viewport.size.height - margin).coerceAtLeast(margin))
                                .minus(start.y)
                                .toPx()
                        }
                        dragDeltaPx = Offset(clampedX, clampedY)
                    },
                    onDragEnd = {
                        val viewport = mapState.viewport
                        val start = dragStartAnchor
                        if (isDragging && viewport != null && start != null) {
                            val dropScreen = with(density) {
                                DpOffset(
                                    x = start.x + dragDeltaPx.x.toDp(),
                                    y = start.y + dragDeltaPx.y.toDp(),
                                )
                            }
                            viewport.positionFromScreenLocation(dropScreen)?.let { pos ->
                                val normalizedLon = ((pos.longitude + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                                val clampedLat = pos.latitude.coerceIn(-85.0, 85.0)
                                latestOnMoved(GeoPoint(latitude = clampedLat, longitude = normalizedLon))
                            }
                        }
                        isDragging = false
                        dragStartAnchor = null
                        dragDeltaPx = Offset.Zero
                    },
                    onDragCancel = {
                        isDragging = false
                        dragStartAnchor = null
                        dragDeltaPx = Offset.Zero
                    },
                )
            }
            .offset { IntOffset(dragDeltaPx.x.roundToInt(), dragDeltaPx.y.roundToInt()) },
    ) {
        if (isDragging) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
        MarkerPin(
            name = name,
            icon = icon,
            color = color,
            modifier = Modifier.offset(y = liftOffset),
        )
    }
}
