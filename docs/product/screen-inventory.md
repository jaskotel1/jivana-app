# Inwentarz ekranów, paneli i nawigacji

Baza: develop `db67da7` dla zrzutów 01–47; końcowa aktualizacja kodu `a1d5b42` po scaleniu JIV-79 w trakcie audytu. Data: 2026-12-10. Zrzuty są oryginalnymi obrazami emulatora 1080 × 2400 px, bez retuszu. Dane „Drink water” i „Weekly audit” są danymi audytowymi osobnego AVD. DEV jest jawnie odróżniony od PROD. Nie używano dodanych deep linków ani zmodyfikowanej logiki do udawania niedostępnych ekranów.

## Nawigacja dostępna użytkownikowi

`MainActivity → Home → CreateHabit (katalog → formularz → zapis → Home)`.

Z Home: potwierdzenie pauzy, wznowienie, potwierdzenie Skip, cofnięcie Skip, potwierdzenie archiwizacji. DEV ma dodatkowe wejście `Jive Playground`; PROD go nie rejestruje. Systemowy Back obsługuje powrót z formularza do katalogu i z katalogu do Home. Nie ma bottom navigation ani menu otwierającego pozostałe zadeklarowane trasy.

## Dostępne widoki

| Widok / cel | Funkcje i komponenty | Wejście / wyjście | Braki i UX / wygląd | Grafiki / rekomendacja |
| --- | --- | --- | --- | --- |
| Home bez nawyku — rozpoczęcie | Canvas Jive, tekst Home, Button Create habit | Start aplikacji; przycisk do katalogu | Brak objaśnienia celu i onboardingu; dużo pustego miejsca, brak perspektywy postępu | Zachować Jive'a; projekt pustego Home i ewentualnego otoczenia |
| Home DAILY — obsługa aktywnego celu | Nazwa, limit 1, dzień/koniec cyklu, limity, wyniki i akcje zarządzania | Zapis formularza / powrót | Brak wykonania/korekty i punktów; zarządzanie ważniejsze wizualnie od celu; akcje poniżej ekranu | Zatwierdzona karta nawyku i hierarchia CTA w JIV-85 |
| Home WEEKLY_TARGET — otwarty tydzień | Ten sam panel; aktualny próg i licznik przez HabitSkipPanel | Utworzenie celu tygodniowego | Brak osi tygodnia i dat wykonania; proporcjonalny próg opisany jako „original target”, bez kontekstu celu 3 | Oddzielić skonfigurowany cel, próg skróconego tygodnia i rzeczywiste wykonania |
| Home podczas pauzy | Status, data rozpoczęcia, liczba dni, Resume, Archive | Dialog Pause / Resume | Brak odrębnej hierarchii stanu; 1/60 przed pauzą → 0/60, gdy bieżący dzień wyłączono; trzeba to wyjaśnić | Copy i zatwierdzony stan pauzy; bez nowej animacji |
| Home ze Skip | Licznik, próg po Skip, historia użytych jednostek i Undo | Dialog Use Skip / Undo Skip | Długa diagnostyczna terminologia i konieczność przewijania | Uproszczone objaśnienie skutku, bez zmiany punktów i limitu |
| Home z ukrytym Jive'em — końcowy a1d5b42 | Komunikat EN/PL zastępuje Canvas; zarządzanie nawykiem pozostaje | Cztery zamknięte porażki DAILY; syntetyczny zegar osobnego AVD | Brak objaśnienia przyczyny i dostępnej akcji wykonania; pauza i wznowienie nie przywracają postaci | JIV-110 projektuje brakujące doświadczenie, nie powiela JIV-79 |
| Katalog — wybór propozycji | 4 kategorie, 16 szablonów, własny nawyk; OutlinedButton/TextButton | Create habit; Cancel lub wybór | Brak wyszukiwania, ikon i dwóch wymaganych starterów; mała eksplorowalność kategorii | Projekt katalogu + zamknięcie luk JIV-54, zatwierdzone ikony |
| Formularz własny / szablon | OutlinedTextField nazwy/opisu, DAILY/weekly RadioButton, cel 1–7 FilterChip, data i Save | Z katalogu; Back to catalog; Save → Home | Brak stałego nagłówka nawigacji; długi formularz, techniczny cel; zapis opiera się na prostych stanach | Ulepszyć wg zatwierdzonego projektu, zachować walidacje i SavedStateHandle |
| Błąd walidacji formularza | Supporting text, automatyczne przewinięcie do błędu | Save pustej nazwy | Weryfikacja czytnikiem i ogłaszanie błędów nie są potwierdzone | QA dostępności; brak potrzeby nowej ilustracji |
| DatePickerDialog | Kalendarz M3, wybór przyszłej daty, potwierdzenie/anulowanie; wbudowany tryb tekstowy i wybór roku | Today / data formularza | Nie jest kalendarzem historii; wcześniejsze daty są wyłączone w tworzeniu | Zachować domenowe znaczenie daty startu; zweryfikować długie locale |
| Dialog Pause | Wyjaśnienie zachowania historii + Confirm/Cancel | Home Pause habit | Nie pokazuje pełnego kontekstu numeru dnia i pozostałego limitu | Copy i jednoznaczne skutki, bez zmiany kalendarza |
| Dialog Skip | Wyjaśnienie obniżenia progu i zachowania wykonań | Home Use Skip | Długi opis techniczny | Copy konsumenckie PL/EN |
| Dialog Archive | Nazwa, zachowanie historii, Confirm/Cancel | Home Archive habit | Brak późniejszego wejścia do zachowanej historii | JIV-82 dla archiwum; hierarchia destrukcyjnej akcji w Home |
| Wybór aktywnego nawyku ze starych danych | Panel konfliktu z potwierdzeniem archiwizacji pozostałych | Warunek wielu starych aktywnych rekordów | Nieosiągalny na świeżej instalacji z limitem 1; kod i istniejące testy, bez ręcznego zrzutu | Zachować migracyjny flow; nie promować do wielu aktywnych nawyków |
| Start pierwszego cyklu starego nawyku | TextButton + stany progress | Historyczny rekord bez cyklu | Nieosiągalny przez normalne tworzenie nowego nawyku; kod/testy | Czytelne wyjaśnienie zachowania dawnej historii |
| Tekst SCHEDULED / COMPLETED | Warunkowe teksty HabitManagementPanel | Przyszły start / upływ 60 aktywnych dni | Brak podsumowania i akcji następnego cyklu; nie jest kompletnym ekranem zakończenia | JIV-80 + zatwierdzony projekt; nie udawać ukończenia cyklu zrzutem dnia 1 |
| Błąd odczytu / zapisu | Komunikaty i Retry dla odczytu kondycji; stan failed panelu | Warunek IO/SQLite | Brak spójnego komponentu błędu i odzyskania; nie wywoływano uszkodzenia produkcyjnej bazy do zdjęcia | Design System i testy błędów |
| DEV Playground — ruchy | Canvas 340 dp, Idle/Happy/Walking/Sad, Default/Hoodie/Sport | Link DEV z Home; Back | Narzędzie diagnostyczne, nie garderoba konsumencka | Zachować istniejące zasoby; nie liczyć jako ukończonej personalizacji |
| DEV Condition Preview | 7 nastrojów, 4 energie, 4 senności | Przełącznik w Playground | Wybór jest symulacją renderowania; nie zapisuje nawyku ani kondycji | Używać do QA i zachowania wizualnej zgodności |

