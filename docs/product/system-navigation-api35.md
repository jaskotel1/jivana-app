# JIV-102 — wyjątek kontrastu systemowej nawigacji API 35

## Decyzja produktowa — 2026-12-13

Po pokazaniu rzeczywistego renderu i pomiarów użytkownik zatwierdził ograniczony wyjątek.
Ciemny podkład jest dopuszczony **wyłącznie przy jednoczesnym API 35, ciemnym ustawieniu
systemowym i nawigacji trzema przyciskami**. Może zajmować tylko obszar systemowego paska.
W pozostałych konfiguracjach obowiązuje dotychczasowe kremowe tło i ciemne oznaczenia.
To nie jest Dark Theme aplikacji: Playful Cozy, tokeny, komponenty i treść pozostają jasne.

## Potwierdzona przyczyna

Badany oficjalny obraz: Android 15/API 35, Google Play x86_64 r9,
`google/sdk_gphone64_x86_64/emu64xa:15/AE3A.240806.036/12592187:user/release-keys`.
Pixel Launcher: `com.google.android.apps.nexuslauncher`, versionName 15, versionCode 907.
[SHA-256 badanego APK](screenshots/2026-12-13-jiv102-api35-fix/api35/launcher-apk-sha256.txt).
APK i jego pełny zdekompilowany kod nie są dodawane do repozytorium.

W chwili niezaliczonego renderu okno Jivany żądało `LIGHT_NAVIGATION_BARS`, SystemUI przekazywało
`darkIntensity=1`, a sam Launcher także miał `mTaskbarNavButtonDarkIntensity=1.0`.
Jednak `mOnTaskbarBackgroundNavButtonColorOverride=1.0` oraz mnożnik 1.0 zastępowały ten kolor
jasnym `mOnBackgroundIconColor` Launchera. `mBgTaskbar` i `mLastSetBackgroundAlpha` miały 1.0.
Przyciski należały do jego okna Taskbar, nie do widoków aplikacji.

