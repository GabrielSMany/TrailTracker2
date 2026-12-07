package pl.trailtracker.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import pl.trailtracker.data.db.AppDatabase
import pl.trailtracker.data.db.BadgeEntity
import pl.trailtracker.data.db.HikeEntity
import pl.trailtracker.data.db.MemoryEntity
import pl.trailtracker.data.db.MemoryType
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.db.SettingsEntity
import pl.trailtracker.data.db.TrailEntity
import pl.trailtracker.data.db.TrailWithCount
import java.io.File

class TrailRepository(private val db: AppDatabase) {
    private val trailDao = db.trailDao()
    private val milestoneDao = db.milestoneDao()

    fun trailsWithCount(): Flow<List<TrailWithCount>> = trailDao.observeTrailsWithCount()
    fun trail(id: Long): Flow<TrailEntity?> = trailDao.observeTrail(id)
    suspend fun getTrail(id: Long): TrailEntity? = trailDao.getTrail(id)

    fun milestones(trailId: Long): Flow<List<MilestoneEntity>> = milestoneDao.observeForTrail(trailId)
    suspend fun getMilestones(trailId: Long): List<MilestoneEntity> = milestoneDao.getForTrail(trailId)
    fun milestone(id: Long): Flow<MilestoneEntity?> = milestoneDao.observe(id)
    suspend fun getMilestone(id: Long): MilestoneEntity? = milestoneDao.get(id)
    fun allMilestones(): Flow<List<MilestoneEntity>> = milestoneDao.observeAll()

    suspend fun unlock(milestoneId: Long, time: Long = System.currentTimeMillis()) =
        milestoneDao.unlock(milestoneId, time)

    suspend fun resetTrail(trailId: Long) = milestoneDao.resetForTrail(trailId)
}

class HikeRepository(private val db: AppDatabase) {
    private val dao = db.hikeDao()
    fun activeHike(): Flow<HikeEntity?> = dao.observeActive()
    suspend fun getActive(): HikeEntity? = dao.getActive()
    fun allHikes(): Flow<List<HikeEntity>> = dao.observeAll()
    suspend fun insert(hike: HikeEntity): Long = dao.insert(hike)
    suspend fun update(hike: HikeEntity) = dao.update(hike)
}

class MemoryRepository(private val db: AppDatabase) {
    private val dao = db.memoryDao()
    fun all(): Flow<List<MemoryEntity>> = dao.observeAll()
    fun byType(type: MemoryType): Flow<List<MemoryEntity>> = dao.observeByType(type)
    fun forMilestone(milestoneId: Long): Flow<List<MemoryEntity>> = dao.observeForMilestone(milestoneId)
    fun memory(id: Long): Flow<MemoryEntity?> = dao.observe(id)
    fun latestVisual(): Flow<MemoryEntity?> = dao.observeLatestVisual()
    suspend fun add(memory: MemoryEntity): Long = dao.insert(memory)
    suspend fun update(memory: MemoryEntity) = dao.update(memory)

    /** Usuwa wpis z bazy oraz plik z pamięci telefonu (pliki wbudowane zostają). */
    suspend fun delete(memory: MemoryEntity) {
        dao.delete(memory)
        if (!memory.uri.startsWith("raw:") && !memory.uri.startsWith("drawable:")) {
            runCatching { File(memory.uri).delete() }
        }
    }
}

class SettingsRepository(private val db: AppDatabase) {
    private val dao = db.settingsDao()
    val settings: Flow<SettingsEntity> = dao.observe().filterNotNull()
    suspend fun get(): SettingsEntity = dao.get() ?: SettingsEntity()
    suspend fun update(transform: (SettingsEntity) -> SettingsEntity) = dao.upsert(transform(get()))
}

/** Przyznaje odznaki na podstawie tekstowej reguły (`MILESTONE:104|303`, `PHOTOS:5`, `KM:10` …). */
class BadgeRepository(private val db: AppDatabase) {
    private val dao = db.badgeDao()
    fun badges(): Flow<List<BadgeEntity>> = dao.observeAll()

    /** Zwraca odznaki zdobyte w tym wywołaniu. */
    suspend fun evaluate(now: Long = System.currentTimeMillis()): List<BadgeEntity> {
        val unlocked = db.milestoneDao().getUnlocked()
        val unlockedIds = unlocked.map { it.id }.toSet()
        val memories = db.memoryDao().getAll()
        val hikes = db.hikeDao().getAll()
        val totalKm = hikes.sumOf { it.distanceKm }
        val newlyEarned = mutableListOf<BadgeEntity>()
        for (badge in dao.getAll().filter { it.earnedAt == null }) {
            val (kind, arg) = badge.rule.split(":", limit = 2).let { it[0] to it.getOrElse(1) { "0" } }
            val n = arg.toDoubleOrNull() ?: 0.0
            val ok = when (kind) {
                "MILESTONE" -> arg.split("|").mapNotNull { it.toLongOrNull() }.any { it in unlockedIds }
                "MILESTONES" -> unlocked.size >= n
                "SUMMITS" -> unlocked.count { it.isSummit } >= n
                "PHOTOS" -> memories.count { it.type == MemoryType.PHOTO } >= n
                "VIDEOS" -> memories.count { it.type == MemoryType.VIDEO } >= n
                "AUDIOS" -> memories.count { it.type == MemoryType.AUDIO } >= n
                "KM" -> totalKm >= n
                "HIKES" -> hikes.count { it.endedAt != null } >= n
                else -> false
            }
            if (ok) {
                dao.earn(badge.id, now)
                newlyEarned += badge.copy(earnedAt = now)
            }
        }
        return newlyEarned
    }

    /** Reset postępów z ekranu Profil: kamienie, wędrówki i odznaki. */
    suspend fun resetProgress() {
        db.milestoneDao().resetAll()
        db.hikeDao().deleteAll()
        dao.resetAll()
    }
}

fun <T, R> Flow<List<T>>.mapList(transform: (T) -> R): Flow<List<R>> = map { list -> list.map(transform) }
