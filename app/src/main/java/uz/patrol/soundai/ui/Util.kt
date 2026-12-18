package uz.patrol.soundai.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import uz.patrol.soundai.AppContainer
import uz.patrol.soundai.PatrolApp
import java.util.Calendar
import java.util.Locale

/** Konteynerdan ViewModel yaratish uchun qulay yordamchi. */
@Composable
inline fun <reified VM : ViewModel> patrolViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as PatrolApp).container
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}

fun Context.findActivity(): ComponentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    return null
}

fun Context.openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

fun Context.openNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { startActivity(intent) } catch (_: Exception) { openAppSettings() }
}

object TimeUtils {
    const val DAY_MS = 24L * 60 * 60 * 1000

    fun startOfDay(timeMs: Long = System.currentTimeMillis()): Long = Calendar.getInstance().run {
        timeInMillis = timeMs
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    /** Kalendar kunlarini qo'shish (yozgi vaqtga chidamli). */
    fun addDays(dayStart: Long, days: Int): Long = Calendar.getInstance().run {
        timeInMillis = dayStart
        add(Calendar.DAY_OF_YEAR, days)
        timeInMillis
    }

    fun formatDuration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private val UZ_WEEKDAYS = arrayOf("Ya", "Du", "Se", "Ch", "Pa", "Ju", "Sh") // Calendar.SUNDAY=1

    fun weekdayShort(dayStart: Long): String = Calendar.getInstance().run {
        timeInMillis = dayStart
        UZ_WEEKDAYS[get(Calendar.DAY_OF_WEEK) - 1]
    }

    fun hourOf(timeMs: Long): Int = Calendar.getInstance().run { timeInMillis = timeMs; get(Calendar.HOUR_OF_DAY) }
}
