package uz.patrol.soundai.domain.usecase

import uz.patrol.soundai.domain.model.AlertSeverity
import kotlin.math.max

/**
 * Chegara oshishini aniqlovchi sof mantiq (Android'ga bog'liq emas, unit-test qilinadi).
 *
 * Qoidalar:
 *  - Daraja chegaradan [minDurationMs] davomida uzluksiz yuqori bo'lsa — ogohlantirish.
 *  - Daraja chegaradan pastga tushsa — oshish taymeri nolga qaytadi.
 *  - Ketma-ket ogohlantirishlar orasida kamida [cooldownMs] o'tishi kerak.
 */
class AlertEngine(
    var thresholdDb: Float,
    var minDurationMs: Long,
    var cooldownMs: Long,
) {
    sealed interface Decision {
        data object None : Decision
        data class Trigger(
            val levelDb: Float,
            val thresholdDb: Float,
            val durationAboveMs: Long,
            val severity: AlertSeverity,
        ) : Decision
    }

    private var aboveSince: Long? = null
    private var lastAlertAt: Long? = null
    private var peakDb: Float = 0f

    /** Joriy oshish davomiyligi (UI uchun), chegaradan past bo'lsa 0. */
    fun currentAboveMs(nowMs: Long): Long = aboveSince?.let { nowMs - it } ?: 0L

    fun process(levelDb: Float, nowMs: Long): Decision {
        if (levelDb < thresholdDb) {
            aboveSince = null
            peakDb = 0f
            return Decision.None
        }
        val start = aboveSince ?: nowMs.also { aboveSince = it }
        peakDb = max(peakDb, levelDb)
        val duration = nowMs - start
        if (duration < minDurationMs) return Decision.None

        val last = lastAlertAt
        if (last != null && nowMs - last < cooldownMs) return Decision.None

        lastAlertAt = nowMs
        val severity = if (peakDb >= thresholdDb + 10f) AlertSeverity.CRITICAL else AlertSeverity.WARNING
        return Decision.Trigger(levelDb, thresholdDb, duration, severity)
    }

    fun reset() {
        aboveSince = null
        lastAlertAt = null
        peakDb = 0f
    }
}
