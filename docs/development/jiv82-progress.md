# JIV-82 — Postęp i historia cyklu

Zakres i odbiór wizualny opisuje [JIV-106](../product/PROGRESS_SPEC.md). Punkt wyjścia to `origin/develop` na `18677ff`, ze scalonym PR #84 i zakończonym JIV-80.

## Audyt i implementacja

| Obszar | Źródło i sposób użycia |
| --- | --- |
| Daty i cykle | Kalendarz cyklu, pauzy oraz daty rzeczywistych wykonań identyfikowane przez `cycleId`. Backfill Room v10 przypisuje dawne daty według granic cyklu. Postęp odczytuje te już przypisane daty i uwzględnia harmonogram legacy. Dziś może być datą wykonania przy otwartym okresie. |
| Okresy i statystyki | Postęp odczytuje bieżącą rewizję i projekcję okresu z `HabitPeriodPersistence`. W tygodniu bez wiersza wyświetla neutralny wynik wyłącznie wtedy, gdy daty w granicach cyklu są objęte pauzą. Skuteczność D2 uwzględnia wszystkie rozliczone zobowiązania przed Skip. Seria regularności korzysta z tych samych rewizji, z jednostką zgodną z harmonogramem. |
| Korekta i ledger | Sposób zapisu i walidacja pozostają wspólne z Główną. Postęp odczytuje rozliczenia, wkład punktowy okresu, zapisane zdarzenia i saldo w jednej transakcji. Historyczne salda w wierszach powstają w kolejności sekwencji ledgera. |
| Profil i finał | Wskaźnik zamkniętych dat i pojemność pochodzą z profilu. Zakończenie, utrwalone saldo i wejście do podsumowania korzystają z finalizacji JIV-80. Archiwum grupuje nawyki i identyfikuje cykle osobno. |
| Nawigacja | Widoki historii należą do istniejącej gałęzi Postęp. Selektor nawyku i cyklu korzysta ze stanu wpisu korzenia, a miesiąc, zaznaczenie, filtr archiwum i przewinięcie należą do odpowiedniego ekranu. Szczegóły odtwarzają kontekst po identyfikatorach. S9 zachowuje własną ścieżkę powrotu. |

Room pozostaje w wersji 14. Dodane zapytania wykorzystują istniejące tabele. Główne ryzyka obejmują mieszanie wyników cykli w tym samym tygodniu, zły mianownik skuteczności, mylenie dnia i zamkniętego okresu, odtwarzanie punktów sprzed resetu oraz utratę kontekstu po powrocie.

## Dowody weryfikacji

Zrzuty i ich konfiguracje są w [zestawie odbioru wizualnego](../product/screenshots/jiv-82-api35/README.md).

Rewizja funkcji `05f43db`. Konfiguracja urządzeniowa to `devDebug`, API 35, emulator `Jivana_JIV82_API35`, 1080 × 2400 px, 420 dpi, tekst 100%, chyba że opis wskazuje wariant kompaktowy. Przed instrumentacją panel DEV Test Lab pokazał **Normal DEV data** i **Device time**.

