package pl.trailtracker.data.location

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pl.trailtracker.data.db.BadgeEntity
import pl.trailtracker.data.db.HikeEntity
import pl.trailtracker.data.db.MilestoneEntity
import pl.trailtracker.data.repository.BadgeRepository
import pl.trailtracker.data.repository.HikeRepository
import pl.trailtracker.data.repository.SettingsRepository
import pl.trailtracker.data.repository.TrailRepository
import pl.trailtracker.util.Geo
import pl.trailtracker.util.GeoPoint

/** Zdarzenia pokazywane użytkownikowi (np. zdobyty kamień, nowa odznaka). */
sealed interface HikeEvent {
    data class MilestoneUnlocked(val milestone: MilestoneEntity) : HikeEvent
    data class BadgeEarned(val badge: BadgeEntity) : HikeEvent
}

/**
 * Silnik aktywnej wędrówki – działa w zasięgu aplikacji, więc liczy postęp także
 * przy przechodzeniu między ekranami. Co 1 s aktualizuje wiersz `hikes`,
 * odblokowuje kamienie (≤ 50 m od punktu) i sprawdza reguły odznak.
 */
class HikeTracker(
    private val scope: CoroutineScope,
    private val trails: TrailRepository,
    private val hikes: HikeRepository,
    private val settings: SettingsRepository,
    private val badges: BadgeRepository,
    private val location: LocationRepository,
) {
    private val mutex = Mutex()
    private var job: Job? = null
    private var lastGps: GeoPoint? = null

    private val _events = MutableSharedFlow<HikeEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<HikeEvent> = _events.asSharedFlow()

    fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            restoreSimulatedPosition()
            while (isActive) {
                runCatching { tick() }
                delay(1_000)
            }
        }
    }

    /** Rozpoczyna nową wędrówkę: kończy poprzednią i zeruje kamienie szlaku. */
    suspend fun startHike(trailId: Long) = mutex.withLock {
        val now = System.currentTimeMillis()
        hikes.getActive()?.let { hikes.update(it.copy(endedAt = now)) }
        trails.resetTrail(trailId)
        settings.update { it.copy(selectedTrailId = trailId) }
        hikes.insert(HikeEntity(trailId = trailId, startedAt = now))
        lastGps = null
        val milestones = trails.getMilestones(trailId)
        val sim = settings.get().simulateGps
        if (sim) milestones.firstOrNull()?.let { location.setSimulated(GeoPoint(it.lat, it.lon, it.elevationM.toDouble())) }
        // kamień startowy (km 0) zdobywamy od razu, jeśli jesteśmy na miejscu
        milestones.firstOrNull { it.km == 0.0 }?.let { first ->
            val here = if (sim) GeoPoint(first.lat, first.lon) else location.gpsLocation.value
            if (here != null && Geo.distanceM(here, GeoPoint(first.lat, first.lon)) <= UNLOCK_RADIUS_M) {
                unlock(first, now)
            }
        }
    }

    suspend fun togglePause() = mutex.withLock {
        hikes.getActive()?.let { hikes.update(it.copy(isPaused = !it.isPaused)) }
    }

    suspend fun finishHike() = mutex.withLock {
        hikes.getActive()?.let { hikes.update(it.copy(endedAt = System.currentTimeMillis(), isPaused = false)) }
        location.setSimulated(null)
        emitBadges(badges.evaluate())
    }

    /** Ręczne odblokowanie z ekranu kamienia (gdy GPS pokazuje ≤ 50 m). */
    suspend fun unlockManually(milestone: MilestoneEntity) = mutex.withLock {
        unlock(milestone, System.currentTimeMillis())
    }

    private suspend fun tick() = mutex.withLock {
        val hike = hikes.getActive() ?: return@withLock
        if (hike.isPaused) return@withLock
        val cfg = settings.get()
        val trail = trails.getTrail(hike.trailId) ?: return@withLock
        val milestones = trails.getMilestones(hike.trailId)
        if (milestones.isEmpty()) return@withLock

        if (cfg.simulateGps) {
            if (hike.progressKm >= trail.lengthKm) return@withLock
            val speedKmh = SIM_WALK_SPEED_KMH
            val stepKm = speedKmh * cfg.simSpeed / 3600.0
            val newProgress = (hike.progressKm + stepKm).coerceAtMost(trail.lengthKm)
            val oldElev = elevationAt(milestones, hike.progressKm)
            val newElev = elevationAt(milestones, newProgress)
            val pos = positionAt(milestones, newProgress)
            location.setSimulated(GeoPoint(pos.lat, pos.lon, newElev))
            hikes.update(
                hike.copy(
                    progressKm = newProgress,
                    distanceKm = hike.distanceKm + (newProgress - hike.progressKm),
                    elevationGainM = hike.elevationGainM + (newElev - oldElev).coerceAtLeast(0.0),
                    movingTimeSec = hike.movingTimeSec + cfg.simSpeed,
                )
            )
            val now = System.currentTimeMillis()
            milestones.filter { it.unlockedAt == null && it.km <= newProgress + 1e-6 }.forEach { unlock(it, now) }
        } else {
            val here = location.gpsLocation.value
            var updated = hike.copy(movingTimeSec = hike.movingTimeSec + 1)
            if (here != null) {
                val prev = lastGps
                if (prev != null) {
                    val d = Geo.distanceM(prev, here)
                    if (d in 2.0..200.0) {
                        updated = updated.copy(distanceKm = updated.distanceKm + d / 1000.0)
                        val dAlt = (here.altitude ?: 0.0) - (prev.altitude ?: 0.0)
                        if (here.altitude != null && prev.altitude != null && dAlt > 0) {
                            updated = updated.copy(elevationGainM = updated.elevationGainM + dAlt)
                        }
                    }
                }
                lastGps = here
                updated = updated.copy(progressKm = maxOf(updated.progressKm, projectKm(milestones, here)))
                val now = System.currentTimeMillis()
                // kamienie odblokowują się po kolei
                milestones.firstOrNull { it.unlockedAt == null }?.let { next ->
                    if (Geo.distanceM(here, GeoPoint(next.lat, next.lon)) <= UNLOCK_RADIUS_M) unlock(next, now)
                }
            }
            hikes.update(updated)
        }
    }

    private suspend fun unlock(m: MilestoneEntity, now: Long) {
        if (m.unlockedAt != null) return
        trails.unlock(m.id, now)
        _events.tryEmit(HikeEvent.MilestoneUnlocked(m.copy(unlockedAt = now)))
        emitBadges(badges.evaluate(now))
    }

    private fun emitBadges(list: List<BadgeEntity>) = list.forEach { _events.tryEmit(HikeEvent.BadgeEarned(it)) }

    private suspend fun restoreSimulatedPosition() {
        val hike = hikes.getActive() ?: return
        if (!settings.get().simulateGps) return
        val ms = trails.getMilestones(hike.trailId)
        if (ms.isEmpty()) return
        val p = positionAt(ms, hike.progressKm)
        location.setSimulated(GeoPoint(p.lat, p.lon, elevationAt(ms, hike.progressKm)))
    }

    companion object {
        const val UNLOCK_RADIUS_M = 50.0
        const val SIM_WALK_SPEED_KMH = 3.6

        /** Pozycja na trasie (interpolacja liniowa między kamieniami) dla danego kilometra. */
        fun positionAt(ms: List<MilestoneEntity>, km: Double): GeoPoint {
            if (km <= ms.first().km) return GeoPoint(ms.first().lat, ms.first().lon)
            for (i in 0 until ms.size - 1) {
                val a = ms[i]
                val b = ms[i + 1]
                if (km <= b.km) {
                    val t = if (b.km == a.km) 1.0 else (km - a.km) / (b.km - a.km)
                    return GeoPoint(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
                }
            }
            return GeoPoint(ms.last().lat, ms.last().lon)
        }

        fun elevationAt(ms: List<MilestoneEntity>, km: Double): Double {
            if (km <= ms.first().km) return ms.first().elevationM.toDouble()
            for (i in 0 until ms.size - 1) {
                val a = ms[i]
                val b = ms[i + 1]
                if (km <= b.km) {
                    val t = if (b.km == a.km) 1.0 else (km - a.km) / (b.km - a.km)
                    return a.elevationM + (b.elevationM - a.elevationM) * t
                }
            }
            return ms.last().elevationM.toDouble()
        }

        /** Rzut pozycji GPS na trasę → przybliżony kilometr szlaku. */
        fun projectKm(ms: List<MilestoneEntity>, p: GeoPoint): Double {
            var bestKm = 0.0
            var bestD = Double.MAX_VALUE
            for (i in 0 until ms.size - 1) {
                val a = ms[i]
                val b = ms[i + 1]
                for (s in 0..20) {
                    val t = s / 20.0
                    val lat = a.lat + (b.lat - a.lat) * t
                    val lon = a.lon + (b.lon - a.lon) * t
                    val d = Geo.distanceM(p.lat, p.lon, lat, lon)
                    if (d < bestD) {
                        bestD = d
                        bestKm = a.km + (b.km - a.km) * t
                    }
                }
            }
            return if (bestD < 300) bestKm else 0.0
        }
    }
}
