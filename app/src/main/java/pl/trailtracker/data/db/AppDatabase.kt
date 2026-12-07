package pl.trailtracker.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TrailEntity::class,
        MilestoneEntity::class,
        HikeEntity::class,
        MemoryEntity::class,
        BadgeEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trailDao(): TrailDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun hikeDao(): HikeDao
    abstract fun memoryDao(): MemoryDao
    abstract fun badgeDao(): BadgeDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "trailtracker.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
