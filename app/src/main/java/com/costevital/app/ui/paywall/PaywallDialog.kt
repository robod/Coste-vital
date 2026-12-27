package com.costevital.app.ui.paywall

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.costevital.app.R
import com.costevital.app.billing.FakeBillingManager

/** Motivo por el que se abre el paywall. */
enum class PaywallReason {
    PAUSED_LIMIT,
    SUBSCRIPTION_LIMIT,
    ADVANCED_SCENARIOS,
}

/**
 * Diálogo del paywall. Explica el motivo y aclara que Pro es un pago único,
 * sin suscripciones ni anuncios. Si Google Play devuelve el precio formateado
 * ([priceText]), el botón lo muestra; si no, usa el texto de respaldo de strings.xml.
 */
@Composable
fun PaywallDialog(
    reason: PaywallReason,
    priceText: String?,
    onDismiss: () -> Unit,
    onBuy: () -> Unit,
) {
    val reasonText = when (reason) {
        PaywallReason.PAUSED_LIMIT -> stringResource(
            R.string.paywall_reason_paused,
            FakeBillingManager.FREE_MAX_ACTIVE_PAUSES,
        )
        PaywallReason.SUBSCRIPTION_LIMIT -> stringResource(
            R.string.paywall_reason_subscriptions,
            FakeBillingManager.FREE_MAX_ACTIVE_SUBSCRIPTIONS,
        )
        PaywallReason.ADVANCED_SCENARIOS -> stringResource(R.string.paywall_reason_advanced)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.paywall_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = reasonText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.paywall_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onBuy) {
                Text(
                    text = priceText?.let {
                        stringResource(R.string.paywall_buy_with_price, it)
                    } ?: stringResource(R.string.paywall_buy),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.paywall_not_now))
            }
        },
    )
}
