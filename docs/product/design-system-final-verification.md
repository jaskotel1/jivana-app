# JIV-102 — końcowa weryfikacja kompatybilności

## Aktualizacja po zatwierdzeniu wyjątku API 35

Użytkownik zatwierdził ciemny podkład tylko dla **API 35 + ciemny system + trzy przyciski**.
Zaimplementowano go w natywnej obsłudze okna, bez zmiany jasnego motywu, tokenów, komponentów,
Jive’a i domeny. Nie wyłączono edge-to-edge. [Przyczyna, decyzja i porównanie przed/po](system-navigation-api35.md).

| Kontrola po poprawce | Wynik |
| --- | --- |
| Paski API 26 — dostępne ustawienia night mode / trzy przyciski | **2/2 PASS** |
| Paski API 35 — Light/Dark × gesty/trzy przyciski | **4/4 PASS** |
| Paski API 36 — Light/Dark × gesty/trzy przyciski | **4/4 PASS** |
| Paski API 37.1 — Light/Dark × gesty/trzy przyciski, 320 dp | **4/4 PASS** |
| Zmiany ustawień podczas działania procesu, API 26/35/36/37 | **PASS**; 3 stany na API 26 i po 5 na pozostałych |
| Pełna regresja Android DEV na API 35 | **129/129 PASS**, w tym Jive i animacje |
| PROD na API 35 — komponenty, paski, live changes, przebieg, brak Playground | **7/7 PASS** |
| Formularz i klawiatura API 35, rzeczywiste 200% tekstu i 320 dp | **5/5 PASS** |
| Chroniony pasek API 35, 200% i 320 dp | **PASS**, kontrast **8,59:1** |
| API 37, 320 dp: fixtures PL/EN 1×/1,3×/2× + regresja pomiaru pikseli | **5/5 PASS** (3 fixtures + 2 pomiaru) |
| Jednostkowe DEV / PROD | **434/434 + 434/434 PASS** |
| qualityCheck i DEV/PROD debug/release | **PASS** |

Pomiary i rendery: [API 26](screenshots/2026-12-13-jiv102-api35-fix/api26),
[API 35](screenshots/2026-12-13-jiv102-api35-fix/api35),
[API 36](screenshots/2026-12-13-jiv102-api35-fix/api36),
[API 37](screenshots/2026-12-13-jiv102-api35-fix/api37).
Na API 35 kontrast nawigacji wzrósł z **1,61:1** do **8,59:1**, status bar pozostaje kremowy.
W pozostałych konfiguracjach nawigacja zachowuje #FFF8EF; próg kontrastu oznaczeń wynosi co najmniej 3:1.

Regresję API 37 przeniesiono na izolowany `Jivana_API37` (Pixel 7, port 5562, ten sam oficjalny
obraz 37.1 r7), ponieważ wcześniejszy emulator przestał być dostępny. Pierwsze uruchomienie fixtures
zakończył Android z powodu LOW_MEMORY. Wprowadzono zwalnianie zapisanych bitmap testowych.
Pierwszy rozszerzony pomiar błędnie wybierał zielone wypełnienie ładowanego akumulatora jako
kolor oznaczeń status bar. Pomiar monochromatycznego tintu odróżnia teraz takie semantyczne
wypełnienie; pomiar nawigacji pozostaje bez tego filtra. Dodano regresję zachowującą wykrywanie
pierwotnego zbyt jasnego koloru #C5C6D0. Nie zmieniano baterii ani ustawień w celu ukrycia błędu.

GitHub CI i gotowość do review są potwierdzane w PR #51 dla końcowego commita.
JIV-102 pozostaje In Review. TalkBack nadal jest pominięty na wcześniejsze polecenie użytkownika.

## Historyczny audyt przed poprawką

Data: 2026-12-13. Kontynuacja PR #51 na `feature/JIV-102-playful-cozy-design-system`.
Zakres produktu, renderer Jive’a, assety, animacje i reguły domenowe nie zostały zmienione.
Aktualizacja AGP 9.3.1 → 9.3.3 została osobno zatwierdzona przez użytkownika podczas audytu.

## Środowisko i odtwarzanie

