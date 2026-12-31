# JIV-105 · Galeria katalogu i konfiguratora

Zrzuty pochodzą z Jivany `devDebug` na odizolowanym emulatorze API 35. Gęstość wynosiła 320 dpi. Obrazy 822 × 1780 px odpowiadają 411 dp przy 100% tekstu. Obrazy 640 × 1386 px odpowiadają 320 dp przy 200% tekstu. Zegar pochodził z urządzenia. [Preflight DEV](jiv105-captures/en-411-preflight.png)

## Przed i po

Zrzuty po trzech poprawkach pochodzą z `devDebug` na tym samym emulatorze API 35. Zrzuty „Przed” pochodzą z pierwotnej implementacji `4b6f148`, której kod wykonawczy był podstawą przeglądu w Draft PR #88.

| Konfiguracja | Przycisk własnego nawyku | Formularz codzienny i przycisk zapisu | Nagłówek celu tygodniowego |
| --- | --- | --- | --- |
| PL · 411 dp / 100% | [Przed](jiv105-captures/pl-411-01-catalog.png) · [Po](po-przegladzie/pl-411-catalog.png) | [Przed](jiv105-captures/pl-411-06-daily.png) · [Po](po-przegladzie/pl-411-daily.png) | [Przed](jiv105-captures/pl-411-08-weekly.png) · [Po](po-przegladzie/pl-411-weekly.png) |
| EN · 411 dp / 100% | [Przed](jiv105-captures/en-411-01-catalog.png) · [Po](po-przegladzie/en-411-catalog.png) | [Przed](jiv105-captures/en-411-06-daily.png) · [Po](po-przegladzie/en-411-daily.png) | [Przed](jiv105-captures/en-411-08-weekly.png) · [Po](po-przegladzie/en-411-weekly.png) |
| PL · 320 dp / 200% | [Przed](jiv105-captures/pl-320-01-catalog.png) · [Po](po-przegladzie/pl-320-catalog.png) | [Przed](jiv105-captures/pl-320-06-daily.png) · [Po](po-przegladzie/pl-320-daily.png) | [Przed](jiv105-captures/pl-320-08-weekly.png) · [Po](po-przegladzie/pl-320-weekly.png) |
| EN · 320 dp / 200% | [Przed](jiv105-captures/en-320-01-catalog.png) · [Po](po-przegladzie/en-320-catalog.png) | [Przed](jiv105-captures/en-320-06-daily.png) · [Po](po-przegladzie/en-320-daily.png) | [Przed](jiv105-captures/en-320-08-weekly.png) · [Po](po-przegladzie/en-320-weekly.png) |

Po przewinięciu formularza widać wszystkie cele 1–7 przy 320 dp i 200% tekstu. [PL](po-przegladzie/pl-320-weekly-targets.png) · [EN](po-przegladzie/en-320-weekly-targets.png)

Wciśnięcie pokazuje warstwę Material 3 i chowa cień. [Przycisk własnego nawyku](po-przegladzie/en-411-catalog-pressed.png) · [Przycisk zapisu](po-przegladzie/en-411-save-pressed.png)

Gradient i cień wykorzystują komponent Home z JIV-139. Karty „Twój nawyk” i „Częstotliwość” mają lawendowe obramowanie. Po zawinięciu wartość celu tygodniowego ma własny wiersz. [Komponenty Home](../../jiv139-home-visual-polish.md) · [Preflight tej sesji](po-przegladzie/en-411-preflight.png)

## Pierwotne rendery

