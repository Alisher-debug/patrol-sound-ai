package uz.patrol.soundai.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoiseEventEntity::class, LevelSampleEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PatrolDatabase : RoomDatabase() {
    abstract fun noiseEventDao(): NoiseEventDao
    abstract fun levelSampleDao(): LevelSampleDao

    companion object {
        fun build(context: Context): PatrolDatabase =
            Room.databaseBuilder(context.applicationContext, PatrolDatabase::class.java, "patrol_sound.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
