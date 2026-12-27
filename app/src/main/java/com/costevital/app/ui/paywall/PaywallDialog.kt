package com.costevital.app.ui.paywall

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.costevital.app.R

/** Diálogo que se muestra al alcanzar un límite del tier gratis. */
@Composable
fun PaywallDialog(
    onDismiss: () -> Unit,
    onBuy: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.paywall_title)) },
        text = { Text(text = stringResource(R.string.paywall_message)) },
        confirmButton = {
            TextButton(onClick = onBuy) {
                Text(text = stringResource(R.string.paywall_buy))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.paywall_not_now))
            }
        },
    )
}