Windows, WHPX, Android Emulator 36.6.11, renderowanie SwiftShader, x86_64.
Nowe AVD utworzono wyłącznie do testów. Oficjalne obrazy pobrano z Google przez SDK Manager;
nie zmieniano minSdk 26, targetSdk 36 ani compileSdk 36.1.

| AVD / port | Obraz i rewizja | Ekran / pamięć |
| --- | --- | --- |
| Jivana_API26 / 5556 | android-26/google_apis/x86_64, r16 | Pixel 2, 1080 × 1920, 420 dpi, 1536 MB |
| Jivana_API35 / 5558 | android-35/google_apis_playstore/x86_64, r9 | Pixel 7, 1080 × 2400, 420 dpi, 2048 MB |
| Jivana_API36 / 5560 | android-36/google_apis/x86_64, r7 | Pixel 7, 1080 × 2400, 420 dpi, 2048 MB |
| Pixel_7 / 5554 | android-37.1/google_apis_playstore_ps16k/x86_64, r7 | 420 dpi; regresja przy oknie 840 × 1680, czyli 320 dp |

Przełączanie systemu: `adb -s SERIAL shell cmd uimode night no` / `yes`.
Przełączanie nawigacji od API 29: `cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural`
albo `.threebutton`. API 26 obsługuje trzy przyciski; gesty nie są dostępne na tej platformie.
Rozmiar tekstu zmieniano systemowo przez `settings put system font_scale 2.0`, następnie przywracano `1.0`.
Ustawienia systemu i rozmiar istniejącego emulatora API 37 przywrócono.

Testy uruchamiano z APK DEV/PROD debug przez `am instrument -w`, aby zachować zrzuty przed
odinstalowaniem aplikacji. Runner: `androidx.test.runner.AndroidJUnitRunner`.
`SystemBarsTest` przyjmuje `expectedApi`, `expectedNight` i `barsCase` — niewłaściwy emulator
lub tryb powoduje błąd. Dowody trafiają do `getExternalFilesDir(null)/jiv102`.

## Testy i zmiany w testach

- `CompatibilityJourneyTest` przechodzi przez rzeczywiste Home, katalog, formularz, walidację pustej nazwy,
  wpisanie tekstu przy otwartej klawiaturze i anulowanie bez zapisania nawyku. Zapisuje render przy 1× i 2×.
- `DesignSystemTest`: fixtures 17 komponentów, PL/EN, skale 1×/1,3×/2×, minimalny dotyk 48 dp,
  brak ellipsis i przepełnienia wysokości, selected/disabled/busy, kontrast pressed, dialogi i fokus klawiatury.
- `SystemBarsTest` mierzy piksele po renderowaniu. Pomija wycięcie aparatu oraz boczne 60 px;
  wymaga ponad 65% dokładnego kremu #FFF8EF i co najmniej 20 pikseli oznaczeń o kontraście ≥3:1
  osobno w status bar i navigation bar. Czarna kamera nie może już fałszywie zaliczyć oznaczeń status bar.
  Raport zapisuje fingerprint, API, rozdzielczość, gęstość, fontScale, night i insets, także przy błędzie.
- Zegar Compose w teście pasków jest kontrolowany przez regułę Compose. Usunięto możliwość
  nieograniczonego oczekiwania `startActivitySync`/idle podczas ciągłego rysowania Jive’a.
- Dwa starsze testy Playground używały `performScrollTo` przy wstrzymanym zegarze i zawieszały się
  na API 26. Korzystają teraz z istniejącego helpera `ScrollBy` + jawne przesunięcie zegara.
  Asercje wyboru, obraz postaci, stroje, fazy i przejścia animacji pozostają sprawdzane.

Pełna regresja DEV po tych poprawkach: **128/128 PASS na API 26 i 128/128 PASS na API 35**.
Pierwsze wykonanie API 26 miało dwa timeouty powyższych fixtures; nie jest raportowane jako PASS.
Testy jednostkowe: **432 DEV + 432 PROD PASS**. `qualityCheck` oraz wszystkie cztery buildy
DEV/PROD debug/release: **PASS na AGP 9.3.3**.

## Rzeczywisty kontrast — niepowodzenie API 35 przed poprawką

