package com.klaudjoshkurta.hopwise.ui.about.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** One credit: what is used ([title]), who made it and its licence ([detail]), and an [icon]. */
data class AboutCredit(@param:StringRes val title: Int, @param:StringRes val detail: Int, @param:DrawableRes val icon: Int)

/** Everything Hopwise credits, in the order the About screen lists them. */
val AboutCredits: List<AboutCredit> = listOf(
    AboutCredit(R.string.about_credit_map, R.string.about_credit_map_detail, R.drawable.ic_marker_map_pin),
    AboutCredit(R.string.about_credit_avatars, R.string.about_credit_avatars_detail, R.drawable.ic_shuffle),
    AboutCredit(R.string.about_credit_icons, R.string.about_credit_icons_detail, R.drawable.ic_marker_star),
    AboutCredit(R.string.about_credit_font, R.string.about_credit_font_detail, R.drawable.ic_type),
)

/** A rounded card holding the [AboutCreditRow]s, with dashed dividers between them. */
@Composable
fun AboutCreditsCard(credits: List<AboutCredit>, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape),
    ) {
        credits.forEachIndexed { index, credit ->
            if (index > 0) DashedDivider(Modifier.padding(start = 56.dp), inset = HopwiseTheme.spacing.lg)
            AboutCreditRow(credit)
        }
    }
}

/**
 * A credit: its icon on a soft blue square, the title, and the detail underneath in a muted colour.
 * With [onClick] the row becomes a link and shows a chevron.
 */
@Composable
fun AboutCreditRow(credit: AboutCredit, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = spacing.lg, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(colors.primaryContainer, MaterialTheme.shapes.small),
        ) {
            Icon(
                painter = painterResource(credit.icon),
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(spacing.lg))
        Column(Modifier.weight(1f)) {
            Text(stringResource(credit.title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(credit.detail),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(spacing.sm))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
