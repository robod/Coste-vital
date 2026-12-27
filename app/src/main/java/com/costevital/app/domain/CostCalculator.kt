package com.costevital.app.domain

import kotlin.math.pow

/**
 * Fórmulas puras de CosteVital (sin dependencias de Android).
 *
 * Convención:
 * - Las tasas se expresan en tanto por uno (0.07 = 7 %).
 * - Un resultado 0.0 indica que la tasa hace desaparecer el capital
 *   (por ejemplo, una rentabilidad anual <= -100 %).
 */
object CostCalculator {

    /** Horizontes de inversión que muestra la Calculadora. */
    val HORIZON_YEARS: List<Int> = listOf(3, 5, 10, 20)

    /**
     * Horas de trabajo necesarias para pagar [amount].
     *
     * Devuelve `null` si [hourlyNetRate] es <= 0 (perfil sin configurar)
     * o si algún valor no es un número finito.
     */
    fun workHours(amount: Double, hourlyNetRate: Double): Double? {
        if (!hourlyNetRate.isFinite() || hourlyNetRate <= 0.0) return null
        if (!amount.isFinite()) return null
        return amount / hourlyNetRate
    }

    /**
     * Valor futuro de un pago único: amount * (1 + r)^years.
     */
    fun futureValueOneTime(amount: Double, annualReturn: Double, years: Double): Double {
        require(amount.isFinite() && amount >= 0.0) { "amount debe ser >= 0 y finito" }
        require(years.isFinite() && years >= 0.0) { "years debe ser >= 0 y finito" }
        require(annualReturn.isFinite()) { "annualReturn debe ser finito" }
        val growth = 1.0 + annualReturn
        if (growth <= 0.0) return 0.0
        return amount * growth.pow(years)
    }

    /**
     * Valor futuro real (ajustado a inflación) de un pago único:
     * amount * ((1 + r) / (1 + i))^years.
     */
    fun futureValueOneTimeReal(
        amount: Double,
        annualReturn: Double,
        inflationRate: Double,
        years: Double,
    ): Double {
        require(amount.isFinite() && amount >= 0.0) { "amount debe ser >= 0 y finito" }
        require(years.isFinite() && years >= 0.0) { "years debe ser >= 0 y finito" }
        require(annualReturn.isFinite()) { "annualReturn debe ser finito" }
        require(inflationRate.isFinite()) { "inflationRate debe ser finito" }
        val growth = 1.0 + annualReturn
        val inflation = 1.0 + inflationRate
        if (growth <= 0.0 || inflation <= 0.0) return 0.0
        return amount * (growth / inflation).pow(years)
    }

    /**
     * Valor futuro de una aportación mensual con capitalización mensual:
     * m * (((1 + r/12)^(12*years) - 1) / (r/12)).
     *
     * Con r = 0 devuelve m * 12 * years (suma de aportaciones).
     */
    fun futureValueMonthly(monthlyAmount: Double, annualReturn: Double, years: Double): Double {
        require(monthlyAmount.isFinite() && monthlyAmount >= 0.0) {
            "monthlyAmount debe ser >= 0 y finito"
        }
        require(years.isFinite() && years >= 0.0) { "years debe ser >= 0 y finito" }
        require(annualReturn.isFinite()) { "annualReturn debe ser finito" }
        val monthlyRate = annualReturn / 12.0
        if (1.0 + monthlyRate <= 0.0) return 0.0
        if (monthlyRate == 0.0) return monthlyAmount * 12.0 * years
        return monthlyAmount *
            (((1.0 + monthlyRate).pow(12.0 * years) - 1.0) / monthlyRate)
    }
}
