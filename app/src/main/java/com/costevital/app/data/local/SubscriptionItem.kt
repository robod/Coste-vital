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
) {
    /** Coste anualizado de la suscripción. */
    val annualAmount: Double
        get() = when (billingCycle) {
            BillingCycle.WEEKLY -> amount * 52.0
            BillingCycle.MONTHLY -> amount * 12.0
            BillingCycle.QUARTERLY -> amount * 4.0
            BillingCycle.YEARLY -> amount
        }
}
