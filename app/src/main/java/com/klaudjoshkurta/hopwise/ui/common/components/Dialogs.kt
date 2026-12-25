package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme

/**
 * Standard Material 3 confirmation/disclosure dialog used across Hopwise.
 * Set [destructive] = `true` for irreversible actions like deleting a saved place.
 */
@Composable
fun HopwiseDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        },
    )
}

@Preview(name = "Dialog Light")
@Composable
private fun HopwiseDialogLightPreview() {
    HopwiseTheme(darkTheme = false) {
        HopwiseDialog(
            title = "Delete this place?",
            body = "This removes the place and its todos from your device.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            onConfirm = {},
            onDismiss = {},
            destructive = true,
        )
    }
}

@Preview(name = "Dialog Dark")
@Composable
private fun HopwiseDialogDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        HopwiseDialog(
            title = "Allow background location?",
            body = "Hopwise uses background location solely to notify you when you arrive near a saved place with open todos.",
            confirmLabel = "Continue",
            dismissLabel = "Not now",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
