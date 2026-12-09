package com.klaudjoshkurta.hopwise.ui.home.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack

/** Height of [HomeRecenterButton], so Home can place it just above the sheet. */
val HomeRecenterButtonHeight = 40.dp

/**
 * "Back to my location": a filled white pill shown over the map once the user has panned away
 * from their own pin. Tapping it flies the camera back.
 */
@Composable
fun HomeRecenterButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = InkBlack),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 6.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(HomeRecenterButtonHeight),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_locate_fixed),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.map_recenter), style = MaterialTheme.typography.labelLarge)
    }
}
