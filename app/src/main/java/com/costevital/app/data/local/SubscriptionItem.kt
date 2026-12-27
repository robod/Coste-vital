package com.costevital.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Suscripción recurrente del usuario (mensual o anual). */
@Entity(tableName = "subscriptions")
data class SubscriptionItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double,
    val billingCycle: BillingCycle,
    val active: Boolean = true,
)
