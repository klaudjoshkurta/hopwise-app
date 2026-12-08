package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.klaudjoshkurta.hopwise.designsystem.theme.HopwiseTheme

@Composable
fun HomeTopBar() {
    CenterAlignedTopAppBar(
        title = {}
    )
}

@Preview(widthDp = 412)
@Composable
fun HomeTopBarPreview() {
    HopwiseTheme {
        HomeTopBar()
    }
}