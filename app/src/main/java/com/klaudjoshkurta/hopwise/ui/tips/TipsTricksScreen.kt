package com.klaudjoshkurta.hopwise.ui.tips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseLargeTopBar
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.tips.components.TutorialBadgePill
import com.klaudjoshkurta.hopwise.ui.tips.components.TutorialGifMedia
import com.klaudjoshkurta.hopwise.ui.tips.components.TutorialProTipCallout
import com.klaudjoshkurta.hopwise.ui.tips.components.rememberTutorialGifImageLoader

/**
 * Dedicated Tips & Tricks screen reachable from Menu, presenting the same animated GIF guides
 * shown during onboarding so users can revisit how Hopwise works anytime.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipsTricksScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
    val gifImageLoader = rememberTutorialGifImageLoader()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            HopwiseLargeTopBar(
                title = stringResource(R.string.nav_tips_tricks),
                scrollBehavior = scrollBehavior,
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = spacing.xl,
                end = spacing.xl,
                top = spacing.sm,
                bottom = navBarBottom + spacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            item(key = "intro") {
                Text(
                    text = stringResource(R.string.tips_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = spacing.xs),
                )
            }
            itemsIndexed(TutorialTips, key = { _, tip -> tip.id }) { index, tip ->
                TipGuideCard(
                    stepNumber = index + 1,
                    tip = tip,
                    imageLoader = gifImageLoader,
                )
            }
        }
    }
}

@Composable
private fun TipGuideCard(
    stepNumber: Int,
    tip: TutorialTip,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    val badgeText = stringResource(
        R.string.tips_step_badge,
        stepNumber,
        stringResource(tip.badgeRes),
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(spacing.lg)) {
            TutorialBadgePill(
                text = badgeText,
                icon = tip.icon,
                accent = tip.accent,
            )
            Spacer(Modifier.height(spacing.md))
            TutorialGifMedia(
                gifRes = tip.gifRes,
                contentDescription = stringResource(tip.mediaDescriptionRes),
                accent = tip.accent,
                shape = MaterialTheme.shapes.medium,
                imageLoader = imageLoader,
            )
            Spacer(Modifier.height(spacing.lg))
            Text(
                text = stringResource(tip.titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(spacing.xs))
            Text(
                text = stringResource(tip.bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(spacing.md))
            TutorialProTipCallout(
                text = stringResource(tip.proTipRes),
                accent = tip.accent,
                containerColor = colors.surface,
            )
        }
    }
}

@Preview(name = "Tips & Tricks Light")
@Composable
private fun TipsTricksScreenLightPreview() {
    HopwiseTheme(darkTheme = false) {
        TipsTricksScreen(onBack = {})
    }
}

@Preview(name = "Tips & Tricks Dark")
@Composable
private fun TipsTricksScreenDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        TipsTricksScreen(onBack = {})
    }
}
