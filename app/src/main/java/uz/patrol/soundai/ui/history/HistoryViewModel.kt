package uz.patrol.soundai.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.patrol.soundai.AppContainer
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.domain.model.NoiseEvent
import uz.patrol.soundai.ui.TimeUtils

enum class DateFilter { ALL, TODAY, LAST_7_DAYS, SPECIFIC_DAY }

data class HistoryFilter(
    val date: DateFilter = DateFilter.ALL,
    val specificDayStart: Long? = null,
    val severity: AlertSeverity? = null,
)

data class HistoryUiState(
    val filter: HistoryFilter = HistoryFilter(),
    val events: List<NoiseEvent> = emptyList(),
    val totalCount: Int = 0,
    val loading: Boolean = true,
)

class HistoryViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.eventRepository
    private val filter = MutableStateFlow(HistoryFilter())

    val uiState: StateFlow<HistoryUiState> = combine(repo.observeEvents(), filter) { all, f ->
        val today = TimeUtils.startOfDay()
        val filtered = all.filter { e ->
            val dateOk = when (f.date) {
                DateFilter.ALL -> true
                DateFilter.TODAY -> e.timestamp >= today
                DateFilter.LAST_7_DAYS -> e.timestamp >= TimeUtils.addDays(today, -6)
                DateFilter.SPECIFIC_DAY -> f.specificDayStart?.let { d ->
                    e.timestamp >= d && e.timestamp < TimeUtils.addDays(d, 1)
                } ?: true
            }
            dateOk && (f.severity == null || e.severity == f.severity)
        }
        HistoryUiState(f, filtered, all.size, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun setDateFilter(date: DateFilter) = filter.update { it.copy(date = date) }
    fun setSpecificDay(dayStart: Long) = filter.update { it.copy(date = DateFilter.SPECIFIC_DAY, specificDayStart = dayStart) }
    fun setSeverity(severity: AlertSeverity?) = filter.update { it.copy(severity = severity) }

    fun clearHistory() {
        viewModelScope.launch { repo.clearEvents() }
    }
}
