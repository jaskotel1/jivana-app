# JIV-80 · Zakończenie cyklu

Implementacja rozpoczęta na `origin/develop` w rewizji `81b2db3`. Kontrakt stanowią zaakceptowane D1–D7, makiety JIV-107 z rewizji `8dee1e6` oraz przekazanie oprawy JIV-118. [Specyfikacja](../product/CYCLE_COMPLETION_PLAN.md) · [Makiety PL/EN](../product/design-references/cycle-completion-mockups/README.md) · [Oprawa](../product/design-references/jiv-118/README.md).

## Audyt domeny przed implementacją

| Obszar | Stan na bazie i wykorzystanie w JIV-80 |
| --- | --- |
| JIV-88 · tożsamość i pojemność | Room zapisuje jednego następcę źródłowego `cycleId` i potwierdzenie żądania w jednej transakcji. Następca korzysta z tego samego `habitId`, odrębnego ledgera i limitów aktualnych w chwili zapisu. S9 używa tej samej granicy startu co zapis, obejmującej zamknięte daty profilu. Osobny formularz tworzenia nadal weryfikuje pojemność w transakcji i ma własny token. Historia używa potwierdzonego `cycleId`. |
| JIV-57 · zamknięcie okresów | `HabitPeriodPersistence` zapisuje okresy, synchronizuje ledger i skutki porażek w tej samej transakcji, a potem zapisuje finalizację. Granica to dzień po 60. aktywnej dacie zgodnie z kalendarzem cyklu. WEEKLY_TARGET stosuje proporcjonalny próg i zamyka ostatni okres na końcu cyklu. S9 bierze okresy i finalne saldo z tych zapisów. |
| JIV-78 · niepowodzenia | Końcowa i najdłuższa seria niepowodzeń pochodzą z `CalculateFailureRecoveryUseCase`. Pełny sukces zeruje serię danego cyklu, a okres neutralny lub warunkowy zachowuje ją. Najdłuższa seria regularności korzysta z istniejącej projekcji okresów. Bieżące HIDDEN pochodzi ze wspólnego snapshotu Home, również gdy utrzymuje je inny cykl. |
| JIV-85 · Home | Zatwierdzony snapshot odróżnia finalizację od ukończenia wyprowadzonego z kalendarza. Wybrany nawyk otrzymuje akcję S9 dopiero po zapisie wyniku. S9 korzysta z tych samych grantów i potwierdzenia ich wyświetlenia oraz z istniejącej sceny, renderera i mierzonej chmurki. Zarchiwizowanie pozwala Home zastosować istniejący fallback. |
| JIV-131 · korekty | Uprawnienia i zakres korekty sprawdza istniejąca transakcja dla konkretnej pary `habitId` i `cycleId`. Zmiany po finalizacji są odrzucane. S9 ma własną bramkę dla archiwizacji zakończonego źródła, dzięki której stary ekran nigdy nie zarchiwizuje następcy. |
| JIV-132 · polityka cyklu | Stats pokazują wykorzystanie względem snapshotu limitów z zakończonego cyklu. Nowy cykl otrzymuje aktualny snapshot i zaczyna z niewykorzystanymi limitami. |

Brakującymi elementami były metadana oceny, wejście do wyniku, prezentacja i obsługa decyzji. Migracja Room 13→14 dodaje tabelę oceny z kluczem obcym do finalizacji. Pierwszy zapis oceny jest trwały. Zapis oceny, rozliczone okresy i ledger pozostają niezależne.

## Ryzyko i zakres weryfikacji

- **Dane i czas.** Zamknięcie daty, granica 60 aktywnych dni z pauzą, częściowy tydzień, pełny sukces względem obowiązków przed Pomiń, zakończenie z saldem zero i historia po ponownym otwarciu bazy. Testy `CycleContinuationRepositoryTest` i `HabitMigrationTest`.
- **Zapisy równoległe.** Pokrywające się żądania, odrzucony zapis potwierdzenia, spóźniona archiwizacja, zachowanie `habitId` i pusty ledger następcy. Dodanie nawyku i kontynuacja testowane w obu kolejnościach.
- **Nawigacja i render.** Home → S9 → data → potwierdzenie, własny formularz nawyku, powrót ze źródła oraz odczyt historyczny w Postępie. DEV API 35, standardowe i 320 dp / 200% w PL/EN. Podstawowe semantyki, dostępność akcji, przewijanie, widoczność Jive’a i rzeczywiste paski w zrzutach.
- **Zakres Postępu.** Lista zakończonych cykli zapewnia dostęp do konkretnego wyniku przez `cycleId`. Za pełny widok Postępu i jego pozostałe dane odpowiada JIV-82.

[Strategia Risk-Based Testing](testing-strategy.md).

## Wyniki weryfikacji

Pełną regresję uruchomiono dla `df780ad`. Rewizja `f089c14` zawęża zmianę po regresji do położenia tytułu na ekranach JIV-80 przy małej szerokości lub dużym tekście. Końcowe kontrole statyczne, JVM, buildy DEV i ponowną instrumentację zakresu UI wykonano dla `f089c14`.

