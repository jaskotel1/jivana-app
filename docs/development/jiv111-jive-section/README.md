# JIV-111 — Jive section and condition explanations

## Dopracowanie Playful Cozy w PR #77

Karta kondycji korzysta z tej samej powierzchni co karty Home po JIV-139. Wspólne są jasne tło, promień, obramowanie, płytki cień i odstępy. Nagłówek karty, etykiety, wartości i objaśnienia zachowują hierarchię z makiety. „Wróć do nawyku” korzysta z komponentu CTA „Dodaj nawyk”, razem z jego gradientem, rozświetleniem, cieniem i obsługą naciśnięcia. Wariant Jive ma samą etykietę, zgodnie z makietą. [Makiety Jive](../../product/design-references/jive-condition-mockups/) · [Weryfikacja komponentów Home](../jiv139-home-visual-polish.md)

Skalowalne wektory mają pastelowe wypełnienia, gradienty, obrysy i rozświetlenia. Proste usta na ikonie nastroju oznaczają neutralny symbol kategorii. Błyskawica i księżyc oznaczają energię i senność niezależnie od ich wartości. Czytnik ekranu odczytuje etykiety i słowne stany, a wektory pełnią funkcję ilustracyjną.

### Porównanie i plansza ikon

| Jive przed zmianą | Jive po zmianie | Home po JIV-139 |
| --- | --- | --- |
| ![Poprzedni ekran Jive](screenshots/jiv111/pl-visible.png) | ![Ekran Jive po dopracowaniu](screenshots/jiv111-visual/pl-visible.png) | ![Karta i CTA na Home](../jiv139-home-visual-polish/after-empty.png) |

Gradient CTA i całą powierzchnię karty widać na [zrzucie po przewinięciu](screenshots/jiv111-visual/pl-full-card.png).

| Nastrój | Energia | Senność |
| --- | --- | --- |
| ![Neutralna twarz](screenshots/jiv111-visual/icons-mood.png) | ![Błyskawica](screenshots/jiv111-visual/icons-energy.png) | ![Księżyc](screenshots/jiv111-visual/icons-sleepiness.png) |

### Galeria po zmianie

Zrzuty z emulatora API 35 pokazują produkcyjne komponenty w uruchomionej aplikacji testowej, z deterministycznymi stanami kondycji. Rzeczywiste przejście Home → Jive → Home obejmuje osobny test w `MainActivity`.

| Stan | Zrzut |
| --- | --- |
| Dobra kondycja | [Scena](screenshots/jiv111-visual/pl-visible.png) |
| Pogorszona kondycja | [Scena](screenshots/jiv111-visual/pl-different-condition.png) |
| Śpiący Jive | [Scena](screenshots/jiv111-visual/pl-sleeping.png) |
| Ukryty Jive | [Scena](screenshots/jiv111-visual/pl-hidden.png) |
| Brak historii | [Scena](screenshots/jiv111-visual/pl-no-history.png) |
| Karta i powrót do nawyku | [Pełna karta z CTA](screenshots/jiv111-visual/pl-full-card.png) |
| PL · 320 dp · 200% | [Scena](screenshots/jiv111-visual/pl-narrow-320dp-200-text-scene.png) · [Karta](screenshots/jiv111-visual/pl-narrow-320dp-200-text.png) · [CTA](screenshots/jiv111-visual/pl-narrow-320dp-200-text-bottom.png) |
| EN · 320 dp · 200% | [Scena](screenshots/jiv111-visual/en-narrow-320dp-200-text-scene.png) · [Karta](screenshots/jiv111-visual/en-narrow-320dp-200-text.png) · [CTA](screenshots/jiv111-visual/en-narrow-320dp-200-text-bottom.png) |

### Weryfikacja dopracowania wizualnego

Wyniki dotyczą rewizji Playful Cozy w PR #77. Profil bazowy to `devDebug`, API 35, 1080 × 2400 px, 420 dpi, 411 dp, 100% tekstu. Przed testami potwierdzono `Normal DEV data` i `Device time`. Zrzuty dostępności wykonano przy 540 dpi, 320 dp i systemowej skali 200%.

- PASS · 11/11 testów bazowych na emulatorze. Zakres obejmował ekran Jive, nawigację w `MainActivity`, współdzielone kontrolki Home oraz zrzuty stanów.
- PASS · 2/2 testów dowodowych PL/EN na profilu 320 dp / 200%. Pełne etykiety CTA są widoczne po przewinięciu.
- PASS · 2/2 testów `HomeVisualContrastTest`, w tym co najmniej 4,5:1 dla tekstu na obu końcach wspólnego gradientu. Wspólne CTA ma minimalną wysokość 52 dp.
- PASS · ktlint, detekt, lint DEV i pakowanie APK DEV oraz AndroidTest. Aktualizację DEV na Motorola edge 60 pro wykonano z zachowaniem danych.
- NOT RUN lokalnie · pełna regresja instrumentacyjna DEV API 35 jest odłożona do odbioru wizualnego. Pozostałe klasy JVM obejmuje standardowa kontrola CI. Migracje, inne API i PROD pominięto ze względu na zakres ograniczony do wspólnej prezentacji i zasobów.

Ryzyko resztkowe dotyczy renderowania na pozostałych profilach urządzeń oraz oceny stylistycznej przez właściciela. Przy 320 dp i 200% wspólna nawigacja nadal zawija niektóre etykiety. Wariant DEV w galerii pokazuje dotychczasowe teksty z nakładki zasobów Playground, np. „Neutralny” zamiast „Spokojny” z głównego słownika. Pełna regresja DEV API 35 pozostaje krokiem po odbiorze wizualnym.

