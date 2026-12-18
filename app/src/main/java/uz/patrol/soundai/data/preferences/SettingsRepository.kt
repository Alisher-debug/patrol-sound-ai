package uz.patrol.soundai.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import uz.patrol.soundai.domain.model.AppSettings
import uz.patrol.soundai.domain.model.ThemeMode
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "patrol_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THRESHOLD = floatPreferencesKey("threshold_db")
        val ALERT_DURATION = intPreferencesKey("alert_duration_sec")
        val COOLDOWN = intPreferencesKey("cooldown_sec")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val CALIBRATION = floatPreferencesKey("calibration_offset_db")
        val THEME = stringPreferencesKey("theme_mode")
        val DEMO = booleanPreferencesKey("demo_mode")
    }

    val settings: Flow<AppSettings> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            val d = AppSettings()
            AppSettings(
                thresholdDb = p[Keys.THRESHOLD] ?: d.thresholdDb,
                alertDurationSec = p[Keys.ALERT_DURATION] ?: d.alertDurationSec,
                cooldownSec = p[Keys.COOLDOWN] ?: d.cooldownSec,
                vibrationEnabled = p[Keys.VIBRATION] ?: d.vibrationEnabled,
                notificationsEnabled = p[Keys.NOTIFICATIONS] ?: d.notificationsEnabled,
                calibrationOffsetDb = p[Keys.CALIBRATION] ?: d.calibrationOffsetDb,
                themeMode = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
                demoMode = p[Keys.DEMO] ?: d.demoMode,
            )
        }
        .distinctUntilChanged()

    suspend fun setThreshold(value: Float) = context.dataStore.edit {
        it[Keys.THRESHOLD] = value.coerceIn(AppSettings.MIN_THRESHOLD, AppSettings.MAX_THRESHOLD)
    }

    suspend fun setAlertDuration(seconds: Int) = context.dataStore.edit { it[Keys.ALERT_DURATION] = seconds.coerceIn(1, 10) }
    suspend fun setCooldown(seconds: Int) = context.dataStore.edit { it[Keys.COOLDOWN] = seconds.coerceIn(5, 300) }
    suspend fun setVibration(enabled: Boolean) = context.dataStore.edit { it[Keys.VIBRATION] = enabled }
    suspend fun setNotifications(enabled: Boolean) = context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    suspend fun setCalibration(offset: Float) = context.dataStore.edit { it[Keys.CALIBRATION] = offset.coerceIn(-30f, 30f) }
    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setDemoMode(enabled: Boolean) = context.dataStore.edit { it[Keys.DEMO] = enabled }
}
