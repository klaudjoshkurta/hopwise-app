package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R

/** The two lists the Home sheet can show. */
enum class HomeSheetTab(@StringRes val label: Int) {
    Nearby(R.string.tab_nearby),
    Favorites(R.string.tab_favorites),
}

/** A pill-shaped segmented control: grey track, the selected tab raised in white. */
@Composable
fun HomeSheetTabs(
    selected: HomeSheetTab,
    onSelect: (HomeSheetTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackShape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(trackShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        HomeSheetTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(2.dp, trackShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest, trackShape)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, trackShape)
                        } else {
                            Modifier
                        },
                    )
                    .clip(trackShape)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
            ) {
                Text(
                    text = stringResource(tab.label),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
