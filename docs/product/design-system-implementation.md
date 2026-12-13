# JIV-102 — Playful Cozy w Compose

Implementacja bazuje na zatwierdzonym JIV-101, obecnym na `develop` po PR #50 (`2f9abd1`). Gałąź: `feature/JIV-102-playful-cozy-design-system`. JIV-130 pozostaje osobnym zadaniem po akceptacji i scaleniu JIV-102.

**Aktualny raport akceptacyjny:** [końcowa weryfikacja API 26/35/36/37](design-system-final-verification.md).
API 35 ma zatwierdzony wyjątek: ciemny podkład wyłącznie w systemowej nawigacji przy API 35,
ciemnym systemie i trzech przyciskach. Kontrast po poprawce to 8,59:1; macierze API 35/36/37
przechodzą 4/4, API 26 2/2. [Przyczyna i dowody przed/po](system-navigation-api35.md).
TalkBack pominięto na późniejsze polecenie użytkownika; nie jest oznaczony jako PASS.

## Zakres i użycie

`core/ui/theme` definiuje jeden `lightColorScheme`, wszystkie role Material 3, typografię systemową, shapes i `JivanaSpacing`. Success i Warning używają par secondaryContainer/onSecondaryContainer oraz tertiaryContainer/onTertiaryContainer. Nie ma dynamicznej palety, Dark Theme ani ustawienia motywu.

Biblioteka w `core/ui/components` przyjmuje stan prezentacji i callbacki. Nie odczytuje bazy i nie oblicza punktów, cykli, Pause, Skip lub kondycji. Widoczne etykiety przekazuje konsument z zasobów Androida; wspólne etykiety mają PL/EN.

| Specyfikacja JIV-101 | Implementacja i kontrakt |
| --- | --- |
| PrimaryButton, SecondaryButton, DestructiveButton | `JivanaButtons.kt`: minimum 48 dp, tekst zawijany, jawne kolory disabled, blokada drugiego kliknięcia podczas busy, etykieta statusu i live region. Destructive jest używany przy potwierdzanej archiwizacji |
| TextField | `JivanaTextField`: trwała etykieta, pomoc/błąd, semantyka błędu, obrys i kształt 12 dp. Istniejący formularz kieruje fokus do pola nazwy po walidacji |
| FrequencySelector | Wiersze radio z semantyką wyboru, cel 1–7 zawijany w FlowRow. Walidacja wartości i zapis pozostają w istniejącej domenie |
| ConfirmationDialog | Kształt 24 dp, jawne skutki, tytuł z fokusem, pionowe akcje i przewijana treść. Dismiss/Back korzysta z callbacku anulowania; potwierdzenie jest oddzielne |
| HabitCard | Tytuł i slot na status oraz działania kontrolowane przez feature |
| CycleProgressCard | Licznik z etykietą, opis i pasek z semantyką zakresu. Nie wyprowadza samodzielnie stanu cyklu |
| WeeklyProgressCard | Wykonania, status i oddzielny slot szczegółów rozliczenia. Nie zamienia otwartego tygodnia w sukces |
| JiveConditionCard | Tytuł i slot na niezależne opisy/wiersze kondycji. Nie dodaje liczbowej ekonomii ani obietnic odzyskania |
| StatusChip | Informacyjna etykieta bez roli przycisku, cztery role kolorystyczne. Znaczenie zawsze wynika z tekstu |
| HabitCalendarDay | Pełna data i słowny status, wybór i obrys, minimum 48 dp. Ten sam element można układać w listę, gdy siatka się nie mieści; docelowy kalendarz należy do JIV-82 |
| BottomNavigationBar | Trzy wizualne elementy `MainTab.Home/Progress/Jive`, selected i callback, pełne etykiety i wzrost wysokości z tekstem. Bez tras lub stosów |
| AppTopBar | Rosnący z tekstem tytuł, widoczne Menu albo Wstecz, callback bez przypisanej trasy. Konsumuje status-bar inset; dolny pasek konsumuje navigation-bar inset |
| LoadingState, EmptyState, ErrorState | Komunikaty i prawdziwe callbacki, bez fikcyjnych danych. Live region dla ładowania i błędu; pojedyncza akcja w pustym stanie |

Home używa wspólnego pustego stanu, karty, przycisków i dialogów. Katalog i formularz używają przycisków, pól i selektora częstotliwości. Nie dodano ekranów, tras ani menu Settings. Komponenty przyszłych ekranów są sprawdzane wyłącznie w fixtures testów Android. Jive, jego renderer, geometria, paleta, assety i animacje są zachowane. Produkcja pokoju pozostaje w JIV-117.

## Paski systemowe — rzeczywisty render

`configureJivanaSystemBars` ustawia styl jasnego okna z ciemnymi oznaczeniami niezależnie od trybu systemu. Główny Scaffold maluje krem pod insetami; platformowy windowBackground ma ten sam kolor przed pierwszą klatką Compose. Zasób `windowLightNavigationBar` jest w values-v27, z konfiguracją runtime dla minSdk 26. Nie wyłączono edge-to-edge i nie zmieniono targetSdk.

Zatwierdzony później wyjątek API 35 / Dark / trzy przyciski rysuje #30243A tylko w insetach
systemowej nawigacji i żąda jasnych oznaczeń. Natywna ochrona reaguje na zmiany konfiguracji
i insetów, nie konsumuje ich i nie przechwytuje interakcji. Pozostałe warianty zachowują krem.

Pixel_7, Android 17 / API 37.1, x86_64, 420 dpi, okno 840 × 1680 px (320 dp). Cztery przypadki rzeczywistej `MainActivity`:

