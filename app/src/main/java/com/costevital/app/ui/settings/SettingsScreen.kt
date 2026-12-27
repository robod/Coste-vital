package com.costevital.app.ui.settings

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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.costevital.app.BuildConfig
import com.costevital.app.R
import com.costevital.app.domain.UserSettings
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.util.formatPlainNumber
import com.costevital.app.ui.util.parseDecimalInput
import com.costevital.app.ui.util.sanitizeDecimalInput
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Opciones del desplegable de rentabilidad anual esperada. */
private enum class AnnualReturnPreset(val percent: Double?, @StringRes val labelRes: Int) {
    SAVINGS(2.0, R.string.settings_annual_return_option_savings),
    SP500(10.0, R.string.settings_annual_return_option_sp500),
    CUSTOM(null, R.string.settings_annual_return_option_custom),
}

/** Elige la opción del desplegable que corresponde a una tasa guardada (0.02 = 2 %). */
private fun presetFor(rate: Double): AnnualReturnPreset {
    val percent = rate * 100.0
    return when {
        abs(percent - 2.0) < 0.0001 -> AnnualReturnPreset.SAVINGS
        abs(percent - 10.0) < 0.0001 -> AnnualReturnPreset.SP500
        else -> AnnualReturnPreset.CUSTOM
    }
}