## Pierwszy etap implementacji (`da99516`)

## Zakres implementacji

- Ekran zastępczy zakładki Jive został zastąpiony docelowym ekranem korzystającym z istniejącego pokoju, 10 slotów wyposażenia, renderera i animacji Jive'a.
- Home i Jive obserwują ten sam atomowy `HomeHabitSnapshot` i tę samą agregację kondycji wielu cykli.
- Karta „Jak się ma Jive?” prezentuje Nastrój, Energię i Senność za pomocą istniejących stanów domenowych oraz zaakceptowanych słowników PL/EN.
- Ekran obsługuje stan widoczny, śpiący, `HIDDEN`, brak historii, odczyt początkowy, błąd bez danych oraz błąd odświeżenia z ostatnimi wiarygodnymi danymi.
- Jive korzysta z istniejącego katalogu komunikatów i pokazuje jedną chmurkę. Wejście do zakładki nie emituje reakcji `RETURN`.
- „O kondycji” z Home otwiera zakładkę Jive, a „Wróć do nawyku” wraca do Home przez istniejący mechanizm wyboru zakładek.
- Nie zmieniono scoringu, odzyskiwania kondycji, punktów, zasad ukrywania, pokoju, animacji ani funkcjonalności Home.

## Weryfikacja

Wyniki końcowe:

- `:app:testDevDebugUnitTest` — 483 testy, 0 błędów.
- Ukierunkowane testy urządzeniowe — 28 testów, 0 błędów: ekran i stany Jive, PL/EN 320 dp/200%, nawigacja oraz repozytorium/agregacja.
- Osobne testy dowodowe na emulatorze API 35 — widoczny, różna kondycja, śpiący, `HIDDEN`, brak historii oraz PL/EN 320 dp/200%.
- `:app:lintDevDebug`, `:app:ktlintCheck`, `:app:detekt` — zaliczone.
- `:app:assembleDevDebug`, `:app:assembleDevDebugAndroidTest`, `:app:assembleProdDebug` — zaliczone.
- Kontrola DEX wariantu PROD — brak `JivePlaygroundScreen`, trasy `dev/jive-playground` i taga kontrolki DEV.
- Test agregacji potwierdza, że sukces jednego cyklu nie przywraca Jive'a, jeżeli inny cykl nadal utrzymuje `HIDDEN`.
- Ścieżka funkcji korzysta wyłącznie z lokalnego snapshotu Room; nie dodano zależności sieciowej ani zdalnej persystencji.

Build DEV został również zainstalowany na fizycznym `motorola edge 60 pro` po świadomym usunięciu poprzedniej wersji DEV podpisanej innym kluczem.

## Galeria z emulatora

Zrzuty pochodzą z emulatora API 35 i produkcyjnych komponentów ekranu/nawigacji, nie z Preview ani z makiety. Stany kondycji są ustawiane deterministycznie przez test instrumentacyjny.

### Widoczny Jive

![Widoczny Jive](screenshots/jiv111/pl-visible.png)

### Inna kondycja

![Jive ze smutnym nastrojem, zmęczeniem i dużą sennością](screenshots/jiv111/pl-different-condition.png)

### Śpiący Jive

![Śpiący Jive](screenshots/jiv111/pl-sleeping.png)

### HIDDEN

![Ukryty Jive z wyjaśnieniem i zachowaną kartą kondycji](screenshots/jiv111/pl-hidden.png)

### Brak historii

![Stan początkowy bez historii](screenshots/jiv111/pl-no-history.png)

### Polski — 320 dp, 200% tekstu

![Polski 320 dp i 200% tekstu — karta](screenshots/jiv111/pl-narrow-320dp-200-text.png)

![Polski 320 dp i 200% tekstu — dół i CTA](screenshots/jiv111/pl-narrow-320dp-200-text-bottom.png)

### English — 320 dp, 200% text

![English 320 dp and 200% text — card](screenshots/jiv111/en-narrow-320dp-200-text.png)

![English 320 dp and 200% text — bottom and CTA](screenshots/jiv111/en-narrow-320dp-200-text-bottom.png)

## Porównanie z zaakceptowanymi makietami

Zachowano kolejność i hierarchię: top bar, istniejąca scena z pojedynczą chmurką, karta kondycji, pełnoszerokie CTA i istniejąca dolna nawigacja. Kolory, promienie, obramowania i cienie wykorzystują aktualny Playful Cozy oraz istniejące komponenty Design Systemu.

Przy dłuższym komunikacie `HIDDEN` działa istniejący fallback i chmurka przechodzi pod scenę zamiast zasłaniać pokój. Na rzeczywistym ekranie 411 dp karta i CTA wymagają przewinięcia — test potwierdza ich osiągalność.

## Odstępstwa i uwagi do odbioru

- Przy 320 dp i 200% tekstu wspólna dolna nawigacja zawija dłuższe etykiety (szczególnie polskie „Główna” i „Postęp”). Jest to zachowanie istniejącego komponentu poza zakresem JIV-111; zgodnie z ograniczeniem zadania nie przebudowano dolnej nawigacji.
- W samej karcie Jive zastosowano lokalną, responsywną odmianę stylu wartości stanu, aby przy 200% nie dzielić nazw w środku słowa. Rozmiar nadal skaluje się z ustawieniem systemowym.
- Implementacja pozostaje do wizualnego i funkcjonalnego odbioru właściciela. Nie wykonano merge.
