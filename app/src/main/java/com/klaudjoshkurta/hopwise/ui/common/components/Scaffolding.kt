package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
 * Standard top app bar used across Hopwise screens, with consistent surface container color,
 * accessible back button, and optional subtitle or actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopwiseTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backEnabled: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Column {
                Text(text = title, modifier = Modifier.semantics { heading() })
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    )
}

/** Collapsible large top app bar used on Settings and Edit Profile. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopwiseLargeTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    LargeTopAppBar(
        modifier = modifier,
        title = { Text(text = title, modifier = Modifier.semantics { heading() }) },
        navigationIcon = {
            if (onBack != null) {
                HopwiseIconButton(
                    icon = R.drawable.ic_arrow_left,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
            }
        },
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
        HopwiseTopBar(title = "Todos", subtitle = "2 of 5 done", onBack = {})
    }
}

@Preview(name = "Top Bar Dark")
@Composable
private fun HopwiseTopBarDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        HopwiseTopBar(title = "Todos", subtitle = "2 of 5 done", onBack = {})
    }
}
