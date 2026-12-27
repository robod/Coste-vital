package com.costevital.app.domain

/**
 * Ajustes del perfil económico guardados en DataStore.
 * Las tasas van en tanto por uno (0.07 = 7 %).
 */
data class UserSettings(
    /** Salario neto mensual en la moneda configurada. */
    val monthlyNetSalary: Double = 0.0,
    val weeklyHours: Double = 40.0,
    val expectedAnnualReturn: Double = 0.07,
    val inflationRate: Double = 0.025,
    val currencySymbol: String = "€",
    /** Horizonte temporal (en años) del cálculo de valor futuro. */
    val projectionYears: Int = 10,
) {
    init {
        require(projectionYears in VALID_PROJECTION_YEARS) {
            "projectionYears debe ser uno de $VALID_PROJECTION_YEARS"
        }
    }

    companion object {
        /** Horizontes temporales permitidos para el valor futuro. */
        val VALID_PROJECTION_YEARS: Set<Int> = setOf(1, 3, 5, 10, 20)
        val DEFAULT = UserSettings()
    }
    /**
     * Salario neto por hora derivado del salario mensual y las horas semanales.
     * Vale 0.0 si el perfil no está configurado.
     */
    val hourlyNetRate: Double
        get() = CostCalculator.hourlyNetRate(monthlyNetSalary, weeklyHours) ?: 0.0

    /** monthlyNetSalary <= 0 (o weeklyHours <= 0) significa "sin configurar". */
    val isProfileConfigured: Boolean
        get() = hourlyNetRate > 0.0


}