## Trasy deklarowane, lecz niedostępne w normalnej nawigacji

| Obszar | Dowód kodowy | Dlaczego brak zrzutu |
| --- | --- | --- |
| Habits | `AppDestination.Habits`, `DestinationPlaceholder(habits_title)` | Brak wejścia z Home; sama etykieta nie stanowi ekranu nawyków |
| Avatar | Analogiczny placeholder | Brak nawigacji oraz kolekcji/wyboru wyposażenia |
| Settings | Analogiczny placeholder | Brak nawigacji i kontrolek ustawień |
| Onboarding | Brak trasy i Composable | Pierwsze uruchomienie prowadzi bezpośrednio do Home |
| Progress, kalendarz, historia, statystyki, punkty | Brak użytkowych tras/ekranów | Dane domenowe nie są dostępem konsumenckim |
| Profile | Brak trasy i ekranu | Nie istnieje |
| Garderoba użytkowa | Wyłącznie stroje w DEV Playground | Brak trwałego wyboru i ekwipunku |
| Powrót / podsumowanie cyklu | Brak docelowych doświadczeń | Nie tworzono makiet udających zrzuty istniejącej aplikacji |

## Rejestr zrzutów

Pliki są w [`screenshots/2026-12-10`](screenshots/2026-12-10/). Numeracja przedstawia kolejność spaceru, nie docelowy flow produktu. Pełny manifest plików, wymiarów i SHA-256 jest generowany jako dowód audytu. Screenshots 01–24 dotyczą realnych ścieżek aplikacji; 25 i kolejne z Playground to jawne demonstracje DEV. Dodatkowe obrazy PROD są oznaczone w nazwach.

