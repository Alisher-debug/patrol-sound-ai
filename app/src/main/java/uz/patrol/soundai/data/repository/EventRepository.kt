package uz.patrol.soundai.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uz.patrol.soundai.data.database.LevelSampleDao
import uz.patrol.soundai.data.database.LevelSampleEntity
import uz.patrol.soundai.data.database.NoiseEventDao
import uz.patrol.soundai.data.database.NoiseEventEntity
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.domain.model.LevelSample
import uz.patrol.soundai.domain.model.NoiseEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventRepository(
    private val eventDao: NoiseEventDao,
    private val sampleDao: LevelSampleDao,
) {
    fun observeEvents(): Flow<List<NoiseEvent>> =
        eventDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeEventsSince(from: Long): Flow<List<NoiseEvent>> =
        eventDao.observeSince(from).map { list -> list.map { it.toDomain() } }

    fun observeAlertCountSince(from: Long): Flow<Int> = eventDao.observeCountSince(from)
    fun observeTotalAlertCount(): Flow<Int> = eventDao.observeTotalCount()

    fun observeSamplesSince(from: Long): Flow<List<LevelSample>> =
        sampleDao.observeSince(from).map { list -> list.map { it.toDomain() } }

    suspend fun saveAlert(
        timestamp: Long,
        levelDb: Float,
        thresholdDb: Float,
        severity: AlertSeverity,
        durationAboveMs: Long,
        isDemo: Boolean,
    ): Long = eventDao.insert(
        NoiseEventEntity(
            timestamp = timestamp,
            levelDb = levelDb,
            thresholdDb = thresholdDb,
            severity = severity.name,
            durationAboveMs = durationAboveMs,
            isDemo = isDemo,
        )
    )

    suspend fun saveSample(sample: LevelSample) = sampleDao.upsert(
        LevelSampleEntity(sample.minuteStart, sample.avgDb, sample.maxDb, sample.sampleCount, sample.isDemo)
    )

    suspend fun clearEvents() = eventDao.clear()

    /** CSV hisobot: barcha ogohlantirishlar + daqiqalik darajalar. */
    suspend fun buildCsvReport(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("PATROL SOUND AI - hisobot (taxminiy dB, kalibrlanmagan)")
        sb.appendLine("Yaratilgan,${fmt.format(Date())}")
        sb.appendLine()
        sb.appendLine("OGOHLANTIRISHLAR")
        sb.appendLine("id,vaqt,daraja_db,chegara_db,jiddiylik,davomiylik_s,demo")
        eventDao.getAll().forEach { e ->
            sb.appendLine(
                listOf(
                    e.id, fmt.format(Date(e.timestamp)), "%.1f".format(Locale.US, e.levelDb),
                    "%.0f".format(Locale.US, e.thresholdDb), e.severity,
                    "%.1f".format(Locale.US, e.durationAboveMs / 1000f), if (e.isDemo) "DEMO" else ""
                ).joinToString(",")
            )
        }
        sb.appendLine()
        sb.appendLine("DAQIQALIK DARAJALAR")
        sb.appendLine("daqiqa,ortacha_db,maks_db,olchovlar,demo")
        sampleDao.getAll().forEach { s ->
            sb.appendLine(
                listOf(
                    fmt.format(Date(s.minuteStart)), "%.1f".format(Locale.US, s.avgDb),
                    "%.1f".format(Locale.US, s.maxDb), s.sampleCount, if (s.isDemo) "DEMO" else ""
                ).joinToString(",")
            )
        }
        return sb.toString()
    }
}
