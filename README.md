# TrailTracker 

Prototyp aplikacji na Androida dla miłośników górskich szlaków.
Pełny interfejs (9 ekranów), architektura MVVM i kompletna baza Room. 

trailtracker – plan VM

Każdy ekran ma swój ViewModel, który:
  1. pobierze potrzebne dane z bazy (przez repozytoria),
  2. przygotuje z nich jeden gotowy "stan ekranu" – wszystko, co ekran ma pokazać,
  3. obsłuży akcje użytkownika (kliknięcia) i zapisze zmiany w bazie.
ViewModel przeżywa obrót telefonu, więc dane na ekranie nie znikają.


Tabele z modelu danych
  trails      – szlaki
  milestones  – kamienie milowe na szlakach
  hikes       – wędrówki (aktywna i zakończone)
  memories    – wspomnienia: zdjęcia, filmy, nagrania
  badges      – odznaki
  settings    – ustawienia użytkownika


PLAN – JEDEN VIEWMODEL NA EKRAN

1. DiscoverViewModel – ekran "Odkrywaj"
   Dane:    trails (+ liczba kamieni każdego szlaku)
   Stan:    szlak tygodnia, lista szlaków, zaznaczone filtry
   Akcje:   włącz/wyłącz filtr (Łatwe, Widoki, Wodospady)
            wybierz szlak -> zapis w settings

2. TrailMapViewModel – ekran "Mapa"
   Dane:    wybrany szlak (settings), jego milestones, aktywna wędrówka (hikes)
   Stan:    szlak, kamienie, następny kamień, ile kamieni zdobyto
   Akcje:   rozpocznij wędrówkę
   Uwaga:   na razie bez mapy i GPS – w miejscu mapy plansza

3. MilestonesViewModel – ekran "Kamienie milowe"
   Dane:    jeden szlak i jego milestones, aktywna wędrówka
   Stan:    lista kamieni: zdobyte / następny / pozostałe, statystyki szlaku
   Akcje:   rozpocznij wędrówkę
   Wejście: id szlaku przekazane z poprzedniego ekranu

4. ActiveHikeViewModel – ekran "Aktywna wędrówka"
   Dane:    aktywna wędrówka (hikes), jej szlak, jego milestones
   Stan:    procent postępu, przewyższenie, liczba zdobytych kamieni, następny kamień
   Akcje:   start, pauza / wznów, zakończ wędrówkę

5. MilestoneDetailViewModel – ekran "Szczegóły kamienia"
   Dane:    jeden kamień (milestones), wspomnienia z tego miejsca (memories),
            odznaki (badges), aktywna wędrówka
   Stan:    dane kamienia, wspomnienia, odznaki, czy można go oznaczyć jako zdobyty
   Akcje:   oznacz kamień jako zdobyty, odtwórz przewodnika audio
   Wejście: id kamienia

6. CameraViewModel – ekran "Aparat"
   Dane:    settings (jakość wideo), przypięty kamień, aktywna wędrówka,
            ostatnie zdjęcie/film (memories)
   Stan:    nazwa miejsca, miniatura ostatniego wspomnienia
   Akcje:   zrób zdjęcie / nagraj film -> zapisz plik i wiersz w memories
   Wejście: tryb (zdjęcie/wideo) i opcjonalnie id kamienia

7. AudioJournalViewModel – ekran "Dziennik audio"
   Dane:    nagrania (memories typu AUDIO), przypięty kamień, aktywna wędrówka
   Stan:    stan dyktafonu (czeka / nagrywa / pauza), czas nagrania, flagi,
            lista nagrań, wybrany filtr
   Akcje:   start, pauza, flaga "ważny moment", stop -> zapis w memories,
            usuń nagranie, zmień filtr

8. MemoriesViewModel – ekran "Wspomnienia"
   Dane:    wszystkie memories
   Stan:    siatka wspomnień, wybrane wspomnienie, filtr (wszystkie/wideo/zdjęcia/audio)
   Akcje:   wybierz, zmień tytuł, usuń, zmień filtr

9. ProfileViewModel – ekran "Profil"
   Dane:    settings, hikes, milestones, memories, badges
   Stan:    imię, poziom i punkty, kilometry, szczyty, kamienie,
            liczba zdjęć/filmów/nagrań, odznaki, zajęte miejsce
   Akcje:   zmień imię, zmień motyw, przełącz wideo HD, resetuj postępy


Zasady 
  - Ekran nie zna bazy – zna tylko swój ViewModel.
  - ViewModel nie zna wyglądu ekranu – tylko przygotowuje dane.
  - Do bazy ViewModel sięga przez repozytoria, nigdy bezpośrednio.
  - Każdy ViewModel dostaje tylko te repozytoria, których potrzebuje.
  - Dane z bazy płyną jako strumień: zmiana w tabeli sama odświeża ekran.

Kolejnosc 
  1. Repozytoria nad tabelami (Trail, Hike, Memory, Settings, Badge).
  2. ViewModele najprostszych ekranów: Odkrywaj, Wspomnienia, Profil.
  3. Wędrówka: Mapa, Kamienie, Aktywna wędrówka, Szczegóły kamienia.
  4. Multimedia: Aparat i Dziennik audio.
  5. Później: GPS i mapa – nowe dane dla ViewModeli Mapy, Wędrówki i Aparatu.

