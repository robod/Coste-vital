package com.costevital.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Perfil económico del usuario. Solo existe una fila (id = 1).
 * hourlyNetRate = 0.0 significa "sin configurar".
 */
@Entity(tableName = "profile_config")
data class ProfileConfig(
    @PrimaryKey val id: Int = SINGLE_PROFILE_ID,
    val hourlyNetRate: Double = 0.0,
    val weeklyHours: Double = 40.0,
    val expectedAnnualReturn: Double = 0.07,
    val inflationRate: Double = 0.025,
    val currencySymbol: String = "€",
) {
    companion object {
        const val SINGLE_PROFILE_ID = 1
    }
}
