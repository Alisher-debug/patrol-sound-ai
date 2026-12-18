package uz.patrol.soundai.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.patrol.soundai.PatrolApp
import uz.patrol.soundai.audio.DemoSoundSource
import uz.patrol.soundai.audio.MicrophoneException
import uz.patrol.soundai.domain.model.ActiveAlert
import uz.patrol.soundai.domain.model.AppSettings
import uz.patrol.soundai.domain.model.LevelSample
import uz.patrol.soundai.domain.model.MonitorError
import uz.patrol.soundai.domain.model.MonitorSource
import uz.patrol.soundai.domain.usecase.AlertEngine
import uz.patrol.soundai.notifications.AlertVibrator
import uz.patrol.soundai.notifications.NotificationHelper

/**
 * Foydalanuvchi tomonidan ishga tushiriladigan mikrofon monitoringi xizmati.
 *
 *  - Mikrofon rejimida: foreground service (type=microphone) + doimiy bildirishnoma.
 *  - DEMO rejimida: mikrofon ishlatilmaydi, oddiy xizmat sifatida ishlaydi.
 *  - Audio saqlanmaydi: faqat dB qiymatlari va ogohlantirish metama'lumotlari.
 */
class SoundMonitorService : Service() {

    companion object {
        private const val TAG = "SoundMonitorService"
        const val ACTION_START = "uz.patrol.soundai.action.START"
        const val ACTION_STOP = "uz.patrol.soundai.action.STOP"
        const val EXTRA_DEMO = "demo"
        private const val NOTIFICATION_UPDATE_MS = 3_000L
        private const val MAX_MIC_RETRIES = 15L

        /** Faqat ilova oldingi planda bo'lganda (foydalanuvchi START bosganda) chaqiriladi. */
        fun start(context: Context, demo: Boolean) {
            val intent = Intent(context, SoundMonitorService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_DEMO, demo)
            if (demo) context.startService(intent) else ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            try {
                context.startService(Intent(context, SoundMonitorService::class.java).setAction(ACTION_STOP))
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Stop request failed", e)
            }
        }
    }

    private val container by lazy { (application as PatrolApp).container }
    // Main: xizmat holati bitta oqimda o'zgaradi; og'ir audio o'qish AudioMonitor ichida IO da.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isDemo = false
    private var isForeground = false
    private var lastNotificationUpdate = 0L
    private var recordingCallback: AudioManager.AudioRecordingCallback? = null
    @Volatile private var silencedBySystem = false

