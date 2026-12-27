package com.costevital.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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

    val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::toSettings)

    suspend fun save(settings: UserSettings) {
        dataStore.edit { preferences ->
            preferences[KEY_HOURLY_NET_RATE] = settings.hourlyNetRate
            preferences[KEY_WEEKLY_HOURS] = settings.weeklyHours
            preferences[KEY_EXPECTED_ANNUAL_RETURN] = settings.expectedAnnualReturn
            preferences[KEY_INFLATION_RATE] = settings.inflationRate
            preferences[KEY_CURRENCY_SYMBOL] = settings.currencySymbol
        }
    }

    private fun toSettings(preferences: Preferences): UserSettings = UserSettings(
        hourlyNetRate = preferences[KEY_HOURLY_NET_RATE]
            ?: UserSettings.DEFAULT.hourlyNetRate,
        weeklyHours = preferences[KEY_WEEKLY_HOURS]
            ?: UserSettings.DEFAULT.weeklyHours,
        expectedAnnualReturn = preferences[KEY_EXPECTED_ANNUAL_RETURN]
            ?: UserSettings.DEFAULT.expectedAnnualReturn,
        inflationRate = preferences[KEY_INFLATION_RATE]
            ?: UserSettings.DEFAULT.inflationRate,
        currencySymbol = preferences[KEY_CURRENCY_SYMBOL]
            ?: UserSettings.DEFAULT.currencySymbol,
    )

    private companion object {
        val KEY_HOURLY_NET_RATE = doublePreferencesKey("hourly_net_rate")
        val KEY_WEEKLY_HOURS = doublePreferencesKey("weekly_hours")
        val KEY_EXPECTED_ANNUAL_RETURN = doublePreferencesKey("expected_annual_return")
        val KEY_INFLATION_RATE = doublePreferencesKey("inflation_rate")
        val KEY_CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    }
}
