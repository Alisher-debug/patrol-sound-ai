package uz.patrol.soundai.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import uz.patrol.soundai.domain.model.ActiveAlert
import uz.patrol.soundai.domain.model.LiveState
import uz.patrol.soundai.domain.model.MonitorError
import uz.patrol.soundai.domain.model.MonitorSource
import uz.patrol.soundai.domain.model.statusFor

/**
 * Jonli monitoring holatining yagona manbasi (single source of truth).
 * Xizmat yozadi, ViewModel'lar StateFlow orqali kuzatadi.
 */
class MonitoringRepository {

    companion object { const val GRAPH_POINTS = 240 } // ~24 soniya, 10 Hz

    private val _state = MutableStateFlow(LiveState())
    val state: StateFlow<LiveState> = _state.asStateFlow()

    private var sum = 0.0
    private var count = 0L

    fun onStarted(source: MonitorSource, now: Long) {
        sum = 0.0
        count = 0
        _state.value = LiveState(isRunning = true, source = source, startedAt = now)
    }

    fun onLevel(levelDb: Float, thresholdDb: Float) {
        sum += levelDb
        count++
        _state.update { s ->
            val recent = (s.recentLevels + levelDb).takeLast(GRAPH_POINTS)
            s.copy(
                currentDb = levelDb,
                maxDb = if (count == 1L) levelDb else maxOf(s.maxDb, levelDb),
                avgDb = (sum / count).toFloat(),
                status = statusFor(levelDb, thresholdDb),
                recentLevels = recent,
                interrupted = false,
                error = null,
            )
        }
    }

    fun onInterrupted(interrupted: Boolean) = _state.update { it.copy(interrupted = interrupted) }

    fun onAlert(alert: ActiveAlert) = _state.update { it.copy(activeAlert = alert) }

    fun dismissAlert() = _state.update { it.copy(activeAlert = null) }

    fun onError(error: MonitorError) = _state.update { it.copy(isRunning = false, error = error, interrupted = false) }

    fun clearError() = _state.update { it.copy(error = null) }

    fun onStopped() = _state.update { it.copy(isRunning = false, interrupted = false, activeAlert = null) }
}
