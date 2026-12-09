package com.klaudjoshkurta.hopwise.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.designsystem.component.AppScreen
import com.klaudjoshkurta.hopwise.designsystem.component.AppTopBar
import com.klaudjoshkurta.hopwise.ui.about.components.AboutCreditRow
import com.klaudjoshkurta.hopwise.ui.about.components.AboutCredits
import com.klaudjoshkurta.hopwise.ui.about.components.AboutHeader
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.ListSectionHeader

/**
 * What Hopwise is, its version, where the data comes from, and credits for what it's built on.
 * Static content: no ViewModel, the version is read from the installed package.
 */
@Composable
fun AboutScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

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
            AboutHeader(versionName)
            Spacer(Modifier.height(8.dp))
            ListSectionHeader(stringResource(R.string.about_credits))
            AboutCredits.forEachIndexed { index, credit ->
                if (index > 0) DashedDivider(thickness = 2.dp, inset = 0.dp)
                AboutCreditRow(credit)
            }
        }
    }
}
