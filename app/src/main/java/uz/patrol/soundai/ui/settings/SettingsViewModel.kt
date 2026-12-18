package uz.patrol.soundai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.patrol.soundai.AppContainer
import uz.patrol.soundai.domain.model.AppSettings
import uz.patrol.soundai.domain.model.ThemeMode

class SettingsViewModel(container: AppContainer) : ViewModel() {
    private val repo = container.settingsRepository
    val liveState = container.monitoringRepository.state

    val settings: StateFlow<AppSettings?> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setThreshold(v: Float) { viewModelScope.launch { repo.setThreshold(v) } }
    fun setAlertDuration(v: Int) { viewModelScope.launch { repo.setAlertDuration(v) } }
    fun setCooldown(v: Int) { viewModelScope.launch { repo.setCooldown(v) } }
    fun setVibration(v: Boolean) { viewModelScope.launch { repo.setVibration(v) } }
    fun setNotifications(v: Boolean) { viewModelScope.launch { repo.setNotifications(v) } }
    fun setCalibration(v: Float) { viewModelScope.launch { repo.setCalibration(v) } }
    fun setTheme(v: ThemeMode) { viewModelScope.launch { repo.setTheme(v) } }
    fun setDemoMode(v: Boolean) { viewModelScope.launch { repo.setDemoMode(v) } }

    fun resetDefaults() {
        val d = AppSettings()
        viewModelScope.launch {
            repo.setThreshold(d.thresholdDb)
            repo.setAlertDuration(d.alertDurationSec)
            repo.setCooldown(d.cooldownSec)
            repo.setVibration(d.vibrationEnabled)
            repo.setNotifications(d.notificationsEnabled)
            repo.setCalibration(d.calibrationOffsetDb)
            repo.setTheme(d.themeMode)
        }
    }
}
