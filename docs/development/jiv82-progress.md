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
