# TrailTracker

Aplikacja na Androida dla miłośników górskich szlaków (Góry Stołowe i Masyw Śnieżnika).
Prowadzi przez **kamienie milowe** na trasie, liczy dystans i przewyższenie, odblokowuje punkty po dotarciu na miejsce (GPS ≤ 50 m) i pozwala zbierać wspomnienia: zdjęcia, filmy i nagrania audio przypięte do miejsc na szlaku.

Projekt na przedmiot *Aplikacje mobilne* – Jetpack Compose, MVVM, Room.

![Mockup](docs/TrailTracker_MockUp.png)

## Ekrany (9)

| # | Ekran | Co robi |
|---|-------|---------|
| 1 | **Odkrywaj** | szlak tygodnia, filtry *Blisko (≤ 30 km) / Łatwe / Widoki / Wodospady*, lista szlaków, nazwa miejscowości z GPS |
| 2 | **Mapa** | mapa OpenStreetMap (satelita / turystyczna), trasa, ponumerowane kamienie, Twoja pozycja, następny kamień |
| 3 | **Kamienie milowe** | oś czasu kamieni: zdobyte / następny / pozostałe, statystyki szlaku |
| 4 | **Aktywna wędrówka** | animowany pierścień postępu, czas, przewyższenie, tempo, szybkie akcje Zdjęcie / Wideo / Audio / Pauza |
| 5 | **Szczegóły kamienia** | zdjęcie miejsca, współrzędne, nagranie przewodnika, dodawanie wspomnień, odznaki, udostępnianie |
| 6 | **Aparat** | CameraX: zdjęcie, wideo, panorama, flesz, przełączanie aparatu, geotag na podglądzie |
| 7 | **Dziennik audio** | dyktafon z pauzą i flagami „ważny moment”, filtry, odtwarzanie i usuwanie nagrań |
| 8 | **Wspomnienia** | galeria + odtwarzacz wideo/audio (Media3 ExoPlayer), przewijanie ±10 s, zmiana tytułu, usuwanie |
| 9 | **Profil** | poziom i punkty, statystyki, odznaki, liczba multimediów i zajęte miejsce, ustawienia, motyw jasny/ciemny |

## Jak wymagania są spełnione

| Wymaganie | Realizacja |
|-----------|-----------|
| ≥ 6 / 8 ekranów | 9 ekranów (tabela wyżej) |
| Android | `minSdk 26`, `targetSdk 37` |
| MVVM | każdy ekran ma swój `ViewModel` (`ui/*/…ViewModel.kt`) z `StateFlow`; dane przez repozytoria (`data/repository`) |
| Jetpack Compose | cały interfejs w Compose + Material 3 |
| Room | 6 tabel: `trails`, `milestones`, `hikes`, `memories`, `badges`, `settings` (`data/db`), DAO zwracają `Flow`; dane startowe w `DatabaseSeeder` (72 wiersze) |
| Kilkanaście obrazów | 22 obrazy w `res/drawable-nodpi` (szlaki, kamienie, zdjęcia we wspomnieniach) |
| Wideo (odtwarzanie) | `res/raw/video_szczeliniec.mp4` odtwarzany w *Wspomnieniach* (ExoPlayer) + własne nagrania z aparatu |
| Audio (odtwarzanie) | 7 plików `res/raw/*.m4a` – nagrania przewodnika (ekran kamienia) i dziennik audio |
| Animacje | pierścień postępu (`animateFloatAsState`), pulsujący przycisk nagrywania, wysuwany baner „kamień zdobyty / nowa odznaka”, animacje listy, przejścia między ekranami, migawka aparatu |
| Zdjęcie / wideo do zbioru | ekran *Aparat* (CameraX) zapisuje plik w pamięci aplikacji i wpis w tabeli `memories` |
| Geolokacja | FusedLocationProvider, filtr „Blisko”, mapa z pozycją, odblokowywanie kamieni w promieniu 50 m, geotag zdjęć/filmów/nagrań, Geocoder |

## Architektura

```
pl.trailtracker
├── TrailTrackerApp / AppContainer   – ręczne DI (baza, repozytoria, GPS, silnik wędrówki)
├── data
│   ├── db           – encje Room, DAO, konwertery enumów, DatabaseSeeder
│   ├── repository   – TrailRepository, HikeRepository, MemoryRepository, BadgeRepository, SettingsRepository
│   ├── location     – LocationRepository (GPS / symulacja), HikeTracker (postęp co 1 s, kamienie, odznaki)
│   └── media        – MediaStorage (pliki), AudioRecorder (MediaRecorder)
├── ui
│   ├── discover, map, milestones, hike, milestone, camera, audio, memories, profile – ekran + ViewModel
│   ├── components   – wspólne komponenty, odtwarzacz Media3
│   ├── navigation   – NavHost + dolny pasek z przyciskiem „+”
│   └── theme        – kolory i typografia z mockupu
└── util             – geometria (haversine), formatowanie
```

Model danych opisuje dokument [docs/Kamienie Milowe – projekt modelu danych.pdf](docs/).

## Tryb demo (symulacja GPS)

Domyślnie włączony (*Profil → Tryb demo*), żeby wędrówkę dało się pokazać bez wychodzenia w góry: po rozpoczęciu szlaku pozycja przesuwa się po trasie z przyspieszeniem ×10 / ×60 / ×300, kamienie odblokowują się po kolei, a odznaki przyznają się same. Po wyłączeniu trybu demo aplikacja korzysta z prawdziwego GPS (na emulatorze: *Extended controls → Location*).

## Uruchomienie

1. Otwórz folder w **Android Studio** (wersja z obsługą AGP 9.5) i poczekaj na synchronizację Gradle.
2. Uruchom na telefonie lub emulatorze (API 26+). Mapa potrzebuje internetu (kafelki OpenStreetMap / Esri) – **nie wymaga klucza API**.
3. Przy pierwszym starcie zezwól na lokalizację; aparat i mikrofon aplikacja poprosi przy pierwszym użyciu.

Z wiersza poleceń:

```bash
./gradlew assembleDebug
```

## Multimedia

Obrazy, film i dźwięki tła zostały wygenerowane na potrzeby projektu (ilustracje i animacja proceduralne, lektor – syntezator mowy macOS), więc nie ma problemu z licencjami. Można je podmienić na prawdziwe zdjęcia z gór – wystarczy zachować nazwy plików w `res/drawable-nodpi` i `res/raw`.

Mapy: © OpenStreetMap contributors, OpenTopoMap (CC-BY-SA), zdjęcia satelitarne © Esri.
