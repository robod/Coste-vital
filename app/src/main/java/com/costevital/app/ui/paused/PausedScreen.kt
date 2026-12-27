package com.costevital.app.ui.paused

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.costevital.app.R
import com.costevital.app.billing.FakeBillingManager
import com.costevital.app.data.local.BillingCycle
import com.costevital.app.data.local.CoolingDuration
import com.costevital.app.data.local.PausedItem
import com.costevital.app.data.local.PurchaseMode
import com.costevital.app.data.local.SubscriptionItem
import com.costevital.app.domain.CostCalculator
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.paywall.PaywallDialog
import com.costevital.app.ui.paywall.PaywallReason
import com.costevital.app.ui.util.formatHours
import com.costevital.app.ui.util.formatMoney
import com.costevital.app.ui.util.formatPercent
import com.costevital.app.ui.util.workTimeEquivalentText
import kotlin.math.ceil
import kotlinx.coroutines.launch

private const val DAY_MS = 24.0 * 60.0 * 60.0 * 1000.0

@Composable
fun PausedScreen(
    viewModel: CosteVitalViewModel,
    onGoToSettings: () -> Unit = {},
) {
    val waitingItems by viewModel.waitingItems.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val totalSaved by viewModel.totalSaved.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val priceText by viewModel.priceText.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var paywallReason by rememberSaveable { mutableStateOf<PaywallReason?>(null) }
    var subscriptionToCancel by remember { mutableStateOf<SubscriptionItem?>(null) }

    val symbol = settings.currencySymbol
    val savedMessage = stringResource(R.string.paused_saved_message)
    val alreadyMessage = stringResource(R.string.paused_saved_already)
    val proMessage = stringResource(R.string.paywall_unlocked)
    val purchaseErrorMessage = stringResource(R.string.paywall_purchase_error)
    val freeLimitMessage = stringResource(
        R.string.paused_subscription_limits_free,
        FakeBillingManager.FREE_MAX_ACTIVE_SUBSCRIPTIONS,
    )
    val cancelSuccessMessage = stringResource(R.string.paused_subscription_cancelled)
    val cancelFailedMessage = stringResource(R.string.paused_subscription_cancel_failed)
    val annualTotal = subscriptions
        .filter { it.active }
        .sumOf { it.annualAmount }

    paywallReason?.let { reason ->
        PaywallDialog(
            reason = reason,
            priceText = priceText,
            onDismiss = { paywallReason = null },
            onBuy = {
                paywallReason = null
                if (activity == null) {
                    scope.launch { snackbarHostState.showSnackbar(purchaseErrorMessage) }
                } else {
                    viewModel.purchasePro(
                        activity = activity,
                        onPurchased = { scope.launch { snackbarHostState.showSnackbar(proMessage) } },
                        onFailed = { scope.launch { snackbarHostState.showSnackbar(purchaseErrorMessage) } },
                    )
                }
            },
        )
    }

    subscriptionToCancel?.let { item ->
        AlertDialog(
            onDismissRequest = { subscriptionToCancel = null },
            title = { Text(text = stringResource(R.string.paused_subscription_cancel_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.paused_subscription_cancel_message,
                        item.name,
                        formatMoney(item.annualAmount, symbol),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        subscriptionToCancel = null
                        viewModel.cancelSubscriptionAndSave(item.id) { added ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (added) cancelSuccessMessage else cancelFailedMessage,
                                )
                            }
                        }
                    },
                ) {
                    Text(text = stringResource(R.string.paused_subscription_cancel_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { subscriptionToCancel = null }) {
                    Text(text = stringResource(R.string.paused_subscription_cancel_dismiss))
                }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.paused_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.paused_saved_total_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = formatMoney(totalSaved, symbol),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (totalSaved > 0.0) {
                        if (settings.isProfileConfigured) {
                            CostCalculator.workHours(totalSaved, settings.hourlyNetRate)?.let { hours ->
                                WorkTimeLine(hours, settings.weeklyHours)
                            }
                        } else {
                            SettingsHint(onGoToSettings)
                        }
                        FutureValueLines(
                            CostCalculator.futureValueOneTime(
                                totalSaved,
                                settings.expectedAnnualReturn,
                                settings.projectionYears.toDouble(),
                            ),
                            settings.expectedAnnualReturn,
                            symbol,
                            settings.projectionYears,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.paused_waiting_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (waitingItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.paused_waiting_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                waitingItems.forEach { item ->
                    PausedItemCard(
                        item = item,
                        symbol = symbol,
                        onBought = { viewModel.markBought(item.id) },
                        onSaved = {
                            viewModel.markSaved(item.id) { added ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (added) savedMessage else alreadyMessage,
                                    )
                                }
                            }
                        },
                    )
                }
            }

            Text(
                text = stringResource(R.string.paused_subscriptions_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.paused_subscriptions_total,
                            formatMoney(annualTotal, symbol),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (annualTotal > 0.0) {
                        if (settings.isProfileConfigured) {
                            CostCalculator.workHours(annualTotal, settings.hourlyNetRate)?.let { hours ->
                                WorkTimeLine(hours, settings.weeklyHours)
                            }
                        } else {
                            SettingsHint(onGoToSettings)
                        }
                        val monthly = annualTotal / 12.0
                        FutureValueLines(
                            CostCalculator.futureValueMonthly(
                                monthly,
                                settings.expectedAnnualReturn,
                                settings.projectionYears.toDouble(),
                            ),
                            settings.expectedAnnualReturn,
                            symbol,
                            settings.projectionYears,
                        )
                    }
                    Text(
                        text = freeLimitMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (subscriptions.isEmpty()) {
                Text(
                    text = stringResource(R.string.paused_subscriptions_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                subscriptions.forEach { item ->
                    SubscriptionRow(
                        item = item,
                        symbol = symbol,
                        hourlyNetRate = settings.hourlyNetRate,
                        onActiveChange = { active ->
                            viewModel.setSubscriptionActive(item, active) {
                                paywallReason = PaywallReason.SUBSCRIPTION_LIMIT
                            }
                        },
                        onCancelAndSave = { subscriptionToCancel = item },
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkTimeLine(hours: Double, weeklyHours: Double) {
    val equivalent = workTimeEquivalentText(hours, weeklyHours) ?: return
    Text(
        text = stringResource(
            R.string.paused_saved_hours_recovered,
            formatHours(hours),
            equivalent,
        ),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun FutureValueLines(value: Double, annualReturn: Double, symbol: String, years: Int) {
    Text(
        text = stringResource(
            R.string.paused_saved_future_value,
            years,
            formatMoney(value, symbol),
        ),
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        text = stringResource(
            R.string.paused_saved_future_disclaimer,
            formatPercent(annualReturn),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsHint(onGoToSettings: () -> Unit) {
    TextButton(onClick = onGoToSettings) {
        Text(text = stringResource(R.string.paused_saved_hours_missing))
    }
}

@Composable
private fun PausedItemCard(
    item: PausedItem,
    symbol: String,
    onBought: () -> Unit,
    onSaved: () -> Unit,
) {
    val days = remember(item.remindAtEpochMs) {
        ceil((item.remindAtEpochMs - System.currentTimeMillis()) / DAY_MS)
            .toInt()
            .coerceAtLeast(0)
    }
    val coolingLabelRes = when (item.coolingDuration) {
        CoolingDuration.COOLING_48H -> R.string.calculator_pause_chip_48h
        CoolingDuration.COOLING_7D -> R.string.calculator_pause_chip_7d
        CoolingDuration.COOLING_30D -> R.string.calculator_pause_chip_30d
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = purchaseModeLabel(item.mode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatMoney(item.amount, symbol),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = stringResource(R.string.paused_cooling_duration, stringResource(coolingLabelRes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (days <= 0) {
                    stringResource(R.string.paused_due_now)
                } else {
                    pluralStringResource(R.plurals.paused_days_remaining, days, days)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onBought, modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.paused_action_bought))
                }
                Button(onClick = onSaved, modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.paused_action_saved))
                }
            }
        }
    }
}

@Composable
private fun purchaseModeLabel(mode: PurchaseMode): String = stringResource(
    when (mode) {
        PurchaseMode.ONE_TIME -> R.string.calculator_mode_one_time
        PurchaseMode.WEEKLY -> R.string.calculator_mode_weekly
        PurchaseMode.MONTHLY -> R.string.calculator_mode_monthly
        PurchaseMode.QUARTERLY -> R.string.calculator_mode_quarterly
        PurchaseMode.YEARLY -> R.string.calculator_mode_yearly
    },
)

@Composable
private fun SubscriptionRow(
    item: SubscriptionItem,
    symbol: String,
    hourlyNetRate: Double,
    onActiveChange: (Boolean) -> Unit,
    onCancelAndSave: () -> Unit,
) {
    val perPeriod = stringResource(
        when (item.billingCycle) {
            BillingCycle.WEEKLY -> R.string.paused_subscription_per_week
            BillingCycle.MONTHLY -> R.string.paused_subscription_per_month
            BillingCycle.QUARTERLY -> R.string.paused_subscription_per_quarter
            BillingCycle.YEARLY -> R.string.paused_subscription_per_year
        },
        formatMoney(item.amount, symbol),
    )
    val annual = item.annualAmount
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = perPeriod,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.paused_subscription_annual,
                            formatMoney(annual, symbol),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CostCalculator.workHours(annual, hourlyNetRate)?.let { hours ->
                        Text(
                            text = stringResource(
                                R.string.paused_subscription_hours_year,
                                formatHours(hours),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(checked = item.active, onCheckedChange = onActiveChange)
            }
            if (item.active) {
                TextButton(onClick = onCancelAndSave) {
                    Text(text = stringResource(R.string.paused_subscription_cancel_action))
                }
            }
        }
    }
}
