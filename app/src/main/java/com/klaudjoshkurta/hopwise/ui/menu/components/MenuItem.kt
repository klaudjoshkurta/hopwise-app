package com.klaudjoshkurta.hopwise.ui.menu.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** Which palette colour a menu icon sits on. */
enum class MenuItemTint { Yellow, Blue, Coral, Neutral }

/** A rounded card that groups [MenuItem]s; put a [MenuDivider] between them. */
@Composable
fun MenuGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape),
        content = content,
    )
}

/** An icon on a soft coloured square, a title with a one-line subtitle, and a chevron. */
@Composable
fun MenuItem(
    @DrawableRes icon: Int,
    label: String,
    subtitle: String,
    tint: MenuItemTint,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    val (container, content) = when (tint) {
        MenuItemTint.Yellow -> colors.secondaryContainer to colors.onSecondaryContainer
        MenuItemTint.Blue -> colors.primaryContainer to colors.onPrimaryContainer
        MenuItemTint.Coral -> colors.tertiaryContainer to colors.onTertiaryContainer
        MenuItemTint.Neutral -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = spacing.lg, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .background(container, MaterialTheme.shapes.medium),
        ) {
            Icon(painter = painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(spacing.lg))
        Column(Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(spacing.sm))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** A dashed line between items inside a [MenuGroup], starting under the text, not the icon. */
@Composable
fun MenuDivider(modifier: Modifier = Modifier) {
    DashedDivider(modifier.padding(start = 64.dp), inset = HopwiseTheme.spacing.lg)
}
