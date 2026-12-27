package com.costevital.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.costevital.app.R
import com.costevital.app.domain.UserSettings
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.util.formatPlainNumber
import com.costevital.app.ui.util.parseDecimalInput
import com.costevital.app.ui.util.sanitizeDecimalInput

@Composable
fun OnboardingScreen(viewModel: CosteVitalViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var salaryText by rememberSaveable { mutableStateOf("") }
    var weeklyText by rememberSaveable { mutableStateOf("40") }
    var currencyText by rememberSaveable { mutableStateOf("€") }
    var loaded by rememberSaveable { mutableStateOf(false) }

    if (!loaded) {
        salaryText = formatPlainNumber(settings.monthlyNetSalary)
        weeklyText = if (settings.weeklyHours > 0.0) formatPlainNumber(settings.weeklyHours) else "40"
        currencyText = if (settings.currencySymbol.isNotBlank()) settings.currencySymbol else "€"
        loaded = true
    }

    val salary = parseDecimalInput(salaryText)
    val weekly = parseDecimalInput(weeklyText)
    val canContinue = salary != null && salary > 0.0 &&
        weekly != null && weekly > 0.0 &&
        currencyText.isNotBlank()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedTextField(
                value = salaryText,
                onValueChange = { salaryText = sanitizeDecimalInput(it) },
                label = { Text(text = stringResource(R.string.settings_monthly_salary_label)) },
                suffix = { Text(text = currencyText.ifBlank { "€" }) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = weeklyText,
                onValueChange = { weeklyText = sanitizeDecimalInput(it) },
                label = { Text(text = stringResource(R.string.settings_weekly_hours_label)) },
                suffix = { Text(text = "h") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = currencyText,
                onValueChange = { currencyText = it.take(3) },
                label = { Text(text = stringResource(R.string.settings_currency_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    if (!canContinue) return@Button
                    viewModel.saveSettings(
                        UserSettings(
                            monthlyNetSalary = salary ?: 0.0,
                            weeklyHours = weekly ?: 40.0,
                            expectedAnnualReturn = 0.07,
                            inflationRate = 0.025,
                            currencySymbol = currencyText.trim(),
                        ),
                    )
                },
                enabled = canContinue,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.onboarding_continue))
            }
        }
    }
}
