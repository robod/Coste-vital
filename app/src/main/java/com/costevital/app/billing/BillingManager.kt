package com.costevital.app.billing

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

/** Identificador del producto de pago único de Google Play Billing. */
const val PRO_PRODUCT_ID = "pro_lifetime"

/**
 * Contrato de facturación común.
 * En release lo implementa [PlayBillingManager] (Google Play Billing real);
 * en debug se usa [FakeBillingManager].
 */
interface BillingManager {

    /** Estado Pro observado por la UI. */
    val isPro: StateFlow<Boolean>

    /**
     * Precio formateado del producto devuelto por Google Play (por ejemplo "4,99 €").
     * Es null si aún no está disponible (debug, sin conexión o error de Play).
     */
    val priceText: StateFlow<String?>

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

    /**
     * Lanza el flujo de compra del producto [PRO_PRODUCT_ID] desde [activity].
     * [onResult] se invoca en el hilo principal con el resultado final.
     */
    fun purchasePro(activity: Activity, onResult: (Result<Unit>) -> Unit)

    /** Restaura el estado Pro consultando las compras del usuario. Devuelve si es Pro. */
    suspend fun restorePurchases(): Result<Boolean>
}
