package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack

/** Round white search button, the same size as [HomeAvatarButton] so the two sit as a pair. */
@Composable
fun HomeSearchButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        // The map is always the light Positron style, so the button stays white in dark theme too.
        color = Color.White,
        contentColor = InkBlack,
        shadowElevation = 4.dp,
        modifier = modifier.size(HomeMapButtonSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = stringResource(R.string.nav_search),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
