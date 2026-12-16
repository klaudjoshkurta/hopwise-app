package com.klaudjoshkurta.hopwise.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont

private val GoogleSans = GoogleFont("Google Sans")

val GoogleSansFontFamily = FontFamily(
    Font(googleFont = GoogleSans, weight = FontWeight.Normal),
    Font(googleFont = GoogleSans, weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(googleFont = GoogleSans, weight = FontWeight.Medium),
    Font(googleFont = GoogleSans, weight = FontWeight.Medium, style = FontStyle.Italic),
    Font(googleFont = GoogleSans, weight = FontWeight.SemiBold),
    Font(googleFont = GoogleSans, weight = FontWeight.SemiBold, style = FontStyle.Italic),
    Font(googleFont = GoogleSans, weight = FontWeight.Bold),
    Font(googleFont = GoogleSans, weight = FontWeight.Bold, style = FontStyle.Italic),
)

// Set of Material typography styles using Google Sans
val Typography = Typography(fontFamily = GoogleSansFontFamily)