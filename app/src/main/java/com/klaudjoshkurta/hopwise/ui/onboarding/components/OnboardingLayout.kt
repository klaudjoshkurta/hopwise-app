package com.klaudjoshkurta.hopwise.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.HopwiseIconButton
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * Persistent top chrome shared across all onboarding steps: back button on the left (invisible
 * on step 1 while reserving space), animated step pills centered, and a compact counter on the
 * right.
 */
@Composable
fun OnboardingTopBar(
    stepIndex: Int,
    stepCount: Int,
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = HopwiseTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = spacing.sm),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.width(56.dp),
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showBack,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                HopwiseIconButton(
                    icon = R.drawable.ic_arrow_left,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
            }
        }
        OnboardingStepDots(
            currentIndex = stepIndex,
            stepCount = stepCount,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier
                .width(56.dp)
                .padding(end = spacing.md),
        ) {
            Text(
                text = stringResource(R.string.onboarding_step_short, stepIndex + 1, stepCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Already announced by OnboardingStepDots as "Step X of Y".
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/**
 * Shared screen scaffold for every onboarding step and standalone privacy re-consent:
 * scrollable header + optional [hero] + body content above a consistent pinned [bottomBar].
 */
@Composable
fun OnboardingStepScaffold(
    title: String,
    body: String,
    bottomBar: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    includeStatusBarPadding: Boolean = false,
    hero: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl),
        ) {
            if (hero != null) {
                Spacer(Modifier.height(if (includeStatusBarPadding) spacing.lg else spacing.xs))
                hero()
                Spacer(Modifier.height(spacing.xxl))
            } else {
                Spacer(Modifier.height(if (includeStatusBarPadding) spacing.xl else spacing.sm))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(spacing.sm))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(spacing.xl))
            content()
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
            content = bottomBar,
        )
    }
}

/**
 * Rounded brand-tinted hero illustration card shared across Welcome, Location, and Privacy steps.
 */
@Composable
fun OnboardingHeroCard(
    containerColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(containerColor),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.12f, size.height * 0.15f),
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.16f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.90f, size.height * 0.88f),
            )
        }
        content()
    }
}

/**
 * Grouped rounded card matching Hopwise's Menu and About cards (`surfaceContainerLow` + `large`
 * corners). Separate child rows with [OnboardingRowDivider] or [DashedDivider].
 */
@Composable
fun OnboardingGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape),
        content = content,
    )
}

/**
 * One informational row inside an [OnboardingGroupedCard]: a `44.dp` tinted icon tile alongside
 * a title and muted description.
 */
@Composable
fun OnboardingInfoRow(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    tileContainer: Color,
    tileContent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = HopwiseTheme.spacing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.lg, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(tileContainer, MaterialTheme.shapes.medium),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tileContent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(spacing.lg))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Dashed divider between [OnboardingInfoRow]s, aligned under the text column. */
@Composable
fun OnboardingRowDivider(modifier: Modifier = Modifier) {
    DashedDivider(modifier.padding(start = 60.dp), inset = HopwiseTheme.spacing.lg)
}
