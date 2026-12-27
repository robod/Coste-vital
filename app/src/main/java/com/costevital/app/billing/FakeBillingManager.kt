package com.costevital.app.billing

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementación en memoria SOLO para desarrollo y tests (debug).
 * Nunca se usa en release: [com.costevital.app.AppContainer] elige [PlayBillingManager].
 * Tier gratis: máximo 3 pausas activas y 3 suscripciones activas.
 */
class FakeBillingManager(initialIsPro: Boolean = false) : BillingManager {

    private val _isPro = MutableStateFlow(initialIsPro)
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    // Sin Google Play no hay precio real: el Paywall usa el texto de respaldo de strings.xml.
    override val priceText: StateFlow<String?> = MutableStateFlow(null)

    override fun canAddPausedItem(activePausedCount: Int): Boolean =
        _isPro.value || activePausedCount < FREE_MAX_ACTIVE_PAUSES

    override fun canAddSubscription(activeSubscriptionCount: Int): Boolean =
        _isPro.value || activeSubscriptionCount < FREE_MAX_ACTIVE_SUBSCRIPTIONS

    override fun purchasePro(activity: Activity, onResult: (Result<Unit>) -> Unit) {
        _isPro.value = true
        onResult(Result.success(Unit))
    }

    override suspend fun restorePurchases(): Result<Boolean> =
        Result.success(_isPro.value)

    /**
     * Solo para la UI de prueba en debug: alterna Gratis / Pro sin pasar por el pago.
     */
    fun setProForTesting(isPro: Boolean) {
        _isPro.value = isPro
    }

    companion object {
        const val FREE_MAX_ACTIVE_PAUSES = 3
        const val FREE_MAX_ACTIVE_SUBSCRIPTIONS = 3
    }
}
