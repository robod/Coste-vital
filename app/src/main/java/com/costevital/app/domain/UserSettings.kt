package com.costevital.app.domain

/**
 * Ajustes del perfil económico guardados en DataStore.
 * Las tasas van en tanto por uno (0.07 = 7 %).
 */
data class UserSettings(
    val hourlyNetRate: Double = 0.0,
    val weeklyHours: Double = 40.0,
    val expectedAnnualReturn: Double = 0.07,
    val inflationRate: Double = 0.025,
    val currencySymbol: String = "€",
) {
    /** hourlyNetRate <= 0 significa "sin configurar". */
    val isProfileConfigured: Boolean
        get() = hourlyNetRate.isFinite() && hourlyNetRate > 0.0

    companion object {
        val DEFAULT = UserSettings()
    }
}
