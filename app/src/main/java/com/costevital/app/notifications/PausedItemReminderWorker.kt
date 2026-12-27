package com.costevital.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.costevital.app.CosteVitalApp
import com.costevital.app.data.local.PausedStatus

/**
 * Comprueba que el [PausedItem] sigue en estado WAITING antes de notificar.
 * Si ya se marcó como BOUGHT o SAVED (o se borró), no muestra nada.
 * Con [TEST_ITEM_ID] muestra la notificación de prueba de Ajustes.
 */
class PausedItemReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val itemId = inputData.getLong(KEY_ITEM_ID, TEST_ITEM_ID)
        return try {
            if (itemId == TEST_ITEM_ID) {
                NotificationHelper.showTestReminder(applicationContext)
            } else {
                val container = (applicationContext as CosteVitalApp).container
                val item = container.repository.getPausedItem(itemId)
                if (item != null && item.status == PausedStatus.WAITING) {
                    NotificationHelper.showPausedItemReminder(applicationContext, item)
                }
            }
            Result.success()
        } catch (error: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_ITEM_ID = "paused_item_id"
        const val TEST_ITEM_ID = -1L

        fun inputData(itemId: Long) = workDataOf(KEY_ITEM_ID to itemId)
    }
}
