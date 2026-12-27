package com.costevital.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Compra pausada para decidir después si se compra o se ahorra. */
@Entity(tableName = "paused_items")
data class PausedItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val mode: PurchaseMode,
    val createdAtEpochMs: Long,
    val remindAtEpochMs: Long,
    val status: PausedStatus = PausedStatus.WAITING,
    val isProLocked: Boolean = false,
    /** Duración de enfriamiento; los registros antiguos valen 30 días. */
    val coolingDuration: CoolingDuration = CoolingDuration.COOLING_30D,
)
