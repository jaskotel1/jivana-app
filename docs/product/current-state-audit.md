# Jivana — audyt aktualnego produktu

Data: 2026-12-10. Baza audytu: `develop`, commit `db67da7472f0204a62cbd4ed80f68e84ff148330` (PR #42, JIV-78). Gałąź dokumentacji: `docs/product-ui-ux-audit`.

## Zakres i wiarygodność

Audyt obejmuje kod, istniejącą dokumentację, pełne opisy 43 zadań projektu Jivana w Linear ze wszystkimi statusami oraz archiwum, dodatkową kontrolę zespołu (JIV-5 poza projektem), rzeczywiste buildy DEV/PROD i osobny emulator. Nie zmieniono logiki, schematu Room, zasad produktu ani istniejących assetów. Nowy backlog jest materiałem do zatwierdzenia; utworzenie story nie oznacza zatwierdzenia projektu graficznego.

Oznaczenia dowodów: **KOD** — potwierdzone w źródłach; **UI** — zaobserwowane na emulatorze; **TEST** — uruchomiony test, z wynikiem podanym w sekcji weryfikacji; **REKOMENDACJA** — kierunek wymagający decyzji. Brak dostępnego widoku jest wynikiem audytu, a nie powodem do dorabiania ekranu lub fikcyjnego zrzutu.

Ważna granica: [PR #43 — JIV-79](https://github.com/jaskotel1/jivana-app/pull/43) istnieje osobno i nie był scalony do audytowanego `develop`. Jego adapter nastroju oraz ukrycie na Home nie są dostępne w tym buildzie. Opis implementacji JIV-79 nie jest dowodem dostępności w obecnej aplikacji. Statusy Linear pozostawiono jako dane wejściowe; nie zamieniono automatycznie „Done” w „COMPLETE”.

## Ocena produktu

**Fakt:** istnieje solidny lokalny fundament nawyków i cykli, ale podstawowa konsumencka pętla „wybierz → wykonaj → zobacz postęp → popraw historię” nie jest domknięta. Użytkownik może utworzyć jeden nawyk, zobaczyć tekstowy dzień cyklu, zastosować Skip, pauzę i archiwizację. Nie może z Home zarejestrować rzeczywistego wykonania ani go poprawić. Nie ma kalendarza, historii użytkowej, podsumowania cyklu, onboardingu ani ustawień użytkowych.

Najpilniejsze ustalenia:

1. **P0: brak UI wykonania i korekty.** `SetHabitCompletionUseCase` i repozytorium działają w domenie; `HabitManagementViewModel` nie wystawia takiej akcji. Właściwym istniejącym zakresem realizacji jest JIV-85, nie nowa kopia JIV-55.
2. **P0: brak zatwierdzonej architektury doświadczenia.** Główne trasy to Home, CreateHabit oraz niepołączone placeholdery Habits/Avatar/Settings. Nie ma głównego menu ani przejścia do Progress/Profile.
3. **P1: katalog ma lukę względem JIV-54.** Jest 16 propozycji w czterech kategoriach. Brakuje wymaganego filtra po nazwie i osobnych propozycji niepodjadania oraz regularnego snu. Status Done zachowuje historyczne znaczenie; brak jest jawnie mapowany na uzupełnienie kryteriów.
4. **P1: techniczny język Home.** „Actual completions”, „original target”, „target after Skip” pomagają diagnostyce, ale nie objaśniają użytkownikowi efektu decyzji. Przyciski zarządzania dominują, a Skip może wymagać przewijania. Archiwizacja ma taki sam rodzaj wypełnionego przycisku jak inne akcje.
5. **P1: punkty i historia są niewidoczne.** Rejestr i rewizje istnieją, lecz użytkownik nie ma salda ani wyjaśnienia resetu. Ponowne czytanie bazy nie zastępuje dostępu w UI.
6. **P1: rozdzielenie gotowej postaci od brakującego otoczenia.** Jive to wspólny renderer Canvas; nie trzeba generować nowej postaci. Brakuje zatwierdzonych materiałów marki, ikon kategorii i ilustracji doświadczeń.
7. **P1: brak domknięcia cyklu.** Aktualny model pozwala rozpoznać koniec, ale brak konsumenckiego podsumowania i następnego cyklu. `habit_cycles` ma unikalne `habitId`; nie należy obiecywać nowego cyklu przez istniejący `startFirstCycle`.

Dodatkowe obserwacje UX: pauza rozpoczęta w pierwszym dniu zmienia wyświetlane „1/60” na „0/60”, ponieważ cały bieżący dzień staje się nieaktywny. Jest to obserwacja zgodna z wyłączaniem daty pauzy, wymagająca jasnego wyjaśnienia, a nie samodzielna zgoda na zmianę reguły. W tygodniowym celu 3 rozpoczętym w czwartek Home pokazuje proporcjonalny próg 2 jako „original target”, nie pokazując obok skonfigurowanego celu 3. Prawidłowa proporcja domenowa wymaga czytelniejszej prezentacji.

Pełna [macierz funkcjonalna](functional-gap-analysis.md), [inwentarz ekranów](screen-inventory.md), [inwentarz assetów](asset-inventory.md), [roadmapa](proposed-mvp-roadmap.md) i [mapowanie Linear](linear-backlog-mapping.md) rozwijają te ustalenia.

## Architektura i źródła prawdy

`Compose → ViewModel → use case → interfejs repozytorium → Room`. Jeden moduł `app`, Hilt, Flow/StateFlow, Navigation Compose, Material 3. Room ma wersję 8 i eksportowane schematy 1–8. Identyfikatory, lokalne daty, zamknięte okresy i rewizje pozostają źródłami prawdy; nie dodano drugiej bazy audytu.

| Obszar | Źródło i stan |
| --- | --- |
| Definicje i limit aktywności | `Habit`, `RoomHabitRepository`; jeden aktywny nawyk, archiwizacja i obsługa konfliktu dawnych danych |
| Wykonania i korekty | `HabitHistoryDao`, `SetHabitCompletionUseCase`; klucz habit/date, reakcja po zatwierdzeniu nowego wpisu |
| 60 aktywnych dni | `HabitCycleCalendar`, `TrackHabitCycleUseCase`; pauza nie zużywa aktywnych dat |
| Okresy i Skip | `SettleHabitPeriodsUseCase`, `HabitPeriodPersistence`, `ManageHabitSkipsUseCase`; zamknięte wyniki, rewizje, trzy neutralne jednostki |
| Punkty | `CyclePointsPersistence`; +10 DAILY/legacy, +50 WEEKLY_TARGET, korekty i idempotentne RESET |
| F1–F4 | `CalculateFailureRecoveryUseCase`, `FailureRecoveryPersistence`; trwałe potwierdzenia skutków i rekonsyliacja |
| Kondycja na audytowanym develop | `ObserveJiveConditionUseCase → JiveConditionScorer → JiveConditionController → JiveVisualStateResolver`; dotychczasowe sygnały dzienne |
| JIV-79 | Osobny PR #43: spójny snapshot, pułapy nastroju i widoczność. Wymaga scalania/przeglądu poza tym audytem |
| Personalizacja/nagrody | Stroje są stałymi renderera. Brak trwałego ekwipunku, waluty sklepu i osiągnięć |

## Design System

**KOD/UI:** centralny `JivanaTheme` korzysta wyłącznie z `lightColorScheme`. Kolory: primary `#48664B`, background/surface `#F8FAF5`, onSurface `#191C19`, error `#BA1A1A`. Paleta Jive'a jest osobna i centralna (`JivePalette`), co jest właściwe dla zachowania zatwierdzonej postaci.

Typografia: Material 3 z `FontFamily.Default`; 15 zdefiniowanych stylów, bez własnych fontów. Kształty: 8/12/16 dp. Komponenty: standardowe Button/TextButton/OutlinedButton, OutlinedTextField, RadioButton, FilterChip, AlertDialog, DatePickerDialog. Brak zatwierdzonej biblioteki kart produktowych, semantycznych stanów wyniku okresu i hierarchii akcji. Odstępy są rozsiane w ekranach (4/8/12/16/20/24 dp), a nie opisane jako zasady układu.

**Dark Mode:** brak implementacji ciemnego schematu i preferencji motywu. Przełączenie systemowe nie jest dowodem obsługi ciemnego motywu aplikacji. **PL/EN:** zasoby istnieją; nazwy marki i DEV Playground mogą świadomie używać fallbacku. Brak selektora języka w aplikacji. Obecność wszystkich kluczy nie potwierdza jakości tłumaczenia ani poprawnej odmiany liczebników.

**UI — konkretny problem kontrastu:** po włączeniu systemowego trybu nocnego ekran nadal jest jasny, ale ikony/godzina paska statusu stają się białe i są słabo czytelne na jasnym tle (zrzut 23). Projekt i implementacja motywów muszą objąć też kontrast system bars, a nie tylko kolory komponentów.

**Dostępność:** standardowe semantyki M3, opisy postaci i role wyboru są obecne. Brak dowodu pełnej weryfikacji TalkBack, Switch Access, kolejności fokusu, dużego tekstu, kontrastu wszystkich kombinacji i szerokich ekranów. To otwarte kryteria QA, nie potwierdzona zgodność. Ocena ma sprawdzić także komunikaty błędów, neutralność treści porażek i informacje niewymagające rozpoznawania koloru.

**REKOMENDACJA:** zatwierdzić hierarchię CTA, komponent aktywnego nawyku, stany pusty/ładowanie/błąd/offline/ukrycie, light/dark, skalę odstępów i ikonografię przed wdrożeniem nowych głównych ekranów. Zachować istniejące proporcje, kolorystykę i animacje Jive'a.

## Granice audytu i dalsze decyzje

- Cztery sekcje Home / Progress / Jive / Profile są propozycją, nie zatwierdzoną zmianą architektury.
- Garderoba, sklep, alternatywne otoczenia, wiele nawyków, synchronizacja i rankingi nie są automatycznie przenoszone z Post-MVP do MVP.
- Podstawowe osiągnięcia wymagają zatwierdzonych reguł i ochrony historii; punktów cyklu nie wolno zamienić w walutę zakupową.
- Konfiguracja Analytics/Crashlytics i kopii zapasowej wymaga sprawdzenia przed wydaniem wraz z polityką danych; audyt nie potwierdza działania usług na zewnętrznym dashboardzie ani gotowości do publikacji.
- Nie sprawdzono fizycznego 60-dniowego używania produktu, realnych płatności, wysyłki powiadomień ani produkcyjnego raportowania crashy. Ich brak nie jest maskowany testem jednostkowym.

## Weryfikacja

Buildy `assembleDevDebug` i `assembleProdDebug` audytowanego commita zakończyły się sukcesem. Spacer po aplikacji odbywa się na osobnym AVD `Jivana_Product_Audit` (`emulator-5556`), z nowymi danymi audytowymi, bez kasowania danych poprzedniego emulatora. Zrzuty przedstawiają faktyczne ekrany, a opisane stany Playground są demonstracją DEV, nie użytkowym ekranem garderoby.

Kontrole `qualityCheck`, `testDevDebugUnitTest` i `testProdDebugUnitTest` przeszły; po 407 testów na wariant, bez błędów i pominięć. Końcowy przebieg `connectedDevDebugAndroidTest` na audytowym AVD przeszedł 111/111.

Pierwszy przebieg tych 111 testów miał jeden timeout w `CreateHabitNavigationTest.kt:35`, oczekującym przycisku tworzenia na pustym Home. Przebieg następował po spacerze z aktywnym syntetycznym nawykiem. To prawdopodobne naruszenie warunku danych początkowych, ale nie udowodniona przyczyna. Ponowne uruchomienie przez Gradle przeszło bez zmiany kodu. Próba `pm clear` zwróciła `Failed`, więc audyt nie przypisuje jej skutecznego wyczyszczenia danych. Oba wyniki zachowano w [verification-results.json](evidence/verification-results.json), a izolację danych scenariusza dopisano do JIV-87. Nie wprowadzono poprawki ani testu maskującego problem.

Nie uruchamiano w tym audycie testów instrumentacyjnych PROD. Starszy raport PROD obecny w katalogu build nie jest dowodem tego audytu. Skróty SHA-256 wszystkich 14 istniejących grafik i 10 źródeł renderera pozostały zgodne z inwentaryzacją.

Pełny rejestr 47 zrzutów i ograniczeń jest w [screen-inventory.md](screen-inventory.md). Wyniki końcowych kontroli oraz status PR są podane w [linear-backlog-mapping.md](linear-backlog-mapping.md).
