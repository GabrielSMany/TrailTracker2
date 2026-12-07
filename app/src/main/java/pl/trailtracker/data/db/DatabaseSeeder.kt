package pl.trailtracker.data.db

import androidx.room.withTransaction

/**
 * Dane startowe: przy pierwszym uruchomieniu w jednej transakcji wpisujemy
 * 9 szlaków, 38 kamieni, 2 wędrówki, 10 wspomnień, 12 odznak i ustawienia (72 wiersze).
 */
object DatabaseSeeder {

    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR

    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.trailDao().count() > 0) return
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.trailDao().insertAll(trails)
            db.milestoneDao().insertAll(milestones(now))
            db.hikeDao().insertAll(hikes(now))
            db.memoryDao().insertAll(memories(now))
            db.badgeDao().insertAll(badges(now))
            db.settingsDao().upsert(SettingsEntity())
        }
    }

    val trails = listOf(
        TrailEntity(
            id = 1, name = "Główny Szlak Sudecki", region = "Góry Stołowe",
            lengthKm = 18.4, durationMin = 360, difficulty = Difficulty.MEDIUM, routeType = "liniowy",
            elevationGainM = 820, hasViews = true, hasWaterfalls = false, imageName = "trail_gss",
            startLat = 50.4436, startLon = 16.2425, isFeatured = true,
            description = "Najsłynniejszy odcinek czerwonego szlaku w Górach Stołowych: z Kudowy-Zdroju przez schronisko Pasterka i Szczeliniec Wielki aż do Karłowa.",
        ),
        TrailEntity(
            id = 2, name = "Błędne Skały", region = "Góry Stołowe",
            lengthKm = 3.2, durationMin = 75, difficulty = Difficulty.EASY, routeType = "pętla",
            elevationGainM = 120, hasViews = true, hasWaterfalls = false, imageName = "trail_bledne",
            startLat = 50.4807, startLon = 16.2885, isFeatured = false,
            description = "Labirynt piaskowcowych korytarzy i szczelin – miejscami trzeba przeciskać się bokiem.",
        ),
        TrailEntity(
            id = 3, name = "Szczeliniec z Karłowa", region = "Góry Stołowe",
            lengthKm = 3.6, durationMin = 90, difficulty = Difficulty.MEDIUM, routeType = "liniowy",
            elevationGainM = 180, hasViews = true, hasWaterfalls = false, imageName = "trail_szczeliniec",
            startLat = 50.4775, startLon = 16.3375, isFeatured = false,
            description = "665 kamiennych schodów prowadzi na najwyższy szczyt Gór Stołowych.",
        ),
        TrailEntity(
            id = 4, name = "Wodospady Pośny", region = "Góry Stołowe",
            lengthKm = 4.5, durationMin = 100, difficulty = Difficulty.EASY, routeType = "pętla",
            elevationGainM = 150, hasViews = false, hasWaterfalls = true, imageName = "trail_posna",
            startLat = 50.4985, startLon = 16.3640, isFeatured = false,
            description = "Kaskady potoku Pośna w cienistym, bukowym lesie – idealne na upalny dzień.",
        ),
        TrailEntity(
            id = 5, name = "Skalne Grzyby", region = "Góry Stołowe",
            lengthKm = 7.2, durationMin = 150, difficulty = Difficulty.MEDIUM, routeType = "pętla",
            elevationGainM = 260, hasViews = true, hasWaterfalls = false, imageName = "trail_grzyby",
            startLat = 50.4580, startLon = 16.3820, isFeatured = false,
            description = "Ostańce o fantazyjnych kształtach grzybów, wyrzeźbione przez wiatr i wodę.",
        ),
        TrailEntity(
            id = 6, name = "Czermna i Kaplica Czaszek", region = "Kudowa-Zdrój",
            lengthKm = 4.0, durationMin = 70, difficulty = Difficulty.EASY, routeType = "pętla",
            elevationGainM = 60, hasViews = false, hasWaterfalls = false, imageName = "trail_czermna",
            startLat = 50.4440, startLon = 16.2440, isFeatured = false,
            description = "Spokojny spacer z parku zdrojowego do zabytkowej Czermnej.",
        ),
        TrailEntity(
            id = 7, name = "Narożnik i Lisia Przełęcz", region = "Góry Stołowe",
            lengthKm = 6.4, durationMin = 140, difficulty = Difficulty.MEDIUM, routeType = "liniowy",
            elevationGainM = 330, hasViews = true, hasWaterfalls = false, imageName = "trail_naroznik",
            startLat = 50.4560, startLon = 16.2800, isFeatured = false,
            description = "Mniej uczęszczany szlak z pięknym widokiem na Kotlinę Kłodzką.",
        ),
        TrailEntity(
            id = 8, name = "Wodospad Wilczki", region = "Masyw Śnieżnika",
            lengthKm = 5.8, durationMin = 120, difficulty = Difficulty.EASY, routeType = "pętla",
            elevationGainM = 210, hasViews = false, hasWaterfalls = true, imageName = "trail_wilczki",
            startLat = 50.2265, startLon = 16.7745, isFeatured = false,
            description = "22-metrowy wodospad w Międzygórzu – jeden z najwyższych w Sudetach.",
        ),
        TrailEntity(
            id = 9, name = "Śnieżnik z Międzygórza", region = "Masyw Śnieżnika",
            lengthKm = 14.6, durationMin = 330, difficulty = Difficulty.HARD, routeType = "liniowy",
            elevationGainM = 900, hasViews = true, hasWaterfalls = false, imageName = "trail_snieznik",
            startLat = 50.2240, startLon = 16.7750, isFeatured = false,
            description = "Wymagające wejście na Śnieżnik (1425 m) – dach Ziemi Kłodzkiej.",
        ),
    )

    private fun milestones(now: Long): List<MilestoneEntity> {
        val doneHike1 = now - 9 * DAY
        val doneHike2 = now - 3 * DAY
        return listOf(
            // 1. Główny Szlak Sudecki
            MilestoneEntity(101, 1, 1, "Kudowa-Zdrój, start", 0.0, 402, 50.4436, 16.2425, "photo_park", "Park Zdrojowy – początek czerwonego szlaku."),
            MilestoneEntity(102, 1, 2, "Błędne Skały", 6.1, 853, 50.4807, 16.2885, "ms_bledne", "Skalny labirynt o długości ok. 500 m.", guideAudio = "raw:przewodnik_bledne"),
            MilestoneEntity(103, 1, 3, "Schronisko Pasterka", 11.2, 780, 50.4870, 16.3180, "ms_pasterka", "Najwyżej położone schronisko w Górach Stołowych, tuż pod Szczelińcem."),
            MilestoneEntity(104, 1, 4, "Szczeliniec Wielki", 14.6, 919, 50.4833, 16.3333, "photo_szczeliniec", "Najwyższy szczyt Gór Stołowych. Z tarasów widać Karkonosze i Śnieżnik.", isSummit = true, guideAudio = "raw:przewodnik_szczeliniec"),
            MilestoneEntity(105, 1, 5, "Karłów", 18.4, 740, 50.4775, 16.3375, "ms_karlow", "Osada u stóp Szczelińca – koniec odcinka."),
            // 2. Błędne Skały
            MilestoneEntity(201, 2, 1, "Parking pod Błędnymi Skałami", 0.0, 820, 50.4795, 16.2860, "ms_bledne", "Start pętli – stąd ścieżka prowadzi do wejścia w labirynt."),
            MilestoneEntity(202, 2, 2, "Labirynt skalny", 1.4, 853, 50.4807, 16.2885, "trail_bledne", "Najwęższe szczeliny mają zaledwie 20 cm.", guideAudio = "raw:przewodnik_bledne"),
            MilestoneEntity(203, 2, 3, "Punkt widokowy Kurza Stopka", 2.4, 852, 50.4820, 16.2905, "photo_widok", "Widok na Czechy i Broumovskie stěny."),
            // 3. Szczeliniec z Karłowa (ukończona wędrówka)
            MilestoneEntity(301, 3, 1, "Karłów", 0.0, 740, 50.4775, 16.3375, "ms_karlow", "Początek kamiennych schodów.", unlockedAt = doneHike1),
            MilestoneEntity(302, 3, 2, "Schody na Szczeliniec", 0.9, 830, 50.4800, 16.3360, "ms_schody", "665 stopni wykutych w XIX wieku.", unlockedAt = doneHike1 + 30 * 60_000),
            MilestoneEntity(303, 3, 3, "Szczeliniec Wielki", 1.6, 919, 50.4833, 16.3333, "photo_szczeliniec", "Taras widokowy przy schronisku.", isSummit = true, guideAudio = "raw:przewodnik_szczeliniec", unlockedAt = doneHike1 + 55 * 60_000),
            MilestoneEntity(304, 3, 4, "Piekiełko i Wielbłąd", 3.6, 880, 50.4842, 16.3310, "photo_wielblad", "Skalne formy na trasie zwiedzania.", unlockedAt = doneHike1 + 95 * 60_000),
            // 4. Wodospady Pośny (ukończona wędrówka)
            MilestoneEntity(401, 4, 1, "Parking Pośna", 0.0, 560, 50.4985, 16.3640, "trail_posna", "Start przy drodze Radków – Karłów.", unlockedAt = doneHike2),
            MilestoneEntity(402, 4, 2, "Dolna kaskada", 1.2, 600, 50.5000, 16.3605, "photo_wodospad", "Pierwsza, najniższa kaskada.", unlockedAt = doneHike2 + 25 * 60_000),
            MilestoneEntity(403, 4, 3, "Górny wodospad", 2.3, 650, 50.5015, 16.3570, "ms_wodospad", "Najwyższy próg potoku.", unlockedAt = doneHike2 + 50 * 60_000),
            MilestoneEntity(404, 4, 4, "Polana Pośna", 4.5, 610, 50.4990, 16.3600, "photo_las", "Polana z wiatą – miejsce na odpoczynek.", unlockedAt = doneHike2 + 95 * 60_000),
            // 5. Skalne Grzyby
            MilestoneEntity(501, 5, 1, "Batorów", 0.0, 620, 50.4580, 16.3820, "photo_las", "Wieś u podnóża Skalnych Grzybów."),
            MilestoneEntity(502, 5, 2, "Skalne Grzyby", 2.1, 700, 50.4620, 16.3720, "trail_grzyby", "Najbardziej znane grzyby skalne."),
            MilestoneEntity(503, 5, 3, "Białe Skały", 3.6, 740, 50.4660, 16.3640, "ms_bledne", "Jasne ściany piaskowca."),
            MilestoneEntity(504, 5, 4, "Pod Szczelińcem", 5.0, 710, 50.4700, 16.3700, "trail_szczeliniec", "Leśna droga z widokiem na Szczeliniec."),
            MilestoneEntity(505, 5, 5, "Powrót do Batorowa", 7.2, 620, 50.4590, 16.3800, "photo_widok", "Koniec pętli."),
            // 6. Czermna
            MilestoneEntity(601, 6, 1, "Park Zdrojowy", 0.0, 400, 50.4440, 16.2440, "photo_park", "Pijalnia wód mineralnych."),
            MilestoneEntity(602, 6, 2, "Kaplica Czaszek", 2.0, 420, 50.4570, 16.2350, "trail_czermna", "Zabytkowa kaplica z XVIII wieku."),
            MilestoneEntity(603, 6, 3, "Skansen w Pstrążnej", 4.0, 450, 50.4520, 16.2240, "photo_las", "Muzeum Kultury Ludowej Pogórza Sudeckiego."),
            // 7. Narożnik
            MilestoneEntity(701, 7, 1, "Kudowa – Zakręt Śmierci", 0.0, 500, 50.4560, 16.2800, "photo_las", "Słynny serpentynowy zakręt na Szosie Stu Zakrętów."),
            MilestoneEntity(702, 7, 2, "Lisia Przełęcz", 2.2, 690, 50.4620, 16.2950, "ms_przelecz", "Leśne skrzyżowanie szlaków."),
            MilestoneEntity(703, 7, 3, "Narożnik", 4.1, 851, 50.4700, 16.3060, "trail_naroznik", "Skalny cypel z widokiem na Kotlinę Kłodzką.", isSummit = true),
            MilestoneEntity(704, 7, 4, "Pasterka", 6.4, 700, 50.4870, 16.3180, "ms_pasterka", "Zejście do schroniska."),
            // 8. Wodospad Wilczki
            MilestoneEntity(801, 8, 1, "Międzygórze – centrum", 0.0, 600, 50.2265, 16.7745, "photo_park", "Drewniane wille w stylu norweskim."),
            MilestoneEntity(802, 8, 2, "Wodospad Wilczki", 1.0, 560, 50.2250, 16.7690, "trail_wilczki", "22-metrowy wodospad na potoku Wilczka.", guideAudio = "raw:przewodnik_wilczka"),
            MilestoneEntity(803, 8, 3, "Ogród Bajek", 3.4, 760, 50.2180, 16.7800, "photo_las", "Leśny ogród z drewnianymi figurami."),
            MilestoneEntity(804, 8, 4, "Powrót do Międzygórza", 5.8, 600, 50.2260, 16.7740, "ms_wodospad", "Koniec pętli."),
            // 9. Śnieżnik
            MilestoneEntity(901, 9, 1, "Międzygórze", 0.0, 640, 50.2240, 16.7750, "photo_park", "Start niebieskim szlakiem."),
            MilestoneEntity(902, 9, 2, "Przełęcz Puchacza", 3.2, 880, 50.2150, 16.7900, "ms_przelecz", "Skrzyżowanie szlaków."),
            MilestoneEntity(903, 9, 3, "Schronisko na Śnieżniku", 7.0, 1218, 50.2100, 16.8320, "ms_pasterka", "Schronisko „Na Śnieżniku” na Hali pod Śnieżnikiem."),
            MilestoneEntity(904, 9, 4, "Śnieżnik", 9.1, 1425, 50.2071, 16.8475, "trail_snieznik", "Najwyższy szczyt Masywu Śnieżnika.", isSummit = true),
            MilestoneEntity(905, 9, 5, "Czarna Góra", 12.4, 1205, 50.2560, 16.8360, "photo_widok", "Szczyt ze stacją narciarską.", isSummit = true),
            MilestoneEntity(906, 9, 6, "Przełęcz Puchaczówka", 14.6, 865, 50.2600, 16.8000, "photo_las", "Koniec szlaku."),
        )
    }

    private fun hikes(now: Long) = listOf(
        HikeEntity(
            trailId = 3, startedAt = now - 9 * DAY, endedAt = now - 9 * DAY + 100 * 60_000,
            distanceKm = 3.8, progressKm = 3.6, elevationGainM = 190.0, movingTimeSec = 88 * 60L,
        ),
        HikeEntity(
            trailId = 4, startedAt = now - 3 * DAY, endedAt = now - 3 * DAY + 105 * 60_000,
            distanceKm = 4.7, progressKm = 4.5, elevationGainM = 160.0, movingTimeSec = 97 * 60L,
        ),
    )

    private fun memories(now: Long) = listOf(
        MemoryEntity(type = MemoryType.PHOTO, uri = "drawable:photo_szczeliniec", title = "Szczyt Szczelińca", createdAt = now - 9 * DAY + 56 * 60_000, lat = 50.4833, lon = 16.3333, altitude = 919.0, km = 1.6, milestoneId = 303, trailId = 3, placeName = "Szczeliniec Wielki"),
        MemoryEntity(type = MemoryType.PHOTO, uri = "drawable:photo_wielblad", title = "Skalny Wielbłąd", createdAt = now - 9 * DAY + 80 * 60_000, lat = 50.4842, lon = 16.3310, altitude = 880.0, km = 2.8, milestoneId = 304, trailId = 3, placeName = "Piekiełko"),
        MemoryEntity(type = MemoryType.PHOTO, uri = "drawable:photo_widok", title = "Widok na Kotlinę", createdAt = now - 9 * DAY + 60 * 60_000, lat = 50.4835, lon = 16.3328, altitude = 915.0, km = 1.7, trailId = 3, placeName = "Taras widokowy"),
        MemoryEntity(type = MemoryType.PHOTO, uri = "drawable:photo_wodospad", title = "Dolna kaskada Pośny", createdAt = now - 3 * DAY + 26 * 60_000, lat = 50.5000, lon = 16.3605, altitude = 600.0, km = 1.2, milestoneId = 402, trailId = 4, placeName = "Wodospady Pośny"),
        MemoryEntity(type = MemoryType.PHOTO, uri = "drawable:photo_las", title = "Bukowy las", createdAt = now - 3 * DAY + 70 * 60_000, lat = 50.5005, lon = 16.3590, altitude = 630.0, km = 3.1, trailId = 4, placeName = "Po drodze"),
        MemoryEntity(type = MemoryType.VIDEO, uri = "raw:video_szczeliniec", title = "Panorama ze Szczelińca", createdAt = now - 9 * DAY + 58 * 60_000, lat = 50.4833, lon = 16.3333, altitude = 919.0, km = 1.6, milestoneId = 303, trailId = 3, placeName = "Szczeliniec Wielki", durationMs = 12_000, thumbnailName = "video_thumb"),
        MemoryEntity(type = MemoryType.AUDIO, uri = "raw:audio_widok", title = "Widok z wodospadów", createdAt = now - 3 * DAY + 52 * 60_000, lat = 50.5015, lon = 16.3570, km = 2.3, milestoneId = 403, trailId = 4, placeName = "Górny wodospad", durationMs = 9_900),
        MemoryEntity(type = MemoryType.AUDIO, uri = "raw:audio_szum", title = "Jak szumi las", createdAt = now - 3 * DAY + 30 * 60_000, lat = 50.5002, lon = 16.3600, km = 1.6, trailId = 4, placeName = "Po drodze", durationMs = 32_000, flagCount = 1),
        MemoryEntity(type = MemoryType.AUDIO, uri = "raw:audio_koniec_etapu", title = "Koniec etapu, myśli", createdAt = now - 9 * DAY + 97 * 60_000, lat = 50.4842, lon = 16.3310, km = 3.6, milestoneId = 304, trailId = 3, placeName = "Piekiełko", durationMs = 14_400, flagCount = 2),
        MemoryEntity(type = MemoryType.AUDIO, uri = "raw:audio_schody", title = "Na schodach", createdAt = now - 9 * DAY + 32 * 60_000, lat = 50.4800, lon = 16.3360, km = 0.9, milestoneId = 302, trailId = 3, placeName = "Schody na Szczeliniec", durationMs = 8_400),
    )

    private fun badges(now: Long) = listOf(
        BadgeEntity(1, "Pierwszy szczyt", "Zdobądź dowolny szczyt", "mountain", "SUMMITS:1", now - 9 * DAY),
        BadgeEntity(2, "Labirynt", "Przejdź przez Błędne Skały", "star", "MILESTONE:102|202", null),
        BadgeEntity(3, "Szczeliniec", "Stań na tarasie Szczelińca Wielkiego", "verified", "MILESTONE:104|303", now - 9 * DAY),
        BadgeEntity(4, "Łowca wodospadów", "Dojdź do górnego wodospadu Pośny", "water", "MILESTONE:403", now - 3 * DAY),
        BadgeEntity(5, "Fotograf", "Zrób 5 zdjęć", "camera", "PHOTOS:5", now - 3 * DAY),
        BadgeEntity(6, "Reporter", "Nagraj 2 filmy", "movie", "VIDEOS:2", null),
        BadgeEntity(7, "Gawędziarz", "Nagraj 6 wspomnień audio", "mic", "AUDIOS:6", null),
        BadgeEntity(8, "Pierwsze 10 km", "Przejdź łącznie 10 km", "route", "KM:10", null),
        BadgeEntity(9, "Maratończyk gór", "Przejdź łącznie 42 km", "route", "KM:42", null),
        BadgeEntity(10, "Trzy wędrówki", "Ukończ 3 wędrówki", "hiking", "HIKES:3", null),
        BadgeEntity(11, "Dach Ziemi Kłodzkiej", "Zdobądź Śnieżnik", "mountain", "MILESTONE:904", null),
        BadgeEntity(12, "Kolekcjoner kamieni", "Zdobądź 15 kamieni milowych", "flag", "MILESTONES:15", null),
    )
}
