package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The Home sheet's drag handle, hidden once the sheet is (or is settling) fully open. In its place
 * sits a status-bar-tall gap, so the list never slides under the clock and icons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSheetHandle(fullyExpanded: Boolean) {
    AnimatedContent(
        targetState = fullyExpanded,
        transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = false) },
        label = "sheetHandle",
    ) { expanded ->
        if (expanded) {
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
        } else {
            BottomSheetDefaults.DragHandle()
        }
    }
}
