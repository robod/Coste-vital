package com.costevital.app.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.costevital.app.AppContainer
import com.costevital.app.billing.FakeBillingManager
import com.costevital.app.data.CosteVitalRepository
import com.costevital.app.data.local.BillingCycle
import com.costevital.app.data.local.CoolingDuration
import com.costevital.app.data.local.PausedItem
import com.costevital.app.data.local.PurchaseMode
import com.costevital.app.data.local.SavedEvent
import com.costevital.app.data.local.SubscriptionItem
import com.costevital.app.domain.UserSettings
import com.costevital.app.notifications.PauseReminderScheduler
import com.costevital.app.widget.refreshSavedAmountWidget
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado y acciones compartidos por las pantallas. */
class CosteVitalViewModel(private val container: AppContainer) : ViewModel() {

    private val repository = container.repository
    private val billing = container.billing
    private val appContext = container.appContext

    val settings: StateFlow<UserSettings> = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserSettings.DEFAULT)

    val notificationsAsked: StateFlow<Boolean> = container.settingsRepository.notificationsAsked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val onboardingCompleted: StateFlow<Boolean> = container.settingsRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    val waitingItems: StateFlow<List<PausedItem>> = repository.waitingPausedItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val subscriptions: StateFlow<List<SubscriptionItem>> = repository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val totalSaved: StateFlow<Double> = repository.totalSaved
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0.0)

    val savedEvents: StateFlow<List<SavedEvent>> = repository.savedEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val isPro: StateFlow<Boolean> = billing.isPro

    /** Precio formateado del producto segun Google Play; null si no esta disponible. */
    val priceText: StateFlow<String?> = billing.priceText

    /**
     * Guarda una pausa con la duración elegida y programa su recordatorio local.
     * [onResult] recibe false si se alcanzó el límite gratis.
     */
    fun pausePurchase(
        title: String,
        amount: Double,
        mode: PurchaseMode,
        coolingDuration: CoolingDuration = CoolingDuration.COOLING_30D,
        onResult: (Boolean) -> Unit,
    ) {
        if (amount <= 0.0) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val id = repository.addPausedItem(title, amount, mode, now, coolingDuration)
            if (id != null) {
                PauseReminderScheduler.schedule(
                    context = appContext,
                    itemId = id,
                    remindAtEpochMs = now + CosteVitalRepository.durationMs(coolingDuration),
                )
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    /** Marca la pausa como comprada y cancela su recordatorio pendiente. */
    fun markBought(id: Long) {
        viewModelScope.launch {
            repository.markBought(id)
            PauseReminderScheduler.cancel(appContext, id)
        }
    }

    /** [onResult] recibe true solo si se registró un SavedEvent nuevo. */
    fun markSaved(id: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val added = repository.markSaved(id, System.currentTimeMillis())
            if (added) {
                PauseReminderScheduler.cancel(appContext, id)
                refreshSavedAmountWidget(appContext)
            }
            onResult(added)
        }
    }

    fun canAddSubscription(activeCount: Int): Boolean = billing.canAddSubscription(activeCount)

    /** [onResult] recibe false si se alcanzó el límite gratis. */
    fun addSubscription(
        name: String,
        amount: Double,
        cycle: BillingCycle,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(repository.addSubscription(name, amount, cycle))
        }
    }

    fun setSubscriptionActive(
        item: SubscriptionItem,
        active: Boolean,
        onLimitReached: () -> Unit,
    ) {
        if (active) {
            val activeCount = subscriptions.value.count { it.active }
            if (!billing.canAddSubscription(activeCount)) {
                onLimitReached()
                return
            }
        }
        viewModelScope.launch { repository.setSubscriptionActive(item, active) }
    }

    /**
     * Cancela la suscripción y registra su coste anual como ahorro evitado.
     * [onResult] recibe true solo si se eliminó y se registró el ahorro.
     */
    fun cancelSubscriptionAndSave(id: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val added = repository.cancelSubscriptionAndSave(id, System.currentTimeMillis())
            if (added) refreshSavedAmountWidget(appContext)
            onResult(added)
        }
    }

    fun saveSettings(settings: UserSettings) {
        viewModelScope.launch {
            container.settingsRepository.save(settings)
            container.settingsRepository.markOnboardingCompleted()
            // El widget muestra la moneda elegida: se refresca al guardar los ajustes.
            refreshSavedAmountWidget(appContext)
        }
    }

    /** Marca que ya se pidió el permiso de notificaciones. */
    fun markNotificationsAsked() {
        viewModelScope.launch { container.settingsRepository.markNotificationsAsked() }
    }

    /** Programa la notificación de prueba del botón de Ajustes. */
    fun scheduleTestNotification() {
        PauseReminderScheduler.scheduleTest(appContext)
    }

    /**
     * Compra Pro desde [activity]. En release usa Google Play Billing;
     * en debug usa [FakeBillingManager].
     */
    fun purchasePro(
        activity: Activity,
        onPurchased: () -> Unit = {},
        onFailed: () -> Unit = {},
    ) {
        billing.purchasePro(activity) { result ->
            if (result.isSuccess) {
                viewModelScope.launch { refreshSavedAmountWidget(appContext) }
                onPurchased()
            } else {
                onFailed()
            }
        }
    }

    /** Restaura las compras desde Google Play. [onResult] recibe null si hubo error. */
    fun restorePurchases(onResult: (Boolean?) -> Unit) {
        viewModelScope.launch {
            val pro = billing.restorePurchases().getOrNull()
            if (pro == true) refreshSavedAmountWidget(appContext)
            onResult(pro)
        }
    }

    /**
     * Solo en debug: alterna el estado Pro con [FakeBillingManager] para probar los límites.
     * En release el cast falla y no hace nada (el interruptor no se muestra).
     */
    fun setProForTesting(isPro: Boolean) {
        val fake = billing as? FakeBillingManager ?: return
        fake.setProForTesting(isPro)
        viewModelScope.launch { refreshSavedAmountWidget(appContext) }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { CosteVitalViewModel(container) }
        }
    }
}
