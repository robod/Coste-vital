package com.costevital.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.costevital.app.domain.UserSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "costevital_settings",
)

/** Lee y guarda los ajustes del perfil económico en DataStore Preferences. */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }

    val settings: Flow<UserSettings> = preferences.map(::toSettings)

    /** Indica si ya se pidió el permiso de notificaciones (solo se pide una vez). */
    val notificationsAsked: Flow<Boolean> = preferences.map { it[KEY_NOTIFICATIONS_ASKED] ?: false }

    /**
     * Indica si ya se completó el onboarding inicial. Se infiere del perfil guardado
     * (salario > 0) para no repetirlo a usuarios que ya tenían datos.
     */
    val onboardingCompleted: Flow<Boolean> = preferences.map {
        it[KEY_ONBOARDING_COMPLETED] ?: ((it[KEY_MONTHLY_NET_SALARY] ?: 0.0) > 0.0)
    }

    suspend fun markOnboardingCompleted() {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun markNotificationsAsked() {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIFICATIONS_ASKED] = true
        }
    }

    suspend fun save(settings: UserSettings) {
        dataStore.edit { preferences ->
            preferences[KEY_MONTHLY_NET_SALARY] = settings.monthlyNetSalary
            preferences.remove(KEY_HOURLY_NET_RATE)
            preferences[KEY_WEEKLY_HOURS] = settings.weeklyHours
            preferences[KEY_EXPECTED_ANNUAL_RETURN] = settings.expectedAnnualReturn
            preferences[KEY_INFLATION_RATE] = settings.inflationRate
            preferences[KEY_CURRENCY_SYMBOL] = settings.currencySymbol
            preferences[KEY_PROJECTION_YEARS] = settings.projectionYears
        }
    }

    private fun toSettings(preferences: Preferences): UserSettings {
        val weeklyHours = preferences[KEY_WEEKLY_HOURS]
            ?: UserSettings.DEFAULT.weeklyHours
        // Migración: versiones anteriores guardaban el salario por hora.
        val legacyHourlyRate = preferences[KEY_HOURLY_NET_RATE]
        val monthlyNetSalary = preferences[KEY_MONTHLY_NET_SALARY]
            ?: legacyHourlyRate?.let { hourly -> hourly * weeklyHours * 52.0 / 12.0 }
            ?: UserSettings.DEFAULT.monthlyNetSalary
        return UserSettings(
            monthlyNetSalary = monthlyNetSalary,
            weeklyHours = weeklyHours,
            expectedAnnualReturn = preferences[KEY_EXPECTED_ANNUAL_RETURN]
                ?: UserSettings.DEFAULT.expectedAnnualReturn,
            inflationRate = preferences[KEY_INFLATION_RATE]
                ?: UserSettings.DEFAULT.inflationRate,
            currencySymbol = preferences[KEY_CURRENCY_SYMBOL]
                ?: UserSettings.DEFAULT.currencySymbol,
            projectionYears = preferences[KEY_PROJECTION_YEARS]
                ?.takeIf { it in UserSettings.VALID_PROJECTION_YEARS }
                ?: UserSettings.DEFAULT.projectionYears,
        )
    }

    private companion object {
        val KEY_MONTHLY_NET_SALARY = doublePreferencesKey("monthly_net_salary")

        /** Clave antigua (salario por hora); solo se lee para migrar el dato guardado. */
        val KEY_HOURLY_NET_RATE = doublePreferencesKey("hourly_net_rate")
        val KEY_WEEKLY_HOURS = doublePreferencesKey("weekly_hours")
        val KEY_EXPECTED_ANNUAL_RETURN = doublePreferencesKey("expected_annual_return")
        val KEY_INFLATION_RATE = doublePreferencesKey("inflation_rate")
        val KEY_CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val KEY_PROJECTION_YEARS = intPreferencesKey("projection_years")
        val KEY_NOTIFICATIONS_ASKED = booleanPreferencesKey("notifications_asked")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
