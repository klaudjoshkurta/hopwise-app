package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.background
import androidx.compose.ui.layout.layout
import org.maplibre.compose.map.StyleLoadState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.ui.common.LocationPermissionStatus
import com.klaudjoshkurta.hopwise.ui.common.openAppSettings
import com.klaudjoshkurta.hopwise.ui.common.rememberLocationPermissionState
import com.klaudjoshkurta.hopwise.ui.home.components.DARK_STYLE
import com.klaudjoshkurta.hopwise.ui.home.components.POSITRON_STYLE
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMarkerScreen(onBack: () -> Unit, vm: MarkerViewModel = hiltViewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf("map-pin") }
    val permission = rememberLocationPermissionState()
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose { }
    }
    val granted = permission.status == LocationPermissionStatus.Granted
    LaunchedEffect(granted) {
        if (granted && vm.position == null) vm.locate()
    }
    LaunchedEffect(vm.saved) { if (vm.saved) onBack() }
    val context = LocalContext.current
    val point = (vm.position as? DataResult.Success)?.data
    val focus = LocalFocusManager.current
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.marker_add)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !vm.saving) {
                        Icon(painterResource(R.drawable.ic_arrow_left), stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    Button(
                        onClick = { vm.save(name, icon) },
                        enabled = name.isNotBlank() && point != null && granted && !vm.saving,
                        modifier = Modifier.padding(end = 12.dp),
                    ) { Text(stringResource(R.string.marker_save)) }
                },
            )
        },
    ) { padding ->
        val preview: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier, contentAlignment = Alignment.Center) {
                when {
                    !granted -> {
                        val settings = permission.status == LocationPermissionStatus.PermanentlyDenied
                        Button(onClick = { if (settings) context.openAppSettings() else permission.request() }) {
                            Text(stringResource(if (settings) R.string.nearby_open_settings else R.string.nearby_use_location))
                        }
                    }
                    point != null -> {
                        val center = Position(latitude = point.latitude, longitude = point.longitude)
                        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                        val map = rememberMapState(
                            baseStyle = BaseStyle.Uri(if (dark) DARK_STYLE else POSITRON_STYLE),
                            initialCameraPosition = CameraPosition(center = center, zoom = 16.0),
                        ) {}
                        MaplibreMap(Modifier.fillMaxSize(), state = map, interactions = MapInteractions.None) {
                            include(MapOverlay.AttributionOnly)
                        }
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
                        // The preview map is locked to the saved point. Keep the pin visible without tiles.
                        MarkerPin(name.trim().ifEmpty { stringResource(R.string.marker_name) }, icon,
                            Modifier.layout { measurable, constraints ->
                                val pin = measurable.measure(constraints)
                                layout(pin.width, pin.height) {
                                    pin.place(0, -minOf(pin.height / 2, (constraints.maxHeight - pin.height) / 2))
                                }
                            })
                        if (!permission.isPrecise) {
                            Surface(Modifier.align(Alignment.TopStart).padding(10.dp), shape = CircleShape) {
                                Text(stringResource(R.string.marker_approximate), Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    vm.position is DataResult.Failure -> Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.nearby_location_unavailable))
                        TextButton(onClick = vm::locate) { Text(stringResource(R.string.retry)) }
                    }
                    else -> CircularProgressIndicator()
                }
            }
        }
        val form: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier.padding(horizontal = 18.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(64) },
                    label = { Text(stringResource(R.string.marker_name)) },
                    singleLine = true, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
                if (vm.failed) Text(stringResource(R.string.marker_error), color = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.marker_icon), Modifier.padding(vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium)
                val unavailable = remember { mutableStateListOf<String>() }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(48.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(markerIcons.filterNot { it in unavailable }, key = { it }) { item ->
                        var ready by remember { mutableStateOf<Boolean?>(null) }
                        val selected = item == icon
                        Surface(
                            selected = selected,
                            onClick = {
                                if (ready == true) {
                                    focus.clearFocus()
                                    icon = item
                                }
                            },
                            color = Color.Transparent,
                            contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(52.dp).semantics { contentDescription = item.replace('-', ' ') },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                MarkerGlyph(item, LocalContentColor.current, Modifier.size(if (selected) 30.dp else 24.dp)) { loaded ->
                                    ready = loaded
                                    if (!loaded && item !in unavailable) unavailable.add(item)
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
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            if (maxWidth > maxHeight && maxWidth >= 540.dp) {
                Row {
                    preview(Modifier.weight(1f).fillMaxHeight())
                    form(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column {
                    preview(Modifier.weight(if (this@BoxWithConstraints.maxHeight < 450.dp) 0.55f else 1f).fillMaxWidth())
                    form(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}
