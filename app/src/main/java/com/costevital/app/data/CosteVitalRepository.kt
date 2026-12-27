package com.costevital.app.data

import androidx.room.withTransaction
import com.costevital.app.billing.BillingManager
import com.costevital.app.data.local.BillingCycle
import com.costevital.app.data.local.CosteVitalDatabase
import com.costevital.app.data.local.CoolingDuration
import com.costevital.app.data.local.PausedItem
import com.costevital.app.data.local.PausedStatus
import com.costevital.app.data.local.PurchaseMode
import com.costevital.app.data.local.SavedEvent
import com.costevital.app.data.local.SubscriptionItem
import java.util.Calendar
import kotlinx.coroutines.flow.Flow

/** Acceso a Room con las reglas de negocio de pausas, suscripciones y ahorro. */
class CosteVitalRepository(
    private val database: CosteVitalDatabase,
    private val billing: BillingManager,
) {
    private val pausedDao = database.pausedItemDao()
    private val subscriptionDao = database.subscriptionDao()
    private val savedEventDao = database.savedEventDao()

    val waitingPausedItems: Flow<List<PausedItem>> =
        pausedDao.observeByStatus(PausedStatus.WAITING)

    val subscriptions: Flow<List<SubscriptionItem>> = subscriptionDao.observeAll()

    val totalSaved: Flow<Double> = savedEventDao.observeTotalSaved()

    /** Ahorros registrados, del más reciente al más antiguo. */
    val savedEvents: Flow<List<SavedEvent>> = savedEventDao.observeAll()

    /**
     * Guarda una pausa de 30 días si el plan lo permite.
     * Devuelve el id del [PausedItem] creado, o null si se alcanzó el límite gratis
     * (la UI abre el paywall).
     */
    suspend fun addPausedItem(
        title: String,
        amount: Double,
        mode: PurchaseMode,
        nowMs: Long,
        coolingDuration: CoolingDuration = CoolingDuration.COOLING_30D,
    ): Long? = database.withTransaction {
        val activeCount = pausedDao.countByStatus(PausedStatus.WAITING)
        if (!billing.canAddPausedItem(activeCount)) {
            null
        } else {
            pausedDao.insert(
                PausedItem(
                    title = title,
                    amount = amount,
                    mode = mode,
                    createdAtEpochMs = nowMs,
                    remindAtEpochMs = nowMs + durationMs(coolingDuration),
                    status = PausedStatus.WAITING,
                    coolingDuration = coolingDuration,
                ),
            )
        }
    }

    /** Lectura puntual de una pausa (la usa el worker de recordatorios). */
    suspend fun getPausedItem(id: Long): PausedItem? = pausedDao.getById(id)

    suspend fun markBought(id: Long) {
        database.withTransaction {
            val item = pausedDao.getById(id) ?: return@withTransaction
            if (item.status == PausedStatus.WAITING) {
                pausedDao.updateStatus(id, PausedStatus.BOUGHT)
            }
        }
    }

    /**
     * Marca la pausa como ahorrada y registra el [SavedEvent] una sola vez.
     * Devuelve false si el artículo ya no estaba en espera (por ejemplo, doble pulsación).
     */
    suspend fun markSaved(id: Long, nowMs: Long): Boolean = database.withTransaction {
        val item = pausedDao.getById(id) ?: return@withTransaction false
        if (item.status != PausedStatus.WAITING) return@withTransaction false
        pausedDao.updateStatus(id, PausedStatus.SAVED)
        savedEventDao.insert(
            SavedEvent(
                sourceTitle = item.title,
                amountSaved = item.amount,
                savedAtEpochMs = nowMs,
            ),
        )
        true
    }

    /** Añade una suscripción activa si el plan lo permite. */
    suspend fun addSubscription(name: String, amount: Double, cycle: BillingCycle): Boolean =
        database.withTransaction {
            val activeCount = subscriptionDao.countActive()
            if (!billing.canAddSubscription(activeCount)) {
                false
            } else {
                subscriptionDao.insert(
                    SubscriptionItem(
                        name = name,
                        amount = amount,
                        billingCycle = cycle,
                        active = true,
                    ),
                )
                true
            }
        }

    suspend fun setSubscriptionActive(item: SubscriptionItem, active: Boolean) {
        subscriptionDao.update(item.copy(active = active))
    }

    /**
     * Cancela la suscripción (la elimina) y registra su coste anual como ahorro,
     * solo si aún estaba activa. Devuelve false si ya no existía o no estaba activa.
     */
    suspend fun cancelSubscriptionAndSave(id: Long, nowMs: Long): Boolean =
        database.withTransaction {
            val item = subscriptionDao.getById(id) ?: return@withTransaction false
            if (!item.active) return@withTransaction false
            val annual = item.annualAmount
            subscriptionDao.delete(item)
            savedEventDao.insert(
                SavedEvent(
                    sourceTitle = item.name,
                    amountSaved = annual,
                    savedAtEpochMs = nowMs,
                ),
            )
            true
        }

    /** Dinero evitado en el año natural de [nowMs]. Lo usa el widget de pantalla de inicio. */
    suspend fun totalSavedThisYear(nowMs: Long = System.currentTimeMillis()): Double {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMs = calendar.timeInMillis
        calendar.add(Calendar.YEAR, 1)
        val endMs = calendar.timeInMillis
        return savedEventDao.totalSavedBetween(startMs, endMs)
    }

    companion object {
        /** 30 días en milisegundos. */
        const val PAUSE_DURATION_MS = 30L * 24L * 60L * 60L * 1000L

        /** Milisegundos de enfriamiento para cada duración. */
        fun durationMs(duration: CoolingDuration): Long = when (duration) {
            CoolingDuration.COOLING_48H -> 48L * 60L * 60L * 1000L
            CoolingDuration.COOLING_7D -> 7L * 24L * 60L * 60L * 1000L
            CoolingDuration.COOLING_30D -> PAUSE_DURATION_MS
        }
    }
}