| Stan | PL · 411 dp | EN · 411 dp | PL · 320 dp | EN · 320 dp | Makiety JIV-104 |
| --- | --- | --- | --- | --- | --- |
| Katalog | [PNG](jiv105-captures/pl-411-01-catalog.png) | [PNG](jiv105-captures/en-411-01-catalog.png) | [PNG](jiv105-captures/pl-320-01-catalog.png) | [PNG](jiv105-captures/en-320-01-catalog.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-01.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-01.png) |
| Rozwinięte Zdrowie | [PNG](jiv105-captures/pl-411-02-expanded.png) | [PNG](jiv105-captures/en-411-02-expanded.png) | [PNG](jiv105-captures/pl-320-02-expanded.png) | [PNG](jiv105-captures/en-320-02-expanded.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-01.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-01.png) |
| Wyniki wyszukiwania | [PNG](jiv105-captures/pl-411-03-search.png) | [PNG](jiv105-captures/en-411-03-search.png) | [PNG](jiv105-captures/pl-320-03-search.png) | [PNG](jiv105-captures/en-320-03-search.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-01.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-01.png) |
| Brak wyników | [PNG](jiv105-captures/pl-411-04-no-results.png) | [PNG](jiv105-captures/en-411-04-no-results.png) | [PNG](jiv105-captures/pl-320-04-no-results.png) | [PNG](jiv105-captures/en-320-04-no-results.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-03.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-03.png) |
| Wyszukiwanie z klawiaturą | [PNG](jiv105-captures/pl-411-05-keyboard.png) | [PNG](jiv105-captures/en-411-05-keyboard.png) | [PNG](jiv105-captures/pl-320-05-keyboard.png) | [PNG](jiv105-captures/en-320-05-keyboard.png) | Osobna kontrola klawiatury |
| Formularz codzienny | [PNG](jiv105-captures/pl-411-06-daily.png) | [PNG](jiv105-captures/en-411-06-daily.png) | [PNG](jiv105-captures/pl-320-06-daily.png) | [PNG](jiv105-captures/en-320-06-daily.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-02.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-02.png) |
| Wybór daty | [PNG](jiv105-captures/pl-411-07-date.png) | [PNG](jiv105-captures/en-411-07-date.png) | [PNG](jiv105-captures/pl-320-07-date.png) | [PNG](jiv105-captures/en-320-07-date.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-03.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-03.png) |
| Formularz tygodniowy | [PNG](jiv105-captures/pl-411-08-weekly.png) | [PNG](jiv105-captures/en-411-08-weekly.png) | [PNG](jiv105-captures/pl-320-08-weekly.png) | [PNG](jiv105-captures/en-320-08-weekly.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-02.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-02.png) |
| Odrzucenie szkicu | [PNG](jiv105-captures/pl-411-09-discard.png) | [PNG](jiv105-captures/en-411-09-discard.png) | [PNG](jiv105-captures/pl-320-09-discard.png) | [PNG](jiv105-captures/en-320-09-discard.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-03.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-03.png) |
| Walidacja nazwy | [PNG](jiv105-captures/pl-411-10-validation.png) | [PNG](jiv105-captures/en-411-10-validation.png) | [PNG](jiv105-captures/pl-320-10-validation.png) | [PNG](jiv105-captures/en-320-10-validation.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-02.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-02.png) |
| Zajęcie ostatniego miejsca | [PNG](jiv105-captures/pl-411-11-capacity.png) | [PNG](jiv105-captures/en-411-11-capacity.png) | [PNG](jiv105-captures/pl-320-11-capacity.png) | [PNG](jiv105-captures/en-320-11-capacity.png) | [PL](../../../product/design-references/catalog-mockups/JIV-104-04.png) · [EN](../../../product/design-references/catalog-mockups/JIV-104-EN-04.png) |

Dodatkowe zrzuty pokazują [CTA po przewinięciu z otwartą klawiaturą w PL](jiv105-captures/pl-320-12-keyboard-cta.png) i [EN](jiv105-captures/en-320-12-keyboard-cta.png) oraz [szkic po obrocie](jiv105-captures/jiv105-rotation.png), [szkic po wznowieniu zadania w nowym procesie](jiv105-captures/jiv105-process-restore.png) i [przywrócone zapytanie](jiv105-captures/jiv105-process-search.png).

## Porównanie z projektem

- Katalog używa czterech zatwierdzonych ikon JIV-119 i kafelków w kolorach motywu. Nagłówki pokazują liczbę propozycji, a wyniki grupują się automatycznie. Przy 200% tekstu karty rosną i przewijają się nad akcją tworzenia.
- Formularz korzysta z pól Material 3 z pływającymi etykietami i jednolitego wypełnienia przycisku Playful Cozy. W wąskim oknie cele tygodniowe zawijają się do kolejnego rzędu. Przy 411 dp data ma widok kalendarza, a przy 320 dp i 200% dostępne są pola dnia, miesiąca i roku.
- Dialog odrzucenia pojawia się nad katalogiem przy opuszczaniu całego procesu. Powrót z formularza zachowuje szkic. Konflikt pojemności w galerii wywołano drugim zapisem do Room po otwarciu formularza.
- Przy 320 dp i otwartej klawiaturze akcję przeniesiono na dół przewijanej treści, żeby pozostawić miejsce na pole wyszukiwania. Kolor tła i wysokość pasków systemowych pochodzą z rzeczywistego renderu.

[Zaakceptowane plansze wejściowe](../../../product/design-references/catalog-mockups/README.md) · [Manifest ikon](../../../product/design-references/category-icons/README.md) · [Raport testów](../README.md)

Właściciel zaakceptował końcowy wygląd, w tym trzy poprawki z commita `9acfcb8`. [Zapis akceptacji w Linearze](https://linear.app/jivana/issue/JIV-105#comment-6194dd0c-8249-42dd-84a6-167846202805)
