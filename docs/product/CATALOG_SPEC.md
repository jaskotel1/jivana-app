# JIV-104 — Katalog i konfigurator nawyku

**Projekt PL/EN i decyzje z sekcji 9 zaakceptowane przez właściciela 29.12.2026.** [Akceptacja kierunku PL](https://linear.app/jivana/issue/JIV-104#comment-55b01f89-6fbc-49a9-ab3a-149afbc0bd03) · [Końcowa akceptacja EN i decyzji](https://linear.app/jivana/issue/JIV-104#comment-8df32ece-4185-4397-8712-b2c1203e9bc8) · [Makiety PL i EN](design-references/catalog-mockups/README.md).
Akceptacja dotyczy projektu, nie renderu działającej aplikacji ani scalenia PR. Baza audytu: `develop` na `0c6b66bef3611ec468188cb0e66a3d4efe6df2d0`. Dokument stanowi przekazanie do JIV-119 i JIV-105; nie implementuje zmian w aplikacji.

Obowiązujące kontrakty: [MVP](JIVANA_MVP_EXPANSION_SPEC.md), [podróż i nawigacja](mvp-journey-navigation.md), [Home](HOME_SPEC.md), [Playful Cozy](jivana-design-system.md), [strategia testowania](../development/testing-strategy.md). Zachować działającą ścieżkę JIV-54, w tym istniejące repozytorium i walidacje.

## 1. Wejścia i powroty (S3 / S4, F02)

- Z Home pierwszy nawyk oraz każdy kolejny korzysta z dokładnie tego samego katalogu i konfiguratora. Nie tworzyć osobnych formularzy dla onboardingu i dodatkowych nawyków. Zachować istniejące przejście z onboardingu do Home.
- Wejście przy wolnym miejscu; gdy brak wolnego miejsca, Home pokazuje przyczynę zgodnie z JIV-85/88 i pozostaje miejscem decyzji użytkownika. Nie otwierać martwego flow ani automatycznie archiwizować nawyków.
- Nagłówek „Dodaj nawyk” / “Create habit”; strzałka powrotu; bez globalnej nawigacji zakładek wewnątrz formularza. Zastosować istniejącą trasę `habits/create` i logiczne kroki katalog → formularz, niezależnie od implementacji tras.
- Wybór szablonu lub „Stwórz własny nawyk” otwiera formularz. Powrót z formularza (strzałka lub systemowy Back) prowadzi do katalogu i zachowuje szkic, zapytanie, rozwiniętą kategorię oraz pozycję/fokus, o ile praktyczne. Powtórne wybranie tego samego szablonu/custom przywraca szkic.
- Back z katalogu do Home w przypadku rozpoczętego szkicu wymaga potwierdzenia odrzucenia; kontynuacja edycji nie zmienia danych. Bez szkicu wrócić bez dialogu. Zmiana wyboru przy już edytowanym szkicu: patrz sekcja 9.
- Po potwierdzonym zapisie usuń zakończony flow ze stosu i pokaż utworzony nawyk na Home (ACTIVE lub SCHEDULED, według domeny). Anulowanie przywraca wcześniejszy kontekst Home; jeśli jest już nieważny, istniejący stabilny fallback Home. Nie tworzyć nawyku przy samym wyborze szablonu.

## 2. Katalog

Kolejność: nagłówek/pytanie, pole wyszukiwania, przewijany katalog, stale dostępne główne CTA tworzenia własnego nawyku (bez nakładania na listę). Zastosować tokeny i komponenty Playful Cozy, a nie osobną paletę. Karty kategorii z ikoną, nazwą, liczbą propozycji i stanem rozwinięcia. Rozwijanie jednej kategorii naraz, jak obecnie; ponowne dotknięcie zwija. Wiersz szablonu ma nazwę i akcję wyboru, bez konieczności przeglądania dodatkowego ekranu. Wynik wyszukiwania może pokazywać istniejącą częstotliwość szablonu jako podpowiedź (nie jako blokadę edycji).

| Trwały klucz kategorii | PL / EN | Szablony (istniejące ID) | Wstępny symbol z makiet |
| --- | --- | --- | --- |
| `health` | Zdrowie / Health | drink_water, eat_healthy, limit_sweets, eat_vegetables; uzupełnienia w sekcji 9 | liść |
| `activity` | Aktywność / Activity | walk, workout, run, stretch | hantel |
| `growth` | Rozwój / Personal growth | read, learn_language, meditate, learn_skill | kiełek |
| `everyday` | Codzienne życie / Everyday life | tidy_up, limit_phone, plan_day, journal | kalendarz |

Kolejność istniejących kategorii, 16 szablonów, ich klucze i wartości domyślne pozostają. Obecne propozycje tygodniowe: workout 3, run 2, learn_language 4, learn_skill 3; pozostałe DAILY. Po dodaniu dwóch uzupełnień łącznie 18 szablonów, w tym 6 w Zdrowiu. Nazwy/treści w zasobach Android, a kategorie i szablony niezależne od tłumaczenia; nie zmieniać kategorii zapisanych danych. JIV-119 dostarcza zatwierdzone ikony (lub jawnie zatwierdzony fallback), manifest i pomiar kontrastu/rozmiaru. Ikony z plansz są odniesieniem, nie eksportami zatwierdzonymi do integracji.

### Wyszukiwanie

- Lokalny filtr po nazwach szablonów w bieżącym języku aplikacji, bez połączenia sieciowego; ignoruje wielkość liter i białe znaki na krańcach zapytania. Nie wyszukiwać po obcojęzycznych tagach ani dodawać mechanizmu synonimów.
- Puste lub składające się z białych znaków zapytanie przywraca katalog. Niepuste wyświetla wszystkie pasujące szablony, grupowane według kategorii w jej ustalonej kolejności, z liczbą wyników. Nie wymaga ręcznego rozwijania grup wyników.
- Brak dopasowań to normalny stan pusty: wyczyść zapytanie lub utwórz własny nawyk. Przycisk custom pozostaje dostępny także przy każdej liczbie wyników i aktywnej klawiaturze (w razie potrzeby przewiń). Nie uzupełniać automatycznie nowego szkicu tekstem wyszukiwania.
- Zmiana języka odświeża nazwy i dopasowania w bieżącym języku; nie tłumaczy zapisanych danych użytkownika ani nie usuwa wprowadzonego szkicu.

## 3. Wspólny formularz

| Sekcja | Zachowanie |
| --- | --- |
| Twój nawyk | Edytowalna nazwa (wymagana) i opcjonalny opis. Szablon wypełnia wartości z zasobów aktualnego języka; własny nawyk zaczyna od pustych pól. Zapis korzysta z istniejącej normalizacji nazwy, limitów/obsługi błędów i zasad opisu. Bez dowolnego nowego limitu UI. |
| Częstotliwość | Dwie jawne opcje wzajemnie wykluczające: DAILY i WEEKLY_TARGET. Własny nawyk startuje z DAILY; przełączenie na WEEKLY_TARGET pokazuje cel 1–7 (obecny domyślny 3). Pamiętać uprzednio wybraną liczbę przy przejściu między trybami w tym szkicu. |
| Cel tygodniowy | Dokładnie jedna liczba 1–7. Wybrany cel jest tekstowo i semantycznie zaznaczony. Dowolne dni w tygodniu od poniedziałku do niedzieli; liczba nie jest wyborem dni tygodnia, a krótsze tygodnie nadal rozlicza domena wg obowiązującego kontraktu. |
| Data rozpoczęcia | Domyślnie dziś (implicit, według lokalnej daty biznesowej). Nową datę można wybrać na dziś lub przyszłość. Pokaż lokalną datę; dla daty dzisiejszej etykieta „Dzisiaj”/“Today”; daty w makietach są przykładami. Picker ma zatwierdzenie, anulowanie, możliwość powrotu do dzisiaj, miesiąc/rok i stan wyboru. Nie zmieniaj zapisanej w szkicu daty po obrocie/północy bez decyzji użytkownika; zachować aktualną regułę odtwarzania i walidację domeny. |
| Zapis | Jedno główne CTA „Zapisz nawyk”/“Save habit”; podczas zapisu blokuj powtórzenie i opuszczenie trwającej operacji. Po walidacji nie twórz drugiego nawyku nawet w wyścigu, po rotacji lub restarcie. Odzyskaj wynik istniejącego requestToken i pokaż sukces wyłącznie po potwierdzonym zapisie. |

Nie dodawać pola „wykonaj/unikaj”, rodzaju nawyku innego niż istniejąca częstotliwość ani przypisywania dni tygodnia. `LEGACY_WEEKDAYS` pozostaje zgodne do odczytu i obsługi istniejących rekordów; nie oferować nowego legacy harmonogramu.

## 4. Stany, błędy i pojemność

| Stan | Widoczne zachowanie |
| --- | --- |
| Walidacja | Błąd przy właściwym polu, tekstowy opis, scroll/fokus do pierwszego błędu; wszystkie wprowadzone dane zostają. Puste lub białe znaki w nazwie, przekroczenie istniejącego limitu, niedozwolona wartość celu (0/8) lub data zgodnie z domenowymi walidacjami. |
| Zapisywanie / odtwarzanie | Informacja w CTA, niedostępne powtórzenie akcji; brak fałszywego sukcesu. SavedStateHandle oraz istniejący requestToken zachowują dane, wybór i wynik; bez nowego mechanizmu persystencji. |
| Błąd odczytu/zapisu | Widoczny komunikat „Nie udało się zapisać nawyku. Wprowadzone dane zostały zachowane. Spróbuj ponownie.” / “Could not save your habit. Your entries are preserved. Please try again.” Retry jawnie inicjowany przez użytkownika, nie dodawać rekordu przy błędzie. Nie mylić z brakiem wyników wyszukiwania. |
| Brak wolnego miejsca przed wejściem | Home pokazuje rzeczywistą pojemność, stan zapełnienia i przyczynę blokady. Zachowuje dostęp do istniejących nawyków i zarządzania nimi. Profil startuje od jednego miejsca, a trwałe przyznania wynikają z JIV-88, nie z UI katalogu. |
| Konflikt miejsca przy zapisie | Atomowa weryfikacja pojemności w domenie; jeżeli ostatnie miejsce zostało zajęte, pokaż powód, zachowaj pełny szkic i nie twórz kolejnego rekordu. Odśwież aktualną pojemność/Home; jawne „Sprawdź dostępność” nie zapisuje nawyku. Po odzyskaniu wolnego miejsca przywróć „Zapisz nawyk”, nigdy automatyczny zapis. Przycisk „Sprawdź dostępność” w makiecie oznacza odświeżenie, a nie zmianę pojemności (sekcja 9). |
| Opuszczenie flow | Potwierdzenie odrzucenia rozpoczętego szkicu. „Kontynuuj edycję” zachowuje szkic, „Odrzuć zmiany” zamyka flow. Nie wywoływać odrzucenia przy samym powrocie do katalogu; osobna akcja przy zmianie wyboru zgodnie z sekcją 9. |

Każdy niezarchiwizowany nawyk zajmuje miejsce również przed startem, podczas pauzy i po zakończeniu cyklu. Archiwizacja zwalnia zajętość, trwałe przyznanie pozostaje. Zachować starsze profile ponad limit bez automatycznych zmian.

## 5. PL/EN — lokalizacja i etykiety

W makietach użyto istniejących odpowiedników zasobów, uzupełniając jedynie brakujące copy. Używać `strings.xml`, `plurals` dla liczników propozycji, wyników i razy; formatowanie dat według locale aplikacji. Bez tekstu zaszytego w ikonach. Zaakceptowane nowe lub doprecyzowane etykiety PL/EN:

| PL | EN |
| --- | --- |
| Szukaj nawyku | Search habits |
| Wyczyść wyszukiwanie | Clear search |
| Kategorie | Categories |
| Wyniki wyszukiwania | Search results |
| 1 propozycja / 2 propozycje / 5 propozycji | 1 suggestion / 2 suggestions / 5 suggestions |
| 1 wynik / 2 wyniki / 5 wyników | 1 result / 2 results / 5 results |
| Nie znaleziono nawyków | No habits found |
| Spróbuj wpisać inną nazwę lub stwórz własny nawyk. | Try another search or create your own habit. |
| Twój nawyk | Your habit |
| Dodaj opis | Add a description |
| Możesz wykonać ten nawyk w dowolne dni tygodnia (pon.–niedz.). | You can do this habit on any day of the week (Mon–Sun). |
| Odrzucić zmiany? | Discard changes? |
| Kontynuuj edycję / Odrzuć zmiany | Continue editing / Discard changes |
| Wprowadzone dane nie zostaną zapisane, jeśli opuścisz dodawanie nawyku. | Your entries will not be saved if you leave habit creation. |
| Wszystkie miejsca są zajęte | All habit slots are in use |
| Zarchiwizuj nawyk, aby zwolnić miejsce. Dane formularza zostały zachowane. | Archive a habit to free a slot. Your entries are preserved. |
| Sprawdź dostępność | Check availability |

Nie wyświetlać technicznych nazw DAILY, WEEKLY_TARGET, ID, tokenów ani flag. Użyć gramatycznie poprawnych form „1 raz”, „2–4 razy”, „5–7 razy” oraz “1 time”, “2–7 times”. Wersja EN jest zaakceptowana; istniejące tłumaczenia 16 szablonów zachować.

## 6. Dostępność i responsywność

- Utrzymać certyfikowane tokeny Playful Cozy, kolory oraz czytelne systemowe paski niezależnie od systemowego dark mode; kontrast minimum 4,5:1 dla tekstu i 3:1 dla istotnych konturów, ikon i oznaczeń. Sprawdzić faktyczne tło z gradientem i stanami, nie tylko tokeny.
- Minimum 48 × 48 dp dla wszystkich celów dotyku, w tym wierszy szablonów, strzałek, czyszczenia wyszukiwania, celów 1–7 i dat. Makiety pokazują kompozycję, nie narzucają mniejszych hitboxów.
- Przy 320 dp / 200% tekstu nie wymuszać stałych wysokości kart, ucinania etykiet ani ścieśniania fontu. Karty i etykiety rosną, tekst zawija się, treść w jednej pionowej strefie scroll. Dla tygodniowego 1–7 użyć zawijanych rzędów lub pionowego wyboru, jeśli siedem celów 48 dp nie mieści się. Picker korzysta z dostępnego trybu wprowadzania daty lub przewijanej alternatywy, gdy siatka nie mieści się; zachować tę samą walidację. Dialog może się przewijać, akcje pozostają dostępne. CTA przy klawiaturze/insetach nie zasłania błędu ani pola; przy braku miejsca w przewijanej treści na końcu.
- Semantyka nagłówków, grupy radiowej i wyboru celu, jawny stan rozwinięcia kategorii, opis „Wyczyść wyszukiwanie” bez dublowania ikoną, unikalne nazwy pól i błędów. Ikony dekoracyjne nie są osobnymi elementami fokusu. Dla daty odczytaj pełną datę oraz stan wyboru/wyłączenia.
- Kolejność fokusu: powrót → nagłówek → wyszukiwanie/kategorie lub pola formularza → częstotliwość/cel → data → główna akcja. Po walidacji fokus do błędnego pola, po dialogu do otwierającej kontrolki. Wspieraj klawiaturę, TalkBack (szczegółowy audyt MVP), systemowy Back i ograniczony ruch.
- JIV-105: ukierunkowany odbiór rzeczywistych renderów PL/EN 411 dp / 100% oraz 320 dp / 200%, w tym długie nazwy szablonów, dynamiczne błędy, klawiatura i dialog. Nie uznawać makiet za wyniki testów emulatora.

## 7. Zachowane decyzje domenowe

Brak zmian w schemacie Room, regułach pojemności, 60 aktywnych dniach, tygodniu pn–nd, progu tygodnia częściowego, domyślnie 2 pauzach i 3 neutralnych Skip na cykl, +10 DAILY / +50 WEEKLY_TARGET, F1/F2/F3/F4 i powrocie Jive po FULL_SUCCESS. Brak zmian w historycznych punktach, resetach, odblokowaniach lub ekonomii. Nie zmieniać Jive ani animacji. Brak nowych sieciowych usług.

## 8. Weryfikacja i przekazanie

| Przypadek | Oczekiwanie dla JIV-105 |
| --- | --- |
| Pierwszy i późniejszy nawyk, Home pełny | Ta sama trasa/formularz; blokada przy braku miejsca; stabilny kontekst po back i zapisie. |
| Katalog PL/EN | 4 kategorie, 18 szablonów po uzupełnieniu; istniejące 16/defaulty; poprawne grupowanie, rozwinięcie, wyszukiwanie (np. „TRENING”, “work”), pusty wynik, wyczyszczenie, custom dostępny. |
| DAILY / tygodniowy | Szablon i custom, edycja, 1 i 7, odrzucenie 0/8, bez dni tygodnia; zachowany stary rekord legacy. |
| Walidacja i data | Biała/pusta nazwa, istniejący limit, opcjonalny opis, dziś/przyszłość, zmiana miesiąca/roku, odrzucenie wczorajszej nowej daty, obrót/północ i anulowanie pickera. |
| Back/szkic | Odtworzenie katalogu i tego samego szkicu, dialog odrzucenia, pozostanie w edycji, zmiana wyboru wg akceptacji. |
| Zapis | Oficjalny use case, podwójny tap, obrót/restart, błąd storage, retry, atomowy wyścig na ostatnie miejsce; zachowane dane i brak duplikatu. |
| UI i regresja | PL/EN 411 dp / 100% i 320 dp / 200%; kontrast, semantyka, długie etykiety, fokus, klawiatura; DEV API 35 + ukierunkowana regresja wg AGENTS.md; pełna regresja przed merge major feature; TalkBack szczegółowo w MVP. |

W JIV-104: przegląd plików i odnośników, inspekcja 11 makiet PL oraz odpowiedników EN (statyczne koncepcje). Brak zmian wykonywalnych, dlatego testy JVM, Gradle/Android, emulator i TalkBack **NOT RUN** w dokumentacyjnym PR. Wyniki wykonawcze należą do JIV-105, a eksport ikon i pomiar do JIV-119. Nie scalać bez osobnej zgody właściciela. Po scaleniu projektu realizować JIV-119 przed JIV-105.

## 9. Zatwierdzone decyzje (29.12.2026)

1. **Nowe startery** (wcześniej uzgodnione w JIV-54, brakujące w aplikacji): w kategorii Zdrowie, domyślnie DAILY, edytowalne jak pozostałe. Zatwierdzone copy: „Bez podjadania” / “Avoid snacking” — „Zaplanuj posiłki i ogranicz nieplanowane przekąski.” / “Plan your meals and reduce unplanned snacking.”; „Regularny sen” / “Regular sleep” — „Kładź się spać o ustalonej porze.” / “Go to bed at a regular time.”. Żadna specjalna mechanika wykonaj/unikaj.
2. **Zmiana wyboru** w katalogu: obecnie ponowne wybranie tego samego szablonu odzyskuje szkic, inny wybór inicjuje nowy. Zatwierdzone zabezpieczenie: jeśli użytkownik rzeczywiście zmienił dotychczasowe pola, potwierdzenie zamiany szkicu przy wyborze innego szablonu/custom; anulowanie zachowuje wcześniejszy wybór. Bez faktycznej edycji bez dodatkowego dialogu. Nie mylić tego dialogu z powrotem do katalogu ani zmieniać innych zasad trwałości.
3. **Konflikt przy zapisie**: jawny „Sprawdź dostępność” odświeża odczyt pojemności bez próby tworzenia; po odzyskaniu miejsca powraca jawne „Zapisz nawyk”. Jeśli aktualna architektura nie oferuje bezpiecznego odczytu w tym kontekście, dostarczyć zgodny z JIV-88 odczyt stanu albo zgłosić blocker do uzgodnienia; nie zastępować sprawdzenia dostępności próbą zapisu bez akceptacji właściciela. Bez nowej reguły przyznawania miejsc i bez automatycznego archiwizowania.
4. **Przegląd EN**: plansze EN i dwujęzyczne copy tej specyfikacji zatwierdzone wraz z wcześniejszym kierunkiem PL. Dokładny render Compose i pomiary dostępności pozostają częścią implementacji.

## Zależności

[JIV-104](https://linear.app/jivana/issue/JIV-104) → [JIV-119](https://linear.app/jivana/issue/JIV-119) → [JIV-105](https://linear.app/jivana/issue/JIV-105). Zachować [JIV-54](https://linear.app/jivana/issue/JIV-54), [JIV-99](https://linear.app/jivana/issue/JIV-99), [JIV-101](https://linear.app/jivana/issue/JIV-101), [JIV-102](https://linear.app/jivana/issue/JIV-102), [JIV-88](https://linear.app/jivana/issue/JIV-88) oraz [JIV-85](https://linear.app/jivana/issue/JIV-85).