| Kontrola | Wynik |
| --- | --- |
| Kontrole przed Draft PR | **PASS** dla `:app:ktlintCheck`, `:app:detekt`, `:app:lintDevDebug`, `:app:assembleDevDebug` i `:app:assembleDevDebugAndroidTest`. |
| JVM | **PASS**, 494 testy. Testy Postępu obejmują mianownik D2, zerowy wynik i brak mianownika, przerwę i wznowienie serii, rozpoznanie neutralnego tygodnia, daty legacy oraz bilans rejestru przy cofnięciu zegara. |
| Instrumentacja celowana | **PASS**, 23/23 na finalnym APK, ponownie po wcześniejszym przebiegu 23/23. Zakres obejmował `CycleContinuationRepositoryTest`, `CyclePointsRepositoryTest`, `NavigationEvidenceTest`, `NavigationRecreationTest` i `CycleSummaryScreenTest`. Weryfikacja dwóch cykli w tym samym tygodniu porównała odczyt Postępu z utrwalonym S9. |
| Widoki standardowe | **PASS** potwierdzono dostępność ośmiu widoków w PL i EN oraz zapis rzeczywistych zrzutów. Szczegóły dnia zostały ponownie uchwycone z rewizji `05f43db` po zmianie ikony wykonania. |
| Wariant kompaktowy | **PASS** kalendarz przełącza się na pionową listę przy 320 dp / 200%. Sprawdzono rzeczywisty render daty, informacji o korekcie i CTA w PL i EN. |
| Zachowanie miesiąca | **PASS** po zmianie zakładki, retapie oraz zakończeniu procesu w tle i powrocie z listy ostatnich aplikacji. Nowy PID i zachowany miesiąc styczeń 2027 potwierdziły odtworzenie kontekstu. |
| Powroty w nawigacji | **PASS** powrót ze szczegółów dnia odtworzył miesiąc. Otworzenie S9 z przefiltrowanego archiwum i powrót zachowały filtr Czytanie. |
| Korekta offline | **PASS**. Tryb samolotowy, korekta niepowodzenia sprzed resetu na wykonanie, stan pełnego sukcesu, wkład okresu 0 pkt, saldo 80 pkt i zachowany wpis RESET w historii. |

Wczesne uruchomienia wykryły formatowanie i złożoność źródeł, import JUnit 4 w teście JVM oraz awarię analizatora lint przy odwiedzaniu nowych deklaracji. Po dostosowaniu importów do Jupiter i rozłożeniu deklaracji na pliki kontrole przeszły bez zmieniania konfiguracji lint. Początkowa próba retapu używała wywołania akcji semantycznej na już wybranej zakładce. Ponowna próba użyła fizycznego dotknięcia zakładki. Oddzielny start z intencją launchera otworzył Główną. Stan istniejącego zadania został odtworzony po wejściu z listy ostatnich aplikacji.

**NOT RUN** pełna regresja instrumentacji DEV pozostaje checkpointem przed scaleniem. Szczegółowy TalkBack pozostaje w audycie MVP zgodnie ze strategią. Pełne przebiegi PROD i macierz API 26/36/37 pozostają kontrolami integracyjnymi i wydaniowymi. Zmiana korzysta z istniejącej powłoki i nie zmienia konfiguracji wariantów. Zakres projektu obejmuje jedną powłokę nawigacji z działaniami kontekstowymi. Na API 35 wykonano zrzuty z gestami i dodatkowy zrzut z nawigacją trzyprzyciskową.

## Poprawki po odbiorze wizualnym Draft PR #85

Zrzuty do odbioru pochodzą z układu wprowadzonego do `3587f20`. Pasek zakładek wykorzystuje rzeczywistą szerokość etykiet w skali systemowej. Podpis miesiąca przechodzi do osobnego wiersza, gdy szerokość z przyciskami jest niewystarczająca. Standardowy układ zachowuje dotychczasowe odstępy. Karty Postępu wyróżniają liczniki, wartości punktowe i statusy, a pusty stan łączy istniejącą ikonę kalendarza z istniejącą ikoną rośliny. Archiwum dobiera istniejące ilustracje według harmonogramu cyklu. Warstwa prezentacji korzysta z istniejącego schematu Room oraz kanonicznych danych ledgera i rozliczeń.

Ryzyko dotyczy wspólnej nawigacji Home, Progress i Jive, przepełnienia tekstu w PL/EN oraz dostępności informacji i akcji po przeorganizowaniu wierszy. Pokrycie obejmuje pomiar linii tekstu w Compose i rzeczywiste rendery DEV API 35 na emulatorze `Jivana_JIV82_API35`.

