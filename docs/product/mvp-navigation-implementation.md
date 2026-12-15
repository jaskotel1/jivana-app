# JIV-130 — implementacja nawigacji MVP

Implementacja realizuje [wariant A i kontrakt D08](mvp-navigation-variant-a.md).
Ekran startowy to Główna. Postęp i Jive są dostępne w dolnym pasku,
a widoczne Menu każdego korzenia otwiera Ustawienia. Postęp, Jive i Ustawienia
mają treść wejściową bez przykładowych danych i nieaktywnych akcji.
Docelowe treści pozostają w JIV-82, JIV-85, JIV-111 i JIV-114, a onboarding w JIV-109.

## Kontrakt integracyjny

| Wejście | Trasa | Właściciel zawartości |
| --- | --- | --- |
| Home | `home` | JIV-85 |
| Progress | `progress` | JIV-82 |
| Jive | `jive` | JIV-111 |
| Settings | `settings` | JIV-114 |
| Katalog i formularz | `habits/create` | Istniejący proces tworzenia |

Jeden kontroler Navigation Compose zapisuje stan poszczególnych sekcji. Aktywna
zakładka wynika z hierarchii aktualnego wpisu. Ponowne wybranie sekcji nie zmienia
stosu ani scrolla. Back z Postępu lub Jive wraca do Głównej. Settings jest zwykłą
trasą nad miejscem otwarcia. Układ źródła zachowuje rozmiary w trakcie przejścia,
aby nie ograniczyć zapamiętanego przewinięcia. Up z Settings bez źródła otwiera Home.

Formularz i katalog współdzielą ViewModel jednego wpisu oraz zapisany draft.
Powrót do katalogu zachowuje edycję, a całkowite wyjście z draftem wymaga decyzji
Zostań / Odrzuć. Zapis i odrzucenie czyszczą pola oraz kończą wpis.
Istniejąca blokada równoległego zapisu i token idempotencji są zachowane.
Playground nadal jest rejestrowany wyłącznie w DEV.

## Ryzyko i zakres weryfikacji

Najważniejsze ryzyka to utrata draftu lub scrolla, błędny powrót z Ustawień,
podwójny zapis, praca Jive’a poza Home i kontrast pasków systemowych.
Rekreacja Activity, przywrócenie procesu z innym PID oraz zimny start mają
osobne scenariusze. API 35 jest środowiskiem głównym. API 26, 36 i 37 pokrywają
ukierunkowaną zgodność nawigacji i pasków. Szczegóły doboru opisuje
[strategia testowania](../development/testing-strategy.md).

## Rzeczywiste zrzuty na API 35

Zrzuty pochodzą z Activity wariantu PROD. Przy 200% tekstu treść Home można przewinąć.

| Ekran | Polski | Angielski | Polski 320 dp / 200% | Angielski 320 dp / 200% |
| --- | --- | --- | --- | --- |
| Home | [PL](screenshots/2026-12-14-jiv130/standard/pl/home.png) | [EN](screenshots/2026-12-14-jiv130/standard/en/home.png) | [PL](screenshots/2026-12-14-jiv130/320dp-200pct/pl/home.png) | [EN](screenshots/2026-12-14-jiv130/320dp-200pct/en/home.png) |
| Progress | [PL](screenshots/2026-12-14-jiv130/standard/pl/progress.png) | [EN](screenshots/2026-12-14-jiv130/standard/en/progress.png) | [PL](screenshots/2026-12-14-jiv130/320dp-200pct/pl/progress.png) | [EN](screenshots/2026-12-14-jiv130/320dp-200pct/en/progress.png) |
| Jive | [PL](screenshots/2026-12-14-jiv130/standard/pl/jive.png) | [EN](screenshots/2026-12-14-jiv130/standard/en/jive.png) | [PL](screenshots/2026-12-14-jiv130/320dp-200pct/pl/jive.png) | [EN](screenshots/2026-12-14-jiv130/320dp-200pct/en/jive.png) |
| Menu | [PL](screenshots/2026-12-14-jiv130/standard/pl/menu.png) | [EN](screenshots/2026-12-14-jiv130/standard/en/menu.png) | [PL](screenshots/2026-12-14-jiv130/320dp-200pct/pl/menu.png) | [EN](screenshots/2026-12-14-jiv130/320dp-200pct/en/menu.png) |
| Settings | [PL](screenshots/2026-12-14-jiv130/standard/pl/settings.png) | [EN](screenshots/2026-12-14-jiv130/standard/en/settings.png) | [PL](screenshots/2026-12-14-jiv130/320dp-200pct/pl/settings.png) | [EN](screenshots/2026-12-14-jiv130/320dp-200pct/en/settings.png) |

## Wyniki

Kod końcowy: `b3a115f`. Dowody przeniesione z wcześniejszego przebiegu są
oznaczone poniżej.

- `qualityCheck`, testy jednostkowe DEV i PROD (po 437), buildy DEV/PROD debug
  i release oraz obie paczki instrumentacji przeszły dla końcowego zestawu zmian.
- Wcześniejsza regresja API 26 przeszła 10/10. Obejmowała nawigację, rekreację,
  formularz i dwa dostępne ustawienia motywu systemowego przy przyciskach.