| Zakres | Pliki / co potwierdzają |
| --- | --- |
| Pierwszy start i pusty Home | [01](screenshots/2026-12-10/01-first-launch-home-empty-en.png), [16 po archiwizacji](screenshots/2026-12-10/16-home-after-archive-en.png) |
| Katalog | [02](screenshots/2026-12-10/02-catalog-en.png), [03 rozwinięta kategoria](screenshots/2026-12-10/03-catalog-health-expanded-en.png) |
| Formularze i data | [04 DAILY](screenshots/2026-12-10/04-daily-form-en.png), [05 DatePicker](screenshots/2026-12-10/05-start-date-picker-en.png), [17 własny](screenshots/2026-12-10/17-custom-form-empty-en.png), [18 walidacja](screenshots/2026-12-10/18-form-validation-en.png), [19 WEEKLY_TARGET](screenshots/2026-12-10/19-weekly-form-en.png), [20 akcje formularza](screenshots/2026-12-10/20-weekly-form-actions-en.png) |
| Home DAILY i zarządzanie | [06 aktywny](screenshots/2026-12-10/06-home-daily-active-en.png), [07 potwierdzenie pauzy](screenshots/2026-12-10/07-pause-confirmation-en.png), [08 pauza](screenshots/2026-12-10/08-home-paused-en.png), [09 wznowienie](screenshots/2026-12-10/09-home-resumed-en.png), [10 akcje poniżej ekranu](screenshots/2026-12-10/10-home-daily-actions-below-fold-en.png) |
| Skip i archiwizacja | [11 potwierdzenie](screenshots/2026-12-10/11-skip-confirmation-en.png), [12 zapis](screenshots/2026-12-10/12-home-skip-active-en.png), [13 historia](screenshots/2026-12-10/13-skip-history-en.png), [14 cofnięcie](screenshots/2026-12-10/14-skip-undone-en.png), [15 dialog archiwizacji](screenshots/2026-12-10/15-archive-confirmation-en.png) |
| Tygodniowy, PL i skalowanie | [21 WEEKLY_TARGET](screenshots/2026-12-10/21-home-weekly-en.png), [22 PL](screenshots/2026-12-10/22-home-weekly-pl.png), [23 system Dark Mode](screenshots/2026-12-10/23-system-dark-mode-app-still-light-pl.png), [24 tekst 1,3×](screenshots/2026-12-10/24-large-text-home-pl.png) |
| DEV ruchy i stroje | [25 Idle/Default](screenshots/2026-12-10/25-playground-idle-default-en.png), [26 Happy w trakcie](screenshots/2026-12-10/26-playground-happy-transient-en.png), [27 Walking](screenshots/2026-12-10/27-playground-walking-en.png), [28 Sad](screenshots/2026-12-10/28-playground-sad-en.png), [29 Hoodie](screenshots/2026-12-10/29-playground-hoodie-en.png), [30 Sport](screenshots/2026-12-10/30-playground-sport-en.png), [31 Condition Preview](screenshots/2026-12-10/31-playground-condition-neutral-en.png) |
| DEV wszystkie nastroje | Neutral w 31; [32 Happy](screenshots/2026-12-10/32-mood-happy-dev.png), [33 Very happy](screenshots/2026-12-10/33-mood-very-happy-dev.png), [34 Ecstatic](screenshots/2026-12-10/34-mood-ecstatic-dev.png), [35 Sad](screenshots/2026-12-10/35-mood-sad-dev.png), [36 Very sad](screenshots/2026-12-10/36-mood-very-sad-dev.png), [37 Devastated](screenshots/2026-12-10/37-mood-devastated-dev.png) |
| DEV energie | [38 Normal](screenshots/2026-12-10/38-energy-normal-dev.png), [39 Tired](screenshots/2026-12-10/39-energy-tired-dev.png), [40 Very tired](screenshots/2026-12-10/40-energy-very-tired-dev.png), [41 Exhausted](screenshots/2026-12-10/41-energy-exhausted-dev.png) |
| DEV senność | [42 Awake](screenshots/2026-12-10/42-sleepiness-awake-dev.png), [43 Sleepy](screenshots/2026-12-10/43-sleepiness-sleepy-dev.png), [44 Very sleepy](screenshots/2026-12-10/44-sleepiness-very-sleepy-dev.png), [45 Sleeping](screenshots/2026-12-10/45-sleepiness-sleeping-dev.png) |
| PROD | [46 pusty Home](screenshots/2026-12-10/46-prod-home-empty-en.png), [47 aktywny DAILY](screenshots/2026-12-10/47-prod-home-daily-active-en.png); brak przycisku i trasy Playground |
| Końcowy a1d5b42 — zwykły Home | [48 pusty](screenshots/2026-12-10/48-final-baseline-home-empty-en.png), [49 nowy DAILY](screenshots/2026-12-10/49-final-baseline-home-daily-en.png) |
| Końcowy a1d5b42 — F4 i pauza | [50 ukryty EN](screenshots/2026-12-10/50-final-f4-hidden-en.png), [51 ukryty PL](screenshots/2026-12-10/51-final-f4-hidden-pl.png), [52 pauza nie odkrywa Jive'a](screenshots/2026-12-10/52-final-f4-paused-hidden-pl.png), [53 wznowienie nie odkrywa](screenshots/2026-12-10/53-final-f4-resumed-hidden-pl.png) |
| Końcowy a1d5b42 — zakończenie i archiwizacja | [54 COMPLETED](screenshots/2026-12-10/54-final-cycle-completed-pl.png), [55 po archiwizacji](screenshots/2026-12-10/55-final-after-archive-pl.png) |
| Końcowy a1d5b42 — start przyszły | [56 SCHEDULED](screenshots/2026-12-10/56-final-future-start-scheduled-en.png), data 2026-12-11 wybrana w istniejącym DatePicker |

Łącznie: **56 oryginalnych zrzutów**. Wymiary, rozmiary, wariant, baseline i SHA-256 każdego pliku są w [screenshot-manifest.json](evidence/screenshot-manifest.json). Wszystkie obrazy mają 1080 × 2400 px; spacer wykonano na Androidzie 17 / API 37, density 420 dpi. Pliki 01–45 oraz 48–56 przedstawiają DEV, 46–47 PROD. Podglądy kondycji 31–45 są świadomą symulacją DEV, a nie skutkiem 60-dniowej historii.

**Pochodzenie 50–55:** datę wyłącznie izolowanego AVD przesunięto z 2026-12-10 na 2026-12-14 (cztery zamknięte porażki), potem na 2027-02-10 (zakończenie). Nie edytowano bazy ani kodu. To rzeczywiste widoki końcowego builda nad syntetycznym upływem dat, bez dowodu fizycznych 60 dni lub odbudowy po FULL_SUCCESS. W 54 Jive jest znów widoczny, ponieważ zakończony cykl nie kwalifikuje się do agregacji; nie jest to nagroda ani FULL_SUCCESS. Przywrócono aktualny zegar i synchronizację. W 56 użyto normalnego wyboru przyszłej daty po przywróceniu czasu.

Zrzut krótkiej reakcji Happy wykonano po kliknięciu podczas jej 1,1-sekundowego przebiegu, przed następnym odczytem UI; późniejsza etykieta może już wskazywać Idle. Nie jest to dowód stałego stanu „Happy” w domenie. Test Dark Mode potwierdza stały jasny schemat aplikacji, nie jego obsługę. Test 1,3× pokazuje większą potrzebę przewijania i nie zastępuje pełnego audytu TalkBack ani testu 200%.