Na API 26 oba ustawienia systemowego night mode przechodzą pomiar z trzema przyciskami.
Na API 35 przechodzą Light + gesty, Light + trzy przyciski oraz Dark + gesty.
**Dark + trzy przyciski: FAIL**, również po pełnym restarcie i kontroli ukończenia bootowania.
Kremowe tło pozostaje prawidłowe, ale przyciski systemowe są zbyt jasne; liczba pikseli
oznaczeń nawigacji o kontraście ≥3:1 wynosi 0. Tego przypadku nie zaliczamy na podstawie flag.

Odczyt aktywnego okna potwierdza `LIGHT_STATUS_BARS LIGHT_NAVIGATION_BARS`, a LightBarController
potwierdza `mNavigationLight=true` i `mDarkIntensity=1.0`. Pasek `Taskbar` jest własnością
`com.google.android.apps.nexuslauncher`. To wskazuje na rozbieżność renderowania po stronie
Pixel Launcher/SystemUI w tym obrazie; nie dowodzi jeszcze naprawy ani pełnej przyczyny.
Próby wymuszenia koloru paska i aplikacyjnego trybu jasnego nie usunęły błędu i zostały wycofane.
Nie zmieniono palety, nie dodano ciemnego scrimu ani ustawień emulatora obchodzących pomiar.

Macierz API 37: **4/4 PASS**, z nowym wykluczeniem wycięcia aparatu; fixtures: **3/3 PASS**.
API 36: **8/8 PASS** (rzeczywisty przebieg, DesignSystemTest i formularz), **5/5 PASS** przy
systemowym tekście 200% oraz **4/4 PASS** macierzy pasków. Nie zastępuje to niepowodzenia API 35.

## Wyniki i dowody sprzed zatwierdzonego wyjątku

| Kontrola | API 26 | API 35 | API 36 | API 37 |
| --- | --- | --- | --- | --- |
| Pełna regresja DEV | [128/128 PASS](screenshots/2026-12-13-jiv102-final/api26/api26-full-dev-final.txt) | [128/128 PASS](screenshots/2026-12-13-jiv102-final/api35/api35-full-dev-final.txt) | zestaw ukierunkowany 8/8 PASS | wcześniejsza regresja 127/127 PASS; teraz fixtures 3/3 PASS |
| PROD: komponenty, paski, rzeczywisty przebieg, brak Playground | [6/6 PASS](screenshots/2026-12-13-jiv102-final/api26/api26-prod-final.txt) | [6/6 PASS](screenshots/2026-12-13-jiv102-final/api35/api35-prod-final.txt) | nie powtarzano PROD | wcześniejszy zestaw 5/5 PASS |
| Rzeczywisty formularz i klawiatura, font_scale=2 | [5/5 PASS](screenshots/2026-12-13-jiv102-final/api26/api26-font2-final.txt) | [5/5 PASS](screenshots/2026-12-13-jiv102-final/api35/api35-font2-final.txt) | [5/5 PASS](screenshots/2026-12-13-jiv102-final/api36/api36-font2.txt) | wcześniejszy zestaw PASS |

Pełna regresja obejmuje migracje Room, punktację, cykle, Pause/Skip, zachowanie draftu i rekreację
Activity, stany Home oraz rzeczywiste renderowanie i animacje Jive’a. Nie deklarujemy pełnej
regresji DEV ani PROD na API 36: [log ukierunkowanych 8 testów](screenshots/2026-12-13-jiv102-final/api36/api36-focused-dev.txt).
Wcześniejszy jednorazowy błąd kliknięcia powrotu do katalogu przy dużym tekście API 35 nie
powtórzył się w końcowych 5/5 testach; nowy test przebiegu również przechodzi przy 1× i 2×.

