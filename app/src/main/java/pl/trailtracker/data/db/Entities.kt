package pl.trailtracker.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Difficulty { EASY, MEDIUM, HARD }

enum class MemoryType { PHOTO, VIDEO, AUDIO }

/** Szlak – centrum modelu danych. */
@Entity(tableName = "trails")
data class TrailEntity(
    @PrimaryKey val id: Long,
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
)

/** Kamień milowy – punkt na szlaku; jedyny twardy klucz obcy w bazie (CASCADE). */
@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = TrailEntity::class,
            parentColumns = ["id"],
            childColumns = ["trailId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("trailId")],
)
data class MilestoneEntity(
    @PrimaryKey val id: Long,
    val trailId: Long,
    val orderIndex: Int,
    val name: String,
    val km: Double,
    val elevationM: Int,
    val lat: Double,
    val lon: Double,
    val imageName: String,
    val description: String,
    @ColumnInfo(defaultValue = "0") val isSummit: Boolean = false,
    val guideAudio: String? = null,
    val unlockedAt: Long? = null,
)

/** Wędrówka – aktywna, gdy endedAt == null (najwyżej jedna naraz). */
@Entity(tableName = "hikes", indices = [Index("trailId")])
data class HikeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trailId: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val distanceKm: Double = 0.0,
    val progressKm: Double = 0.0,
    val elevationGainM: Double = 0.0,
    val movingTimeSec: Long = 0,
    val isPaused: Boolean = false,
)

/** Wspomnienie – zdjęcie, film lub nagranie. W bazie trzymamy tylko ścieżkę pliku. */
@Entity(tableName = "memories", indices = [Index("milestoneId"), Index("trailId")])
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: MemoryType,
    /** Ścieżka pliku w telefonie albo `raw:nazwa` / `drawable:nazwa` dla plików wbudowanych. */
    val uri: String,
    val title: String,
    val createdAt: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val altitude: Double? = null,
    val km: Double? = null,
    val milestoneId: Long? = null,
    val trailId: Long? = null,
    val placeName: String? = null,
    val durationMs: Long? = null,
    val thumbnailName: String? = null,
    @ColumnInfo(defaultValue = "0") val flagCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val isPanorama: Boolean = false,
)

/** Odznaka – reguła zdobycia zapisana tekstem, np. `MILESTONE:104|303`, `PHOTOS:5`, `KM:10`. */
@Entity(tableName = "badges")
data class BadgeEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val description: String,
    val iconName: String,
    val rule: String,
    val earnedAt: Long? = null,
)

/** Ustawienia – zawsze jeden wiersz o id = 0. */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val userName: String = "Kasia Wędrowniczka",
    val selectedTrailId: Long = 1,
    val backgroundGps: Boolean = true,
    val offlineMaps: Boolean = false,
    val hdVideo: Boolean = false,
    val simulateGps: Boolean = true,
    val simSpeed: Int = 60,
    val themeMode: Int = 0,
    val satelliteMap: Boolean = true,
)
