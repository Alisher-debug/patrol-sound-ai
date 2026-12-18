package uz.patrol.soundai

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import uz.patrol.soundai.audio.AudioMonitor
import uz.patrol.soundai.data.database.PatrolDatabase
import uz.patrol.soundai.data.preferences.SettingsRepository
import uz.patrol.soundai.data.repository.EventRepository
import uz.patrol.soundai.data.repository.MonitoringRepository

/** Oddiy qo'lda DI konteyneri. Ilova davomida bitta nusxa. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Xizmat to'xtatilganda ham tugashi kerak bo'lgan yozuvlar uchun (masalan, oxirgi daqiqa). */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database by lazy { PatrolDatabase.build(appContext) }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val eventRepository by lazy { EventRepository(database.noiseEventDao(), database.levelSampleDao()) }
    val monitoringRepository = MonitoringRepository()
    val audioMonitor by lazy { AudioMonitor(appContext) }
}
