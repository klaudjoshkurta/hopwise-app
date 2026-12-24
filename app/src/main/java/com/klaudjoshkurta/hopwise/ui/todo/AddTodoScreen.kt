package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.remember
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTodoScreen(
    markerId: String?,
    onBack: () -> Unit,
    vm: AddTodoViewModel = hiltViewModel<AddTodoViewModel, AddTodoViewModel.Factory>(
        key = "add-todo-${markerId ?: "general"}",
        creationCallback = { factory -> factory.create(markerId) },
    ),
) {
    val marker by vm.marker.collectAsStateWithLifecycle()
    val titleState = rememberTextFieldState()
    val notesState = rememberTextFieldState()
    val titleFocus = remember { FocusRequester() }
    val notesFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { titleFocus.requestFocus() }
    LaunchedEffect(vm.saved) { if (vm.saved) onBack() }

    val canSave = titleState.text.isNotBlank() && !vm.saving
    val submit = {
        if (canSave) vm.save(titleState.text.toString(), notesState.text.toString())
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
                        enabled = canSave,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.marker_todos_save),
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
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            marker?.let { current ->
                MarkerContextChip(marker = current)
                Spacer(Modifier.height(24.dp))
            }

            Text(
                text = stringResource(R.string.marker_todos_title_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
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

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.marker_todos_notes_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                modifier = Modifier.fillMaxWidth().focusRequester(notesFocus),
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
                )
            }
        }
    }
}

@Composable
private fun MarkerContextChip(marker: SavedMarker, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        ) {
            MarkerStickerIcon(
                icon = marker.icon,
                stickerColor = Color(marker.color),
                iconSize = 20.dp,
                borderWidth = 3.5.dp,
                shadowBlur = 1.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = marker.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
