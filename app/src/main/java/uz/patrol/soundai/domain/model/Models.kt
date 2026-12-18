package uz.patrol.soundai.domain.model

/** Jonli holat darajasi (dashboard ranglari va matni uchun). */
enum class NoiseStatus { NORMAL, WARNING, CRITICAL }

/** Saqlangan ogohlantirish jiddiyligi. */
enum class AlertSeverity { WARNING, CRITICAL }

enum class ThemeMode { NAVY, AMOLED }

enum class MonitorSource { MICROPHONE, DEMO }

enum class MonitorError { PERMISSION_DENIED, MIC_UNAVAILABLE, INIT_FAILED, SERVICE_START_FAILED }

/** Xonada saqlanadigan ogohlantirish hodisasi (faqat metama'lumot, audio emas). */
data class NoiseEvent(
    val id: Long,
    val timestamp: Long,
    val levelDb: Float,
    val thresholdDb: Float,
    val severity: AlertSeverity,
    val durationAboveMs: Long,
    val isDemo: Boolean,
)

/** Bir daqiqalik agregat: o'rtacha va maksimal taxminiy dB. */
data class LevelSample(
    val minuteStart: Long,
    val avgDb: Float,
    val maxDb: Float,
    val sampleCount: Int,
    val isDemo: Boolean,
)

data class AppSettings(
    val thresholdDb: Float = DEFAULT_THRESHOLD,
    val alertDurationSec: Int = 2,
    val cooldownSec: Int = 30,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val calibrationOffsetDb: Float = 0f,
    val themeMode: ThemeMode = ThemeMode.NAVY,
    val demoMode: Boolean = false,
) {
    companion object {
        const val DEFAULT_THRESHOLD = 70f
        const val MIN_THRESHOLD = 40f
        const val MAX_THRESHOLD = 100f
    }
}

data class ActiveAlert(
    val levelDb: Float,
    val thresholdDb: Float,
    val timestamp: Long,
    val severity: AlertSeverity,
)

/** Monitoring xizmatining real vaqtdagi holati. Xizmat yozadi, UI o'qiydi. */
data class LiveState(
    val isRunning: Boolean = false,
    val source: MonitorSource = MonitorSource.MICROPHONE,
    val currentDb: Float = 0f,
    val maxDb: Float = 0f,
    val avgDb: Float = 0f,
    val startedAt: Long = 0L,
    val status: NoiseStatus = NoiseStatus.NORMAL,
    val error: MonitorError? = null,
    val interrupted: Boolean = false,
    val recentLevels: List<Float> = emptyList(),
    val activeAlert: ActiveAlert? = null,
)

/** Joriy daraja va chegara asosida holatni aniqlash. */
fun statusFor(levelDb: Float, thresholdDb: Float): NoiseStatus = when {
    levelDb >= thresholdDb -> NoiseStatus.CRITICAL
    levelDb >= thresholdDb - 5f -> NoiseStatus.WARNING
    else -> NoiseStatus.NORMAL
}