    // Daqiqalik agregat
    private var minuteStart = 0L
    private var minuteSum = 0.0
    private var minuteCount = 0
    private var minuteMax = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val demo = intent.getBooleanExtra(EXTRA_DEMO, false)
                if (!demo && !enterForeground()) return START_NOT_STICKY
                startMonitoring(demo)
            }
            else -> {
                // Tizim xizmatni qayta yaratgan bo'lsa (intent=null) — o'z-o'zidan mikrofonni ochmaymiz.
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    /** Foreground holatiga o'tadi. Muvaffaqiyatsiz bo'lsa xatoni UI ga yetkazadi. */
    private fun enterForeground(): Boolean {
        val notification = NotificationHelper.buildMonitoringNotification(this, null, false)
        return try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else 0
            ServiceCompat.startForeground(this, NotificationHelper.MONITORING_NOTIFICATION_ID, notification, type)
            isForeground = true
            true
        } catch (e: Exception) {
            // SecurityException (ruxsat yo'q) yoki ForegroundServiceStartNotAllowedException.
            Log.e(TAG, "startForeground failed", e)
            val err = if (e is SecurityException) MonitorError.PERMISSION_DENIED else MonitorError.SERVICE_START_FAILED
            container.monitoringRepository.onError(err)
            stopSelf()
            false
        }
    }

    private fun startMonitoring(demo: Boolean) {
        if (monitorJob?.isActive == true) return
        isDemo = demo
        val monitoring = container.monitoringRepository
        monitoring.onStarted(if (demo) MonitorSource.DEMO else MonitorSource.MICROPHONE, System.currentTimeMillis())
        if (!demo) {
            acquireWakeLock()
            registerInterruptionCallback()
        }
        resetMinute(System.currentTimeMillis())

        monitorJob = scope.launch {
            val settings = container.settingsRepository.settings
                .stateIn(this, SharingStarted.Eagerly, AppSettings())
            val engine = AlertEngine(
                thresholdDb = settings.value.thresholdDb,
                minDurationMs = settings.value.alertDurationSec * 1000L,
                cooldownMs = settings.value.cooldownSec * 1000L,
            )
            val offset = { settings.value.calibrationOffsetDb }

            val source: Flow<Float> = if (demo) {
                DemoSoundSource.levels(offset)
            } else {
                container.audioMonitor.levels(offset)
                    // Qo'ng'iroq yoki boshqa ilova mikrofonni egallaganda — kutib, qayta urinamiz.
                    .retryWhen { cause, attempt ->
                        val retry = cause is MicrophoneException &&
                            cause.error == MonitorError.MIC_UNAVAILABLE && attempt < MAX_MIC_RETRIES
                        if (retry) {
                            monitoring.onInterrupted(true)
                            delay(2_000)
                        }
                        retry
                    }
            }

            source
                .catch { e ->
                    Log.e(TAG, "Monitoring failed", e)
                    val err = (e as? MicrophoneException)?.error ?: MonitorError.MIC_UNAVAILABLE
                    monitoring.onError(err)
                    stopMonitoring(keepError = true)
                }
                .collect { level ->
                    val s = settings.value
                    engine.thresholdDb = s.thresholdDb
                    engine.minDurationMs = s.alertDurationSec * 1000L
                    engine.cooldownMs = s.cooldownSec * 1000L
                    handleLevel(level, s, engine)
                }
        }
    }

    private fun handleLevel(level: Float, settings: AppSettings, engine: AlertEngine) {
        val now = System.currentTimeMillis()
        val monitoring = container.monitoringRepository

        if (silencedBySystem) {
            // Tizim mikrofonni o'chirib qo'ygan (masalan, qo'ng'iroq) — soxta "jimlik"ni hisobga olmaymiz.
            monitoring.onInterrupted(true)
            engine.process(0f, now) // oshish taymerini tiklash
            return
        }

        monitoring.onLevel(level, settings.thresholdDb)
        accumulateMinute(level, now)

        when (val decision = engine.process(level, now)) {
            is AlertEngine.Decision.Trigger -> fireAlert(decision, settings, now)
            AlertEngine.Decision.None -> Unit
        }

        if (isForeground && now - lastNotificationUpdate > NOTIFICATION_UPDATE_MS) {
            lastNotificationUpdate = now
            updateForegroundNotification(level)
        }
    }

    private fun fireAlert(t: AlertEngine.Decision.Trigger, settings: AppSettings, now: Long) {
        val demo = isDemo
        // 1) UI banner + hisoblagich
        container.monitoringRepository.onAlert(ActiveAlert(t.levelDb, t.thresholdDb, now, t.severity))
        // 2) Ma'lumotlar bazasiga yozish (ilova darajasidagi scope — xizmat to'xtasa ham yoziladi)
        container.applicationScope.launch(Dispatchers.IO) {
            try {
                container.eventRepository.saveAlert(now, t.levelDb, t.thresholdDb, t.severity, t.durationAboveMs, demo)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save alert", e)
            }
        }
        // 3) Tebranish va bildirishnoma
        if (settings.vibrationEnabled) AlertVibrator.vibrateAlert(this)
        if (settings.notificationsEnabled) {
            val posted = NotificationHelper.showAlert(this, t.levelDb, t.thresholdDb, t.severity, demo)
            if (!posted) Log.w(TAG, "Alert notification not posted (permission disabled)")
        }
    }

    private fun updateForegroundNotification(level: Float) {
        try {
            NotificationManagerCompat.from(this).notify(
                NotificationHelper.MONITORING_NOTIFICATION_ID,
                NotificationHelper.buildMonitoringNotification(this, level, isDemo)
            )
        } catch (_: SecurityException) {
            // Bildirishnoma ruxsati yo'q — foreground bildirishnoma baribir tizim tomonidan ko'rsatiladi.
        }
    }

    // ---- Daqiqalik statistika ----

    private fun resetMinute(now: Long) {
        minuteStart = now - now % 60_000L
        minuteSum = 0.0
        minuteCount = 0
        minuteMax = 0f
    }

    private fun accumulateMinute(level: Float, now: Long) {
        if (now - minuteStart >= 60_000L) {
            flushMinute()
            resetMinute(now)
        }
        minuteSum += level
        minuteCount++
        if (level > minuteMax) minuteMax = level
    }

    private fun flushMinute() {
        if (minuteCount == 0) return
        val sample = LevelSample(minuteStart, (minuteSum / minuteCount).toFloat(), minuteMax, minuteCount, isDemo)
        container.applicationScope.launch(Dispatchers.IO) {
            try { container.eventRepository.saveSample(sample) } catch (e: Exception) { Log.e(TAG, "sample", e) }
        }
        minuteCount = 0
    }

    // ---- Uzilishlar (qo'ng'iroq va h.k.) ----

    private fun registerInterruptionCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val am = getSystemService(AudioManager::class.java) ?: return
        val cb = object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
                val session = container.audioMonitor.audioSessionId
                val ours = configs.firstOrNull { it.clientAudioSessionId == session }
                silencedBySystem = ours?.isClientSilenced == true
                container.monitoringRepository.onInterrupted(silencedBySystem)
            }
        }
        am.registerAudioRecordingCallback(cb, Handler(Looper.getMainLooper()))
        recordingCallback = cb
    }

    private fun unregisterInterruptionCallback() {
        val cb = recordingCallback ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(AudioManager::class.java)?.unregisterAudioRecordingCallback(cb)
        }
        recordingCallback = null
        silencedBySystem = false
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PatrolSound:monitor").apply {
            setReferenceCounted(false)
            acquire(12 * 60 * 60 * 1000L) // xavfsizlik uchun maksimal 12 soat
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun stopMonitoring(keepError: Boolean = false) {
        flushMinute()
        monitorJob?.cancel() // AudioMonitor finally blokida AudioRecord bo'shatiladi
        monitorJob = null
        unregisterInterruptionCallback()
        releaseWakeLock()
        if (!keepError) container.monitoringRepository.onStopped()
        if (isForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isForeground = false
        }
        stopSelf()
    }

    override fun onDestroy() {
        if (monitorJob != null) {
            flushMinute()
            monitorJob?.cancel()
            container.monitoringRepository.onStopped()
        }
        unregisterInterruptionCallback()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }
}
