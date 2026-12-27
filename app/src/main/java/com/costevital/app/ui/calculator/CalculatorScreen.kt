package com.costevital.app.ui.calculator

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.costevital.app.R
import com.costevital.app.billing.FakeBillingManager
import com.costevital.app.data.local.PurchaseMode
import com.costevital.app.domain.CostCalculator
import com.costevital.app.domain.UserSettings
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.paywall.PaywallDialog
import com.costevital.app.ui.util.formatHours
import com.costevital.app.ui.util.formatMoney
import com.costevital.app.ui.util.formatPercent
import com.costevital.app.ui.util.parseDecimalInput
import com.costevital.app.ui.util.sanitizeDecimalInput
import kotlinx.coroutines.launch

/** Horizonte fijo que pide la SPEC para las tarjetas de valor futuro. */
private const val FUTURE_YEARS = 10

private enum class ModeOption(val mode: PurchaseMode, @StringRes val labelRes: Int) {
    ONE_TIME(PurchaseMode.ONE_TIME, R.string.calculator_mode_one_time),
    MONTHLY(PurchaseMode.MONTHLY, R.string.calculator_mode_monthly),
    YEARLY(PurchaseMode.YEARLY, R.string.calculator_mode_yearly),
}

private data class Projection(
    val hours: Double?,
    val futureValue: Double,
    val realValue: Double,
)

@Composable
fun CalculatorScreen(
    viewModel: CosteVitalViewModel,
    onGoToSettings: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var amountText by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(PurchaseMode.ONE_TIME) }
    var titleText by rememberSaveable { mutableStateOf("") }
    var showPaywall by rememberSaveable { mutableStateOf(false) }

    val amount = parseDecimalInput(amountText) ?: 0.0
    val symbol = settings.currencySymbol
    val projection = remember(amount, mode, settings) { calculateProjection(amount, mode, settings) }
    val defaultTitle = stringResource(R.string.paused_default_title, formatMoney(amount, symbol))
    val pauseSavedMessage = stringResource(R.string.calculator_pause_saved)
    val proMessage = stringResource(R.string.paywall_unlocked)
    val freeLimitMessage = stringResource(
        R.string.calculator_pause_limits_free,
        FakeBillingManager.FREE_MAX_ACTIVE_PAUSES,
    )

    if (showPaywall) {
        PaywallDialog(
            onDismiss = { showPaywall = false },
            onBuy = {
                showPaywall = false
                viewModel.purchasePro {
                    scope.launch { snackbarHostState.showSnackbar(proMessage) }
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
                text = stringResource(R.string.calculator_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = sanitizeDecimalInput(it) },
                label = { Text(text = stringResource(R.string.calculator_amount_label)) },
                placeholder = { Text(text = stringResource(R.string.calculator_amount_placeholder)) },
                prefix = { Text(text = symbol) },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.calculator_mode_label),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeOption.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option.mode,
                        onClick = { mode = option.mode },
                        label = { Text(text = stringResource(option.labelRes)) },
                    )
                }
            }

            // Horas de trabajo neto
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.calculator_hours_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val hours = projection.hours
                    if (settings.isProfileConfigured && hours != null) {
                        Text(
                            text = formatHours(hours),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                R.string.calculator_hours_caption,
                                formatMoney(settings.hourlyNetRate, symbol),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.calculator_hours_missing),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = onGoToSettings) {
                            Text(text = stringResource(R.string.calculator_go_to_settings))
                        }
                    }
                }
            }

            // Valor futuro a 10 años
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.calculator_future_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = formatMoney(projection.futureValue, symbol),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.calculator_future_caption,
                            formatPercent(settings.expectedAnnualReturn),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            // Valor real ajustado por inflación
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.calculator_real_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = formatMoney(projection.realValue, symbol),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.calculator_real_caption,
                            formatPercent(settings.inflationRate),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            // Pausar la compra 30 días
            Text(
                text = stringResource(R.string.calculator_pause_section),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it.take(60) },
                label = { Text(text = stringResource(R.string.calculator_pause_title_label)) },
                placeholder = { Text(text = stringResource(R.string.calculator_pause_title_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val title = titleText.trim().ifBlank { defaultTitle }
                    viewModel.pausePurchase(title, amount, mode) { saved ->
                        if (saved) {
                            titleText = ""
                            scope.launch { snackbarHostState.showSnackbar(pauseSavedMessage) }
                        } else {
                            showPaywall = true
                        }
                    }
                },
                enabled = amount > 0.0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.calculator_pause_button))
            }
            Text(
                text = freeLimitMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun calculateProjection(
    amount: Double,
    mode: PurchaseMode,
    settings: UserSettings,
): Projection {
    val hours = CostCalculator.workHours(amount, settings.hourlyNetRate)
    if (amount <= 0.0) {
        return Projection(hours = hours, futureValue = 0.0, realValue = 0.0)
    }
    val years = FUTURE_YEARS.toDouble()
    val annualReturn = settings.expectedAnnualReturn
    val inflation = settings.inflationRate
    return when (mode) {
        PurchaseMode.ONE_TIME -> {
            val future = CostCalculator.futureValueOneTime(amount, annualReturn, years)
            val real = CostCalculator.futureValueOneTimeReal(amount, annualReturn, inflation, years)
            Projection(hours = hours, futureValue = future, realValue = real)
        }
        PurchaseMode.MONTHLY, PurchaseMode.YEARLY -> {
            val monthly = if (mode == PurchaseMode.MONTHLY) amount else amount / 12.0
            val future = CostCalculator.futureValueMonthly(monthly, annualReturn, years)
            // Equivalente real: se descuenta la inflación del valor futuro nominal.
            val real = CostCalculator.futureValueOneTimeReal(future, 0.0, inflation, years)
            Projection(hours = hours, futureValue = future, realValue = real)
        }
    }
}
