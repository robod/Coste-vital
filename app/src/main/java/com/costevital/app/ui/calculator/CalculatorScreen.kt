package com.costevital.app.ui.calculator

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.costevital.app.R
import com.costevital.app.billing.FakeBillingManager
import com.costevital.app.data.local.BillingCycle
import com.costevital.app.data.local.CoolingDuration
import com.costevital.app.data.local.PurchaseMode
import com.costevital.app.domain.CostCalculator
import com.costevital.app.domain.UserSettings
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.paywall.PaywallDialog
import com.costevital.app.ui.paywall.PaywallReason
import com.costevital.app.ui.share.ShareCardContent
import com.costevital.app.ui.share.ShareCardData
import com.costevital.app.ui.util.formatHours
import com.costevital.app.ui.util.formatMoney
import com.costevital.app.ui.util.formatPercent
import com.costevital.app.ui.util.parseDecimalInput
import com.costevital.app.ui.util.sanitizeDecimalInput
import com.costevital.app.ui.util.workTimeEquivalentText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Horizonte fijo que pide la SPEC para las tarjetas de valor futuro. */
private const val FUTURE_YEARS = 10

private enum class ModeOption(val mode: PurchaseMode, @StringRes val labelRes: Int) {
    ONE_TIME(PurchaseMode.ONE_TIME, R.string.calculator_mode_one_time),
    WEEKLY(PurchaseMode.WEEKLY, R.string.calculator_mode_weekly),
    MONTHLY(PurchaseMode.MONTHLY, R.string.calculator_mode_monthly),
    QUARTERLY(PurchaseMode.QUARTERLY, R.string.calculator_mode_quarterly),
    YEARLY(PurchaseMode.YEARLY, R.string.calculator_mode_yearly),
}

