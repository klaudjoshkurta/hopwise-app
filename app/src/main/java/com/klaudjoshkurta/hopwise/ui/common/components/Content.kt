package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/** Standard Material 3 filled button with an optional leading [icon]. */
@Composable
fun HopwiseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(HopwiseTheme.spacing.sm))
        }
        Text(text)
    }
}

/** Full-width 56dp primary CTA button used at the bottom of form and onboarding screens. */
@Composable
fun HopwisePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Standard Material 3 outlined button. */
@Composable
fun HopwiseOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        Text(text)
    }
}

@Preview(name = "Buttons Light")
@Composable
private fun HopwiseButtonsLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.sm),
            modifier = Modifier.padding(HopwiseTheme.spacing.lg),
        ) {
            HopwiseButton(text = "Add place", onClick = {}, icon = R.drawable.ic_plus)
            HopwiseOutlinedButton(text = "Use my location", onClick = {})
            HopwisePrimaryButton(text = "Save", onClick = {})
        }
    }
}

@Preview(name = "Buttons Dark")
@Composable
private fun HopwiseButtonsDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Column(
            verticalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.sm),
            modifier = Modifier.padding(HopwiseTheme.spacing.lg),
        ) {
            HopwiseButton(text = "Add place", onClick = {}, icon = R.drawable.ic_plus)
            HopwiseOutlinedButton(text = "Use my location", onClick = {})
            HopwisePrimaryButton(text = "Save", onClick = {})
        }
    }
}
