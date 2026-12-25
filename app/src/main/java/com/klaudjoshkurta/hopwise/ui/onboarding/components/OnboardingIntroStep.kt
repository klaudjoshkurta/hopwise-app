package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.tips.TutorialTips
import com.klaudjoshkurta.hopwise.ui.tips.components.TutorialBadgePill
import com.klaudjoshkurta.hopwise.ui.tips.components.TutorialGifMedia
import com.klaudjoshkurta.hopwise.ui.tips.components.TutorialProTipCallout
import com.klaudjoshkurta.hopwise.ui.tips.components.rememberTutorialGifImageLoader
import kotlinx.coroutines.launch

/**
 * The first onboarding step: an interactive, swipeable walkthrough introducing how Hopwise works
 * using animated GIF media for each core workflow. The exact same [TutorialTips] remain available
 * after onboarding in Menu → Tips & Tricks.
 */
@Composable
fun OnboardingIntroStep(
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    val tips = TutorialTips
    val pagerState = rememberPagerState(pageCount = { tips.size })
    val scope = rememberCoroutineScope()
    val gifImageLoader = rememberTutorialGifImageLoader()

    val isLastPage = pagerState.currentPage == tips.lastIndex

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(spacing.xs))
            Text(
                text = stringResource(R.string.onboarding_intro_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                modifier = Modifier.padding(horizontal = spacing.xl),
            )
            Spacer(Modifier.height(spacing.md))

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = spacing.xl),
                pageSpacing = spacing.md,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val tip = tips[page]
                TutorialGifMedia(
                    gifRes = tip.gifRes,
                    contentDescription = stringResource(tip.mediaDescriptionRes),
                    accent = tip.accent,
                    imageLoader = gifImageLoader,
                )
            }

            Spacer(Modifier.height(spacing.lg))

            TutorialPagerDots(
                currentPage = pagerState.currentPage,
                pageCount = tips.size,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(spacing.xl))

            AnimatedContent(
                targetState = pagerState.currentPage,
                transitionSpec = {
                    val spec = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
                    fadeIn(spec) togetherWith fadeOut(spec)
                },
                label = "tutorialCopy",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl),
            ) { pageIndex ->
                val tip = tips[pageIndex]
                val badgeText = stringResource(
                    R.string.tips_step_badge,
                    pageIndex + 1,
                    stringResource(tip.badgeRes),
                )
                Column(Modifier.fillMaxWidth()) {
                    TutorialBadgePill(
                        text = badgeText,
                        icon = tip.icon,
                        accent = tip.accent,
                    )
                    Spacer(Modifier.height(spacing.md))
                    Text(
                        text = stringResource(tip.titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(spacing.sm))
                    Text(
                        text = stringResource(tip.bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(spacing.lg))
                    TutorialProTipCallout(
                        text = stringResource(tip.proTipRes),
                        accent = tip.accent,
                    )
                }
            }

            Spacer(Modifier.height(spacing.xl))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(
                    start = spacing.xl,
                    end = spacing.xl,
                    top = spacing.sm,
                    bottom = spacing.lg,
                ),
        ) {
            OnboardingButton(
                text = stringResource(
                    if (isLastPage) R.string.onboarding_get_started else R.string.onboarding_next,
                ),
                onClick = {
                    if (isLastPage) {
                        onNext()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
            )
            TextButton(
                onClick = onNext,
                enabled = !isLastPage,
                modifier = Modifier
                    .padding(top = spacing.xs)
                    .alpha(if (isLastPage) 0f else 1f),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_skip_tutorial),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun TutorialPagerDots(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.onboarding_tutorial_page, currentPage + 1, pageCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                label = "tutorialDotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.outlineVariant,
                label = "tutorialDotColor",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Preview(name = "Intro Tutorial Light")
@Composable
private fun OnboardingIntroStepLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            OnboardingIntroStep(onNext = {})
        }
    }
}

@Preview(name = "Intro Tutorial Dark")
@Composable
private fun OnboardingIntroStepDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            OnboardingIntroStep(onNext = {})
        }
    }
}
