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
/** Unidad de una equivalencia de horas de trabajo. */
enum class WorkTimeUnit { LESS_THAN_DAY, WORKDAYS, LONG_WEEKEND, WEEKS, MONTHS, YEARS }

/** Equivalencia tangible: [amount] unidades de [unit]. */
data class WorkTimeEquivalent(val amount: Double, val unit: WorkTimeUnit)

object CostCalculator {

    /** Horizontes de inversión que muestra la Calculadora. */
    val HORIZON_YEARS: List<Int> = listOf(3, 5, 10, 20)

    /** Semanas de trabajo que tiene un año (para pasar de salario mensual a horario). */
    const val WEEKS_PER_YEAR: Double = 52.0

    /**
     * Salario neto por hora a partir del salario neto mensual y las horas semanales:
     * monthlyNetSalary / (weeklyHours * 52 / 12).
     *
     * Devuelve null si el salario o las horas semanales son <= 0 o no finitos.
     */
    fun hourlyNetRate(monthlyNetSalary: Double, weeklyHours: Double): Double? {
        if (!monthlyNetSalary.isFinite() || monthlyNetSalary <= 0.0) return null
        if (!weeklyHours.isFinite() || weeklyHours <= 0.0) return null
        val monthlyHours = weeklyHours * WEEKS_PER_YEAR / 12.0
        return monthlyNetSalary / monthlyHours
    }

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
     * Equivalencia "tangible" de [hours] de trabajo, usando [weeklyHours] como
     * jornada semanal. Una jornada laboral son weeklyHours / 5 horas.
     *
     * Devuelve null si algún valor no es finito o es <= 0.
     */
    fun tangibleWorkTime(hours: Double, weeklyHours: Double): WorkTimeEquivalent? {
        if (!hours.isFinite() || hours <= 0.0) return null
        if (!weeklyHours.isFinite() || weeklyHours <= 0.0) return null
        val days = hours / (weeklyHours / 5.0)
        if (days < 0.5) return WorkTimeEquivalent(0.0, WorkTimeUnit.LESS_THAN_DAY)
        if (days < 5.0) {
            if (days >= 2.5 && days < 3.5) {
                return WorkTimeEquivalent(3.0, WorkTimeUnit.LONG_WEEKEND)
            }
            return WorkTimeEquivalent(roundToTenth(days), WorkTimeUnit.WORKDAYS)
        }
        val weeks = days / 5.0
        if (weeks < 4.0) return WorkTimeEquivalent(roundToTenth(weeks), WorkTimeUnit.WEEKS)
        val months = hours / (weeklyHours * WEEKS_PER_YEAR / 12.0)
        if (months < 12.0) return WorkTimeEquivalent(roundToTenth(months), WorkTimeUnit.MONTHS)
        return WorkTimeEquivalent(roundToTenth(months / 12.0), WorkTimeUnit.YEARS)
    }

    private fun roundToTenth(value: Double): Double = kotlin.math.round(value * 10.0) / 10.0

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

    /**
     * Estimación simple del ahorro de intereses al aplicar [extraPayment] al capital
     * pendiente [principal] de una hipoteca con interés anual [annualRate] y
     * [remainingYears] de vida restante (cuota francesa, capitalización mensual).
     *
     * Devuelve null si algún dato no permite calcular y 0.0 si la tasa es 0.
     * Si [extraPayment] supera el capital pendiente, se limita a ese capital.
     */
    fun interestSavedByExtraPayment(
        principal: Double,
        annualRate: Double,
        remainingYears: Double,
        extraPayment: Double,
    ): Double? {
        if (!principal.isFinite() || principal <= 0.0) return null
        if (!annualRate.isFinite() || annualRate < 0.0) return null
        if (!remainingYears.isFinite() || remainingYears <= 0.0) return null
        if (!extraPayment.isFinite() || extraPayment <= 0.0) return null
        val months = remainingYears * 12.0
        val monthlyRate = annualRate / 12.0
        if (monthlyRate == 0.0) return 0.0
        fun totalInterest(amount: Double): Double {
            if (amount <= 0.0) return 0.0
            val payment = amount * monthlyRate / (1.0 - (1.0 + monthlyRate).pow(-months))
            return payment * months - amount
        }
        val applied = extraPayment.coerceAtMost(principal)
        return (totalInterest(principal) - totalInterest(principal - applied)).coerceAtLeast(0.0)
    }
}