- Pierwszy pełny przebieg API 35 z wyłączonym Wi-Fi i transmisją danych wykonał
  140 testów DEV (138 PASS, 2 FAIL) i 136 PROD (134 PASS, 2 FAIL). Dwa starsze
  testy formularza oczekiwały natychmiastowego opuszczenia katalogu po edycji.
  Skorygowane testy potwierdzają nowy dialog, powrót i brak zapisu. Na obu
  wariantach przeszło następnie wszystkich pięć przypadków formularza i
  katalogu oraz osiem przypadków nawigacji i odtwarzania Activity. Ostatni
  retest na `b3a115f` przeszedł 9/9 (Design System i nawigacja), a zapis zrzutów
  4/4 (oba języki i obie skale). Zielony pełny przebieg na końcowym zestawie
  pozostaje bramką przed scaleniem, poza tym ukierunkowanym retestem.
- Test ciemnego systemu i trzech przycisków na API 35 potwierdził kontrast
  **8,59:1** oraz zasięg ochrony ograniczony do insetu. Piksele nad insetem
  sprawdzono względem koloru powierzchni dolnego paska Playful Cozy, a wewnątrz
  insetu względem zatwierdzonego `#30243A`. Na tym pomiarze pasek stanu
  osiągnął **5,66:1**. [Zrzut](screenshots/2026-12-14-jiv130/jiv130-api35-dark-threebutton.png)
  i [pomiary](screenshots/2026-12-14-jiv130/jiv130-api35-dark-threebutton.txt).
- Ukierunkowana regresja API 36 i 37 przeszła po 9/9 dla nawigacji, rekreacji,
  Predictive Back na dispatcherze oraz czterech rzeczywiście renderowanych
  kombinacji pasków podczas zmian ustawień. Wyniki poprzedzają korektę odstępu
  etykiet w dolnej nawigacji. Ta korekta została zweryfikowana na API 35.
- Rekreacja Activity przeszła w instrumentacji. Osobna próba ADB potwierdziła
  śmierć i odtworzenie procesu dla Settings (3773 → 4060), formularza
  z draftem (4060 → 4370) oraz formularza po odrzuceniu starego draftu
  (4370 → 4694). Systemowy Back zamknął Menu. Zimny start wrócił do Home.
- Test przełączający Home, Progress i Jive 12 razy pokazał maksymalnie jednego
  aktywnego odbiorcę reakcji i zero poza Home. Testy klatek zegara i renderera
  przeszły w regresji. Surowe liczby instancji `JiveAnimator` po GC w czystym
  procesie wyniosły 1 na Home, 1 na Progress i 2 na Home po 20 cyklach.
  Pierwsza próba z dodatkową Activity pokazała ścieżki przez sloty Compose
  i pamięć semantyki Canvas. Powtórzenie z jednym procesem i odświeżonym drzewem
  dostępności dało 1 instancję na Home, 0 na Progress po pierwszym przejściu
  oraz po 10 i 20 cyklach, i 1 po powrocie do Home. W tym scenariuszu nie
  zaobserwowano narastania liczby instancji. Wynik dotyczy testowanego przejścia
  i nie jest pełnym profilem pamięci całej aplikacji.

Poza zakresem dowodów pozostaje audyt TalkBack, pominięty zgodnie z uzgodnionym
planem, oraz pełne zestawy instrumentalne na dodatkowych API. Przed wydaniem
pozostaje pełna macierz zgodności, w tym dostępność z rzeczywistą usługą.


## Akceptacja wizualna — 2026-12-15

Referencja została zapisana jako [oryginalny Playful Cozy](design-references/playful-cozy-approved.webp).
Powłoka ma biały pasek na pełną szerokość, lawendową kapsułę bez obramowania,
wektorowe ikony domu/słupków/serca, hamburger i strzałkę oraz zakotwiczone menu Ustawienia.
Ikony mają warianty konturowe i wypełnione, przyciski górnego paska mają cel dotyku 48 dp.

Weryfikacja obejmuje wyłącznie API 35, devDebug, 411 dp i tekst 100%.
Kompilacja i 7/7 testów nawigacji przeszły. Po synchronizacji animacji menu
ponowiony test pięciu zrzutów przeszedł 1/1. Pełne logi pozostają lokalnie
w app/build/jiv130-visual-*.log. Akceptacja wizualna właściciela pozostaje otwarta.

[Home](screenshots/2026-12-15-navigation/pl/home.png) ·
[Progress](screenshots/2026-12-15-navigation/pl/progress.png) ·
[Jive](screenshots/2026-12-15-navigation/pl/jive.png) ·
[Menu](screenshots/2026-12-15-navigation/pl/menu.png) ·
[Settings](screenshots/2026-12-15-navigation/pl/settings.png).

Pozostałe różnice względem grafiki obejmują płaskie wypełnienie ikon i kapsuły
z zatwierdzonej palety zamiast ilustracyjnych gradientów oraz systemowy krój
bezszeryfowy. Kształty wektorów są przybliżeniem konturów rastrowej referencji.
Treść ekranów pozostaje tymczasowa. Dalsze kryteria akceptacji obowiązują przed scaleniem.


### Korekta dolnego paska — do finalnej akceptacji

Kapsuła ma maksymalnie 88 dp szerokości i co najmniej 58 dp wysokości, z możliwością
wzrostu przy skalowaniu tekstu. Cała kolumna zakładki pozostaje klikalna.
Ikony mają 23 dp, etykiety 12 sp Medium, kolor etykiet #30243A,
nieaktywnych ikon #51445A i aktywnych #653B91. Tło kapsuły pozostaje #E9DBF8.
Kompilacja devDebug i ukierunkowany test przełączania/retap/Back 1/1 PASS na API 35.
[Zrzut Home, tekst 100%](screenshots/2026-12-15-navigation/pl/home-bottom-refined.png).
