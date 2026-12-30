# JIV-119 — Ikony kategorii nawyków

**Zestaw zaakceptowany przez właściciela 30.12.2026.** [Zapis decyzji w Linear](https://linear.app/jivana/issue/JIV-119#comment-9911116f-47ea-484b-8d9e-3cd6938b8158). Zachowuje symbole, kolejność i kolory kafelków z zaakceptowanego katalogu PL/EN. Cztery wektory katalogowe mają wspólną siatkę 32 × 32, kontur 1,8 dp w skali docelowej i zaokrąglone zakończenia detali. Pastelowe wypełnienia i refleksy nadają głębię liściowi, hantlowi i kiełkowi. Kalendarz zachowuje jasną kartkę, lawendowy nagłówek i czytelne kropki.

[JIV-119](https://linear.app/jivana/issue/JIV-119) · [CATALOG_SPEC](../../CATALOG_SPEC.md#2-katalog) · [Makiety JIV-104](../catalog-mockups/README.md) · [Playful Cozy](../../jivana-design-system.md)

## Galeria zaakceptowanych ikon

![Cztery rekomendowane ikony w powiększeniu](category-icons-enlarged.png)

| Plansza | Widok |
| --- | --- |
| [Ikony w powiększeniu](category-icons-enlarged.png) | Wszystkie cztery symbole i nazwy PL/EN |
| [Ikony w rozmiarze docelowym](category-icons-at-size.png) | 32 dp na kafelku 44 dp przy 411 dp / 100% oraz 320 dp / 200%. Osobna próba 24 dp w skali szarości. Otwórz PNG w 100% powiększenia, aby oglądać w skali 1 px na 1 dp. |
| [Pełny ekran katalogu PL](catalog-pl.png) · [EN](catalog-en.png) | Przegląd czterech kategorii, rozwinięte Zdrowie z sześcioma propozycjami oraz przykład pogrupowanego wyniku wyszukiwania. Przycisk własnego nawyku jest pod listą we wszystkich stanach. |
| [Porównanie z wektorami źródłowymi](category-icons-comparison.png) | Każde źródło i jego wariant katalogowy na tym samym kolorze kafelka i w tej samej skali |

## Manifest

Format wszystkich eksportów to Android Vector Drawable XML, 32 × 32 dp, viewport 32 × 32. Przezroczyste tło pozwala użyć koloru kafelka zgodnego z Playful Cozy. Każdy klucz odwołuje się do jednego wariantu wektora wspólnego dla PL/EN.

| Trwały klucz | Etykieta PL / EN | Wektor źródłowy | Wektor katalogowy | Kafelek 44 × 44 dp |
| --- | --- | --- | --- | --- |
| `health` | Zdrowie / Health | [ic_cozy_leaf.xml](../../../../app/src/main/res/drawable/ic_cozy_leaf.xml) | [ic_catalog_category_health.xml](../../../../app/src/main/res/drawable/ic_catalog_category_health.xml) | `secondaryContainer` · `#DCECDD` |
| `activity` | Aktywność / Activity | [ic_progress_workout.xml](../../../../app/src/main/res/drawable/ic_progress_workout.xml) | [ic_catalog_category_activity.xml](../../../../app/src/main/res/drawable/ic_catalog_category_activity.xml) | `primaryContainer` · `#E9DBF8` |
| `growth` | Rozwój / Personal growth | [ic_progress_sprout.xml](../../../../app/src/main/res/drawable/ic_progress_sprout.xml) | [ic_catalog_category_growth.xml](../../../../app/src/main/res/drawable/ic_catalog_category_growth.xml) | `tertiaryContainer` · `#F8E0D3` |
| `everyday` | Codzienne życie / Everyday life | [ic_cozy_calendar.xml](../../../../app/src/main/res/drawable/ic_cozy_calendar.xml) | [ic_catalog_category_everyday.xml](../../../../app/src/main/res/drawable/ic_catalog_category_everyday.xml) | `primaryContainer` · `#E9DBF8` |

### Użycie w Compose w JIV-105

Dobierz `@DrawableRes` według trwałego klucza z manifestu. Wyśrodkuj `Image` w kafelku 44 dp o promieniu 14 dp i kolorze z motywu. Wielokolorowy wektor korzysta ze swoich oryginalnych wypełnień, bez tintowania.

```kotlin
Image(
    painter = painterResource(id = categoryDrawableRes),
    contentDescription = null,
    modifier = Modifier.size(32.dp),
)
```

Wyświetl istniejący zasób `habit_category_*` jako tekst obok grafiki. Nazwa z zasobów i lokalizowany stan rozwinięcia należą do jednego interaktywnego nagłówka o celu dotyku co najmniej 48 × 48 dp. Ikona jest dekoracyjna względem nazwy. Przy dużym tekście wiersz rośnie i pozwala etykiecie się zawinąć.

## Weryfikacja projektu

Kontrast to stosunek luminancji względnej sRGB dla nieprzezroczystych próbek. Kolumna „Kontur / kafelek” podaje najniższy wynik dla konturów danego symbolu, a „Kontur / wypełnienie” najniższy wynik dla stykających się par definiujących kształt i detale. Jasne refleksy są dekoracyjne. Powierzchnia karty `#FFFDF9` daje 14,36:1 dla nazwy `#30243A` i 7,19:1 dla licznika `#61506D`.

| Klucz | Kontur / kafelek | Kontur / wypełnienie | Ślad na rastrze 32 px | Min. zapas przy 32 / 24 px |
| --- | ---: | ---: | ---: | ---: |
| `health` | 5,45:1 | 3,70:1 | 24 × 23 px | 4 / 3 px |
| `activity` | 7,58:1 | 4,38:1 | 26 × 22 px | 3 / 2 px |
| `growth` | 6,41:1 | 3,85:1 | 24 × 21 px | 4 / 3 px |
| `everyday` | 6,16:1 | 4,46:1 | 24 × 24 px | 4 / 3 px |

- **PASS, kontrast projektu** — kontury przekraczają 3:1, tekst przekracza 4,5:1 na powierzchniach makiet. [Progi Playful Cozy](../../jivana-design-system.md#jeden-zestaw-kolorów-material-3)
- **PASS, raster i marginesy** — pomiar obejmuje półprzezroczyste piksele krawędzi w podglądzie wygenerowanym z danych ścieżek wektorów. Margines liczony jest od granicy grafiki do krawędzi viewportu. Wyśrodkowanie obrazu 32 dp na kafelku 44 dp dokłada po 6 dp z każdej strony.
- **PASS, czytelność makiet** — cztery symbole rozróżnialne w skali docelowej oraz w próbie 24 dp w skali szarości. Kiełek od liścia odróżnia kopczyk. Pełne etykiety i liczniki mieszczą się na statycznych planszach PL/EN przy 411 dp / 100% i zawijają się w nagłówkach 320 dp / 200% odpowiednio do długości.
- **NOT RUN, render Compose i testy urządzeniowe katalogu** — wektory czekają na integrację. W JIV-105 sprawdzić rzeczywiste tła i stany wciśnięcia, PL/EN przy 411 dp / 100% oraz 320 dp / 200%, odczyt nazwy i stanu rozwinięcia i cel dotyku. Szczegółowy audyt TalkBack pozostaje w zakresie końcowego audytu MVP. [Strategia testowania](../../../development/testing-strategy.md)

Akceptację właściciela zapisano w [JIV-119](https://linear.app/jivana/issue/JIV-119#comment-9911116f-47ea-484b-8d9e-3cd6938b8158). Integracja pozostaje w zakresie JIV-105 po scaleniu PR #87. Weryfikacja rzeczywistego renderu i dostępności nie została wykonana na tym etapie.
