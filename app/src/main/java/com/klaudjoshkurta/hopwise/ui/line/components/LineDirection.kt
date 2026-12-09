package com.klaudjoshkurta.hopwise.ui.line.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.utils.preferGreekNames

/**
 * The direction being shown, in a rounded card. When the line has more than one direction, a
 * round button switches to the next one (and back to the first after the last). With more than
 * two directions the label also says which one of how many this is.
 */
@Composable
fun LineDirection(
    routes: List<Route>,
    selectedRouteCode: String?,
    onSelectRoute: (routeCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val index = routes.indexOfFirst { it.code == selectedRouteCode }.coerceAtLeast(0)
    val route = routes.getOrNull(index) ?: return
    val label = stringResource(R.string.line_directions).let { if (routes.size > 2) "$it · ${index + 1}/${routes.size}" else it }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = route.localizedName(preferGreekNames()),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (routes.size > 1) {
            Spacer(Modifier.width(12.dp))
            Surface(
                onClick = { onSelectRoute(routes[(index + 1) % routes.size].code) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_up_down),
                        contentDescription = stringResource(R.string.line_switch_direction),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
