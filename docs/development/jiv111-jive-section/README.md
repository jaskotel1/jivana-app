# JIV-111 — Jive section and condition explanations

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
