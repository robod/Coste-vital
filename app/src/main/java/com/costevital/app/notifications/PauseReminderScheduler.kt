package com.costevital.app.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Programa y cancela los recordatorios locales de pausa con WorkManager.
 * Cada pausa usa un trabajo único ("paused_item_<id>") para evitar duplicados.
 */
object PauseReminderScheduler {

    private const val UNIQUE_PREFIX = "paused_item_"
    private const val TEST_UNIQUE_NAME = "test_reminder"
    private const val TEST_DELAY_MS = 5_000L

    fun uniqueName(itemId: Long): String = "$UNIQUE_PREFIX$itemId"

    fun schedule(context: Context, itemId: Long, remindAtEpochMs: Long) {
        val delayMs = (remindAtEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<PausedItemReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(PausedItemReminderWorker.inputData(itemId))
            .addTag(UNIQUE_PREFIX.trimEnd('_'))
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(uniqueName(itemId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, itemId: Long) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(uniqueName(itemId))
    }

    /** Programa la notificación de prueba del botón de Ajustes (5 segundos). */
    fun scheduleTest(context: Context) {
        val request = OneTimeWorkRequestBuilder<PausedItemReminderWorker>()
            .setInitialDelay(TEST_DELAY_MS, TimeUnit.MILLISECONDS)
            .setInputData(PausedItemReminderWorker.inputData(PausedItemReminderWorker.TEST_ITEM_ID))
            .addTag(TEST_UNIQUE_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(TEST_UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
