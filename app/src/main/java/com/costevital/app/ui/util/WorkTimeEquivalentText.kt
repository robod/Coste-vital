package com.costevital.app.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.costevital.app.R
import com.costevital.app.domain.CostCalculator
import com.costevital.app.domain.WorkTimeUnit

/**
 * Línea corta con la equivalencia tangible de [hours] de trabajo, por ejemplo
 * "~3,5 jornadas laborales". Devuelve null si no se puede calcular.
 */
@Composable
fun workTimeEquivalentText(hours: Double, weeklyHours: Double): String? {
    val equivalent = CostCalculator.tangibleWorkTime(hours, weeklyHours) ?: return null
    return when (equivalent.unit) {
        WorkTimeUnit.LESS_THAN_DAY ->
            stringResource(R.string.calculator_hours_less_than_day)
        WorkTimeUnit.LONG_WEEKEND ->
            stringResource(R.string.calculator_hours_long_weekend)
        WorkTimeUnit.WORKDAYS ->
            pluralText(R.plurals.calculator_hours_workdays, equivalent.amount)
        WorkTimeUnit.WEEKS ->
            pluralText(R.plurals.calculator_hours_weeks, equivalent.amount)
        WorkTimeUnit.MONTHS ->
            pluralText(R.plurals.calculator_hours_months, equivalent.amount)
        WorkTimeUnit.YEARS ->
            pluralText(R.plurals.calculator_hours_years, equivalent.amount)
    }
}

@Composable
private fun pluralText(resId: Int, amount: Double): String {
    val quantity = if (amount == 1.0) 1 else 2
    return pluralStringResource(resId, quantity, formatShortNumber(amount))
}
