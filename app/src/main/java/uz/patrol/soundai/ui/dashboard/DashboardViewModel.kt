package uz.patrol.soundai.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.patrol.soundai.AppContainer
import uz.patrol.soundai.domain.model.AppSettings
import uz.patrol.soundai.domain.model.LiveState
import uz.patrol.soundai.domain.model.MonitorError
import uz.patrol.soundai.ui.TimeUtils

data class DashboardUiState(
    val live: LiveState = LiveState(),
    val settings: AppSettings = AppSettings(),
    val alertsToday: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(container: AppContainer) : ViewModel() {
    private val monitoring = container.monitoringRepository
    private val settingsRepo = container.settingsRepository
    private val events = container.eventRepository

    /** Yarim tunda "bugun" hisoblagichi avtomatik yangilanadi. */
    private val dayStart = flow {
        while (true) {
            emit(TimeUtils.startOfDay())
            delay(60_000)
        }
    }.distinctUntilChanged()

    val uiState: StateFlow<DashboardUiState> = combine(
        monitoring.state,
        settingsRepo.settings,
        dayStart.flatMapLatest { events.observeAlertCountSince(it) },
    ) { live, settings, alerts -> DashboardUiState(live, settings, alerts) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState(live = monitoring.state.value))

    fun dismissAlert() = monitoring.dismissAlert()
    fun clearError() = monitoring.clearError()
    fun reportPermissionDenied() = monitoring.onError(MonitorError.PERMISSION_DENIED)
    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDemoMode(enabled) }
    }
}
