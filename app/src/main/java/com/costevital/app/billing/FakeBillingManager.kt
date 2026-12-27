package com.costevital.app.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementación en memoria para desarrollo y tests.
 * Tier gratis: máximo 3 pausas activas y 3 suscripciones activas.
 */
class FakeBillingManager(initialIsPro: Boolean = false) : BillingManager {

    private val _isPro = MutableStateFlow(initialIsPro)
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    override fun canAddPausedItem(activePausedCount: Int): Boolean =
        _isPro.value || activePausedCount < FREE_MAX_ACTIVE_PAUSES

    override fun canAddSubscription(activeSubscriptionCount: Int): Boolean =
        _isPro.value || activeSubscriptionCount < FREE_MAX_ACTIVE_SUBSCRIPTIONS

    override suspend fun purchasePro(): Result<Unit> {
        _isPro.value = true
        return Result.success(Unit)
    }

    override suspend fun restorePurchases(): Result<Boolean> =
        Result.success(_isPro.value)

    companion object {
        const val FREE_MAX_ACTIVE_PAUSES = 3
        const val FREE_MAX_ACTIVE_SUBSCRIPTIONS = 3
    }
}
