package com.costevital.app.billing

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Facturación real con Google Play Billing Library para el producto de pago único
 * [PRO_PRODUCT_ID] (tipo INAPP).
 *
 * - Al conectar consulta las compras activas (queryPurchasesAsync) y el precio del producto.
 * - Reconoce (acknowledgePurchase) las compras en estado PURCHASED que aún no se reconocieron.
 * - Lanza el flujo de compra desde una Activity y avisa del resultado en el hilo principal.
 * - restorePurchases() vuelve a consultar las compras para restaurar Pro.
 */
class PlayBillingManager(context: Context) : BillingManager {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isPro = MutableStateFlow(false)
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _priceText = MutableStateFlow<String?>(null)
    override val priceText: StateFlow<String?> = _priceText.asStateFlow()

    /** Callback de la compra en curso (flujo lanzado desde purchasePro). */
    private var pendingPurchaseCallback: ((Result<Unit>) -> Unit)? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases.isNullOrEmpty()) {
                    finishPurchase(Result.failure(IllegalStateException("Sin compras")))
                } else {
                    handlePurchases(purchases) { pro ->
                        if (pro) {
                            finishPurchase(Result.success(Unit))
                        } else {
                            // Compra pendiente (PENDING) o no completada.
                            finishPurchase(
                                Result.failure(IllegalStateException("Compra no completada")),
                            )
                        }
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED ->
                finishPurchase(Result.failure(IllegalStateException("Compra cancelada")))
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED ->
                // Ya hay una compra de pro_lifetime: se consulta y se reconoce.
                runWhenReady(
                    onReady = {
                        queryPurchases { pro ->
                            if (pro) {
                                finishPurchase(Result.success(Unit))
                            } else {
                                finishPurchase(
                                    Result.failure(IllegalStateException("Compra no disponible")),
                                )
                            }
                        }
                    },
                    onUnavailable = {
                        finishPurchase(
                            Result.failure(IllegalStateException("Facturación no disponible")),
                        )
                    },
                )
            else -> finishPurchase(
                Result.failure(
                    IllegalStateException(
                        billingResult.debugMessage.ifBlank { "Error de facturación" },
                    ),
                ),
            )
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
        )
        .build()

    init {
        runWhenReady(
            onReady = {
                queryPurchases { }
                queryPrice()
            },
        )
    }

    override fun canAddPausedItem(activePausedCount: Int): Boolean =
        _isPro.value || activePausedCount < FakeBillingManager.FREE_MAX_ACTIVE_PAUSES

    override fun canAddSubscription(activeSubscriptionCount: Int): Boolean =
        _isPro.value || activeSubscriptionCount < FakeBillingManager.FREE_MAX_ACTIVE_SUBSCRIPTIONS

    override fun purchasePro(activity: Activity, onResult: (Result<Unit>) -> Unit) {
        pendingPurchaseCallback = onResult
        runWhenReady(
            onReady = {
                val params = QueryProductDetailsParams.newBuilder()
                    .setProductList(
                        listOf(
                            QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(PRO_PRODUCT_ID)
                                .setProductType(BillingClient.ProductType.INAPP)
                                .build(),
                        ),
                    )
                    .build()
                billingClient.queryProductDetailsAsync(params) { result, productDetailsList ->
                    if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                        finishPurchase(
                            Result.failure(
                                IllegalStateException(
                                    result.debugMessage.ifBlank { "Producto no disponible" },
                                ),
                            ),
                        )
                        return@queryProductDetailsAsync
                    }
                    val details = productDetailsList
                        .firstOrNull { it.productId == PRO_PRODUCT_ID }
                    if (details == null) {
                        finishPurchase(
                            Result.failure(IllegalStateException("Producto no disponible")),
                        )
                        return@queryProductDetailsAsync
                    }
                    _priceText.value =
                        details.oneTimePurchaseOfferDetails?.formattedPrice ?: _priceText.value
                    val flowParams = BillingFlowParams.newBuilder()
                        .setProductDetailsParamsList(
                            listOf(
                                BillingFlowParams.ProductDetailsParams.newBuilder()
                                    .setProductDetails(details)
                                    .build(),
                            ),
                        )
                        .build()
                    val launchResult = billingClient.launchBillingFlow(activity, flowParams)
                    if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                        finishPurchase(
                            Result.failure(
                                IllegalStateException(
                                    launchResult.debugMessage.ifBlank {
                                        "No se pudo abrir el pago"
                                    },
                                ),
                            ),
                        )
                    }
                    // Si se abrió bien, el resultado llega por purchasesUpdatedListener.
                }
            },
            onUnavailable = {
                finishPurchase(
                    Result.failure(IllegalStateException("Facturación no disponible")),
                )
            },
        )
    }

    override suspend fun restorePurchases(): Result<Boolean> {
        val deferred = CompletableDeferred<Result<Boolean>>()
        runWhenReady(
            onReady = {
                queryPurchases { pro ->
                    if (!deferred.isCompleted) deferred.complete(Result.success(pro))
                }
            },
            onUnavailable = {
                if (!deferred.isCompleted) {
                    deferred.complete(
                        Result.failure(IllegalStateException("Facturación no disponible")),
                    )
                }
            },
        )
        return deferred.await()
    }

    /** Ejecuta [onReady] si el cliente está conectado; si no, conecta y reintenta una vez. */
    private fun runWhenReady(onReady: () -> Unit, onUnavailable: () -> Unit = {}) {
        if (billingClient.isReady) {
            onReady()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onReady()
                } else {
                    onUnavailable()
                }
            }

            override fun onBillingServiceDisconnected() {
                // La próxima llamada volverá a conectar desde runWhenReady.
            }
        })
    }

    /** Consulta el precio formateado de pro_lifetime para mostrarlo en el Paywall. */
    private fun queryPrice() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRO_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        billingClient.queryProductDetailsAsync(params) { result, productDetailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = productDetailsList
                    .firstOrNull { it.productId == PRO_PRODUCT_ID }
                _priceText.value = details?.oneTimePurchaseOfferDetails?.formattedPrice
            }
        }
    }

    /** Consulta las compras INAPP activas y actualiza el estado Pro. */
    private fun queryPurchases(onDone: (Boolean) -> Unit) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                onDone(_isPro.value)
                return@queryPurchasesAsync
            }
            handlePurchases(purchases, onDone)
        }
    }

    /**
     * Marca Pro si hay una compra PURCHASED de [PRO_PRODUCT_ID] y reconoce las que
     * todavía no estén reconocidas. [onDone] recibe si el usuario es Pro.
     */
    private fun handlePurchases(purchases: List<Purchase>, onDone: (Boolean) -> Unit) {
        val purchased = purchases.filter {
            PRO_PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        if (purchased.isEmpty()) {
            _isPro.value = false
            onDone(false)
            return
        }
        _isPro.value = true
        val pendingAck = purchased.filter { !it.isAcknowledged }
        if (pendingAck.isEmpty()) {
            onDone(true)
            return
        }
        var remaining = pendingAck.size
        pendingAck.forEach { purchase ->
            acknowledge(purchase) {
                remaining -= 1
                if (remaining == 0) onDone(true)
            }
        }
    }

    /** Reconoce la compra; si falla, se reintentará en la próxima consulta de compras. */
    private fun acknowledge(purchase: Purchase, onFinished: () -> Unit) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { _ ->
            mainHandler.post { onFinished() }
        }
    }

    private fun finishPurchase(result: Result<Unit>) {
        val callback = pendingPurchaseCallback ?: return
        pendingPurchaseCallback = null
        mainHandler.post { callback(result) }
    }
}
