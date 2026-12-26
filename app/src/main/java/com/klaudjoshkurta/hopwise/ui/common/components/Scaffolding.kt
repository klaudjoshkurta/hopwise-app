package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** Standard Material 3 icon button showing a drawable [icon]. */
@Composable
fun HopwiseIconButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
) {
    IconButton(onClick = onClick, enabled = enabled, colors = colors, modifier = modifier) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription)
    }
}

/**
 * Standard centered top app bar used across Hopwise screens, with consistent surface container
 * color, accessible back button, and optional subtitle or actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopwiseTopBar(
    modifier: Modifier = Modifier,
    title: String = "",
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backEnabled: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    CenterAlignedTopAppBar(
        modifier = modifier,
        title = {
            if (title.isNotBlank() || !subtitle.isNullOrBlank()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                HopwiseIconButton(
                    icon = R.drawable.ic_arrow_left,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    enabled = backEnabled,
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

/** Collapsible large top app bar used across secondary Hopwise screens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopwiseLargeTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backEnabled: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    LargeTopAppBar(
        modifier = modifier,
        title = {
            Column {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                HopwiseIconButton(
                    icon = R.drawable.ic_arrow_left,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    enabled = backEnabled,
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Preview(name = "Top Bar Light")
@Composable
private fun HopwiseTopBarLightPreview() {
    HopwiseTheme(darkTheme = false) {
        HopwiseTopBar(title = "", onBack = {})
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Large Top Bar Light")
@Composable
private fun HopwiseLargeTopBarLightPreview() {
    HopwiseTheme(darkTheme = false) {
        HopwiseLargeTopBar(
            title = "Todos",
            subtitle = "2 of 5 done",
            scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
            onBack = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Large Top Bar Dark")
@Composable
private fun HopwiseLargeTopBarDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        HopwiseLargeTopBar(
            title = "Todos",
            subtitle = "2 of 5 done",
            scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
            onBack = {},
        )
    }
}