| System / nawigacja | API 26 | API 35 | API 36 | API 37 |
| --- | --- | --- | --- | --- |
| Light / gesty | brak obsługi gestów | [PASS](screenshots/2026-12-13-jiv102-final/api35/api35_no_gestural.png) | [PASS](screenshots/2026-12-13-jiv102-final/api36/api36_no_gestural.png) | [PASS](screenshots/2026-12-13-jiv102-final/api37/api37_no_gestural.png) |
| Light / trzy przyciski | [PASS](screenshots/2026-12-13-jiv102-final/api26/api26_no_threebutton.png) | [PASS](screenshots/2026-12-13-jiv102-final/api35/api35_no_threebutton.png) | [PASS](screenshots/2026-12-13-jiv102-final/api36/api36_no_threebutton.png) | [PASS](screenshots/2026-12-13-jiv102-final/api37/api37_no_threebutton.png) |
| Dark / gesty | brak obsługi gestów | [PASS](screenshots/2026-12-13-jiv102-final/api35/api35_yes_gestural.png) | [PASS](screenshots/2026-12-13-jiv102-final/api36/api36_yes_gestural.png) | [PASS](screenshots/2026-12-13-jiv102-final/api37/api37_yes_gestural.png) |
| Dark / trzy przyciski | [PASS](screenshots/2026-12-13-jiv102-final/api26/api26_yes_threebutton.png) | [FAIL](screenshots/2026-12-13-jiv102-final/api35/api35_yes_threebutton.png) | [PASS](screenshots/2026-12-13-jiv102-final/api36/api36_yes_threebutton.png) | [PASS](screenshots/2026-12-13-jiv102-final/api37/api37_yes_threebutton.png) |

Każdemu zrzutowi pasków towarzyszy plik `.txt` o tej samej nazwie z pomiarem. Przykłady:
[niepowodzenie API 35](screenshots/2026-12-13-jiv102-final/api35/api35_yes_threebutton.txt),
[zaliczony odpowiednik API 36](screenshots/2026-12-13-jiv102-final/api36/api36_yes_threebutton.txt).
[Log asercji](screenshots/2026-12-13-jiv102-final/api35/api35_yes_threebutton-final-test.txt),
[aktywny LightBarController](screenshots/2026-12-13-jiv102-final/api35/systemui-active.txt)
i [właściciel Taskbar](screenshots/2026-12-13-jiv102-final/api35/taskbar-owner.txt) dokumentują rozbieżność API 35.
W API 36 udział kremu to 97,0–97,1% status bar i 95,3–96,3% navigation bar; odpowiednio
ponad 2300 i ponad 2800 pikseli oznaczeń spełnia próg kontrastu.

Rzeczywiste ekrany przy 200%: [Home API 26](screenshots/2026-12-13-jiv102-final/api26/home_font2.0.png),
[katalog API 35](screenshots/2026-12-13-jiv102-final/api35/catalog_font2.0.png),
[walidacja API 36](screenshots/2026-12-13-jiv102-final/api36/validation_keyboard_font2.0.png),
[formularz z klawiaturą API 35](screenshots/2026-12-13-jiv102-final/api35/form_keyboard_font2.0.png).
Zrzuty po przewinięciu pokazują działanie dostępnej akcji; treść wychodząca poza viewport pozostaje
osiągalna przewijaniem. Systemowy zegar Androida 8 przy 200% ma obcięty pionowo tekst w pasku
o stałej wysokości — nie deklarujemy poprawy tego renderu SystemUI przez komponenty Jivany.

## TalkBack — decyzja użytkownika

Użytkownik podczas audytu polecił: „olej te testy z talkBack”. Dalszy audyt został przerwany.
Na API 37 potwierdzono związanie rzeczywistej usługi TalkBack 17.0.0.889642762,
`touchExplorationEnabled=true`, `serviceHandlesDoubleTap=true` i wizualny fokus na Home.
Nie wykonano pełnego odsłuchu, przeglądu wszystkich ekranów i fixtures, kolejności odczytu,
powrotu fokusu po dialogu ani głównej akcji przez usługę. **Nie jest to wynik PASS.**
Audyt TalkBack wyłączono z dalszych prac w tym przebiegu na polecenie użytkownika.
Testy semantyki nie są deklarowane jako jego zamiennik. Usługę przywrócono do stanu wyłączonego.

## Granica akceptacji

JIV-102 pozostaje In Review. Nie wykonano merge ani JIV-130.
Wykryty przypadek API 35 został rozwiązany zatwierdzonym wyjątkiem opisanym na początku raportu.
Po zielonej końcowej regresji i CI PR może przejść do finalnego review zgodnie z poleceniem użytkownika.
JIV-130 może rozpocząć się dopiero po akceptacji i scaleniu JIV-102.
