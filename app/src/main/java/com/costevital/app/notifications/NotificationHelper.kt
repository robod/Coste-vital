package com.costevital.app.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.costevital.app.MainActivity
import com.costevital.app.R
import com.costevital.app.data.local.CoolingDuration
import com.costevital.app.data.local.PausedItem

/** Crea el canal de recordatorios y muestra las notificaciones locales de pausa. */
object NotificationHelper {

    const val CHANNEL_ID = "paused_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    /** Recuerda al usuario que su enfriamiento ha terminado. */
    fun showPausedItemReminder(context: Context, item: PausedItem) {
        ensureChannel(context)
        val text = context.getString(reminderTextRes(item.coolingDuration))
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_paused_title, item.title))
            .setContentText(text)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(text),
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent(context, item.id.toInt()))
            .setAutoCancel(true)
            .build()
        notifyIfAllowed(context, item.id.toInt(), notification)
    }

    /** Notificación de prueba que lanza el botón de Ajustes. */
    fun showTestReminder(context: Context) {
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_test_title))
            .setContentText(context.getString(R.string.notification_test_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent(context, TEST_NOTIFICATION_ID))
            .setAutoCancel(true)
            .build()
        notifyIfAllowed(context, TEST_NOTIFICATION_ID, notification)
    }

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @SuppressLint("MissingPermission")
    private fun notifyIfAllowed(context: Context, notificationId: Int, notification: Notification) {
        // En Android 13+ sin permiso no se puede notificar: se omite sin fallar.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun reminderTextRes(duration: CoolingDuration): Int = when (duration) {
        CoolingDuration.COOLING_48H -> R.string.notification_paused_text_48h
        CoolingDuration.COOLING_7D -> R.string.notification_paused_text_7d
        CoolingDuration.COOLING_30D -> R.string.notification_paused_text_30d
    }

    private const val TEST_NOTIFICATION_ID = 1002
}
