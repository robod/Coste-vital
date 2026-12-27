package com.costevital.app.billing

import kotlinx.coroutines.flow.StateFlow

/** Identificador del producto de pago único de Google Play Billing. */
const val PRO_PRODUCT_ID = "pro_lifetime"

/**
 * Contrato de facturación. La Fase 4 lo conecta con Google Play Billing;
 * hoy se usa [FakeBillingManager].
 */
interface BillingManager {

    /** Estado Pro observado por la UI. */
    val isPro: StateFlow<Boolean>

    /**
     * Indica si se puede añadir otra pausa activa.
     * Si devuelve false, la UI muestra el paywall.
     */
    fun canAddPausedItem(activePausedCount: Int): Boolean

    /**
     * Indica si se puede añadir otra suscripción activa.
     * Si devuelve false, la UI muestra el paywall.
     */
    fun canAddSubscription(activeSubscriptionCount: Int): Boolean

    /** Compra el producto [PRO_PRODUCT_ID]. */
    suspend fun purchasePro(): Result<Unit>

    /** Restaura el estado Pro guardado en el dispositivo. Devuelve si es Pro. */
    suspend fun restorePurchases(): Result<Boolean>
}
