package uz.patrol.soundai.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import uz.patrol.soundai.MainActivity
import uz.patrol.soundai.R
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.service.SoundMonitorService
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

object NotificationHelper {
    const val CHANNEL_MONITORING = "patrol_monitoring"
    const val CHANNEL_ALERTS = "patrol_alerts"
    const val MONITORING_NOTIFICATION_ID = 1001
    private val alertIds = AtomicInteger(2000)

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val monitoring = NotificationChannel(
            CHANNEL_MONITORING, "Monitoring holati", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mikrofon monitoringi ishlayotganini ko'rsatadi"
            setShowBadge(false)
        }
        val alerts = NotificationChannel(
            CHANNEL_ALERTS, "Shovqin ogohlantirishlari", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Chegara oshganda yuqori ustuvorlikdagi ogohlantirishlar"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            enableLights(true)
            lightColor = Color.RED
        }
        nm.createNotificationChannel(monitoring)
        nm.createNotificationChannel(alerts)
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun buildMonitoringNotification(context: Context, levelDb: Float?, isDemo: Boolean): Notification {
        val stopIntent = PendingIntent.getService(
            context, 1,
            Intent(context, SoundMonitorService::class.java).setAction(SoundMonitorService.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val text = buildString {
            append(if (isDemo) "DEMO rejimi • " else "Telefon mikrofoni • ")
            append(levelDb?.let { String.format(Locale.US, "%.0f dB (taxm.)", it) } ?: "ishga tushmoqda…")
        }
        return NotificationCompat.Builder(context, CHANNEL_MONITORING)
            .setSmallIcon(R.drawable.ic_stat_patrol)
            .setContentTitle("PATROL SOUND AI — monitoring faol")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setColor(0xFF20D9F2.toInt())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent(context))
            .addAction(0, "TO'XTATISH", stopIntent)
            .build()
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** @return bildirishnoma yuborildimi (ruxsat bo'lmasa false). */
    @SuppressLint("MissingPermission")
    fun showAlert(context: Context, levelDb: Float, thresholdDb: Float, severity: AlertSeverity, isDemo: Boolean): Boolean {
        if (!canPostNotifications(context)) return false
        val title = (if (isDemo) "[DEMO] " else "") + "YUQORI SHOVQIN!"
        val body = String.format(
            Locale.US, "Taxminiy daraja: %.0f dB • Chegara: %.0f dB • %s",
            levelDb, thresholdDb, if (severity == AlertSeverity.CRITICAL) "KRITIK" else "OGOHLANTIRISH"
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_patrol)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFFFF5368.toInt())
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(alertIds.incrementAndGet(), n)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
