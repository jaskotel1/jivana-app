# JIV-101 — Design System Playful Cozy

**Decyzja właściciela produktu z 10 grudnia 2026 r.** Jivana MVP używa jednego stałego, jasnego motywu Playful Cozy. Decyzja zastępuje wcześniejszy podział na jasny i ciemny motyw w JIV-100. Ustawienie systemowe Androida nie wybiera schematu aplikacji, palety dynamicznej ani grafiki pokoju. Settings nie zawiera wyboru motywu. Pokój Jive’a ma jeden wariant kolorystyczny. [JIV-101 w Linear](https://linear.app/jivana/issue/JIV-101/specify-and-approve-the-jivana-design-system) · [Kierunek i plansza referencyjna](jivana-art-direction.md).

**Status projektu: APPROVED — formalna akceptacja właściciela produktu, Marka Janczaka, 13 grudnia 2026 r.** Zatwierdzono poniższe wartości, [17 specyfikacji komponentów](jivana-design-system-components.md) oraz [porównanie i kompozycje czterech ekranów](jivana-design-system-review.md). Wdrożenie w Compose należy do osobnego JIV-102, a weryfikacja aplikacji na urządzeniu do JIV-102 i JIV-124. Obowiązuje [wariant A z JIV-99](mvp-navigation-variant-a.md), istniejąca postać Jive’a, jej proporcje, assety i animacje.

## Formalna akceptacja i przekazanie do implementacji — 2026-12-13

Źródło decyzji: jawna wiadomość właściciela „JIV-101 — Finalizacja akceptacji Design System Playful Cozy” w czacie „Zaimplementuj nawigację MVP Jivana”. Akceptowana wersja to [commit bcb76d9](https://github.com/jaskotel1/jivana-app/commit/bcb76d9937d0e48fd78606c94f8570b411dc0144), obejmujący ten dokument, bibliotekę komponentów i materiał przeglądowy. [PR #49](https://github.com/jaskotel1/jivana-app/pull/49) został scalony do `develop` jako `db781fcfb1c889ea294aa5f89b9bd477f436c6e1` przed niniejszym zapisem akceptacji. Zapis decyzji powstaje na istniejącej gałęzi PR po jego scaleniu; nie jest częścią zamkniętego diffu ani automatycznie częścią `develop`.

Zatwierdzony zakres:

1. Jeden stały, jasny motyw Playful Cozy, niezależny od systemowego trybu nocnego, bez dynamicznej palety i wyboru motywu w Settings.
2. Pełne role semantyczne Material 3 ze specyfikacji, w tym krem `#FFF8EF`, fiolet `#653B91`, lawenda `#E9DBF8`, brzoskwinia `#F8E0D3` i delikatna zieleń `#DCECDD`.
3. Systemowy krój bezszeryfowy, skale sp, spacing, shapes i zasady komponentów.
4. Biblioteka 17 komponentów wraz ze stanami i wymaganiami dostępności.
5. Hierarchia Home, Progress, Jive i Create Habit.
6. Jeden przytulny, brzoskwiniowy pokój Jive’a.
7. Istniejąca postać Jive’a, jej proporcje, renderer, assety i animacje pozostają zachowane.
8. Wariant A nawigacji z JIV-99.
9. Ciemne oznaczenia pasków systemowych na jasnym podkładzie w obu ustawieniach systemowego trybu nocnego Androida.
10. PL/EN, skalowanie tekstu, TalkBack, fokus i odpowiedni kontrast.

Warunki weryfikacji pozostają częścią przekazania:

- JIV-102 sprawdza rzeczywiste kolory i kontrast komponentów po renderowaniu przez Material 3 oraz paski systemowe w obu ustawieniach trybu nocnego, przy gestach i trzech przyciskach. Zachować przypadek regresji ze zrzutu 23; pomiary próbek nie zastępują pomiarów aplikacji.
- JIV-117 weryfikuje pozycję i skalowanie Jive’a w pokoju na podstawie rzeczywistych animacji. Wysokość 280 dp i proporcje 4:3 są wartościami referencyjnymi, a nie obowiązkowym rozmiarem sceny.
- Akceptacja nie zmienia reguł domenowych ani zatwierdzonej nawigacji. Nie rozstrzyga otwartych szczegółów ekranów, procentu skuteczności, następnego cyklu ani osiągnięć. Produkcja tła pozostaje w JIV-117.

JIV-101 obejmuje specyfikację i formalny zapis akceptacji. JIV-102 jest gotowe do osobnej implementacji na podstawie zaakceptowanej specyfikacji obecnej na `develop` oraz tej decyzji. JIV-130 nadal czeka na zaakceptowane i scalone JIV-102. W tej finalizacji nie implementuje się Compose i nie wykonuje merge.

## Jeden zestaw kolorów Material 3

W tabeli podano jedyny projektowany schemat sRGB. Kontrast obliczono dla podanych, nieprzezroczystych próbek. Rzeczywiste tła pod treścią, warstwy stanów i paski systemowe trzeba ocenić na urządzeniu.

| Rola | Tekst, ikona lub kontur | Tło | Kontrast | Przykład |
| --- | --- | --- | --- | --- |
| `onPrimary` / `primary` | `#FFFFFF` | `#653B91` | 8,12:1 | główny CTA |
| `onPrimaryContainer` / `primaryContainer` | `#432562` | `#E9DBF8` | 9,50:1 | wybrana zakładka, filtr i zaznaczenie |
| `onSecondary` / `secondary` | `#FFFFFF` | `#426350` | 6,70:1 | mocne oznaczenie potwierdzenia |
| `onSecondaryContainer` / `secondaryContainer` | `#315343` | `#DCECDD` | 6,98:1 | potwierdzony stan z etykietą |
| `onTertiary` / `tertiary` | `#FFFFFF` | `#8B4F38` | 6,42:1 | mocna ikona uwagi |
| `onTertiaryContainer` / `tertiaryContainer` | `#633726` | `#F8E0D3` | 7,88:1 | objaśnienie pauzy lub uwagi |
| `onError` / `error` | `#FFFFFF` | `#8B3044` | 8,06:1 | destrukcyjne potwierdzenie |
| `onErrorContainer` / `errorContainer` | `#8B3044` | `#FBE5EA` | 6,72:1 | błąd pola i komunikat błędu |
| `onSurface` / `surface` | `#30243A` | `#FFF8EF` | 13,85:1 | tło ekranu i pasek aplikacji |
| `onSurface` / `surfaceContainerLowest` | `#30243A` | `#FFFDF9` | 14,36:1 | główna karta |
| `onSurface` / `surfaceContainerLow` | `#30243A` | `#FCF0E8` | 13,04:1 | podgrupa treści |
| `onSurface` / `surfaceContainer` | `#30243A` | `#F6E9E7` | 12,32:1 | pasek dolny i zgrupowane kontrolki |
| `onSurface` / `surfaceContainerHigh` | `#30243A` | `#F0E1E5` | 11,54:1 | menu i dialog |
| `onSurface` / `surfaceContainerHighest` | `#30243A` | `#EADBE5` | 10,95:1 | neutralne pole lub kontener stanu |
| `onSurfaceVariant` / `surfaceContainerHighest` | `#61506D` | `#EADBE5` | 5,48:1 | tekst pomocniczy na najciemniejszej jasnej powierzchni |
| `outline` / `surface` | `#796789` | `#FFF8EF` | 4,84:1 | obrys pola na tle ekranu |
| `outline` / `surfaceContainerHighest` | `#796789` | `#EADBE5` | 3,83:1 | obrys pola na najciemniejszej powierzchni |
| Fokus zewnętrzny | `#653B91` | `#EADBE5` | 6,09:1 | pierścień na najciemniejszej powierzchni |
| Fokus wewnętrzny | `#FFFFFF` | `#653B91` | 8,12:1 | wewnętrzna jasna separacja na wypełnionym CTA |
| `inverseOnSurface` / `inverseSurface` | `#FFF8EF` | `#30243A` | 13,85:1 | snackbar |
| `inversePrimary` / `inverseSurface` | `#E9DBF8` | `#30243A` | 11,09:1 | akcja w snackbarze |
| Stan wyłączony | `#61506D` | `#F0E1E5` | 5,77:1 | przygaszona etykieta z jawnym stanem |
| Paski systemowe, para wzorcowa | `#30243A` | `#FFF8EF` | 13,85:1 | wzorzec ciemnych oznaczeń na jasnym podkładzie |

`background` i `surfaceBright` korzystają z roli `surface`. `onBackground` korzysta z `onSurface`. `surfaceDim` i `surfaceVariant` korzystają z `surfaceContainerHighest`. `outlineVariant` ma wartość `#C9B9C9` i służy wyłącznie do dekoracyjnych separatorów. Granice interaktywnych pól korzystają z `outline`. Role `surfaceTint` i `scrim` korzystają odpowiednio z `primary` i czerni `#000000`. Docelowe karty używają jawnych powierzchni. Jeżeli komponent wnosi tonalne podbicie lub alfa, wyrenderowana para wymaga ponownego pomiaru.

Dla ról Material 3 `primaryFixed`, `secondaryFixed` i `tertiaryFixed` używamy odpowiednich kontenerów z tej tabeli, a ich ról `on…Fixed` z odpowiednich `on…Container`. Role `…FixedDim` i `on…FixedVariant` mają w tym pojedynczym schemacie te same wartości co powiązana para Fixed. Dzięki temu komponent korzystający z tych ról dostaje tę samą paletę.

| Stan lub semantyka aplikacji | Tekst, ikona lub kontur | Tło | Kontrast | Użycie |
| --- | --- | --- | --- | --- |
| Success / OnSuccess | `#315343` | `#DCECDD` | 6,98:1 | Potwierdzony stan, znak i etykieta |
| Warning / OnWarning | `#633726` | `#F8E0D3` | 7,88:1 | Uwaga z opisem skutku |
| Primary Pressed | `#FFFFFF` | `#724B9A` | 6,59:1 | Ekwiwalent pokazany na płaskiej próbce przycisku |
| Outlined Pressed | `#432562` | `#F0E7F2` | 10,37:1 | Obrys 1 dp zachowany |
| Destructive Pressed | `#FFFFFF` | `#944154` | 6,68:1 | Potwierdzenie archiwizacji |
| Selected | `#432562` | `#E9DBF8` | 9,50:1 | Wybór z semantyką, konturem albo ikoną |
| Focused na jasnym tle kremowym | `#653B91` | `#FFF8EF` | 7,70:1 | Zewnętrzny kontur 2 dp, odstęp 2 dp na wypełnionym przycisku |
| StatusBar i NavigationBar | `#30243A` | `#FFF8EF` | 13,85:1 | Wzorzec ciemnych oznaczeń na jasnym podkładzie pod obydwoma paskami |

Disabled używa przygaszonej pary z tabeli, z zachowaniem etykiety, semantyki wyłączenia i opisu przyczyny tam, gdzie jest potrzebny. Stan focused na ciemnym wypełnieniu korzysta z wewnętrznej jasnej separacji. Pary wciśnięte opisują docelowe kolory po złożeniu warstw. JIV-102 sprawdzi, czy wyrenderowany efekt stanu M3 zachowuje co najmniej 4,5:1 dla tekstu i 3:1 dla istotnych konturów i ikon.

Wymagania projektowe to co najmniej 4,5:1 dla zwykłego tekstu i 3:1 dla istotnych konturów, ikon i oznaczeń stanu. W kalendarzu wybrana data ma czytelną granicę, symbol albo opis stanu. Dla istotnych ikonek na kolorowej karcie używamy jej roli `on…`. Porównanie kolorów mierzy się po nałożeniu stanów i ochrony tła. [WCAG 2.2, kontrast tekstu i elementów nietekstowych](https://www.w3.org/TR/WCAG22/#contrast-minimum).

## Typografia, odstępy i kształty

| Token projektu | Wartość początkowa | Zastosowanie |
| --- | --- | --- |
| `headlineSmall` | 24/32 sp, 600 | Tytuł ekranu PL/EN |
| `headlineMedium` | 28/36 sp, 600 | Licznik aktywnych dni „17 z 60”, z etykietą cyklu |
| `titleLarge` | 22/28 sp, 600 | Saldo punktów oraz główne liczby okresów z jednostką |
| `titleMedium` | 18/24 sp, 600 | Tytuł karty i aktywnego nawyku |
| `bodyLarge` / `bodyMedium` | 16/24 sp i 14/20 sp, 400 | Treść główna i tekst pomocniczy |
| Kalendarz | `bodyMedium` 14/20 sp dla dnia, `labelMedium` 12/16 sp dla legendy | Liczba dnia i oznaczenie stanu pozostają oddzielne |
| `labelLarge` / `labelMedium` | 14/20 sp, 600 i 12/16 sp, 500 | Przyciski, zakładki, podpisy i jednostki |
| Odstępy | 4, 8, 12, 16, 24, 32 dp | Rytm układu, domyślny margines 16 dp, odstęp między sekcjami 24 dp |
| Promienie | 12 dp pole, 16 dp przycisk, 24 dp karta/dialog | Łagodne kształty ze stałą hierarchią |
| Dotyk | Minimum 48 × 48 dp | Menu, ikony, pola wyboru, zakładki i elementy dat, również przy ikonie 24 dp |
| Wzniesienie | Karta 0 dp, menu i dialog 3 dp, `outline` 1 dp tam, gdzie istotne granice się zlewają | Karta odcina się jasną powierzchnią. Zmiana cienia nie jest jedyną wskazówką interakcji. Dialog stosuje jednolity scrim poza kartą |

Systemowy krój bezszeryfowy zachowuje polskie znaki i skalowanie `sp`. Przy 1,3× i 2× treść zawija się, a przewijanie daje dostęp do CTA. Przykłady do porównania w obu językach obejmują „Zarchiwizuj nawyk” / “Archive habit”, „Wznów nawyk” / “Resume habit”, długą nazwę nawyku, daty i wartości /60. Jeżeli kalendarz nie mieści rozmiaru dotyku i pełnej treści, przy dużym tekście zapewnia czytelną listę dat zgodną z projektem Progress. [Minimum dotyku w Android Compose](https://developer.android.com/develop/ui/compose/accessibility/api-defaults#minimum-touch-target-sizes).

## Komponenty i stany do przeglądu

| Komponent | Wzorzec | Stany i dostępność |
| --- | --- | --- |
| Górny pasek, menu, dolne zakładki | Na korzeniu Home, Progress i Jive widoczna etykieta lub dostępna nazwa menu. Wybrana zakładka dostaje lawendowy kontener z pełną etykietą. Settings otwiera się globalnie z menu, z powrotem do źródła | Domyślny, wybrany, fokus, wciśnięty, menu otwarte. Czytnik ogłasza nazwę i wybór. Back/Up zgodnie z JIV-99 |
| Przyciski | Główna akcja używa `primary`, pomocnicza ma obrys lub tekst. Archiwizacja jest w zarządzaniu, a dopiero potwierdzenie w dialogu używa roli błędu jako akcji destrukcyjnej | Normalny, wciśnięty, fokus, wyłączony, zapis w toku. Wciśnięcie daje warstwę Material 3, z weryfikacją kontrastu. Fokus zewnętrzny na jasnym tle, jasna separacja na wypełnionym CTA |
| Karta, lista, znacznik stanu | Wspólny kontener, nie więcej niż jedno główne działanie na widok. Tekst i ikona opisują sukces, pauzę, Skip, niepowodzenie, zaplanowaną datę i oczekiwanie | Karta ma stan domyślny, interaktywny lub statyczny oraz widoczny fokus, jeśli jest klikalna. Niepowodzenie nawyku używa spokojnego opisu i symbolu. Błąd techniczny ma własne objaśnienie i Retry |
| Pola, wybór i data | Trwała etykieta, pomocniczy opis, obrys i wyraźny wybór. Walidacja ma treść przy polu i kieruje fokus do pierwszego błędu | Puste, wpisane, fokus, wybrane, błąd, wyłączone. Wyboru nie sygnalizuje sam kolor. Klawiatura i insets zostawiają dostęp do bieżącego pola i zapisu |
| Dialog, menu i snackbar | Dialog ma tytuł, jednoznaczne skutki, „Anuluj” oraz konkretny czasownik potwierdzenia. Krótkie potwierdzenie po rzeczywistym zapisie może użyć snackbar | Fokus w dialogu, po zamknięciu wraca do źródła. Anulowanie pozostawia dane. Komunikat błędu ma tekstową alternatywę i jest czytany bez utraty pozycji |
| Pusty, ładowanie, błąd, offline | Pusty stan wskazuje następną akcję. Ładowanie i zapis mają komunikat postępu. Błąd daje Retry, a dane lokalne pozostają widoczne zgodnie z kontraktem ekranu | Opóźniony lub niepewny zapis nie udaje sukcesu. Status ma semantykę dla TalkBack, a ograniczenie ruchu dotyczy dekoracyjnego feedbacku UI bez zmian istniejących animacji Jive’a |
| Pokój Jive’a | Jeden kolorystyczny wariant, spokojna strefa za sylwetką. Jasny podkład pod treścią i paskami. Kadr może się dopasować do ekranu bez zmiany palety | Małe i szerokie okno, pełny zakres aktualnej animacji, ukrycie z wyjaśnieniem i dostępem do działania. Produkcja tła w JIV-117 |

Przykłady do weryfikacji implementacji mają objąć Home pusty, aktywny, wstrzymany i z ukrytym Jive’em, Progress ze stanem pustym i wpisami, Jive widoczny i ukryty, formularz z błędem oraz Settings z językiem i zatwierdzonymi preferencjami. Funkcjonalne stany, powrót i uprawnienia wynikają z [kontraktu podróży MVP](mvp-journey-navigation.md). Testy obejmują PL/EN, duży tekst, fokus, TalkBack, klawiaturę, odzyskanie kontekstu i wystarczające cele dotyku.

## Paski systemowe Androida

Aplikacja pokazuje jasny podkład Playful Cozy pod statusem i obszarem nawigacji systemowej. Ciemne oznaczenia mają kontrastować z faktycznym podkładem niezależnie od trybu nocnego Androida. Przy edge-to-edge stosuje się jednolitą ochronę tła w obszarze insets, jeśli treść, zdjęcie albo dialog mogłyby zmieniać kontrast. Pasek gestów i pasek trzech przycisków ocenia się osobno, z uwzględnieniem rzeczywistej warstwy nakładanej przez Androida. Odcień ikon systemowych ustala Android, więc para w tabeli jest wzorcem, a nie pomiarem produkcyjnym. Treść, klawiatura i elementy dotykowe nie wchodzą pod paski. [Wytyczne Androida dotyczące system bars](https://developer.android.com/develop/ui/compose/system/system-bars) · [Audyt, zrzut 23](screenshots/2026-12-10/23-system-dark-mode-app-still-light-pl.png).

| Próba JIV-102 / JIV-124 | Warunek zaliczenia na urządzeniu |
| --- | --- |
| Systemowy tryb jasny i ciemny × gesty i trzy przyciski | Ten sam motyw i pokój we wszystkich czterech przypadkach. Godzina, ikony statusu, uchwyt gestów lub przyciski są czytelne na rzeczywistym tle. Zmierzyć co najmniej 3:1 dla oznaczeń i 4,5:1 dla tekstu czasu |
| Start, powrót z tła i zmiana systemowego trybu nocnego przy otwartej aplikacji | Czytelne paski i zachowany kontekst po rekreacji. Brak białych oznaczeń na jasnym tle i brak zmiany palety |
| Przewijanie Home/Progress, otwarty dialog, formularz z klawiaturą i ustawienia | Tło pod paskami pozostaje czytelne. Po zamknięciu dialogu lub klawiatury wraca właściwy styl pasków, bez zakrycia CTA |
| Najniższy wspierany Android i Android z wymuszonym edge-to-edge | Macierz obejmuje API 26 oraz współczesne urządzenie/emulator API 35 lub 36, w obu ustawieniach systemowych. Zrzuty rzeczywistych powierzchni, wyniki pomiaru i konfiguracja urządzenia trafiają do JIV-124 |

Systemowe elementy poza oknem aplikacji, np. klawiatura, zachowują ustawienia Androida. Próba w obu trybach to test zgodności platformy dla jednej palety. Reprodukcja audytu 23 i pomiar rzeczywistych pikseli będą dowodem po wdrożeniu. Akceptacja JIV-101 obejmuje przegląd specyfikacji, kompozycji ekranów i [zatwierdzonych decyzji](jivana-design-system-review.md#zatwierdzone-decyzje-właściciela). Akceptacja działania na urządzeniu należy do JIV-102 i JIV-124.

## Plan weryfikacji dostępności

| Obszar | Kryterium w projekcie | Dowód w aplikacji |
| --- | --- | --- |
| Kontrast i znaczenie | WCAG 2.2 AA w zakresie m.in. użycia koloru, kontrastu tekstu i elementów nietekstowych oraz widoczności fokusu. Ikona lub etykieta uzupełnia kolor dla statusów, wyboru i błędów | Zapisać najgorszą próbkę po kompozycji powierzchni oraz próbki stanów domyślnego, wciśniętego, wybranego i focus. Odczytać zawartość bez wskazówek kolorystycznych |
| Tekst i PL/EN | Warianty 1×, 1,3× i 2×, długie tłumaczenia, polskie znaki, krótkie i długie nazwy nawyku, liczebniki, format okresu i liczby z etykietą | Przejść wszystkie cztery kompozycje na wąskim i szerokim ekranie, z klawiaturą przy tworzeniu. Pełne etykiety, brak obcięcia akcji, kolejność i znaczenie treści zachowane |
| Fokus, dotyk i TalkBack | Cele minimum 48 × 48 dp, kolejność zgodna z czytaniem, rola i stan kontrolki, widoczny fokus, opis błędu i zmiany stanu | Nawigować po menu, kartach, kalendarzu i formularzu czytnikiem oraz klawiaturą. Potwierdzić powrót fokusu z dialogu i Settings oraz wskazanie błędnego pola |
| Reduced Motion i statusy | Przekazywać postęp i ważne zdarzenia tekstem. Animacje dekoracyjne interfejsu pomijać lub uprościć przy ograniczonym ruchu. Istniejące animacje Jive’a zachowują swój kontrakt | Sprawdzić pusty ekran, ponowienie, odczyt, zapis, duży tekst i ograniczony ruch. Główna akcja i komunikaty pozostają dostępne bez widocznej animacji UI |
| Tryb systemowy | Stała paleta aplikacji z dopasowaną ochroną elementów systemowych | Wykonać macierz pasków powyżej, udokumentować realne tło, wskaźnik, konfigurację urządzenia i pomiar |

[WCAG 2.2](https://www.w3.org/TR/WCAG22/) stanowi podstawę kryteriów projektu. Specyfikacja i pomiar próbek nie stanowią jeszcze wyników z aplikacji.
