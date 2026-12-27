package com.costevital.app

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    ).addMigrations(MIGRATION_1_2).build()

    // Debug usa la facturación simulada; release usa siempre Google Play Billing.
    val billing: BillingManager = if (BuildConfig.DEBUG) {
        FakeBillingManager()
    } else {
        PlayBillingManager(appContext)
    }
    val settingsRepository = SettingsRepository(appContext)
    val repository = CosteVitalRepository(database, billing)
}

/** Añade la columna de duración de enfriamiento con valor por defecto 30 días. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE paused_items ADD COLUMN coolingDuration TEXT NOT NULL DEFAULT 'COOLING_30D'",
        )
    }
}
