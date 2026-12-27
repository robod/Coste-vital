package com.costevital.app.ui.util

import java.text.NumberFormat
import kotlin.math.round

/** Ejemplo: 1.234,56 € (según la configuración regional del dispositivo). */
fun formatMoney(value: Double, currencySymbol: String): String {
    val number = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(value)
    return "$number $currencySymbol"
}

/** Ejemplo: 12,5 h. */
fun formatHours(hours: Double): String {
    val number = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }.format(hours)
    return "$number h"
}

/** Número con hasta un decimal y sin ceros de más. Ejemplo: 3.5 -> "3,5", 2.0 -> "2". */
fun formatShortNumber(value: Double): String {
    return NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }.format(value)
}

/** Convierte una tasa en tanto por uno a texto. Ejemplo: 0.025 -> "2,5 %". */
fun formatPercent(rate: Double): String {
    val number = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }.format(rate * 100.0)
    return "$number %"
}

/** Número corto para rellenar campos de formulario. Ejemplo: 12.5 -> "12,5". */
fun formatPlainNumber(value: Double): String {
    val rounded = round(value * 10_000.0) / 10_000.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        rounded.toString().replace('.', ',')
    }
}

/** Acepta coma o punto como separador decimal. Devuelve null si el texto no es un número. */
fun parseDecimalInput(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

/** Deja solo dígitos y un separador decimal (coma o punto), con un máximo de 12 caracteres. */
fun sanitizeDecimalInput(input: String): String {
    val filtered = input.filter { it.isDigit() || it == ',' || it == '.' }.take(12)
    val firstSeparator = filtered.indexOfFirst { it == ',' || it == '.' }
    if (firstSeparator < 0) return filtered
    return filtered.substring(0, firstSeparator + 1) +
        filtered.substring(firstSeparator + 1).filter { it.isDigit() }
}
