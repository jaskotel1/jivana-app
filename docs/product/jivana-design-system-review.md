# JIV-101 — Zatwierdzony materiał przeglądowy Design System

**APPROVED — właściciel produktu, Marek Janczak, 13 grudnia 2026 r.** [Formalny zapis akceptacji](jivana-design-system.md#formalna-akceptacja-i-przekazanie-do-implementacji--2026-12-13) obejmuje paletę, typografię, 17 komponentów, cztery kompozycje, zasady pokoju oraz pasków i dostępności. Weryfikacja działania w aplikacji pozostaje w zadaniach implementacyjnych.

Cztery specyfikacje kompozycyjne przedstawiają jeden jasny Playful Cozy. Do przeglądu służą konkretne role i wymiary z [palety i skal](jivana-design-system.md) oraz [biblioteki komponentów](jivana-design-system-components.md). Przykładowe dane ilustrują różne scenariusze i nie stanowią zapisu z jednej instalacji. [Plansza poglądowa w art direction](jivana-art-direction.md) pokazuje materiał referencyjny. Produkcja tła to JIV-117, a szczegółowe projekty ekranów pozostają w ich stories.

## Porównanie z aktualną aplikacją

| Ekran | Stan z audytu | Zatwierdzony projekt |
| --- | --- | --- |
| Home / Główna | Postać i panel zarządzania. Główna intencja nawyku ginie w akcjach zarządzania | Scena Jive’a i jedna główna akcja na karcie nawyku. Funkcje Pause, Skip i archiwizacja trafiają do „Zarządzaj”. „Wznów” przejmuje główne miejsce w pauzie |
| Progress / Postęp | Dane okresów istnieją, a widok konsumencki jest niedostępny | Czytelny cykl 60 aktywnych dni, zamknięte rozliczenia i punkty, odrębne wykonania dat oraz filtry archiwum. Bez procentu skuteczności przed decyzją |
| Jive | Jive na Home i demonstracja stanów w DEV | Ten sam renderer w pokoju. Nastrój, energia i senność z opisami. W ukryciu komunikat i powrót do działania |
| Create Habit / Dodaj nawyk | Katalog i formularz M3 z prostym wyborem i walidacją | Ujednolicone karty, pola, focus i selektor częstotliwości. Hierarchia zapisu i błędów czytelna także przy powiększeniu. Katalog i formularz zachowują istniejące kroki projektu |

Stan wyjściowy dokumentuje [inwentarz ekranów](screen-inventory.md). Obecny Material 3 używa scentralizowanego `lightColorScheme` z zielonym `primary`, `FontFamily.Default` oraz promieni 8/12/16 dp. `MainActivity` włącza edge-to-edge. Projekt wykorzystuje tę organizację, dodając fioletową akcję, wspólne semantyczne role i wymaganie jawnej ochrony jasnego tła pasków. [Zrzut porównawczy 23](screenshots/2026-12-10/23-system-dark-mode-app-still-light-pl.png).

## Cztery kompozycje referencyjne

Każdy korzeń ma kolejno pasek statusu, AppTopBar z menu, przewijaną kolumnę i BottomNavigationBar nad systemowym insetem. W tabeli kolejność czyta się od góry do dołu. Projekt obejmuje okna od 320 dp, a przy braku miejsca sekcje idą jedna pod drugą. Wartości i powrót są spójne z [wariantem A](mvp-navigation-variant-a.md).

### Home / Główna

| Pozycja | Kompozycja |
| --- | --- |
| Nagłówek | „Główna” i widoczne „Menu”. Kremowy pasek pod ciemnymi oznaczeniami systemowymi |
| Scena | Przytulny, brzoskwiniowy pokój z istniejącą postacią. Gdy ukrycie F4+ zastępuje postać, spokojny panel „Jive jest ukryty” z „O kondycji” nadal daje dostęp do wyjaśnienia |
| HabitCard | Przykład DAILY „Wypij szklankę wody”, „Dzień 17 z 60”, fioletowe „Wykonaj” i „Zarządzaj”. Po faktycznym zapisie widoczny stan „Wykonano”, „Zmień wykonanie” i +10 dopiero według rozliczenia. Tytuł i główna akcja mają pierwszeństwo przed dekoracją |
| Zmiana stanu | W pauzie zamiast wykonania „Wznów” i opis zatrzymania postępu. Przy późniejszej dacie startu „Zaczynamy [data]”. Bez nawyku „Dodaj nawyk”. Przy WEEKLY_TARGET dzień wykonania i licznik tygodnia są oddzielne |
| Zarządzanie | Pauza, Skip i archiwizacja według uprawnień, w dialogach z objaśnieniem. Nawyk wyświetla jeden bieżący cykl. Dialog archiwizacji zachowuje działanie pierwotnego przycisku za zamkniętym dialogiem |

### Progress / Postęp

| Pozycja | Kompozycja |
| --- | --- |
| Nagłówek | „Postęp”, widoczne menu, wybór cyklu i wejście do historii lub archiwum |
| CycleProgressCard i WeeklyProgressCard | Przykład WEEKLY_TARGET: „Dzień 24 z 60”, „Wykonania 3 z 3”, „Tydzień otwarty”. „100 punktów” pochodzi z dwóch wcześniej zamkniętych pełnych tygodni po +50. Zamknięty skrócony pełny tydzień również daje stałe +50. Wyniki warunkowe, neutralne Skip i pauza mają własne etykiety, bez standardowej nagrody |
| Kalendarz | Miesiąc, wybrana data, dni wykonane z symbolem i legenda. Zaznaczenie i status dnia mają osobne oznaczenia. „Dzień bez wpisu” podczas otwartego tygodnia nie oznacza porażki. Tygodniowy Skip pokazuje się przy okresie |
| Szczegóły | Na dopuszczonym dniu korekta z powrotem do tego samego cyklu, daty i przewinięcia. Archiwum pozostaje tylko do odczytu. Brak danych nie udaje zera. Po 60 aktywnych dniach rozróżnić finalizację i dostęp do podsumowania |

### Jive

| Pozycja | Kompozycja |
| --- | --- |
| Nagłówek | „Jive” i widoczne menu |
| Scena | Ten sam pokój i renderer, z miejscem na całą sylwetkę i aktywne animacje. Pokój nie niesie informacji o wyniku przez zmianę koloru |
| JiveConditionCard | Trzy osobne wiersze z ikoną i nazwą. Przykład: „Nastrój — dobry”, „Energia — niska”, „Senność — umiarkowana”. Komunikaty są jakościowe, bez nowego licznika |
| Ukrycie | Zachowana kompozycja tła i panel „Jive jest ukryty”. Lakoniczne wyjaśnienie i „Wróć do nawyku”. Brak sklepu i niezdefiniowanych nagród. Zmiana stanu jest oparta o rozliczenie, pauza i Resume nie odkrywają postaci automatycznie |

### Create Habit / Dodaj nawyk

| Pozycja | Kompozycja |
| --- | --- |
| Wejście i katalog | AppTopBar z Up. Katalog z kategoriami i „Własny nawyk”. Brak trafień daje wyczyszczenie filtrów lub własny nawyk. Korzeń dolnej nawigacji nie jest niezależnym punktem formularza |
| Formularz | Etykieta pola i opis, FrequencySelector DAILY/WEEKLY_TARGET, cel 1–7 dla tygodnia, data startu, fioletowe „Zapisz nawyk”. Formularz nie tworzy drugiego aktywnego nawyku |
| Walidacja | Błąd nazwy lub zakresu widoczny pod polem z fokusem. Przy klawiaturze formularz przewija się do pola, a akcja zapisu jest osiągalna. „Zapisywanie…” blokuje duplikat i ogłasza status |
| Powrót | Udany zapis wraca do Home. Back do katalogu zachowuje draft, a opuszczenie zmienionego formularza wymaga decyzji „Zostań / Odrzuć”. Niepewny wynik zapisu wymaga odczytu przed ponowieniem |

## Pokój i animowany renderer

| Parametr | Zatwierdzony projekt i warunki weryfikacji |
| --- | --- |
| Kadr i punkt osadzenia | Na Home pokój w szerokości kolumny, orientacyjnie proporcje 4:3 i maksymalna wysokość 280 dp. Pośrodku niezależny prostokąt renderera z jawnym punktem osadzenia na dywanie. Jive używa istniejącej przestrzeni projektowej 360 × 480 i skaluje się równomiernie wewnątrz tego prostokąta. Zmiana proporcji pokoju nie zmienia proporcji ani transformacji postaci |
| Obszar bezpieczny | Odrysować obwiednię wszystkich używanych póz i przejść na istniejącym rendererze. Zostawić co najmniej 16 dp pomiędzy obwiednią przy docelowej skali a granicą kadru lub rekwizytem. Przy braku miejsca zmniejszyć cały renderer równomiernie i przyciąć obrzeża tła. JIV-117 weryfikuje przyłożenie do rzeczywistego ruchu przed eksportem |
| Małe okno i powiększenie | Na wąskim ekranie priorytet ma główne działanie i opisy. Kadruj obrzeża pokoju i zachowaj zapas wokół postaci. Przy 1,3× i 2× scenę można zmniejszyć, a opis i przyciski zawijają się pod nią. Warstwy UI mają własne kontrastowe tło i nie wchodzą bezpośrednio na ilustrację |
| Ukrycie i jasny podkład | Grafika może zostać w tle bez renderowania postaci, a stan jest komunikowany na spokojnym panelu. Jeśli produkcyjna grafika jest niedostępna, jednolity kremowy podkład utrzymuje wszystkie akcje. Oba stany używają tego samego wariantu koloru |
| Przekazanie do JIV-117 | Warstwowe źródło sRGB, jeden wariant kolorystyczny, oznaczony punkt osadzenia, obwiednia ruchu, bezpieczne kadry, rozmiary eksportu i dowód czytelności. Brak tekstu w pliku. Zasady formatów i licencji są w [wymaganiach art direction](jivana-art-direction.md#6-wymagania-eksportu-dla-zadań-produkcyjnych) |

## Zatwierdzone decyzje właściciela

Wszystkie poniższe obszary zatwierdzono 13 grudnia 2026 r. Wysokość 280 dp i proporcje 4:3 są referencją, a pozycję oraz skalę postaci weryfikuje JIV-117 na rzeczywistych animacjach. Kontrast renderowanego UI i pasków Androida sprawdzają JIV-102/JIV-124.

| Obszar | Zatwierdzona decyzja | Dowód lub dalsza weryfikacja |
| --- | --- | --- |
| Paleta i kontrolki | Kremowe powierzchnie, fioletowy CTA, lawendowy wybór oraz brzoskwinia i zieleń jako role informacyjne. Archiwizacja ma osobny styl i jawne potwierdzenie | Zweryfikowane heksy i pary normalne oraz wciśnięte w specyfikacji. Przegląd czytelności całych komponowanych widoków |
| Typografia i rytm | Systemowy bezszeryfowy krój, 16 dp marginesu i 24 dp zaokrąglenia kart. Hierarchia liczników z jednostką i opisem | Porównać tekst polski i angielski, skalowanie 1,3× i 2× oraz kalendarz w wąskim oknie |
| Ekrany | Hierarchia i przykład kompozycji czterech ekranów, rozróżnienie bieżącego dnia i zamkniętego okresu oraz czytelny powrót | Sekcje powyżej i [JIV-99](mvp-journey-navigation.md). Kopia decyzji JIV-101 nie zatwierdza otwartego mianownika, cyklu ani osiągnięć |
| Pokój | Jedna brzoskwiniowa scena z brzegami do kadrowania i bez zmian postaci; pozycja Jive’a i sposób prezentacji ukrycia według kompozycji, z weryfikacją skali w JIV-117 | JIV-117 potwierdza zasięg poz i gotowe eksporty, a JIV-110 projektuje tekst i objaśnienie ukrycia |
| Paski i dostępność | Ciemne oznaczenia na jasnym podkładzie i matryca pomiaru dla obu ustawień Androida | Pomiar pikseli, TalkBack, fokus i zachowanie w realnych buildach należą do JIV-102/JIV-124 |

Właściciele ekranów korzystają z zatwierdzonych ról, rozmiarów i stanów. Następnym zadaniem jest JIV-102; JIV-130 rozpoczyna się dopiero po akceptacji i scaleniu JIV-102. Ta finalizacja zapisuje decyzję bez implementacji UI, produkcji assetów ani zmian renderera i animacji Jive’a.