| Kontrola | Wynik |
| --- | --- |
| Kontrole jakości i build | **PASS** dla `:app:ktlintCheck`, `:app:detekt`, `:app:lintDevDebug`, `:app:assembleDevDebug`, `:app:assembleDevDebugAndroidTest`. |
| JVM | **PASS**, 494/494 w `:app:testDevDebugUnitTest`. |
| Instrumentacja celowana | **PASS**, 23/23 na `bf9061c`, API 35, DEV, zwykłe dane i zegar urządzenia. Uruchomiono `ProgressLayoutTest`, `MainNavigationTest`, `NavigationEvidenceTest`, `NavigationRecreationTest`, `JiveScreenTest` i `CycleSummaryScreenTest`. Na `2f148d5` ponownie przeszedł test układu 1/1. Ostateczne angielskie brzmienie „Done” w `3587f20` sprawdzono na rzeczywistym renderze. |
| Weryfikacja wspólnej rewizji | **PASS**, 8/8 wykonań na emulatorze API 35. Rozszerzony `NavigationEvidenceTest` sprawdził etykiety na Home, Progress i Jive, a `ProgressMonthLayoutTest` nazwę miesiąca. Oba testy przeszły w PL i EN przy 411 dp / 100% oraz 320 dp / 200%. Analiza statyczna, buildy DEV i 494 testy JVM przeszły na tej samej rewizji. |
| Łamanie etykiet | **PASS**. Test układu sprawdził pojedynczą linię dla każdej etykiety zakładki i granice słów w nagłówku miesiąca w PL/EN przy 411 dp / 100% oraz 320 dp / 200%. |
| Wspólna nawigacja | **PASS**. Przy 411 dp / 100% porównanie pikseli wnętrza paska zakładek przed i po dało identyczny wynik na Home, Progress i Jive w PL i EN. Przy 320 dp / 200% zrzuty pokazują pełne etykiety na wszystkich trzech ekranach. |
| Akcje archiwum | **PASS**. Na finalnym APK zweryfikowano oba przejścia z archiwum i powrót z podsumowania S9 oraz z historii cyklu. |
| Kontrast kwot | **PASS**. Próbki z rzeczywistego renderu PL przy 411 dp dały 5,59:1 dla dodatniej kwoty i 5,61:1 dla kwoty resetu. |
| Dowody wizualne | Zestaw 42 nowych zrzutów bazowych i 58 aktualnych zrzutów uzupełnia poprzednią galerię. Porównania pokrywają osiem widoków Postępu oraz wspólną nawigację w PL i EN przy obu rozmiarach. |

Pierwsze uruchomienie analizy wykryło formatowanie i długość funkcji historii punktów. Przeniesienie kodu podczas tego uruchomienia przerwało pierwszy przebieg lint. Ponowne przebiegi na ustalonym układzie plików zakończyły się powodzeniem przy tej samej konfiguracji kontroli. Wspólna rewizja zachowuje historię równoległych commitów i ich dodatkowe testy, a układ ekranów odpowiada zrzutom po poprawkach.

Szczegółowy TalkBack pozostaje do końcowego audytu MVP. Pełną regresję DEV zaplanowano po akceptacji wizualnej. [Porównania i aktualne zrzuty](../product/screenshots/jiv-82-api35/review/README.md).

## Akceptacja wizualna właściciela

Właściciel zaakceptował wygląd sekcji Postęp po wdrożeniu sześciu poprawek w rewizji `b329666`. Odbiór dotyczy interfejsu przedstawionego w [galerii przed i po](../product/screenshots/jiv-82-api35/review/README.md). Decyzja o scaleniu pozostaje po stronie właściciela.

## Końcowy przegląd kodu

