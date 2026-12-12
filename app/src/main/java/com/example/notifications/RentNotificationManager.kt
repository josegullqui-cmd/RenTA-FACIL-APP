package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object RentNotificationManager {
    const val CHANNEL_DUE_SOON = "rentafacil_due_soon"
    const val CHANNEL_OVERDUE = "rentafacil_overdue"
    private const val REMINDER_REQUEST_CODE = 4091
    private const val NOTIF_ID_SUMMARY = 7001
    private const val NOTIF_ID_TEST = 7002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val dueSoonChannel = NotificationChannel(
                CHANNEL_DUE_SOON,
                context.getString(R.string.notification_channel_due_soon_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_due_soon_desc)
            }
            val overdueChannel = NotificationChannel(
                CHANNEL_OVERDUE,
                context.getString(R.string.notification_channel_overdue_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_overdue_desc)
            }
            manager.createNotificationChannel(dueSoonChannel)
            manager.createNotificationChannel(overdueChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDailyReminderCheck(context: Context, prefs: AppPreferences) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RentReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!prefs.notificationsEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, prefs.reminderHour.coerceIn(6, 21))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Play-compliant inexact repeating alarm (no SCHEDULE_EXACT_ALARM needed)
        val intervalMillis = AlarmManager.INTERVAL_DAY * prefs.overdueIntervalDays.coerceIn(1, 3)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerCal.timeInMillis,
            intervalMillis,
            pendingIntent
        )
    }

    fun showReminderNotification(
        context: Context,
        isOverdue: Boolean,
        title: String,
        body: String,
        notificationId: Int = NOTIF_ID_SUMMARY
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (isOverdue) CHANNEL_OVERDUE else CHANNEL_DUE_SOON
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isOverdue) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun sendTestNotification(context: Context, overdueCount: Int, dueSoonCount: Int): Boolean {
        val title = if (overdueCount > 0) {
            "RentaFácil • $overdueCount cobro(s) vencido(s)"
        } else if (dueSoonCount > 0) {
            "RentaFácil • $dueSoonCount cobro(s) por vencer"
        } else {
            "RentaFácil • Recordatorios activos"
        }
        val body = if (overdueCount > 0 || dueSoonCount > 0) {
            "Tienes $overdueCount atrasado(s) y $dueSoonCount próximo(s) a vencer. Toca para cobrar o enviar recordatorio por WhatsApp."
        } else {
            "Tus alertas de cobros vencidos y por vencer están configuradas correctamente."
        }
        return showReminderNotification(
            context = context,
            isOverdue = overdueCount > 0,
            title = title,
            body = body,
            notificationId = NOTIF_ID_TEST
        )
    }
}

class RentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(context.applicationContext).getSnapshot()
                if (!prefs.notificationsEnabled) return@launch
                if (prefs.cachedOverdueCount > 0 || prefs.cachedDueSoonCount > 0) {
                    val headline = prefs.cachedAlertHeadline.ifBlank {
                        "RentaFácil • Tienes cobros pendientes"
                    }
                    val body = prefs.cachedAlertBody.ifBlank {
                        "${prefs.cachedOverdueCount} vencido(s) y ${prefs.cachedDueSoonCount} por vencer este mes."
                    }
                    RentNotificationManager.showReminderNotification(
                        context = context.applicationContext,
                        isOverdue = prefs.cachedOverdueCount > 0,
                        title = headline,
                        body = body
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