| Kontrola | Wynik |
| --- | --- |
| `ktlintCheck`, `detekt`, `lintDevDebug`, oba APK DEV debug | **PASS**. Końcowy przebieg Gradle użył lokalnego cache i wrappera. Wcześniejszy lint wykrył brak polskich form `few` i `many`. Uzupełniono formy i ponowiono kontrolę. |
| `testDevDebugUnitTest` | **PASS**, 489 testów, 0 błędów, 0 pominiętych. |
| Ukierunkowana instrumentacja | Pierwszy przebieg **FAIL**, 22/23. Test Compose oczekiwał na bezczynność podczas działającej animacji Jive’a. Sprawdzenie zapisu i przycisków używa teraz stanu HIDDEN, a widoczny Jive jest sprawdzany na rzeczywistym renderze. Oba testy S9, migracja i scenariusze rozliczeń przeszły w poniższym nieprzefiltrowanym przebiegu. |
| Pełna instrumentacja DEV | **PASS**, 222/222, 371,769 s. `adb shell am instrument -w -r com.uniccomj.jivana.dev.test/androidx.test.runner.AndroidJUnitRunner` bez filtra na API 35. Emulator `Jivana_API35_411dp`, 1080 × 2400 px, 420 dpi, tekst 100%. Przed przebiegiem potwierdzono `Normal DEV data` i `Device time` na ekranie DEV Test Lab. |
| Układ po poprawce | **PASS**, 5/5 testów `CycleSummaryScreenTest` i `DesignSystemTest` na API 35. Pierwszy render polskiego tytułu przy 320 dp / 200% łamał ostatnią literę słowa w osobnym wierszu. Poprawka udostępnia tytułowi szerokość po prawej stronie przycisku Wstecz. Kod standardowego układu korzysta z tych samych wymiarów i wyrównania co w pełnej regresji. |
| Rzeczywista ścieżka użytkownika | **PASS** na syntetycznej bazie DEV API 35. Dodanie nawyku sprawdzono przed kontynuacją i po niej. Po zapisaniu oceny i następcy starszy cykl otwiera się w Postępie do odczytu. Po archiwizacji Home wybiera pierwszy dostępny nawyk. |
| Odtworzenie procesu | **PASS** na DEV API 35. Po wybraniu przyszłej daty przeniesiono aplikację w tło, zakończono jej proces i przywrócono istniejące zadanie z listy ostatnich aplikacji. PID zmienił się z 7500 na 8612. Formularz zachował datę 28 grudnia, którą następnie jawnie zatwierdzono. Wcześniejsza próba uruchomienia aplikacji przez nową intencję prowadziła do Home i nie stanowi dowodu odtworzenia zadania. |

[Rzeczywiste zrzuty z API 35](../product/screenshots/jiv-80-api35/README.md).

Szczegółowy TalkBack ma status **NOT RUN** zgodnie z bieżącą strategią i decyzją w JIV-80. Rutynowe PROD oraz API 26/36/37 mają status **NOT RUN**. Zmiana korzysta ze wspólnych źródeł i istniejącego właściciela nawigacji, a migracja dodaje tabelę i klucz obcy obsługiwane przez Room. Regresja wydania, środowisko produkcyjne i pełny audyt dostępności pozostają na bramce MVP.

## Poprawki do ponownego odbioru PR #84

Zakres to tytuł i status S9, znaczniki oceny i daty oraz polskie etykiety już obliczonych statystyk. Największe ryzyko to łamanie tytułu i dłuższych etykiet przy 320 dp / 200% oraz mylące zaznaczenie po powrocie z kalendarza. Węższy widok używa mniejszego stylu nagłówka i pionowych opcji oceny. Ocena i data korzystają z tej samej prezentacji jednokrotnego wyboru opartej na aktualnym stanie ekranu.

- **PASS** dla `ktlintCheck`, `detekt`, `lintDevDebug`, `assembleDevDebug` i `assembleDevDebugAndroidTest`. Pierwszy detekt wskazał złożoność funkcji ekranu po rozbudowaniu konfiguracji nagłówka. Wydzielenie kompozycji nagłówka usunęło ten błąd. Ponowny build pojedynczą sesją Gradle odtworzył także pliki wyjściowe po kolizji z wcześniejszą sesją na Windows.
- **PASS** dla 6 testów `CycleSummaryScreenTest` i `DesignSystemTest` na DEV API 35. Sprawdzono między innymi obecność tytułu i statusu, przejście z niezaznaczonej na zaznaczoną ocenę oraz przełączanie podświetlenia po potwierdzeniu późniejszej daty i powrocie do najwcześniejszej. Preflight potwierdził `Normal DEV data` i `Device time`.
- **PASS** dla renderu PL/EN na API 35 w układzie standardowym i 320 dp / 200%. Rozliczenia DAILY pokazują wszystkie trzy nowe polskie etykiety, a częściowy tydzień pokazuje wykorzystane pominięcia w obrębie tygodnia. Dla dat są zrzuty obu stanów wyboru. [Zrzuty do ponownego odbioru](../product/screenshots/jiv-80-api35/visual-refinements/README.md).

Pełna instrumentacja DEV, osobna instrumentacja migracji, PROD i dodatkowe wersje Androida mają w tym przebiegu status **NOT RUN** ze względu na zakres poprawek prezentacji i zasobów. Szczegółowy TalkBack należy do końcowego audytu MVP. Odbiór wizualny należy do właściciela.
