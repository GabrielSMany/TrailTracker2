package pl.trailtracker.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class TrailWithCount(
    val id: Long,
    val name: String,
    val region: String,
    val lengthKm: Double,
    val durationMin: Int,
    val difficulty: Difficulty,
    val routeType: String,
    val elevationGainM: Int,
    val hasViews: Boolean,
    val hasWaterfalls: Boolean,
    val imageName: String,
    val startLat: Double,
    val startLon: Double,
    val isFeatured: Boolean,
    val description: String,
    val milestoneCount: Int,
)

@Dao
interface TrailDao {
    @Query(
        """SELECT t.*, (SELECT COUNT(*) FROM milestones m WHERE m.trailId = t.id) AS milestoneCount
           FROM trails t ORDER BY t.isFeatured DESC, t.lengthKm ASC"""
    )
    fun observeTrailsWithCount(): Flow<List<TrailWithCount>>

    @Query("SELECT * FROM trails WHERE id = :id")
    fun observeTrail(id: Long): Flow<TrailEntity?>

    @Query("SELECT * FROM trails WHERE id = :id")
    suspend fun getTrail(id: Long): TrailEntity?

    @Query("SELECT COUNT(*) FROM trails")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(trails: List<TrailEntity>)
}

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM milestones WHERE trailId = :trailId ORDER BY orderIndex")
    fun observeForTrail(trailId: Long): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE trailId = :trailId ORDER BY orderIndex")
    suspend fun getForTrail(trailId: Long): List<MilestoneEntity>

    @Query("SELECT * FROM milestones WHERE id = :id")
    fun observe(id: Long): Flow<MilestoneEntity?>

    @Query("SELECT * FROM milestones WHERE id = :id")
    suspend fun get(id: Long): MilestoneEntity?

    @Query("SELECT * FROM milestones")
    fun observeAll(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE unlockedAt IS NOT NULL")
    suspend fun getUnlocked(): List<MilestoneEntity>

    @Query("UPDATE milestones SET unlockedAt = :time WHERE id = :id AND unlockedAt IS NULL")
    suspend fun unlock(id: Long, time: Long)

    @Query("UPDATE milestones SET unlockedAt = NULL WHERE trailId = :trailId")
    suspend fun resetForTrail(trailId: Long)

    @Query("UPDATE milestones SET unlockedAt = NULL")
    suspend fun resetAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(milestones: List<MilestoneEntity>)
}

@Dao
interface HikeDao {
    @Query("SELECT * FROM hikes WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<HikeEntity?>

    @Query("SELECT * FROM hikes WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActive(): HikeEntity?

    @Query("SELECT * FROM hikes ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<HikeEntity>>

    @Query("SELECT * FROM hikes")
    suspend fun getAll(): List<HikeEntity>

    @Insert
    suspend fun insert(hike: HikeEntity): Long

    @Insert
    suspend fun insertAll(hikes: List<HikeEntity>)

    @Update
    suspend fun update(hike: HikeEntity)

    @Query("DELETE FROM hikes")
    suspend fun deleteAll()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE type = :type ORDER BY createdAt DESC")
    fun observeByType(type: MemoryType): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE milestoneId = :milestoneId ORDER BY createdAt DESC")
    fun observeForMilestone(milestoneId: Long): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE id = :id")
    fun observe(id: Long): Flow<MemoryEntity?>

    @Query("SELECT * FROM memories WHERE type IN ('PHOTO','VIDEO') ORDER BY createdAt DESC LIMIT 1")
    fun observeLatestVisual(): Flow<MemoryEntity?>

    @Query("SELECT * FROM memories")
    suspend fun getAll(): List<MemoryEntity>

    @Insert
    suspend fun insert(memory: MemoryEntity): Long

    @Insert
    suspend fun insertAll(memories: List<MemoryEntity>)

    @Update
    suspend fun update(memory: MemoryEntity)

    @Delete
    suspend fun delete(memory: MemoryEntity)
}

@Dao
interface BadgeDao {
    @Query("SELECT * FROM badges ORDER BY earnedAt IS NULL, id")
    fun observeAll(): Flow<List<BadgeEntity>>

    @Query("SELECT * FROM badges")
    suspend fun getAll(): List<BadgeEntity>

    @Query("UPDATE badges SET earnedAt = :time WHERE id = :id AND earnedAt IS NULL")
    suspend fun earn(id: Long, time: Long)

    @Query("UPDATE badges SET earnedAt = NULL")
    suspend fun resetAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(badges: List<BadgeEntity>)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 0")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 0")
    suspend fun get(): SettingsEntity?

    @Upsert
    suspend fun upsert(settings: SettingsEntity)
}
