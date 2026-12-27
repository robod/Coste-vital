package com.costevital.app.data.local

import androidx.room.TypeConverter

/** Convierte los enums de Room a texto para guardarlos en SQLite. */
class Converters {

    @TypeConverter
    fun fromPurchaseMode(value: PurchaseMode): String = value.name

    @TypeConverter
    fun toPurchaseMode(value: String?): PurchaseMode = runCatching {
        PurchaseMode.valueOf(value.orEmpty())
    }.getOrDefault(PurchaseMode.ONE_TIME)

    @TypeConverter
    fun fromPausedStatus(value: PausedStatus): String = value.name

    @TypeConverter
    fun toPausedStatus(value: String?): PausedStatus = runCatching {
        PausedStatus.valueOf(value.orEmpty())
    }.getOrDefault(PausedStatus.WAITING)

    @TypeConverter
    fun fromBillingCycle(value: BillingCycle): String = value.name

    @TypeConverter
    fun toBillingCycle(value: String?): BillingCycle = runCatching {
        BillingCycle.valueOf(value.orEmpty())
    }.getOrDefault(BillingCycle.MONTHLY)

    @TypeConverter
    fun fromCoolingDuration(value: CoolingDuration): String = value.name

    /** Los valores desconocidos (o nulos) de registros antiguos valen 30 días. */
    @TypeConverter
    fun toCoolingDuration(value: String?): CoolingDuration = runCatching {
        CoolingDuration.valueOf(value.orEmpty())
    }.getOrDefault(CoolingDuration.COOLING_30D)
}