Mechanizm potwierdzono w bytecode rzeczywiście zainstalowanego APK oficjalnym `apkanalyzer`,
zestawiając go z kodem AOSP Android 15:
[NavbarButtonsViewController — wybór i nadpisanie koloru](https://android.googlesource.com/platform/packages/apps/Launcher3/+/refs/tags/android-15.0.0_r1/quickstep/src/com/android/launcher3/taskbar/NavbarButtonsViewController.java),
[TaskbarDragLayerController — intensywność nadpisania zależna od tła](https://android.googlesource.com/platform/packages/apps/Launcher3/+/refs/tags/android-15.0.0_r1/quickstep/src/com/android/launcher3/taskbar/TaskbarDragLayerController.java).
[Stan Launchera podczas niepowodzenia](screenshots/2026-12-13-jiv102-api35-fix/api35/launcher-before-state.txt).

To konkretny błąd założenia o tle w tym Launcherze: jasny kolor przewidziany na jego ciemnej
powierzchni trafiał na przezroczysty obszar nad kremem aplikacji. Sama flaga okna była poprawna.
Nie zakładamy, że każdy Launcher/OEM API 35 ma ten błąd. Ponowne ustawianie tych samych flag
nie daje aplikacji kontroli nad wewnętrznym nadpisaniem koloru w uprzywilejowanym Launcherze.
Rozwiązanie chroni podkład pod rzeczywiście renderowanymi oznaczeniami, zamiast obchodzić pomiar.

Uruchomienie przez shell potrafiło pozostawić Launcher w innym stanie widoczności i dać
`mOnTaskbarBackgroundNavButtonColorOverride=0.0`. Dlatego poprawnego pojedynczego zrzutu z takiej
ścieżki nie uznano za rozwiązanie. Porównanie i regresja wykorzystują rzeczywistą MainActivity
oraz ten sam przypadek instrumentacji, który odtwarzał błąd.

## Implementacja

`SystemBars.kt` zachowuje edge-to-edge i dotychczasową konfigurację status bar.
`SystemNavigationProtection.kt` instaluje pomocniczy natywny widok tylko na API 35.
Nie przechwytuje dotyku ani fokusu i jest wyłączony z drzewa dostępności.

Przy każdym `onApplyWindowInsets` sprawdza systemowy night mode oraz przecięcie insetów
`navigationBars` i `tappableElement`. Inset status bar nie może włączyć wyjątku dla gestów.
Po spełnieniu trzech warunków maluje istniejącym kolorem `JivanaOnSurface` **#30243A** wyłącznie
prostokąty systemowej nawigacji i żąda jasnych oznaczeń. Obsługuje również boczny pasek.
Przy gestach lub jasnym systemie usuwa ochronę i przywraca ciemne oznaczenia na kremie.
Nie konsumuje insetów Compose i reaguje na ich zmianę bez ponownego uruchomienia procesu.

Nie ma nowego tokenu, przełącznika motywu, ekranu, dodatkowej biblioteki ani zmiany renderera,
assetów, animacji Jive’a czy logiki domenowej. Ciemna powierzchnia nie przykrywa treści aplikacji.

## Rzeczywiste porównanie przed/po

| Wariant API 35 Dark + trzy przyciski | Podkład | Dominujący kolor wnętrza oznaczeń | Kontrast |
| --- | --- | --- | --- |
| [Przed](screenshots/2026-12-13-jiv102-api35-fix/api35/api35_cream_before.png) | #FFF8EF | #C5C6D0 | **1,61:1 — FAIL** |
| [Po — kod produkcyjny](screenshots/2026-12-13-jiv102-api35-fix/api35/api35_after.png) | #30243A | #C5C6D0 | **8,59:1 — PASS** |
| [Po — tekst 200%, 320 dp](screenshots/2026-12-13-jiv102-api35-fix/api35/api35_font2_width320.png) | #30243A | #C5C6D0 | **8,59:1 — PASS** |

[Pomiar przed](screenshots/2026-12-13-jiv102-api35-fix/api35/api35_cream_before.txt),
[pomiar po](screenshots/2026-12-13-jiv102-api35-fix/api35/api35_after.txt),
[pomiar 200% / 320 dp](screenshots/2026-12-13-jiv102-api35-fix/api35/api35_font2_width320.txt).
Status bar zachowuje #FFF8EF i kontrast oznaczeń **5,66:1**. Test sprawdza także, że pas
8 px bezpośrednio nad dolnym insetem pozostaje kremowy — ochrona nie rozlewa się na ekran.

Pomiar opiera się na pikselach, nie tylko flagach. Pomija wycięcie aparatu i boczne 60 px,
ustala dominujący podkład oraz dominujący płaski kolor oznaczeń (minimum 20 pikseli), liczy
kontrast z rzeczywistej luminancji i wymaga co najmniej 3:1. Przy status bar kolorowe wypełnienie
akumulatora nie jest mylone z monochromatycznym tintem ikon/zegara; ten filtr nie dotyczy nawigacji.
Antyaliasowane krawędzie nie
zastępują pomiaru wnętrza oznaczeń. Raport zapisuje też gęstość, fontScale, night, insets i fingerprint.

## Regresja

Końcowe wyniki API 26/35/36/37, przełączania ustawień, testów i CI podaje aktualizowany
[raport weryfikacyjny](design-system-final-verification.md) oraz PR #51.
`SystemNavigationProtectionTest` sprawdza 48 kombinacji API 26–37 / night / przyciski oraz
oddzielnie gesty ze statusem, trzy przyciski, boczną nawigację i brak paska.
`SystemBarsLiveChangesTest` zmienia systemowe ustawienia w tym samym procesie, dopuszczając
zwykłą rekreację Activity przez Androida; mierzy każdy render i przywraca jasny tryb systemu.

PR jest przeznaczony do finalnego review po zielonej regresji i CI. JIV-102 pozostaje In Review.
Nie wykonujemy merge ani JIV-130, a finalna akceptacja nadal należy do użytkownika.
