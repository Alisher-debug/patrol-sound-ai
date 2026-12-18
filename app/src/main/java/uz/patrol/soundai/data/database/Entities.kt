package uz.patrol.soundai.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.domain.model.LevelSample
import uz.patrol.soundai.domain.model.NoiseEvent

@Entity(tableName = "noise_events", indices = [Index("timestamp")])
data class NoiseEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val levelDb: Float,
    val thresholdDb: Float,
    val severity: String,
    val durationAboveMs: Long,
    val isDemo: Boolean,
) {
    fun toDomain() = NoiseEvent(
        id = id,
        timestamp = timestamp,
        levelDb = levelDb,
        thresholdDb = thresholdDb,
        severity = runCatching { AlertSeverity.valueOf(severity) }.getOrDefault(AlertSeverity.WARNING),
        durationAboveMs = durationAboveMs,
        isDemo = isDemo,
    )
}

/** Daqiqalik ovoz darajasi agregati (statistika uchun). Audio emas — faqat raqamlar. */
@Entity(tableName = "level_samples")
data class LevelSampleEntity(
    @PrimaryKey val minuteStart: Long,
    val avgDb: Float,
    val maxDb: Float,
    val sampleCount: Int,
    val isDemo: Boolean,
) {
    fun toDomain() = LevelSample(minuteStart, avgDb, maxDb, sampleCount, isDemo)
}