private enum class CoolingOption(
    val duration: CoolingDuration,
    @StringRes val chipRes: Int,
    @StringRes val buttonRes: Int,
    @StringRes val microcopyRes: Int,
    @StringRes val savedRes: Int,
) {
    H48(
        CoolingDuration.COOLING_48H,
        R.string.calculator_pause_chip_48h,
        R.string.calculator_pause_button_48h,
        R.string.calculator_pause_microcopy_48h,
        R.string.calculator_pause_saved_48h,
    ),
    D7(
        CoolingDuration.COOLING_7D,
        R.string.calculator_pause_chip_7d,
        R.string.calculator_pause_button_7d,
        R.string.calculator_pause_microcopy_7d,
        R.string.calculator_pause_saved_7d,
    ),
    D30(
        CoolingDuration.COOLING_30D,
        R.string.calculator_pause_chip_30d,
        R.string.calculator_pause_button_30d,
        R.string.calculator_pause_microcopy_30d,
        R.string.calculator_pause_saved_30d,
    ),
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
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isPro by viewModel.isPro.collectAsStateWithLifecycle()
    val priceText by viewModel.priceText.collectAsStateWithLifecycle()
    val notificationsAsked by viewModel.notificationsAsked.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var amountText by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(PurchaseMode.ONE_TIME) }
    var coolingDurationName by rememberSaveable { mutableStateOf(CoolingOption.D30.name) }
    val coolingOption = CoolingOption.valueOf(coolingDurationName)
    var titleText by rememberSaveable { mutableStateOf("") }
    var paywallReason by rememberSaveable { mutableStateOf<PaywallReason?>(null) }
    var pendingPermissionPause by remember { mutableStateOf(false) }
    var advancedEnabled by rememberSaveable { mutableStateOf(false) }
    var principalText by rememberSaveable { mutableStateOf("") }
    var mortgageRateText by rememberSaveable { mutableStateOf("") }
    var mortgageYearsText by rememberSaveable { mutableStateOf("") }

    val amount = parseDecimalInput(amountText) ?: 0.0
    val symbol = settings.currencySymbol
    val projection = remember(amount, mode, settings) { calculateProjection(amount, mode, settings) }
    val defaultTitle = stringResource(R.string.paused_default_title, formatMoney(amount, symbol))
    val modeLabel = stringResource(
        when (mode) {
            PurchaseMode.ONE_TIME -> R.string.calculator_mode_one_time
            PurchaseMode.WEEKLY -> R.string.calculator_mode_weekly
            PurchaseMode.MONTHLY -> R.string.calculator_mode_monthly
            PurchaseMode.QUARTERLY -> R.string.calculator_mode_quarterly
            PurchaseMode.YEARLY -> R.string.calculator_mode_yearly
        },
    )
    val pauseSavedMessage = stringResource(coolingOption.savedRes)
    val proMessage = stringResource(R.string.paywall_unlocked)
    val shareChooserTitle = stringResource(R.string.share_card_chooser_title)
    val shareErrorMessage = stringResource(R.string.share_card_error)
    val purchaseErrorMessage = stringResource(R.string.paywall_purchase_error)
    val activity = context as? Activity
    val freeLimitMessage = stringResource(
        R.string.calculator_pause_limits_free,
        FakeBillingManager.FREE_MAX_ACTIVE_PAUSES,
    )
    val subscriptionLimitMessage = stringResource(
        R.string.paused_subscription_limits_free,
        FakeBillingManager.FREE_MAX_ACTIVE_SUBSCRIPTIONS,
    )
    val subscriptionAddedMessage = stringResource(R.string.calculator_subscription_added)
    val defaultSubscriptionName = stringResource(
        R.string.calculator_subscription_default_name,
        formatMoney(amount, symbol),
    )
    val activeSubscriptionCount = subscriptions.count { it.active }

    // Si se desactiva Pro (interruptor de prueba), los escenarios avanzados se apagan.
    LaunchedEffect(isPro) {
        if (!isPro) advancedEnabled = false
    }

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

    fun startPause() {
        val title = titleText.trim().ifBlank { defaultTitle }
        viewModel.pausePurchase(title, amount, mode, coolingOption.duration) { saved ->
            if (saved) {
                titleText = ""
                scope.launch { snackbarHostState.showSnackbar(pauseSavedMessage) }
            } else {
                paywallReason = PaywallReason.PAUSED_LIMIT
            }
        }
    }

    // Permiso de notificaciones (Android 13+): se pide la primera vez que se pulsa "Enfriar".
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // El permiso es opcional: la pausa se guarda aunque el usuario lo deniegue.
        if (pendingPermissionPause) {
            pendingPermissionPause = false
            startPause()
        }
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

            if (mode == PurchaseMode.ONE_TIME) {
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
                Text(
                    text = stringResource(R.string.calculator_pause_duration_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoolingOption.entries.forEach { option ->
                        FilterChip(
                            selected = coolingOption == option,
                            onClick = { coolingDurationName = option.name },
                            label = { Text(text = stringResource(option.chipRes)) },
                        )
                    }
                }
                Button(
                    onClick = {
                        val needsNotificationPermission =
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !notificationsAsked &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                        if (needsNotificationPermission) {
                            pendingPermissionPause = true
                            viewModel.markNotificationsAsked()
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            startPause()
                        }
                    },
                    enabled = amount > 0.0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(coolingOption.buttonRes))
                }
                Text(
                    text = stringResource(coolingOption.microcopyRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = freeLimitMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // Suscripción: se añade desde la Calculadora con el importe y la periodicidad elegidos.
                Text(
                    text = stringResource(R.string.calculator_subscription_section),
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it.take(60) },
                    label = {
                        Text(text = stringResource(R.string.calculator_subscription_name_label))
                    },
                    placeholder = {
                        Text(text = stringResource(R.string.calculator_subscription_name_placeholder))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (!viewModel.canAddSubscription(activeSubscriptionCount)) {
                            paywallReason = PaywallReason.SUBSCRIPTION_LIMIT
                            return@Button
                        }
                        val name = titleText.trim().ifBlank { defaultSubscriptionName }
                        val cycle = when (mode) {
                            PurchaseMode.WEEKLY -> BillingCycle.WEEKLY
                            PurchaseMode.MONTHLY -> BillingCycle.MONTHLY
                            PurchaseMode.QUARTERLY -> BillingCycle.QUARTERLY
                            else -> BillingCycle.YEARLY
                        }
                        viewModel.addSubscription(name, amount, cycle) { added ->
                            if (added) {
                                titleText = ""
                                scope.launch {
                                    snackbarHostState.showSnackbar(subscriptionAddedMessage)
                                }
                            } else {
                                paywallReason = PaywallReason.SUBSCRIPTION_LIMIT
                            }
                        }
                    },
                    enabled = amount > 0.0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.calculator_subscription_button))
                }
                Text(
                    text = subscriptionLimitMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.calculator_mode_label),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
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
                        val equivalent = workTimeEquivalentText(hours, settings.weeklyHours)
                        if (equivalent != null) {
                            Text(
                                text = equivalent,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.calculator_hours_caption,
                                formatMoney(settings.monthlyNetSalary, symbol),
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
                        text = stringResource(R.string.calculator_future_title, settings.projectionYears),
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

            // Escenarios avanzados (inflación y amortización): solo Pro
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.calculator_advanced_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(
                                    if (isPro && advancedEnabled) {
                                        R.string.calculator_advanced_on
                                    } else {
                                        R.string.calculator_advanced_off
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = isPro && advancedEnabled,
                            onCheckedChange = { checked ->
                                if (checked && !isPro) {
                                    paywallReason = PaywallReason.ADVANCED_SCENARIOS
                                } else {
                                    advancedEnabled = checked
                                }
                            },
                        )
                    }
                    if (isPro && advancedEnabled) {
                        Text(
                            text = stringResource(R.string.calculator_advanced_amortization_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        OutlinedTextField(
                            value = principalText,
                            onValueChange = { principalText = sanitizeDecimalInput(it) },
                            label = {
                                Text(
                                    text = stringResource(R.string.calculator_advanced_principal_label),
                                )
                            },
                            prefix = { Text(text = symbol) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = mortgageRateText,
                            onValueChange = { mortgageRateText = sanitizeDecimalInput(it) },
                            label = {
                                Text(
                                    text = stringResource(R.string.calculator_advanced_rate_label),
                                )
                            },
                            suffix = { Text(text = "%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = mortgageYearsText,
                            onValueChange = { mortgageYearsText = sanitizeDecimalInput(it) },
                            label = {
                                Text(
                                    text = stringResource(R.string.calculator_advanced_years_label),
                                )
                            },
                            suffix = {
                                Text(text = stringResource(R.string.calculator_advanced_years_suffix))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val principal = parseDecimalInput(principalText)
                        val ratePercent = parseDecimalInput(mortgageRateText)
                        val mortgageYears = parseDecimalInput(mortgageYearsText)
                        val savedInterest = if (
                            amount > 0.0 && principal != null && ratePercent != null &&
                            mortgageYears != null
                        ) {
                            CostCalculator.interestSavedByExtraPayment(
                                principal = principal,
                                annualRate = ratePercent / 100.0,
                                remainingYears = mortgageYears,
                                extraPayment = amount,
                            )
                        } else {
                            null
                        }
                        Text(
                            text = if (savedInterest != null) {
                                stringResource(
                                    R.string.calculator_advanced_amortization_result,
                                    formatMoney(savedInterest, symbol),
                                )
                            } else {
                                stringResource(R.string.calculator_advanced_amortization_hint)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (savedInterest != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            // Compartir tarjeta (PNG en cacheDir/shared + FileProvider + ACTION_SEND)
            OutlinedButton(
                onClick = {
                    val data = ShareCardData(
                        amountText = formatMoney(amount, symbol),
                        modeText = modeLabel,
                        hoursText = if (settings.isProfileConfigured && projection.hours != null) {
                            formatHours(projection.hours)
                        } else {
                            null
                        },
                        opportunityText = formatMoney(projection.futureValue, symbol),
                        opportunityYears = settings.projectionYears,
                    )
                    scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) {
                                ShareCardContent.savePng(context, data)
                            }
                            val sendIntent = ShareCardContent.shareIntent(context, file)
                            context.startActivity(Intent.createChooser(sendIntent, shareChooserTitle))
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(shareErrorMessage)
                        }
                    }
                },
                enabled = amount > 0.0,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.share_card_button))
            }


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
    val years = settings.projectionYears.toDouble()
    val annualReturn = settings.expectedAnnualReturn
    val inflation = settings.inflationRate
    return when (mode) {
        PurchaseMode.ONE_TIME -> {
            val future = CostCalculator.futureValueOneTime(amount, annualReturn, years)
            val real = CostCalculator.futureValueOneTimeReal(amount, annualReturn, inflation, years)
            Projection(hours = hours, futureValue = future, realValue = real)
        }
        PurchaseMode.WEEKLY, PurchaseMode.MONTHLY, PurchaseMode.QUARTERLY, PurchaseMode.YEARLY -> {
            val monthly = when (mode) {
                PurchaseMode.WEEKLY -> amount * 52.0 / 12.0
                PurchaseMode.MONTHLY -> amount
                PurchaseMode.QUARTERLY -> amount / 3.0
                else -> amount / 12.0
            }
            val future = CostCalculator.futureValueMonthly(monthly, annualReturn, years)
            // Equivalente real: se descuenta la inflación del valor futuro nominal.
            val real = CostCalculator.futureValueOneTimeReal(future, 0.0, inflation, years)
            Projection(hours = hours, futureValue = future, realValue = real)
        }
    }
}
