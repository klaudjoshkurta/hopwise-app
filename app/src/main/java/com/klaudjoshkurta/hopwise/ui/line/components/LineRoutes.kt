package com.klaudjoshkurta.hopwise.ui.line.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.designsystem.component.AppChoiceChip
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.ui.common.preferGreekNames

/** A line's directions as choice chips that wrap onto more rows; the selected one is checked. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LineRoutes(
    routes: List<Route>,
    selectedRouteCode: String?,
    onSelectRoute: (routeCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val preferGreek = preferGreekNames()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(horizontal = 16.dp),
    ) {
        routes.forEach { route ->
            AppChoiceChip(
                text = route.localizedName(preferGreek),
                selected = route.code == selectedRouteCode,
                onClick = { onSelectRoute(route.code) },
            )
        }
    }
}
