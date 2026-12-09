package com.klaudjoshkurta.hopwise.ui.about

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.ui.stops.DashedDivider
import com.klaudjoshkurta.hopwise.ui.stops.ListSectionHeader

/** What Hopwise is, its version, where the data comes from, and credits for what it's built on. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    AboutContent(versionName = versionName, onBack = onBack)
}

@Composable
fun AboutContent(versionName: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    AppScreen(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.nav_about),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Header(versionName)
            Spacer(Modifier.height(8.dp))
            ListSectionHeader(stringResource(R.string.about_credits))
            CREDITS.forEachIndexed { index, credit ->
                if (index > 0) DashedDivider(thickness = 2.dp, inset = 0.dp)
                CreditRow(credit)
            }
        }
    }
}

@Composable
private fun Header(versionName: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.img_onboarding_bus),
            contentDescription = null,
            modifier = Modifier.size(140.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.about_version, versionName),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.about_body),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

private data class Credit(@StringRes val title: Int, @StringRes val detail: Int)

private val CREDITS = listOf(
    Credit(R.string.about_credit_data, R.string.about_data_source),
    Credit(R.string.about_credit_map, R.string.about_credit_map_detail),
    Credit(R.string.about_credit_avatars, R.string.about_credit_avatars_detail),
    Credit(R.string.about_credit_icons, R.string.about_credit_icons_detail),
    Credit(R.string.about_credit_font, R.string.about_credit_font_detail),
)

@Composable
private fun CreditRow(credit: Credit) {
    Column(
        Modifier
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