Przegląd rewizji `b329666` względem [PROGRESS_SPEC.md](../product/PROGRESS_SPEC.md), decyzji P1–P7 oraz [kryteriów JIV-82](https://linear.app/jivana/issue/JIV-82/show-habit-calendar-and-statistics).

| Obszar | Sprawdzenie |
| --- | --- |
| Daty, wyniki i izolacja cykli | `RoomHabitProgressRepository` pobiera faktyczne daty, okresy, saldo i zdarzenia oddzielnie dla wybranego `cycleId` w jednym odczycie transakcyjnym. `ReadProgressHistory` klasyfikuje zapis dnia niezależnie od wyniku tygodnia i odtwarza brakujący neutralny tydzień wyłącznie z kalendarza pauz. Widok tygodnia używa zapisanego progu dla liczby aktywnych dni. |
| Skuteczność, serie i profil | `CalculateProgressStatisticsUseCase` uwzględnia zamknięte zobowiązania przed Skip. Sukces warunkowy zachowuje serię regularności bez wydłużenia. Niepowodzenie ją przerywa, a brak mianownika pozostaje odrębny od 0%. Miejsca na nawyki pochodzą ze snapshotu całego profilu. |
| Korekty, punkty i finalizacja | Korekta korzysta z istniejącego przypadku użycia i walidacji. Historia czyta zdarzenia według sekwencji ledgera, w tym zapisany RESET. Zakończony cykl korzysta z utrwalonego wyniku i historycznego podsumowania S9. |
| Stan i integracja | Identyfikatory nawyku i cyklu trafiają do `SavedStateHandle`, miesiąc i data do zapamiętanego stanu widoku, a archiwum trzyma własny filtr. Powłoka pozostaje wspólna dla Home, Postępu i Jive. Diff względem `develop` nie zmienia schematu Room ani ekranów i zasobów onboardingu. |

## Pełna regresja DEV po akceptacji

Testowane APK odpowiadają rewizji `b329666`. Emulator `Jivana_JIV82_API35` uruchomił wariant `devDebug` na API 35 przy 411 dp / 100% tekstu. Preflight w panelu DEV Test Lab potwierdził **Normal DEV data** oraz **Device time**. Przebieg AndroidJUnitRunner wykonano bez filtra klas i metod. Testy `LabStoreTest` używają własnej, izolowanej bazy i zegara.

| Kontrola | Wynik |
| --- | --- |
| Pełna instrumentacja DEV | **PASS**, 225/225, 243,1 s. Obejmuje 14 testów migracji Room, 8 testów izolowanego LAB oraz testy cykli, korekt i punktów. |
| Home, Jive i wspólna nawigacja | **PASS**. W pełnym przebiegu przeszło 16 testów z pakietu Home, 11 z pakietu ekranu Jive i 11 z pakietu nawigacji. Pokrycie obejmuje przełączanie zakładek, powroty ze szczegółów i ustawień, odtworzenie kontekstu oraz etykiety Postępu. |
| Onboarding | **PASS**, 5 testów repozytorium i scenariusze nawigacji z ponownym otwarciem wprowadzenia. Na zainstalowanym APK przejście od Jive przez ustawienia, wszystkie cztery plansze i powrót do Jive oraz Home także przeszło. |
| GitHub CI dla kodu | **PASS**. Analiza statyczna, 494 testy jednostkowe DEV i budowanie APK przeszły na tej samej rewizji. [Przebieg Android CI](https://github.com/jaskotel1/jivana-app/actions/runs/52547605324). |

Pierwsze sprawdzenie przejścia oczekiwało pustego ekranu Postęp, a po instrumentacji poprawnie pojawiło się archiwum z danymi testowymi. Powtórzenie przy tej samej bazie zakończyło się powodzeniem.

**NOT RUN** szczegółowy TalkBack pozostaje do audytu MVP. Pełny przebieg PROD i dodatkowe wersje Androida pozostają w macierzy wydaniowej, ponieważ w tym kroku zmieniła się wyłącznie dokumentacja. Wniosek z przeglądu i regresji DEV: można przekazać PR #85 do końcowego przeglądu. Scalenie wymaga decyzji właściciela.
