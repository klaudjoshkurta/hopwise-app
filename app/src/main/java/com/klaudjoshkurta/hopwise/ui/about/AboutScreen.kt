package com.klaudjoshkurta.hopwise.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.about.components.AboutCredit
import com.klaudjoshkurta.hopwise.ui.about.components.AboutCreditRow
import com.klaudjoshkurta.hopwise.ui.about.components.AboutCredits
import com.klaudjoshkurta.hopwise.ui.about.components.AboutCreditsCard
import com.klaudjoshkurta.hopwise.ui.about.components.AboutHeader
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseLargeTopBar
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * What Hopwise is and its version, in a yellow card, then the credits (map, avatars, icons, font)
 * in a rounded card, and a link to the privacy policy.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val spacing = HopwiseTheme.spacing
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseLargeTopBar(
                title = stringResource(R.string.nav_about),
                scrollBehavior = scrollBehavior,
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = spacing.xl, end = spacing.xl, top = spacing.sm, bottom = spacing.xxl),
        ) {
            AboutHeader(versionName)
            Spacer(Modifier.height(spacing.lg))
            Text(
                text = stringResource(R.string.about_disclaimer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = spacing.xs),
            )
            Spacer(Modifier.height(spacing.xxl))
            Text(
                text = stringResource(R.string.about_credits),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = spacing.xs, bottom = 10.dp)
                    .semantics { heading() },
            )
            AboutCreditsCard(AboutCredits)
            Spacer(Modifier.height(spacing.lg))
            val privacyUrl = stringResource(R.string.privacy_policy_url)
            AboutCreditRow(
                credit = AboutCredit(R.string.about_privacy_policy, R.string.about_privacy_policy_detail, R.drawable.ic_info),
                onClick = { uriHandler.openUri(privacyUrl) },
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            )
        }
    }
}
