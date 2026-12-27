package com.costevital.app.data.local

enum class PurchaseMode { ONE_TIME, MONTHLY, YEARLY }

enum class PausedStatus { WAITING, BOUGHT, SAVED }

enum class BillingCycle { MONTHLY, YEARLY }

/** Duración del enfriamiento de una compra pausada. */
enum class CoolingDuration {
    COOLING_48H,
    COOLING_7D,
    COOLING_30D,
}