| Tryb systemu | Nawigacja | Dowód |
| --- | --- | --- |
| Jasny | Gesty | [Render](screenshots/2026-12-13-jiv102/no_gestural.png), [pomiar](screenshots/2026-12-13-jiv102/no_gestural.txt) |
| Jasny | Trzy przyciski | [Render](screenshots/2026-12-13-jiv102/no_threebutton.png), [pomiar](screenshots/2026-12-13-jiv102/no_threebutton.txt) |
| Ciemny | Gesty | [Render](screenshots/2026-12-13-jiv102/yes_gestural.png), [pomiar](screenshots/2026-12-13-jiv102/yes_gestural.txt) |
| Ciemny | Trzy przyciski | [Render](screenshots/2026-12-13-jiv102/yes_threebutton.png), [pomiar](screenshots/2026-12-13-jiv102/yes_threebutton.txt) |

`SystemBarsTest` sprawdza flagi okna, rzeczywiste ustawienie night mode oraz piksele zrzutu po ustabilizowaniu systemowego przejścia. Raport zapisuje rozmiar i insets oraz pary `(udział dokładnego #FFF8EF, liczba pikseli o kontraście co najmniej 3:1 wobec kremu)`. Pomija boczne 60 px. Nie traktuje antyaliasowanych krawędzi jako osobnego koloru oznaczenia i nie deklaruje kontrastu całej powierzchni na podstawie samej flagi Androida. To dowód regresji białych oznaczeń na jasnym tle ze zrzutu 23 na dostępnej platformie.

## Pierwotne wyniki weryfikacji — przed audytem kompatybilności

| Kontrola | Wynik |
| --- | --- |
| qualityCheck (ktlint, detekt, Android lint) | PASS |
| Testy jednostkowe DEV / PROD | 432/432 + 432/432 PASS, w tym progi kontrastu |
| Pełna regresja Android DEV | 127/127 PASS, w tym Room, Pause/Skip, formularz, nawigacja formularza, renderowanie i animacje Jive’a |
| Android PROD — DesignSystemTest, SystemBarsTest, ProdNavigationTest | 5/5 PASS; brak wejścia do DEV Playground |
| Fixtures PL/EN 1×/1,3×/2× przy rzeczywistej szerokości 320 dp | 3/3 testy PASS; minimalny dotyk 48 dp, wybór, tekst, disabled/busy i kontrast pressed |
| Rzeczywiste systemowe font_scale=2 — formularz i dialog | 5/5 PASS; przewijanie, walidacja, zachowanie draftu i blokada duplikatu zapisu |
| MainActivity: night no/yes × gesty/trzy przyciski | 4/4 PASS na API 37.1; zrzuty i pomiary powyżej |
| Buildy DEV/PROD debug i release | PASS; bez nowej zależności lub frameworka |

Przykłady wyłącznie z fixtures testowych, bez dodawania ekranów do aplikacji: [przyciski EN 2×](screenshots/2026-12-13-jiv102/buttons_en_font_2.png), [pola i wybór PL 2×](screenshots/2026-12-13-jiv102/inputs_pl_font_2.png), [dialog przy rzeczywistym systemowym tekście 2×](screenshots/2026-12-13-jiv102/dialog_system_font_2.png). Na zrzucie przewiniętej sekcji fragment treści na granicy viewportu może być zasłonięty przez pasek — cała sekcja pozostaje osiągalna przewijaniem. Systemowa czcionka i rozmiar okna po testach są przywrócone.

## Testy i granice dowodu

- `JivanaContrastTest`: kontrast tekstu na powierzchniach i kontenerach minimum 4,5:1; obrys/fokus na najciemniejszej jasnej powierzchni minimum 3:1.
- `DesignSystemTest`: PL/EN, skale 1×/1,3×/2×, szerokość 320 dp, wybór zakładek/radio, disabled/busy, anulowanie/potwierdzenie dialogu, fokus klawiatury i kontrast wciśniętego CTA. Wszystkie fixtures i przykładowe dane pozostają w androidTest.
- Pomiar tekstu dopuszcza do 1 fizycznego piksela różnicy wynikającej z zaokrąglenia szerokości akapitu; nie dopuszcza ellipsis ani przepełnienia wysokości. Przewijanie może częściowo zasłaniać element na brzegu viewportu; to nie jest obcięcie jego layoutu. Test celów dotyku mierzy pełny rozmiar węzła semantycznego, również poza viewportem.
- Screenshoty fixtures trafiają do `getExternalFilesDir(null)/jiv102/components`, a pasków do `jiv102/bars`. Można je pobrać przez ADB po bezpośrednim uruchomieniu instrumentacji. Gradle connected tests odinstalowuje pakiety po zakończeniu, więc przed odinstalowaniem należy zachować artefakty.

Pełne wyniki regresji i status PR są podane w opisie PR oraz JIV-102 w Linear. Kod domeny, DAO, repozytoria, schemat Room i źródła renderera nie są zmieniane.

**Stan po audycie:** oficjalne obrazy API 26, 35 i 36 zostały zainstalowane i sprawdzone.
Po zatwierdzeniu wyjątku pełna regresja DEV API 35: 129/129; PROD API 35: 7/7; formularz
200% / 320 dp: 5/5. Macierz pasków: API 26 2/2, API 35/36/37 po 4/4; przełączanie na żywo PASS.
Dowody i historię wykrytego błędu zawiera [raport końcowy](design-system-final-verification.md).
TalkBack pominięto na polecenie użytkownika; testy semantyki nie zastępują odsłuchu.
Fixtures nie są dowodem ukończenia JIV-82/85/111/114 ani nawigacji D08.
JIV-102 pozostaje In Review; po zielonym CI PR przechodzi do finalnego review. JIV-130 czeka na akceptację i merge.
