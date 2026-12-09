package com.klaudjoshkurta.hopwise.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.klaudjoshkurta.hopwise.R

/*
 * Google Sans (SIL Open Font License 1.1, https://github.com/googlefonts/googlesans), shipped as
 * one variable font. Each weight the app uses points at the same file with its own weight axis
 * setting, so bold text is drawn bold rather than faked.
 */
@OptIn(ExperimentalTextApi::class)
private fun googleSans(weight: FontWeight) = Font(
    resId = R.font.google_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val GoogleSans = FontFamily(
    googleSans(FontWeight.Normal),
    googleSans(FontWeight.Medium),
    googleSans(FontWeight.SemiBold),
    googleSans(FontWeight.Bold),
)

private val Base = Typography()

private fun TextStyle.withGoogleSans() = copy(fontFamily = GoogleSans)

/** Material 3 sizes and weights, in Google Sans. */
val HopwiseTypography = Typography(
    displayLarge = Base.displayLarge.withGoogleSans(),
    displayMedium = Base.displayMedium.withGoogleSans(),
    displaySmall = Base.displaySmall.withGoogleSans(),
    headlineLarge = Base.headlineLarge.withGoogleSans(),
    headlineMedium = Base.headlineMedium.withGoogleSans(),
    headlineSmall = Base.headlineSmall.withGoogleSans(),
    titleLarge = Base.titleLarge.withGoogleSans(),
    titleMedium = Base.titleMedium.withGoogleSans(),
    titleSmall = Base.titleSmall.withGoogleSans(),
    bodyLarge = Base.bodyLarge.withGoogleSans(),
    bodyMedium = Base.bodyMedium.withGoogleSans(),
    bodySmall = Base.bodySmall.withGoogleSans(),
    labelLarge = Base.labelLarge.withGoogleSans(),
    labelMedium = Base.labelMedium.withGoogleSans(),
    labelSmall = Base.labelSmall.withGoogleSans(),
)
