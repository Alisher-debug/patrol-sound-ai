package uz.patrol.soundai.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoiseEventDao {
    @Insert
    suspend fun insert(event: NoiseEventEntity): Long

    @Query("SELECT * FROM noise_events ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<NoiseEventEntity>>

    @Query("SELECT * FROM noise_events WHERE timestamp >= :from ORDER BY timestamp DESC")
    fun observeSince(from: Long): Flow<List<NoiseEventEntity>>

    @Query("SELECT COUNT(*) FROM noise_events WHERE timestamp >= :from")
    fun observeCountSince(from: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM noise_events")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM noise_events ORDER BY timestamp ASC")
    suspend fun getAll(): List<NoiseEventEntity>

    @Query("DELETE FROM noise_events")
    suspend fun clear()
}

@Dao
interface LevelSampleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sample: LevelSampleEntity)

    @Query("SELECT * FROM level_samples WHERE minuteStart >= :from ORDER BY minuteStart ASC")
    fun observeSince(from: Long): Flow<List<LevelSampleEntity>>

    @Query("SELECT * FROM level_samples ORDER BY minuteStart ASC")
    suspend fun getAll(): List<LevelSampleEntity>

    @Query("DELETE FROM level_samples")
    suspend fun clear()
}
