# JIV-105 · Raport implementacji i weryfikacji

[JIV-105 w Linear](https://linear.app/jivana/issue/JIV-105) · [Galeria emulatora i porównanie z makietami](catalog-gallery/README.md) · [Specyfikacja katalogu](../../product/CATALOG_SPEC.md)

## Zakres i kryteria akceptacji

| Obszar | Implementacja i dowód |
| --- | --- |
| Katalog i wyszukiwanie | Cztery kategorie z zaakceptowanymi ikonami JIV-119 32 dp na kafelkach 44 dp. Jedna rozwinięta kategoria, liczniki propozycji i wyników, filtr nazw PL/EN na bieżąco, czyszczenie, pusty wynik i dostępne CTA własnego nawyku. |
| Szablony | 18 szablonów, w tym 6 w Zdrowiu. Dotychczasowe ID, kolejność i wartości domyślne pokryte testem. Nowe szablony `avoid_snacking` i `regular_sleep` są domyślnie codzienne. |
| Formularz | Wspólne pola nazwy, opcjonalnego opisu i daty. DAILY i WEEKLY_TARGET z celami 1–7, pamiętanym wyborem i domyślnym celem 3 dla customu. Dotychczasowa normalizacja nazwy i opisu. Walidacja daty odróżnia nowy wniosek po terminie od ponowienia zatwierdzonego zapisu. |
| Nawigacja i szkic | Ten sam katalog z Home. Powrót zachowuje zapytanie, rozwinięcie i scroll. Ten sam wybór odzyskuje szkic. Faktyczna edycja warunkuje potwierdzenie zamiany. Anulowanie wraca do źródła, a zapis z Home wybiera nowy nawyk. Zachowano zaakceptowany powrót do podsumowania po dodaniu z S9. |
| Zapis i pojemność | Dotychczasowy `requestToken`, `SavedStateHandle` i atomowa kontrola Room. Konflikt zachowuje dane i oferuje odczyt dostępności. Po zwolnieniu miejsca użytkownik sam zapisuje. Błąd dysku zachowuje szkic i umożliwia ponowienie. |
| Architektura i dane | Stan UI w istniejącym ViewModelu, lokalne zasoby Androida, istniejący use case zapisu i repozytorium pojemności. Bez migracji Room. Zachowane zachowanie `LEGACY_WEEKDAYS` sprawdzone w testach Room i migracji. |

## Weryfikacja pierwotnej implementacji

Baza `develop` to `3bd239b` z PR #86 i #87. Testy lokalne wykonano na kodzie tej gałęzi w konfiguracji `devDebug`. Device preflight potwierdził **Normal DEV data** oraz **Device time** na API 35. Emulator `Jivana_JIV_105` miał odizolowane dane. [Zrzut preflightu](catalog-gallery/jiv105-captures/en-411-preflight.png)

| Wynik | Kontrola | Dowód |
| --- | --- | --- |
| PASS | ktlint, detekt, `:app:lintDevDebug`, `:app:assembleDevDebug` | Gradle, istniejące konfiguracje projektu. |
| PASS | `:app:testDevDebugUnitTest` | 500 testów, 0 błędów i 0 niepowodzeń. |
| PASS | 49 celowanych testów DEV API 35 po ponowieniu testów formularza | `HabitCatalogResourcesTest`, `CreateHabitScreenTest`, `CreateHabitNavigationTest`, `HomeHabitPanelTest`, `DesignSystemTest`, `HabitCapacityRepositoryTest`, `HabitMigrationTest`, `RoomHabitRepositoryTest`. |
| PASS | PL/EN przy 411 dp / 100% oraz 320 dp / 200% | Zrzuty rzeczywistej aplikacji, w tym konflikt po wyścigu z konkurencyjnym zapisem do Room. Każdy przebieg sprawdzał przywrócenie akcji zapisu po zwolnieniu miejsca. |
| PASS | Obrót i odtworzenie procesu | Obrót zachował zmienioną nazwę. Po zakończeniu procesu DEV w tle i wznowieniu tej samej karty z ostatnich aplikacji nowy proces odtworzył formularz, a Back przywrócił zapytanie i wynik. |
| PASS | Dostępność w zakresie tej zmiany | Zweryfikowano etykiety, czytelność, cele 48 dp, stan wyboru, błąd pola i przewijanie. W obu językach przy 320 dp / 200% dotknięcie CTA po przewinięciu z otwartą klawiaturą otworzyło pusty formularz. |
| FAIL → PASS | Pierwszy celowany zestaw API 35 | 48 z 49 testów. Asercja po dotknięciu zapisu równolegle przewijała treść ze zmieniającymi się insetami IME. Ponowienie pięciu testów formularza po zmianie na asercję widoczności zaliczyło 5 z 5. |
| FAIL → PASS | Pierwsze uruchomienia lokalne | Uporządkowano importy i podzielono metody wskazane przez ktlint i detekt. Po ustaleniu portretowego okna emulatora i ponownym połączeniu urządzenia wszystkie cztery konfiguracje zostały przechwycone. |
| NOT RUN | Pełna regresja DEV API 35 | Uruchomić po akceptacji wizualnej, przed rekomendacją merge. |
| NOT RUN | Szczegółowy TalkBack | Zaplanowany w końcowym audycie MVP. |
| NOT RUN | PROD, API 26, 36 i 37 | Zakres współdzielony bez zmian wariantów, SDK, schematu lub systemowych pasków. Zweryfikowano ryzykowną ścieżkę na API 35. |

Próbki z rzeczywistych renderów dały 8,12∶1 dla białego tekstu CTA, 13,85∶1 dla tekstu na tle ekranu, 7,19∶1 dla tekstu pomocniczego na karcie, 5,02∶1 dla obrysu na karcie i 7,88∶1 dla tekstu komunikatu o pojemności.

Pozostałe ryzyko regresji dotyczy połączenia bardzo krótkiego okna, klawiatury i odtwarzania zadania, a także późniejszych wejść z innych ekranów. Pełny przebieg DEV po odbiorze i audyt TalkBack pozostają etapami przed wydaniem.

## Korekty wizualne po przeglądzie właściciela

- Oba główne przyciski używają gradientu, cienia i warstwy wciśnięcia z JIV-139. Zachowano kształt i ikony katalogu oraz formularza. Zapis w toku ma dotychczasową etykietę, ogłoszenie i blokadę kolejnego dotknięcia.
- Karty „Twój nawyk” i „Częstotliwość” dostały lawendową linię 1 dp. Powierzchnie, kształty i odstępy pochodzą z istniejącego komponentu karty.
- Nagłówek celu tygodniowego rezerwuje 8 dp między tekstami w jednym wierszu. Przy zawinięciu wartość przechodzi do następnego wiersza z przerwą 4 dp. Reguła jest wspólna dla PL i EN.

[Porównania przed i po](catalog-gallery/README.md#przed-i-po) · [Wzorzec Home JIV-139](../jiv139-home-visual-polish.md)

| Wynik | Kontrola korekt | Dowód |
| --- | --- | --- |
| PASS | ktlint, detekt, lint DEV, testy JVM i build DEV | `:app:ktlintCheck :app:detekt :app:lintDevDebug :app:testDevDebugUnitTest :app:assembleDevDebug`. 500 testów JVM, 0 błędów, niepowodzeń i pominięć. |
| PASS | 15 celowanych testów Compose DEV na API 35 | `CreateHabitScreenTest`, `DesignSystemTest`, `HomeCozyControlsTest`, `HomeHabitPanelTest`. Sprawdzono minimalny odstęp w obu językach, wybór wszystkich 7 celów, cele dotyku obu CTA, etykietę i blokadę podczas zapisu oraz dotychczasowych odbiorców komponentów. |
| PASS | Preflight i cztery przebiegi renderów | Odizolowany `Jivana_JIV_105`, API 35, `devDebug`, **Normal DEV data**, **Device time**, 320 dpi. Porównano PL/EN przy 411 dp / 100% i 320 dp / 200%. Przy 320 dp wartość celu jest pod nagłówkiem w obu językach. |
| PASS | Kontrast i kontrola Home | Na wysokości białych etykiet zmierzono 5,45–8,08∶1 w stanie spoczynku i 5,53–6,77∶1 w stanie wciśniętym. Na zrzutach przycisk ma co najmniej 48 dp wysokości, a wewnętrzny obszar CTA Home w kontrolnym renderze był identyczny pikselowo. |
| FAIL → PASS | Pierwsza kompilacja kontroli | Skrócono deklarację układu i dostosowano obliczanie rozmiarów testowych do `DpRect`. Końcowa kompilacja i testy przeszły. |
| NOT RUN | Pełna regresja DEV API 35 | Oczekuje na końcową akceptację wizualną. |
| NOT RUN | PROD, dodatkowe API i szczegółowy TalkBack | Korekty lokalnej prezentacji zweryfikowano na docelowym API 35. Szczegółowy audyt pozostaje na końcowy etap MVP. |

Do odbioru zostało porównanie renderów z zatwierdzonymi makietami. Pozostałe ryzyko dotyczy bardzo krótkich okien z klawiaturą i powiadomień czytnika ekranu przy skrajnej skali tekstu.

## GitHub Pull Request Status

**PR CREATED**

- Repozytorium `jaskotel1/jivana-app`.
- Gałąź `feature/JIV-105-habit-catalog` → `develop`.
- Draft PR #88. [Pull request](https://github.com/jaskotel1/jivana-app/pull/88)
- Commit z implementacją i dowodami lokalnymi `4b6f148`. [GitHub CI aktualnego PR](https://github.com/jaskotel1/jivana-app/pull/88/checks)
