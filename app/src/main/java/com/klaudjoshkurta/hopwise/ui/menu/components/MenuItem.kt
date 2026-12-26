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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.StickerCoral
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue
import com.klaudjoshkurta.hopwise.ui.theme.StickerWhite
import com.klaudjoshkurta.hopwise.ui.theme.StickerYellow

/** Which sticker backing colour a menu icon uses. */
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

/** A die-cut sticker icon, a title with a short subtitle, and a chevron. */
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
    val stickerColor = when (tint) {
        MenuItemTint.Yellow -> StickerYellow
        MenuItemTint.Blue -> StickerSkyBlue
        MenuItemTint.Coral -> StickerCoral
        MenuItemTint.Neutral -> StickerWhite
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
            modifier = Modifier.size(48.dp),
        ) {
            HopwiseStickerIcon(
                iconRes = icon,
                stickerColor = stickerColor,
                iconSize = 26.dp,
                borderWidth = 4.5.dp,
                shadowBlur = 2.dp,
            )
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

@Preview(name = "Menu Group Light")
@Composable
private fun MenuGroupLightPreview() {
    HopwiseTheme(darkTheme = false) {
        MenuGroup(Modifier.padding(16.dp)) {
            MenuItem(R.drawable.ic_list_todo, "Todos", "Unassigned tasks and checklists", MenuItemTint.Yellow, {})
            MenuDivider()
            MenuItem(R.drawable.ic_lightbulb, "Tips & Tricks", "Learn how Hopwise works", MenuItemTint.Coral, {})
            MenuDivider()
            MenuItem(R.drawable.ic_settings, "Settings", "Theme, language and privacy", MenuItemTint.Blue, {})
            MenuDivider()
            MenuItem(R.drawable.ic_info, "About", "Version and open-source credits", MenuItemTint.Neutral, {})
        }
    }
}

@Preview(name = "Menu Group Dark")
@Composable
private fun MenuGroupDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        MenuGroup(Modifier.padding(16.dp)) {
            MenuItem(R.drawable.ic_list_todo, "Todos", "Unassigned tasks and checklists", MenuItemTint.Yellow, {})
            MenuDivider()
            MenuItem(R.drawable.ic_lightbulb, "Tips & Tricks", "Learn how Hopwise works", MenuItemTint.Coral, {})
            MenuDivider()
            MenuItem(R.drawable.ic_settings, "Settings", "Theme, language and privacy", MenuItemTint.Blue, {})
            MenuDivider()
            MenuItem(R.drawable.ic_info, "About", "Version and open-source credits", MenuItemTint.Neutral, {})
        }
    }
}
