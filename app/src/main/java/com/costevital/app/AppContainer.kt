package com.costevital.app

import android.content.Context
import androidx.room.Room
import com.costevital.app.billing.BillingManager
import com.costevital.app.billing.FakeBillingManager
import com.costevital.app.billing.PlayBillingManager
import com.costevital.app.data.CosteVitalRepository
import com.costevital.app.data.local.CosteVitalDatabase
import com.costevital.app.data.prefs.SettingsRepository

/** Inyección manual de dependencias: sin frameworks externos. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    private val database: CosteVitalDatabase = Room.databaseBuilder(
        appContext,
        CosteVitalDatabase::class.java,
        "costevital.db",
    ).build()

    // Debug usa la facturación simulada; release usa siempre Google Play Billing.
    val billing: BillingManager = if (BuildConfig.DEBUG) {
        FakeBillingManager()
    } else {
        PlayBillingManager(appContext)
    }
    val settingsRepository = SettingsRepository(appContext)
    val repository = CosteVitalRepository(database, billing)
}
