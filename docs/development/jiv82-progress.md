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

## Dopracowanie wizualne — akceptacja zakresu 29.12.2026

Właściciel zaakceptował sześć zmian prezentacji po odbiorze pierwszych zrzutów.
Punktem odniesienia są cztery oryginalne plansze JIV-106 i rewizja
`15acf3f16633d33ab73c29ab5ee013b9aac76930`.

- Wskaźniki cyklu: większa wartość N/60 niż jednostka; symetryczne kolumny
  wykonań i punktów, z pionowym rozdzieleniem w standardowym układzie.
- Ledger i szczegóły dnia: wartości wyrównane do prawej, zielone dodatnie
  delty, pomarańczowe resety i wartości ujemne, neutralne zero. Znacznik
  ukończenia korzysta z istniejącego wektora zamiast znaku fontu.
- Archiwum i tygodnie: istniejące ilustracje zależne od harmonogramu,
  wyróżnione wyniki cykli, hierarchia licznika tygodnia i wierszy rozliczeń.
  Oba wejścia do historii i podsumowania pozostają dostępne.
- Statystyki: mocniejsza hierarchia wartości serii i karty globalnej.
- Pusty stan: większy zatwierdzony kalendarz onboardingu z osobną dekoracyjną
  siatką dni rysowaną przez Compose. Plik WebP pozostaje niezmieniony.
- Kompakt: zakładki otrzymują szerokość odpowiadającą mierzonej etykiecie,
  bez zmiany jej tekstu, stylu i skali; tytuł miesiąca ma pełną szerokość
  w osobnym wierszu. Standardowy pasek nawigacji pozostaje bez zmian.

Zakres zmian wyłącznie w prezentacji, zasobach tekstowych, testach UI
i dokumentacji. Nie zmieniono domeny, Room v14, ledgera ani reguł korekty.

| Weryfikacja nowej rewizji | Stan |
| --- | --- |
| Zakres zmian, `git diff --check`, zgodność kluczy i formatów zasobów PL/EN | PASS |
| Kontrast kolorów plakietek na obu końcach gradientów, obliczenie na płaskich kolorach | PASS: zielone 5,59–6,50:1, pomarańczowe 5,61–6,37:1 |
| ktlint, detekt, lint DEV, testy JVM, build DEV | Pierwsze CI (52543855355): FAIL detekt — trzy reguły organizacji kodu; pozostałe etapy nieukończone. Drugie CI (52544857280): detekt PASS; ktlint FAIL (trzy linie powyżej limitu). Po poprawie formatowania oczekuje na ponowne CI. Lokalnie NOT RUN (brak checkoutu z SDK) |
| Nowe asercje układu etykiet w `NavigationEvidenceTest` oraz `ProgressMonthLayoutTest` | NOT RUN: brak dostępnego SDK, ADB i emulatora |
| API 35: 411 dp / 100% oraz 320 dp / 200%, PL/EN, zrzuty, kontrast renderu, rzeczywiste cele dotykowe | NOT RUN: brak emulatora |
| Pełna regresja instrumentacji DEV | NOT RUN — po odbiorze wizualnym |
| Szczegółowy TalkBack | NOT RUN — końcowy audyt MVP |

Lokalne testy pierwszej rewizji pozostają historycznym wynikiem, nie dowodem
dla tej zmiany. Przed odbiorem odświeżyć galerię przy wskazanych konfiguracjach,
porównać wszystkie zmienione widoki oraz Home/Progress/Jive ze stanem przed
poprawkami. Nie zastępować rzeczywistych zrzutów renderami statycznymi.
