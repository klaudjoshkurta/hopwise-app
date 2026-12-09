package com.klaudjoshkurta.hopwise.ui.about.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R

/** One credit: what is used ([title]) and who made it, with its licence ([detail]). */
data class AboutCredit(@StringRes val title: Int, @StringRes val detail: Int)

/** Everything Hopwise credits, in the order the About screen lists them. */
val AboutCredits: List<AboutCredit> = listOf(
    AboutCredit(R.string.about_credit_data, R.string.about_data_source),
    AboutCredit(R.string.about_credit_map, R.string.about_credit_map_detail),
    AboutCredit(R.string.about_credit_avatars, R.string.about_credit_avatars_detail),
    AboutCredit(R.string.about_credit_icons, R.string.about_credit_icons_detail),
    AboutCredit(R.string.about_credit_font, R.string.about_credit_font_detail),
)

/** A credit's title with its detail underneath in a muted colour. */
@Composable
fun AboutCreditRow(credit: AboutCredit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(stringResource(credit.title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(credit.detail),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