/** Lista de monedas de uso popular para elegir rápidamente. */
private val popularCurrencies = listOf(
    "€", "$", "£", "¥", "CHF", "kr", "zł", "₹", "₩", "₽", "₺", "R$", "A$", "C$",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: CosteVitalViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isPro by viewModel.isPro.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var salaryText by rememberSaveable { mutableStateOf("") }
    var weeklyText by rememberSaveable { mutableStateOf("") }
    var annualReturnText by rememberSaveable { mutableStateOf("") }
    var annualReturnPreset by rememberSaveable { mutableStateOf(AnnualReturnPreset.CUSTOM) }
    var annualReturnExpanded by rememberSaveable { mutableStateOf(false) }
    var inflationText by rememberSaveable { mutableStateOf("") }
    var currencyText by rememberSaveable { mutableStateOf("") }
    var currencyExpanded by rememberSaveable { mutableStateOf(false) }
    var projectionYears by rememberSaveable { mutableStateOf(10) }
    var projectionYearsExpanded by rememberSaveable { mutableStateOf(false) }
    var loaded by rememberSaveable { mutableStateOf(false) }

    // Rellena el formulario una sola vez con lo guardado en DataStore.
    LaunchedEffect(settings) {
        if (!loaded) {
            salaryText = formatPlainNumber(settings.monthlyNetSalary)
            weeklyText = formatPlainNumber(settings.weeklyHours)
            annualReturnText = formatPlainNumber(settings.expectedAnnualReturn * 100.0)
            annualReturnPreset = presetFor(settings.expectedAnnualReturn)
            inflationText = formatPlainNumber(settings.inflationRate * 100.0)
            currencyText = settings.currencySymbol
            projectionYears = settings.projectionYears
            loaded = true
        }
    }

    val salary = parseDecimalInput(salaryText)
    val weekly = parseDecimalInput(weeklyText)
    val annualReturnPercent = parseDecimalInput(annualReturnText)
    val inflationPercent = parseDecimalInput(inflationText)
    val salaryError = salaryText.isNotBlank() && (salary == null || salary < 0.0)
    val weeklyError = weeklyText.isNotBlank() && (weekly == null || weekly < 0.0)
    val annualReturnError =
        annualReturnText.isNotBlank() && (annualReturnPercent == null || annualReturnPercent < 0.0)
    val inflationError =
        inflationText.isNotBlank() && (inflationPercent == null || inflationPercent < 0.0)
    val canSave = salary != null && salary >= 0.0 &&
        weekly != null && weekly >= 0.0 &&
        annualReturnPercent != null && annualReturnPercent >= 0.0 &&
        inflationPercent != null && inflationPercent >= 0.0 &&
        currencyText.isNotBlank()

    val savedMessage = stringResource(R.string.settings_saved)
    val invalidMessage = stringResource(R.string.settings_invalid)
    val testNotificationMessage = stringResource(R.string.settings_test_notification_scheduled)
    val restoreFoundMessage = stringResource(R.string.settings_restore_found)
    val restoreNoneMessage = stringResource(R.string.settings_restore_none)
    val restoreErrorMessage = stringResource(R.string.settings_restore_error)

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
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            Text(
                text = stringResource(R.string.settings_profile_title),
                style = MaterialTheme.typography.titleLarge,
            )

            NumericField(
                value = salaryText,
                onValueChange = { salaryText = sanitizeDecimalInput(it) },
                labelRes = R.string.settings_monthly_salary_label,
                isError = salaryError,
                suffix = settings.currencySymbol,
            )
            NumericField(
                value = weeklyText,
                onValueChange = { weeklyText = sanitizeDecimalInput(it) },
                labelRes = R.string.settings_weekly_hours_label,
                isError = weeklyError,
                suffix = "h",
            )
            // Rentabilidad anual esperada: 2 % (cuenta remunerada), 10 % (S&P 500) o personalizada.
            ExposedDropdownMenuBox(
                expanded = annualReturnExpanded,
                onExpandedChange = { annualReturnExpanded = !annualReturnExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = stringResource(annualReturnPreset.labelRes),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(text = stringResource(R.string.settings_annual_return_label)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = annualReturnExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = annualReturnExpanded,
                    onDismissRequest = { annualReturnExpanded = false },
                ) {
                    AnnualReturnPreset.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(option.labelRes)) },
                            onClick = {
                                annualReturnPreset = option
                                when (option) {
                                    AnnualReturnPreset.SAVINGS -> annualReturnText = "2"
                                    AnnualReturnPreset.SP500 -> annualReturnText = "10"
                                    AnnualReturnPreset.CUSTOM -> Unit
                                }
                                annualReturnExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                        )
                    }
                }
            }
            if (annualReturnPreset == AnnualReturnPreset.CUSTOM) {
                NumericField(
                    value = annualReturnText,
                    onValueChange = { annualReturnText = sanitizeDecimalInput(it) },
                    labelRes = R.string.settings_annual_return_custom_label,
                    isError = annualReturnError,
                    suffix = "%",
                )
            }
            NumericField(
                value = inflationText,
                onValueChange = { inflationText = sanitizeDecimalInput(it) },
                labelRes = R.string.settings_inflation_label,
                isError = inflationError,
                suffix = "%",
            )
            ExposedDropdownMenuBox(
                expanded = currencyExpanded,
                onExpandedChange = { currencyExpanded = !currencyExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                ExposedDropdownMenuBox(
                    expanded = projectionYearsExpanded,
                    onExpandedChange = { projectionYearsExpanded = !projectionYearsExpanded },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = pluralStringResource(
                            R.plurals.settings_projection_years_option,
                            projectionYears,
                            projectionYears,
                        ),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(text = stringResource(R.string.settings_projection_years_label)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectionYearsExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = projectionYearsExpanded,
                        onDismissRequest = { projectionYearsExpanded = false },
                    ) {
                        listOf(1, 3, 5, 10, 20).forEach { years ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.settings_projection_years_option,
                                            years,
                                            years,
                                        ),
                                    )
                                },
                                onClick = {
                                    projectionYears = years
                                    projectionYearsExpanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = currencyText,
                    onValueChange = { currencyText = it.take(3) },
                    label = { Text(text = stringResource(R.string.settings_currency_label)) },
                    singleLine = true,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = currencyExpanded,
                    onDismissRequest = { currencyExpanded = false },
                ) {
                    popularCurrencies.forEach { currency ->
                        DropdownMenuItem(
                            text = { Text(text = currency) },
                            onClick = {
                                currencyText = currency
                                currencyExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (!canSave) {
                        scope.launch { snackbarHostState.showSnackbar(invalidMessage) }
                        return@Button
                    }
                    viewModel.saveSettings(
                        UserSettings(
                            monthlyNetSalary = salary ?: 0.0,
                            weeklyHours = weekly ?: 0.0,
                            expectedAnnualReturn = (annualReturnPercent ?: 0.0) / 100.0,
                            inflationRate = (inflationPercent ?: 0.0) / 100.0,
                            currencySymbol = currencyText.trim(),
                            projectionYears = projectionYears,
                        ),
                    )
                    scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_save))
            }

            // Interruptor de prueba SOLO en debug: alterna FakeBillingManager entre Gratis y Pro.
            // En release no se muestra y la facturación es siempre Google Play Billing.
            if (BuildConfig.DEBUG) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_pro_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(
                                    if (isPro) R.string.settings_pro_active else R.string.settings_pro_free,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = isPro,
                            onCheckedChange = { checked -> viewModel.setProForTesting(checked) },
                        )
                    }
                }
            }

            // Restauración de compras (consulta Google Play en release).
            TextButton(
                onClick = {
                    viewModel.restorePurchases { pro ->
                        val message = when (pro) {
                            null -> restoreErrorMessage
                            true -> restoreFoundMessage
                            false -> restoreNoneMessage
                        }
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_restore_purchases))
            }

            // Botón discreto para comprobar los recordatorios locales en un dispositivo real.
            TextButton(
                onClick = {
                    viewModel.scheduleTestNotification()
                    scope.launch { snackbarHostState.showSnackbar(testNotificationMessage) }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.settings_test_notification))
            }
        }
    }
}

@Composable
private fun NumericField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    isError: Boolean,
    modifier: Modifier = Modifier,
    suffix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = stringResource(labelRes)) },
        isError = isError,
        supportingText = if (isError) {
            { Text(text = stringResource(R.string.settings_field_error)) }
        } else {
            null
        },
        suffix = suffix?.let { suffixText -> { Text(text = suffixText) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
    )
}
