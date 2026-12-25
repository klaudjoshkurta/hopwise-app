package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack

/** Sticker color swatch row + outlined Lucide icon grid for Step 2 of Add/Edit Place. */
@Composable
internal fun MarkerAppearancePicker(
    selectedColor: Int,
    selectedIcon: String,
    failed: Boolean,
    onSelectColor: (Int) -> Unit,
    onSelectIcon: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
    Column(modifier.padding(horizontal = 18.dp)) {
        if (failed) {
            Text(
                text = stringResource(R.string.marker_error),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = spacing.sm),
            )
        }
        val unavailable = remember { mutableStateListOf<String>() }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(52.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            contentPadding = PaddingValues(vertical = spacing.md),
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
                    selectedColor = selectedColor,
                    onSelect = onSelectColor,
                    modifier = Modifier.padding(top = 2.dp, bottom = spacing.xs),
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "icon_header") {
                Text(
                    text = stringResource(R.string.marker_icon),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = spacing.xs),
                )
            }
            items(markerIcons.filterNot { it in unavailable }, key = { it }) { item ->
                val selected = item == selectedIcon
                var ready by remember(item) { mutableStateOf(if (selected) true else null) }
                Surface(
                    selected = selected,
                    onClick = { if (ready == true) onSelectIcon(item) },
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .height(56.dp)
                        .semantics { contentDescription = item.replace('-', ' ') },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            HopwiseStickerIcon(
                                icon = item,
                                stickerColor = Color(selectedColor),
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
                        Spacer(Modifier.width(spacing.sm))
                        Text(stringResource(R.string.marker_retry_icons))
                    }
                }
            }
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
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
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
