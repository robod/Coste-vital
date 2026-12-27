package com.costevital.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CostCalculatorTest {

    // ---------------------------------------------------------------------
    // workHours
    // ---------------------------------------------------------------------

    @Test
    fun workHours_withValidRate_returnsAmountDividedByRate() {
        assertEquals(76.0, CostCalculator.workHours(950.0, 12.5)!!, DELTA)
    }

    @Test
    fun workHours_withZeroAmount_returnsZero() {
        assertEquals(0.0, CostCalculator.workHours(0.0, 15.0)!!, DELTA)
    }

    @Test
    fun workHours_withVerySmallRate_returnsLargeNumberOfHours() {
        assertEquals(100.0, CostCalculator.workHours(1.0, 0.01)!!, DELTA)
    }

    @Test
    fun workHours_withZeroRate_returnsNull() {
        assertNull(CostCalculator.workHours(100.0, 0.0))
    }

    @Test
    fun workHours_withNegativeRate_returnsNull() {
        assertNull(CostCalculator.workHours(100.0, -10.0))
    }

    @Test
    fun workHours_withNegativeZeroRate_returnsNull() {
        assertNull(CostCalculator.workHours(100.0, -0.0))
    }

    @Test
    fun workHours_withNaNRate_returnsNull() {
        assertNull(CostCalculator.workHours(100.0, Double.NaN))
    }

    @Test
    fun workHours_withInfiniteRate_returnsNull() {
        assertNull(CostCalculator.workHours(100.0, Double.POSITIVE_INFINITY))
        assertNull(CostCalculator.workHours(100.0, Double.NEGATIVE_INFINITY))
    }

    @Test
    fun workHours_withNonFiniteAmount_returnsNull() {
        assertNull(CostCalculator.workHours(Double.NaN, 10.0))
        assertNull(CostCalculator.workHours(Double.POSITIVE_INFINITY, 10.0))
    }

    // ---------------------------------------------------------------------
    // hourlyNetRate (salario mensual -> por hora)
    // ---------------------------------------------------------------------

    @Test
    fun hourlyNetRate_withMonthlySalaryAndWeeklyHours_dividesByMonthlyHours() {
        // 40 h/semana * 52 / 12 = 173,333... h al mes; 2000 / 173,333... = 11,53846...
        assertEquals(11.5384615385, CostCalculator.hourlyNetRate(2000.0, 40.0)!!, DELTA)
        assertEquals(2000.0 / (40.0 * 52.0 / 12.0), CostCalculator.hourlyNetRate(2000.0, 40.0)!!, DELTA)
    }

    @Test
    fun hourlyNetRate_isMonotonicInSalaryAndWorkingHours() {
        val base = CostCalculator.hourlyNetRate(2000.0, 40.0)!!
        assertTrue(CostCalculator.hourlyNetRate(3000.0, 40.0)!! > base)
        assertTrue(CostCalculator.hourlyNetRate(2000.0, 20.0)!! > base)
    }

    @Test
    fun hourlyNetRate_withInvalidArguments_returnsNull() {
        assertNull(CostCalculator.hourlyNetRate(0.0, 40.0))
        assertNull(CostCalculator.hourlyNetRate(-100.0, 40.0))
        assertNull(CostCalculator.hourlyNetRate(2000.0, 0.0))
        assertNull(CostCalculator.hourlyNetRate(2000.0, -40.0))
        assertNull(CostCalculator.hourlyNetRate(Double.NaN, 40.0))
        assertNull(CostCalculator.hourlyNetRate(2000.0, Double.POSITIVE_INFINITY))
    }

    // ---------------------------------------------------------------------
    // futureValueOneTime
    // ---------------------------------------------------------------------

    @Test
    fun futureValueOneTime_atHorizons_3_5_10_20Years() {
        assertEquals(1225.043, CostCalculator.futureValueOneTime(1000.0, 0.07, 3.0), DELTA)
        assertEquals(1402.5517307, CostCalculator.futureValueOneTime(1000.0, 0.07, 5.0), DELTA)
        assertEquals(1967.1513572896, CostCalculator.futureValueOneTime(1000.0, 0.07, 10.0), DELTA)
        assertEquals(3869.6844624862, CostCalculator.futureValueOneTime(1000.0, 0.07, 20.0), DELTA)
    }

    @Test
    fun futureValueOneTime_withZeroRate_returnsPrincipal() {
        assertEquals(1000.0, CostCalculator.futureValueOneTime(1000.0, 0.0, 10.0), DELTA)
        assertEquals(1000.0, CostCalculator.futureValueOneTime(1000.0, 0.0, 3.0), DELTA)
    }

    @Test
    fun futureValueOneTime_withZeroYears_returnsAmount() {
        assertEquals(750.0, CostCalculator.futureValueOneTime(750.0, 0.07, 0.0), DELTA)
    }

    @Test
    fun futureValueOneTime_withNegativeRate_losesValue() {
        assertEquals(598.7369392384, CostCalculator.futureValueOneTime(1000.0, -0.05, 10.0), DELTA)
        assertTrue(CostCalculator.futureValueOneTime(1000.0, -0.05, 10.0) < 1000.0)
    }

    @Test
    fun futureValueOneTime_withTotalLossRate_returnsZero() {
        assertEquals(0.0, CostCalculator.futureValueOneTime(1000.0, -1.0, 10.0), DELTA)
        assertEquals(0.0, CostCalculator.futureValueOneTime(1000.0, -1.5, 10.0), DELTA)
    }

    @Test
    fun futureValueOneTime_withZeroAmount_returnsZero() {
        assertEquals(0.0, CostCalculator.futureValueOneTime(0.0, 0.07, 10.0), DELTA)
    }

    @Test
    fun futureValueOneTime_isMonotonicInYearsAndRate() {
        val short = CostCalculator.futureValueOneTime(1000.0, 0.07, 5.0)
        val long = CostCalculator.futureValueOneTime(1000.0, 0.07, 10.0)
        val lowRate = CostCalculator.futureValueOneTime(1000.0, 0.02, 10.0)
        val highRate = CostCalculator.futureValueOneTime(1000.0, 0.10, 10.0)
        assertTrue(long > short)
        assertTrue(highRate > CostCalculator.futureValueOneTime(1000.0, 0.07, 10.0))
        assertTrue(CostCalculator.futureValueOneTime(1000.0, 0.07, 10.0) > lowRate)
    }

    @Test
    fun futureValueOneTime_withInvalidArguments_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTime(1000.0, 0.07, -1.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTime(-1000.0, 0.07, 10.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTime(Double.NaN, 0.07, 10.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTime(1000.0, Double.NaN, 10.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTime(1000.0, 0.07, Double.POSITIVE_INFINITY)
        }
    }

    // ---------------------------------------------------------------------
    // futureValueOneTimeReal
    // ---------------------------------------------------------------------

    @Test
    fun futureValueOneTimeReal_adjustsByInflation() {
        assertEquals(
            1536.7354962672,
            CostCalculator.futureValueOneTimeReal(1000.0, 0.07, 0.025, 10.0),
            DELTA,
        )
        assertEquals(
            1239.6513607733,
            CostCalculator.futureValueOneTimeReal(1000.0, 0.07, 0.025, 5.0),
            DELTA,
        )
    }

    @Test
    fun futureValueOneTimeReal_withZeroInflation_equalsNominalValue() {
        val real = CostCalculator.futureValueOneTimeReal(1000.0, 0.07, 0.0, 10.0)
        val nominal = CostCalculator.futureValueOneTime(1000.0, 0.07, 10.0)
        assertEquals(nominal, real, DELTA)
        assertEquals(1967.1513572896, real, DELTA)
    }

    @Test
    fun futureValueOneTimeReal_withInflationEqualReturn_keepsValue() {
        assertEquals(1000.0, CostCalculator.futureValueOneTimeReal(1000.0, 0.03, 0.03, 10.0), DELTA)
    }

    @Test
    fun futureValueOneTimeReal_withInflationHigherThanReturn_losesValue() {
        val real = CostCalculator.futureValueOneTimeReal(1000.0, 0.02, 0.05, 10.0)
        assertTrue(real < 1000.0)
        assertTrue(real > 0.0)
    }

    @Test
    fun futureValueOneTimeReal_withNegativeInflation_gainsMorePurchasingPower() {
        assertEquals(
            1491.9042828487,
            CostCalculator.futureValueOneTimeReal(1000.0, 0.02, -0.02, 10.0),
            DELTA,
        )
        assertTrue(
            CostCalculator.futureValueOneTimeReal(1000.0, 0.02, -0.02, 10.0) >
                CostCalculator.futureValueOneTimeReal(1000.0, 0.02, 0.02, 10.0),
        )
    }

    @Test
    fun futureValueOneTimeReal_withZeroYears_returnsAmount() {
        assertEquals(1000.0, CostCalculator.futureValueOneTimeReal(1000.0, 0.07, 0.025, 0.0), DELTA)
    }

    @Test
    fun futureValueOneTimeReal_withTotalLossOrNegativeInflationOver100Percent_returnsZero() {
        assertEquals(0.0, CostCalculator.futureValueOneTimeReal(1000.0, -1.0, 0.025, 10.0), DELTA)
        assertEquals(0.0, CostCalculator.futureValueOneTimeReal(1000.0, 0.07, -1.0, 10.0), DELTA)
        assertEquals(0.0, CostCalculator.futureValueOneTimeReal(1000.0, 0.07, -1.5, 10.0), DELTA)
    }

    @Test
    fun futureValueOneTimeReal_withInvalidArguments_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTimeReal(1000.0, 0.07, 0.025, -1.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTimeReal(-1.0, 0.07, 0.025, 10.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueOneTimeReal(1000.0, 0.07, Double.NaN, 10.0)
        }
    }

    // ---------------------------------------------------------------------
    // futureValueMonthly
    // ---------------------------------------------------------------------

    @Test
    fun futureValueMonthly_withPositiveReturn_compoundsMonthly() {
        assertEquals(
            8654.2403716769,
            CostCalculator.futureValueMonthly(50.0, 0.07, 10.0),
            DELTA,
        )
        assertEquals(
            608.8183539940,
            CostCalculator.futureValueMonthly(100.0, 0.07, 0.5),
            DELTA,
        )
        assertEquals(
            6304.7355918493,
            CostCalculator.futureValueMonthly(100.0, 0.02, 5.0),
            DELTA,
        )
    }

    @Test
    fun futureValueMonthly_withZeroRate_returnsSumOfContributions() {
        assertEquals(6000.0, CostCalculator.futureValueMonthly(50.0, 0.0, 10.0), DELTA)
        assertEquals(1200.0, CostCalculator.futureValueMonthly(100.0, 0.0, 1.0), DELTA)
    }

    @Test
    fun futureValueMonthly_withNegativeRate_isLowerThanContributions() {
        val result = CostCalculator.futureValueMonthly(200.0, -0.05, 5.0)
        assertEquals(10637.0815873868, result, DELTA)
        assertTrue(result < 200.0 * 12.0 * 5.0)
    }

    @Test
    fun futureValueMonthly_withZeroYears_returnsZero() {
        assertEquals(0.0, CostCalculator.futureValueMonthly(50.0, 0.07, 0.0), DELTA)
    }

    @Test
    fun futureValueMonthly_withZeroAmount_returnsZero() {
        assertEquals(0.0, CostCalculator.futureValueMonthly(0.0, 0.07, 10.0), DELTA)
    }

    @Test
    fun futureValueMonthly_withExtremeNegativeRate_returnsZero() {
        assertEquals(0.0, CostCalculator.futureValueMonthly(50.0, -12.0, 10.0), DELTA)
        assertEquals(0.0, CostCalculator.futureValueMonthly(50.0, -13.0, 10.0), DELTA)
    }

    @Test
    fun futureValueMonthly_isMonotonicInYearsAndRate() {
        val fiveYears = CostCalculator.futureValueMonthly(100.0, 0.07, 5.0)
        val tenYears = CostCalculator.futureValueMonthly(100.0, 0.07, 10.0)
        val higherRate = CostCalculator.futureValueMonthly(100.0, 0.10, 5.0)
        assertTrue(tenYears > fiveYears)
        assertTrue(higherRate > fiveYears)
    }

    @Test
    fun futureValueMonthly_withInvalidArguments_throws() {
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueMonthly(50.0, 0.07, -1.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueMonthly(-50.0, 0.07, 10.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueMonthly(50.0, Double.NaN, 10.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CostCalculator.futureValueMonthly(Double.NaN, 0.07, 10.0)
        }
    }

    // ---------------------------------------------------------------------
    // interestSavedByExtraPayment
    // ---------------------------------------------------------------------

    @Test
    fun interestSavedByExtraPayment_withZeroRate_returnsZero() {
        assertEquals(
            0.0,
            CostCalculator.interestSavedByExtraPayment(100000.0, 0.0, 20.0, 10000.0)!!,
            DELTA,
        )
    }

    @Test
    fun interestSavedByExtraPayment_withPartialPayment_isPositiveAndBelowFullPayment() {
        val partial = CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 20.0, 10000.0)!!
        val full = CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 20.0, 100000.0)!!
        assertTrue(partial > 0.0)
        assertTrue(partial < full)
        assertTrue(full in 30000.0..36000.0)
    }

    @Test
    fun interestSavedByExtraPayment_withFullPayment_isLinearInPrincipalAndCapsExtra() {
        val full = CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 20.0, 100000.0)!!
        val half = CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 20.0, 50000.0)!!
        val over = CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 20.0, 200000.0)!!
        assertEquals(full, half * 2.0, DELTA)
        assertEquals(full, over, DELTA)
    }

    @Test
    fun interestSavedByExtraPayment_withInvalidArguments_returnsNull() {
        assertEquals(null, CostCalculator.interestSavedByExtraPayment(0.0, 0.03, 20.0, 1000.0))
        assertEquals(null, CostCalculator.interestSavedByExtraPayment(100000.0, -0.01, 20.0, 1000.0))
        assertEquals(null, CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 0.0, 1000.0))
        assertEquals(null, CostCalculator.interestSavedByExtraPayment(100000.0, 0.03, 20.0, 0.0))
    }

    // ---------------------------------------------------------------------
    // tangibleWorkTime
    // ---------------------------------------------------------------------

    @Test
    fun tangibleWorkTime_withLessThanHalfDay_isLessThanDay() {
        val result = CostCalculator.tangibleWorkTime(2.0, 40.0)!!
        assertEquals(WorkTimeUnit.LESS_THAN_DAY, result.unit)
    }

    @Test
    fun tangibleWorkTime_withDays_usesWorkdays() {
        val result = CostCalculator.tangibleWorkTime(28.0, 40.0)!!
        assertEquals(WorkTimeUnit.WORKDAYS, result.unit)
        assertEquals(3.5, result.amount, DELTA)
    }

    @Test
    fun tangibleWorkTime_withThreeDays_isLongWeekend() {
        val result = CostCalculator.tangibleWorkTime(24.0, 40.0)!!
        assertEquals(WorkTimeUnit.LONG_WEEKEND, result.unit)
    }

    @Test
    fun tangibleWorkTime_withWeeksMonthsYears_usesBiggerUnits() {
        // 60 h con 40 h/semana = 1,5 semanas
        val weeks = CostCalculator.tangibleWorkTime(60.0, 40.0)!!
        assertEquals(WorkTimeUnit.WEEKS, weeks.unit)
        assertEquals(1.5, weeks.amount, DELTA)
        // 40 h/semana * 52 / 12 = 173,33 h/mes; 520 h = 3 meses
        val months = CostCalculator.tangibleWorkTime(520.0, 40.0)!!
        assertEquals(WorkTimeUnit.MONTHS, months.unit)
        assertEquals(3.0, months.amount, DELTA)
        // 2080 h = 1 año a 40 h/semana
        val years = CostCalculator.tangibleWorkTime(2080.0, 40.0)!!
        assertEquals(WorkTimeUnit.YEARS, years.unit)
        assertEquals(1.0, years.amount, DELTA)
    }

    @Test
    fun tangibleWorkTime_usesConfiguredWeeklyHours() {
        // Con 20 h/semana, 28 h son 7 jornadas (4 h por jornada) -> 1,4 semanas
        val result = CostCalculator.tangibleWorkTime(28.0, 20.0)!!
        assertEquals(WorkTimeUnit.WEEKS, result.unit)
        assertEquals(1.4, result.amount, DELTA)
    }

    @Test
    fun tangibleWorkTime_withInvalidArguments_returnsNull() {
        assertNull(CostCalculator.tangibleWorkTime(0.0, 40.0))
        assertNull(CostCalculator.tangibleWorkTime(-5.0, 40.0))
        assertNull(CostCalculator.tangibleWorkTime(Double.NaN, 40.0))
        assertNull(CostCalculator.tangibleWorkTime(10.0, 0.0))
        assertNull(CostCalculator.tangibleWorkTime(10.0, -40.0))
        assertNull(CostCalculator.tangibleWorkTime(10.0, Double.POSITIVE_INFINITY))
    }

    // ---------------------------------------------------------------------
    // Constantes
    // ---------------------------------------------------------------------

    @Test
    fun horizonYears_containsExpectedHorizons() {
        assertEquals(listOf(3, 5, 10, 20), CostCalculator.HORIZON_YEARS)
    }

    private companion object {
        const val DELTA = 1e-6
    }
}
