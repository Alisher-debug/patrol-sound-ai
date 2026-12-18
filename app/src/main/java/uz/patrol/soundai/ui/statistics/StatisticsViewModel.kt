package uz.patrol.soundai.ui.statistics

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uz.patrol.soundai.AppContainer
import uz.patrol.soundai.domain.model.LevelSample
import uz.patrol.soundai.domain.model.NoiseEvent
import uz.patrol.soundai.ui.TimeUtils

data class DayStat(val dayStart: Long, val label: String, val avg: Float?, val max: Float?, val alerts: Int)

data class StatisticsUiState(
    val loading: Boolean = true,
    val todayMax: Float? = null,
    val todayAvg: Float? = null,
    val todayAlerts: Int = 0,
    val totalAlerts: Int = 0,
    val hourly: List<Float?> = List(24) { null },
    val weekly: List<DayStat> = emptyList(),
    val hasDemoData: Boolean = false,
    val hasAnyData: Boolean = false,
)

class StatisticsViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.eventRepository
    private val today = TimeUtils.startOfDay()
    private val weekStart = TimeUtils.addDays(today, -6)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<StatisticsUiState> = combine(
        repo.observeSamplesSince(weekStart),
        repo.observeEventsSince(weekStart),
        repo.observeTotalAlertCount(),
    ) { samples, events, total -> compute(samples, events, total) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    /** O'rtacha — o'lchovlar soni bo'yicha vaznli. */
    private fun weightedAvg(list: List<LevelSample>): Float? {
        val n = list.sumOf { it.sampleCount }
        if (n == 0) return null
        return (list.sumOf { it.avgDb.toDouble() * it.sampleCount } / n).toFloat()
    }

    private fun compute(samples: List<LevelSample>, events: List<NoiseEvent>, total: Int): StatisticsUiState {
        val todaySamples = samples.filter { it.minuteStart >= today }
        val hourly = List(24) { h -> weightedAvg(todaySamples.filter { TimeUtils.hourOf(it.minuteStart) == h }) }
        val weekly = (0..6).map { i ->
            val d = TimeUtils.addDays(weekStart, i)
            val next = TimeUtils.addDays(d, 1)
            val ds = samples.filter { it.minuteStart in d until next }
            DayStat(
                dayStart = d,
                label = TimeUtils.weekdayShort(d),
                avg = weightedAvg(ds),
                max = ds.maxOfOrNull { it.maxDb },
                alerts = events.count { it.timestamp in d until next },
            )
        }
        return StatisticsUiState(
            loading = false,
            todayMax = todaySamples.maxOfOrNull { it.maxDb },
            todayAvg = weightedAvg(todaySamples),
            todayAlerts = events.count { it.timestamp >= today },
            totalAlerts = total,
            hourly = hourly,
            weekly = weekly,
            hasDemoData = samples.any { it.isDemo } || events.any { it.isDemo },
            hasAnyData = samples.isNotEmpty() || events.isNotEmpty(),
        )
    }

    /** CSV hisobotni foydalanuvchi tanlagan faylga yozadi (Storage Access Framework). */
    fun exportCsv(uri: Uri, resolver: ContentResolver) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val csv = repo.buildCsvReport()
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) // Excel uchun UTF-8 BOM
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } != null
                } catch (e: Exception) {
                    false
                }
            }
            _message.value = if (ok) "CSV hisobot saqlandi" else "Hisobotni saqlab bo'lmadi"
        }
    }

    fun messageShown() { _message.value = null }
}
