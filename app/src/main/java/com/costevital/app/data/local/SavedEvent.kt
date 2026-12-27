package com.costevital.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Registro de dinero ahorrado al renunciar a una compra o suscripción. */
@Entity(tableName = "saved_events")
data class SavedEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceTitle: String,
    val amountSaved: Double,
    val savedAtEpochMs: Long,
)
