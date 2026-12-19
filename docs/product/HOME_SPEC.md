# HOME_SPEC — JIV-103

Status: **APPROVED — HOME_SPEC i wszystkie sześć makiet zaakceptowane ostatecznie**, 2026-12-16. Specyfikacja projektowa; bez implementacji UI.
Baza kodu: develop `6dd58e4a93a03c5e98856d5bdfa3ff974eefbfdf`.
Właściciel implementacji: JIV-85, dopiero po osobnym zleceniu Stage 2.

## Aktualizacja zakresu Stage 2 po akceptacji audytu

[Kontrakt rozwoju MVP](JIVANA_MVP_EXPANSION_SPEC.md) zastępuje wcześniejszy limit jednego aktywnego nawyku. Autorytatywne pozostają akceptacje makiet, architektura nawigacji, kompozycja pokoju Stage 1 i zasady dymku. Historyczne snapshoty opisują stan w chwili akceptacji.

- [JIV-88](https://linear.app/jivana/issue/JIV-88) jest P0 w MVP. Przed integracją Stage 2 dostarcza pojemność profilu, migrację i jednoznaczne tożsamości cykli. [JIV-131](https://linear.app/jivana/issue/JIV-131) i [JIV-132](https://linear.app/jivana/issue/JIV-132) są Done po scaleniu PR #57 i #58. Home konsumuje walidację, limity, wykorzystanie, pozostałe jednostki i uprawnienia z domeny.
- Przy kilku nawykach Home ma jawny wybór nawyku, odtwarzany przy powrocie. Karta i zapis używają pary habitId/cycleId. Obszar miejsc pokazuje wolną pojemność i postęp globalnego progu. Brak wolnego miejsca blokuje dodanie także po bezpośrednim wywołaniu zapisu. Reguła wyboru przy archiwizacji lub już nieważnym kontekście ma przewidywalny fallback. Konflikt starszych danych ponad limit nie może automatycznie archiwizować pozostałych nawyków.
- Po zakończeniu karta pokazuje 60/60 i zapisane saldo końcowe. JIV-107/JIV-80 zatwierdzą i dostarczą kontynuację, archiwizację oraz dodanie przy wolnym miejscu. Do dostępności podsumowania i kontynuacji wyświetlać wyłącznie dostępne działania. Pierwotne makiety pokazują stan jednej karty.
- Dymek pozostaje jeden. HIDDEN i wiarygodny RETURN pochodzą ze wspólnej projekcji globalnej, a zwykłe ryzyko i akcje z wybranego cyklu. Rozliczenie, które tylko kończy cykl lub któremu towarzyszy drugi ukrywający cykl, nie tworzy dymku RETURN. Zmiana kontekstu lub opuszczenie Home kończy prezentację. [JIVE_CONDITION_SPEC](JIVE_CONDITION_SPEC.md).
- Pokój z PR #55 i manifest z PR #59 są zaakceptowaną sceną Stage 1 oraz bezpłatnym pokojem startowym. [JIV-85](https://linear.app/jivana/issue/JIV-85) i [JIV-117](https://linear.app/jivana/issue/JIV-117) pozostają In Progress. Relacja JIV-85 → JIV-117 oznacza weryfikację pełnego renderu po Stage 2. Pokoje dodatkowe i darmowe wakacje mają zadania JIV-92 i JIV-135.

## 1. Źródła i poziom zatwierdzenia

**Zatwierdzone decyzje właściciela, 2026-12-16:** (1) wykonanie jednym
kliknięciem bez potwierdzenia; (2) segmentowy wskaźnik tygodnia; (3) punkty
razem z postępem cyklu; (4) osobny przycisk Korekta; (5) potwierdzenie Pauzy,
Skip i archiwizacji; (6) archiwizacja przez trzy kropki na karcie nawyku;
(7) ukryty Jive = ten sam pokój bez maskotki; (8) zachować pokój, nawigację
oraz kolorystykę; (9) błąd zapisu lokalny, bez usuwania zawartości Home.
Źródło: formalne polecenie właściciela „JIV-103 — Home Design Specification”.
Te dziewięć decyzji pozostaje zaakceptowane.

### Formalna akceptacja końcowa — 2026-12-16

Zatwierdzający: **Marek Janczak, właściciel produktu**. Źródło: jawne polecenie
w tym czacie „JIV-103 — Final product approval”, po review HOME_SPEC z commita
`7b8a7b1` w PR #56. Zakres: osiem decyzji poniżej, łącznie **17 zatwierdzonych
decyzji produktowych**. Akceptacja produktowa nie oznacza wdrożenia UI ani wykonania przyszłych testów.
Ostateczna akceptacja sześciu poprawionych makiet jest zapisana poniżej.

10. Dzień wznowienia aktywny: 25/60 → 26/60 już przy wznowieniu → 27/60 następnej aktywnej daty.
11. Korekty wcześniejszych rozliczonych okresów dozwolone w niezakończonym cyklu,
    również podczas pauzy dla wcześniejszej uprawnionej daty.
12. Zakończone i zarchiwizowane cykle tylko do odczytu, bez korekt.
13. Dopisywanie wykonań poza granicami cyklu niedozwolone.
14. Dopisanie przez Korektę: jawne kliknięcie zapisu, bez dodatkowego dialogu;
    cofnięcie wykonania wymaga potwierdzenia.
15. Dymek nad Jive’em wewnątrz sceny, fallback pod pokojem przy braku miejsca/dużym tekście.
16. Okrągły przycisk wykonania zgodny z zaakceptowanym mockupem.
17. Wyczerpanie Skip/Pause blokuje kolejne użycie danej funkcji.

O1/O2 zamknięte produktowo. Walidacja wymaga przyszłego [JIV-131](https://linear.app/jivana/issue/JIV-131).
Historia: wersja 7b8a7b1 wskazywała te kwestie jako otwarte i proponowała dymek
pod pokojem. Powyższa akceptacja zastępuje te zapisy; historia pozostaje w Git.

Referencje oglądnięte przy przygotowaniu specyfikacji:

- [Oryginalny Playful Cozy](design-references/playful-cozy-approved.webp).
- [Zatwierdzony board Home JIV-85](https://github.com/jaskotel1/jivana-app/blob/e0cd877ee94aa35fd64ec5e362610fc3c60fb66e/docs/product/design-references/jive-room/home-brief.png).
- [Rzeczywisty zaakceptowany render ffcc5e2](https://github.com/jaskotel1/jivana-app/blob/ffcc5e2/docs/product/design-references/jive-room/verification/home-equipped.png).
- [Zapis akceptacji e0cd877](https://github.com/jaskotel1/jivana-app/blob/e0cd877ee94aa35fd64ec5e362610fc3c60fb66e/docs/product/design-references/jive-room/README.md)
  oraz [PR #55 — Draft, bez merge](https://github.com/jaskotel1/jivana-app/pull/55).
- [Design System](jivana-design-system.md), [komponenty](jivana-design-system-components.md),
  [JIV-99](mvp-journey-navigation.md), [Back/Up D08](mvp-navigation-variant-a.md).

Render ma pierwszeństwo przed ilustracyjnymi uproszczeniami boardu w zakresie
pokoju/Jive’a. Board nie zatwierdza sklepu, dzwonka, dodatkowych slotów ani nowej
maskotki. Nie przenosić ich do Home. Akceptacja Stage 1 nie zatwierdza jeszcze
wdrożenia nowych stanów i kontrolek opisanych poniżej; ich projekt został
ostatecznie zaakceptowany w ramach JIV-103.

## 2. Układ i komponenty

Kolejność: istniejący pokój z Menu → dymek/status → karta nawyku → wspólna karta
postępu i punktów → Pauza / Pomiń / Korekta. Biały dolny pasek Home / Progress /
Jive i lawendowa kapsuła aktywnej sekcji pozostają jak w zaakceptowanej powłoce.
Menu na pokoju nadal prowadzi do Settings. Trzy kropki należą do nawyku, nie do
menu aplikacji. Pokój zachowuje wszystkie **10 slotów**, warstwy, kadr, proporcje,
wysokość i położenie Jive’a z ffcc5e2; kontrolki nie nakładają się na postać.
Każdy komunikat kontekstowy na Home i w zakładce Jive domyślnie pojawia się
w chmurce wewnątrz pokoju. Przy widocznym Jive ogonek wskazuje postać.
W HIDDEN chmurka nie ma ogonka. Cały komponent, łącznie z ogonkiem, zostaje
poza sylwetką i włosami w całym zakresie ruchu, z dala od Menu i istotnego
wyposażenia. To natywny komponent Compose z tekstem PL/EN, który zawija się
i rośnie z treścią. Fallback pod pokojem jest dopuszczalny tylko wtedy,
gdy rzeczywiste ograniczenia dostępności uniemożliwiają zmieszczenie pełnej
chmurki w bezpiecznej części sceny. Wtedy cały tekst przechodzi pod pokój
bez ogonka, obcinania i zmniejszania czcionki.

JIV-110 doprecyzowuje priorytety, ton, warunek i czas prezentacji RETURN.
Odnośnik „O kondycji” przy scenie jest drugorzędny i prowadzi do zakładki Jive,
w której znajduje się karta „Jak się ma Jive?”. [JIVE_CONDITION_SPEC](JIVE_CONDITION_SPEC.md)

Treść pod pokojem: kolumna do 600 dp, margines 16 dp, odstępy sekcji 24 dp,
karty radius 24 dp / padding 16 dp / odstępy 12 dp. Cała treść pomiędzy paskami
jest przewijalna; pokój zachowuje własną geometrię. Brak wymogu zmieszczenia
wszystkich kontrolek nad foldem. Stosować istniejące role i komponenty DS:
`surfaceContainerLowest`, `primary`, Success, Warning i Error; jeden Playful Cozy
również przy systemowym night mode. Bez lokalnej nowej palety i gradientów.

| Komponent | Wygląd i dane | Interakcja / semantyka |
| --- | --- | --- |
| Karta nawyku | Pełna nazwa (`titleMedium`), DAILY / WEEKLY_TARGET, lokalna data, opis statusu, ⋮ w osobnym celu 48 dp. DAILY: stan dzisiejszej daty. Weekly: dodatkowo zakres pn–nd, cel, próg i postęp | Okrągły przycisk wykonania po prawej, około 54 dp, cel ≥48 dp; osobna Korekta. Nie czynić całej karty przełącznikiem. Aktywacja wykonania zapisuje `completed=true`, nigdy toggle |
| Wskaźnik tygodniowy | Tyle segmentów, ile rzeczywisty próg `T` (1–7), nie siedem przypisanych dni. Wypełnione `min(C,T)`; puste pozostałe; neutralne jednostki Skip mają odrębny wzór/oznaczenie. Tekst zawsze podaje prawdziwe `C`, także ponad T | Nieinteraktywny, jedna semantyczna grupa. „Wykonania 2, próg 3, cel ustawiony 4 w tygodniu; po Skip wymagane 2”. Segmenty nie są checkboxami ani datami; brak fałszywego wykonania za Skip |
| Postęp cyklu + punkty | „Dzień N z 60”, „Pozostało 60−N aktywnych dni”, pasek 8 dp, saldo „Punkty cyklu: P” (`titleLarge`). W pauzie „Osiągnięto N z 60”. Przyszły start: 0/60 | Odczyt `HabitCycleProgress` i salda tego samego cycleId. Punkty nie są walutą sklepu ani globalnym saldem. Brak akcji resetowania punktów. Szczegóły kierują do Progress wyłącznie po dostępności docelowej trasy |
| Pauza / Pomiń / Korekta | Osobne podpisane SecondaryButton, ikona pomocnicza; limity „Pozostało pauz: {remainingPause} z {pauseLimit}”, „Pozostało Skip: {remainingSkip} z {skipLimit}” | Każdy licznik limitu występuje tylko raz, przy właściwej akcji; bez powtórnego podsumowania liczbowego pod rzędem przycisków. Priorytet poniżej wykonania. Przy braku miejsca pionowo, min. 48 dp każda. W PAUSED głównym CTA jest „Wznów”; blokady i powody według sekcji 5 |
| Menu ⋮ | „Więcej opcji nawyku: {nazwa}”; pozycja „Zarchiwizuj nawyk” z ikoną | Otwiera ConfirmationDialog. Bez natychmiastowej archiwizacji, bez opcji przywrócenia archiwum |
| Dymek | Powierzchnia DS, tekst rośnie i zawija się, bez tekstu w bitmapie. Przekazuje sukces zapisu / status / wyjaśnienie ukrycia | Katalog zdarzeń i tekstów należy do JIV-83. Brak własnego algorytmu intensywności i rotacji. JIV-103 definiuje miejsce i wymagane wejścia: empty, ready, recorded, paused, Skip, hidden, return, completed; błąd techniczny pozostaje przy akcji |


Przycisk wykonania używa istniejących tokenów DS. Przed zapisem: jasna powierzchnia,
lawendowy obrys i znacznik; po zapisie: Success zielone wypełnienie i biały ✓.
DAILY i WEEKLY_TARGET mają tę samą formę. Po dzisiejszym wpisie disabled dla
kolejnego zapisu; cofnięcie wyłącznie przez Korektę. Saving: wskaźnik wewnątrz
okręgu i blokada duplikatu, bez zmiany rozmiaru. Dostępna nazwa „Wykonaj {nazwa}
za {data} / Complete {name} for {date}”, potem „Wykonano / Completed”; opis
saving i disabled. Wciśnięcie nie przełącza true/false. Przy długiej nazwie tekst
zawija się obok odrębnego celu. Osiągnięty cel weekly nie blokuje kolejnych
kwalifikujących się dat.

### Pomocniczy schemat zaakceptowanej pętli

Poniższe makiety strukturalne uzupełniają zatwierdzony board i render. Każdy
wariant dziedziczy **ten sam pokój, Menu i dolną nawigację** z referencji.
Nie są nowym renderem aplikacji ani zapisem akceptacji wizualnej.

```text
EMPTY                    DAILY — PRZED              DAILY — PO COMMIT
[dymek: empty]           [dymek: ready]             [dymek: recorded]
[Twój pierwszy nawyk]    [Spacer                 ⋮] [Spacer                 ⋮]
[Utwórz nawyk]           [Codziennie · dziś]        [Codziennie · dziś]
                        [○ po prawej: Wykonaj]    [●✓ po prawej: Wykonano]
                        [Dzień 25/60 | 35 zostało] [Dzień 25/60 | 35 zostało]
                        [Punkty cyklu: P]         [Punkty cyklu: P]
                        [Pauza][Pomiń][Korekta]    [Pauza*][Pomiń][Korekta]
                        * po wykonaniu: przyczyna blokady pauzy

WEEKLY — PRZED CELEM      WEEKLY — CEL OSIĄGNIĘTY    PAUSED / HIDDEN
[Spacer               ⋮] [Spacer                 ⋮] [status pauzy / ukrycia]
[Cel ustawiony: 3/tydz.] [Cel ustawiony: 3/tydz.]   [Spacer                 ⋮]
[Próg: 3 · wykonania: 2] [Próg: 3 · wykonania: 3]   [W pauzie od {data}]
[■ ■ □]                 [■ ■ ■]                   [Wznów]
[Wykonaj — jeśli dziś   [Cel osiągnięty; okres     [Osiągnięto 25/60]
 brak wpisu]             jeszcze otwarty]          [Pozostało 35 | punkty P]
[postęp cyklu + P]      [Wykonaj — jeśli dziś      [Pomiń — disabled]
[Pauza][Pomiń][Korekta]   brak wpisu]               [Korekta wcześniejszej daty]
                        [postęp cyklu + P]         [Lista Skip / Cofnij]
                        [Pauza][Pomiń][Korekta]    [pokój bez Jive, gdy hidden]
```

Wykonanie DAILY nie zmienia dnia cyklu; +10 pojawia się po zamknięciu okresu,
nie w momencie kliknięcia. Weekly +50 również dopiero po FULL_SUCCESS.

## 3. Kontrakt danych i rozliczenia

Istniejące kontrakty JIV-52/54/55/56/57/58/59/76/78/79 są wejściem, nie nowymi
decyzjami UI. Jeden niezarchiwizowany nawyk; DAILY i WEEKLY_TARGET 1–7.
LEGACY_WEEKDAYS pozostaje ścieżką zgodności odczytu i walidacji, bez nowego
selektora na Home. Cykl = 60 **aktywnych dat**, nie 60 wykonań; Skip nie zatrzymuje
kalendarza. Jedno wykonanie na lokalną datę; historycznej daty nie przeliczać
na inną strefę. Zmiana częstotliwości nie jest akcją Home.

Dane widoku: habitId/cycleId, nazwa lokalizowana lub własna, harmonogram,
start/status, dzisiejszy wpis, `activeDays`, pozostałe dni, znany `endDate`,
pozostałe starty pauzy, otwarta pauza, okres i jego rewizja, aktywne jednostki
Skip i limit, saldo punktów, `JiveCondition.hidden`, stan operacji i lokalny błąd.
Nie pokazywać diagnostyki epoch, rewizji, enumów i ID użytkownikowi.

Dla tygodnia rozdzielić cztery wartości:

- **G** — skonfigurowany cel, np. 3/tydzień; nie zmienia się przez pauzę.
- **A / T** — aktywne daty danego tygodnia w cyklu i próg `T=ceil(G×A/7)`.
  A obejmuje aktywne daty okresu według kalendarza, nie tylko dni już minione.
- **C / K / R** — rzeczywiste wykonania, liczba Skip, próg po Skip `R=max(T−K,0)`.
- **Wynik** — PENDING do zamknięcia; potem FULL_SUCCESS gdy C≥T,
  CONDITIONAL_SUCCESS gdy R≤C<T, FAILURE gdy C<R; zero aktywnych dni neutralne.

Przykład częściowego tygodnia: G=3, A=4 → T=2. Pokazać „Cel: 3/tydzień;
próg w tym tygodniu: 2 (4 aktywne dni)”, C=1 jako `■ □`. Przy K=1 nadal dwa
segmenty, jeden oznaczony jako neutralny Skip, R=1. C=1 nie jest pełnym sukcesem.
Tydzień pn–nd; koniec cyklu może skrócić ostatni okres. Rozliczenie następuje
po końcu okresu, nie po samym osiągnięciu T. Mieszany tydzień zamknięty w pauzie
rozlicza się jednokrotnie przy wznowieniu; pełny tydzień pauzy bez obowiązku.
Nie etykietować brakujących dni otwartego tygodnia jako porażek.

Punkty: DAILY/legacy FULL_SUCCESS +10, weekly FULL_SUCCESS +50 niezależnie od
G, częściowego tygodnia i nadwykonań; pozostałe wyniki 0. Korekty zmieniają
saldo zgodnie z ledgerem. F1/F2 bez kary punktowej, F3 resetuje tylko punkty
własnego cyklu, F4 ukrywa Jive’a. Neutralność/Skip/pauza nie resetują serii
porażek. FULL_SUCCESS czyści tylko serię własnego cyklu; odzyskiwanie nastroju
jest stopniowe. Korekta nie refunduje automatycznie historycznego RESET.
Sam Skip nie przyznaje punktów ani rzeczywistych wykonań. [Zasady serii regularności](JIVANA_MVP_EXPANSION_SPEC.md#seria-regularności) są wspólne dla Progress, odznak i rankingu.
Nie zmieniać osiągnięć ani przedmiotów; nie projektować tu ekonomii sklepu.

## 4. Macierz stanów Home

Każdy wiersz zachowuje powłokę i pokój. Status ukrycia Jive’a jest niezależny
od statusu nawyku, loading i błędów; nie wyłącza dostępnych działań.

| Stan | Widok / dane | Akcje i wynik |
| --- | --- | --- |
| Initial loading | Pokój o znanym stanie, „Wczytywanie nawyku…”, LoadingState zamiast danych. Bez zmyślonego 0/60, salda czy empty | Bez mutacji do odczytu. Menu i zakładki działają; nie uruchamiać onboardingu z powodu loading |
| Empty po poprawnym odczycie | EmptyState „Twój nawyk zaczyna się tutaj” / “Your habit starts here”; opis i jedno CTA „Utwórz nawyk” / “Create habit”. Brak karty punktów fikcyjnego cyklu | CTA → istniejący katalog/formularz; zapis → Home, anulowanie → ten sam empty. Progress zachowuje dostęp do historii/archiwum |
| DAILY przed wykonaniem | Nazwa, dziś, „Jeszcze niewykonano”, wykonanie enabled, N/60 i saldo | Jedno kliknięcie → lokalny zapis → po commit ✓. Bez dialogu i optymistycznego sukcesu |
| DAILY po wykonaniu | ✓ „Wykonano dzisiaj” / “Completed today”. Status nie jest nowym CTA | Brak kolejnego wykonania tej daty; osobna Korekta. Pauza blokowana przy istniejącym wykonaniu od dziś, z wyjaśnieniem |
| Weekly C<T | Cel G, próg T, ewentualnie R, C i segmenty; otwarty okres opisany neutralnie | Wykonaj gdy dzisiaj brak wpisu; po wpisie ✓ dla dziś i Korekta. Bez dziennej porażki za inne daty |
| Weekly C≥T | „Cel na ten okres osiągnięty” i prawdziwe C, pełne segmenty; PENDING podpisany „Rozliczenie po zakończeniu okresu” | Nadal można rejestrować następne rzeczywiste daty, maks. raz/dzień. Nie przyznawać +50 za każde wykonanie; Skip nie znika automatycznie |
| Częściowy tydzień | G i T widoczne równocześnie; wyjaśnienie A i zakresu; przykład w sekcji 3 | Te same akcje, bez sztucznego zwiększania T do G ani segmentów „brakujących dni” |
| Dzień bez obowiązku / SCHEDULED | „Start {data}” lub „Dziś bez obowiązku” / “No obligation today”; bez porażki. Przyszły cykl 0/60 | Wykonanie i nowy Skip disabled z powodem; korekta wcześniejszej kwalifikującej się daty możliwa. Weekly nie przypisuje dni obowiązku: osiągnięty cel sam w sobie nie blokuje wykonania |
| Skip aktywny | DAILY: „Pominięto neutralnie”, weekly: konkretna jednostka okresu, K i R; widoczna lista aktywnych Skip z datą okresu/jednostką | Potwierdzone Pomiń dodaje jednostkę, nie wykonanie. Cofnij Skip dla konkretnej jednostki zwalnia limit. Prawdziwe wykonanie nadal możliwe; nie usuwa Skip |
| PAUSED | Status, data rozpoczęcia, osiągnięte N/60, 60−N, saldo, brak prognozowanej daty końca otwartej pauzy. Jive zachowuje stan | Wznów enabled również przy 0 pozostałych startów; bez nowego potwierdzenia. Dziś Wykonaj i nowy Skip disabled. Dostępne wcześniejsze korekty i cofnięcie Skip według sekcji 5; ⋮ dostępne |
| Limit Pause/Skip = 0 | Kontrolka widoczna disabled, obok „Wykorzystano limit pauz: {pauseLimit}” / “Pause limit reached: {pauseLimit}” lub analogiczny tekst z {skipLimit} | Brak obejścia, opłaty, automatycznej kary lub archiwizacji. Wznowienie i uprawnione cofnięcie Skip nadal działają; cofnięcie Skip przywraca jednostkę, wznowienie nie zwraca startu pauzy |
| Archiwizacja | Dialog ze skutkiem zachowania historii. Stara karta pozostaje podczas zapisu | Po potwierdzonym zapisie i odczycie → empty, możliwość nowego nawyku. Back nie przywraca archiwizacji; archiwum tylko do odczytu |
| Jive hidden | Dokładnie ten sam wyposażony pokój bez postaci, jej cienia i efektów; jedna chmurka bez ogonka w bezpiecznej strefie sceny. Fallback pod pokojem wyłącznie przy rzeczywistym braku bezpiecznego miejsca na pełny tekst. HIDDEN + PAUSED zachowuje jeden komunikat o kryjówce i przerwie | Wszystkie uprawnione działania nawyku i zakładki pozostają. Brak ręcznego „Pokaż Jive’a”. Powrót według projekcji domenowej po FULL_SUCCESS, weekly dopiero po rozliczeniu |
| Jive wraca | Ten sam renderer, pozycja i pokój; komunikat RETURN z JIV-83 wyłącznie po wiarygodnym potwierdzeniu przyczyny. Gdy w tej samej obserwacji cykl jest zakończony, karta nadal pokazuje COMPLETED | Bez timera. RETURN zastępuje następne kwalifikujące się zdarzenie, nowy kontekst lub HIDDEN. Wyjście z Home kończy prezentację, bez ponownego odtwarzania po wejściu lub restarcie. Aktualna kondycja i reakcje pozostają niezależne |
| Saving | Zachować dane i wysokość akcji, wskaźnik oraz „Zapisywanie…” / “Saving…” przy operacji | Blokada równoległych mutacji nawyku, także z dialogu; nawigacja dostępna. Wynik dopiero z zatwierdzonego odczytu Room |
| Błąd zapisu | Lokalny ErrorState przy źródłowej akcji/dialogu; nazwa, pokój, postęp i saldo pozostają. „Nie udało się zapisać” / “Could not save” | Bez sukcesu i reakcji. Odczyt stanu przed retry niepewnego zapisu, ponowna walidacja; „Spróbuj ponownie” / “Try again” dla nadal dopuszczonej operacji |
| Błąd odczytu | Z ostatnimi danymi: opis odświeżania/błędu przy sekcji. Bez danych: ErrorState zamiast empty | Retry odczytu, Menu/zakładki; mutacje zależne od nieznanych danych disabled. Nie kasować pokoju ani pozostałych poprawnych sekcji |
| Dzień 60 i COMPLETED | W dniu 60 jeszcze aktywny 60/60, 0 pozostało. Po jego końcu „Cykl zakończony”, 60/60 i saldo po finalnym rozliczeniu | Brak nowego obowiązku i nowego Skip/Pause. Podsumowanie po dostępności JIV-107/80; bez martwego CTA. Archiwizacja zwalnia miejsce. Po dostarczeniu JIV-80 udostępnić jawną kontynuację z nowym cycleId oraz dodanie nawyku przy wolnym miejscu. Zakończony cykl jest tylko do odczytu zgodnie z JIV-131 |
| Starszy profil ponad przyznany limit | Pokazać zachowane nawyki i brak wolnego miejsca | Użyć reguły migracji JIV-88. Dodanie jest dostępne po zwolnieniu miejsca lub trwałym zwiększeniu pojemności |

## 5. Dokładne uprawnienia — zweryfikowane w kodzie

Punkty odniesienia (względem bazy develop):
[completion DAO](../../app/src/main/java/com/uniccomj/jivana/data/local/dao/HabitHistoryDao.kt),
[repozytorium wykonań](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitHistoryRepository.kt),
[pauzy](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitCycleRepository.kt),
[Skip](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitSkipRepository.kt),
[projekcja uprawnień Skip](../../app/src/main/java/com/uniccomj/jivana/data/repository/HabitPeriodPersistence.kt).

**Wykonanie / korekta:** ten sam `SetHabitCompletionUseCase(habitId,date,completed)`.
Repozytorium odrzuca przyszłość. DAO odrzuca archiwum, datę przed startem i datę
objętą pauzą; DAILY/legacy wymaga zaplanowanej daty, weekly nie wymaga dnia
przypisanego w harmonogramie. Brak limitu „ostatnich 7/30 dni”, brak blokady samego
zamknięcia okresu. Aktualna pauza nie zabrania korekty wcześniejszej aktywnej daty.
Brak globalnego sprawdzenia ACTIVE/COMPLETED i granicy 60 dni w zapisie wykonania;
weekly może przyjąć także datę poza końcem cyklu. To potwierdzona luka implementacji do naprawy w JIV-131,
nie zgoda na dodawanie wykonań poza cyklem przez Home. Nie utożsamiać tego API
z bardziej restrykcyjnymi uprawnieniami Skip.

**Korekta w UI:** osobny przycisk otwiera S5 z dzisiejszą datą; wcześniejszą datę
wybiera się przez Progress (ten sam S5 i ten sam zapis). Pokazać datę i stan,
„Oznacz jako wykonane” / “Mark completed” albo „Cofnij wykonanie” / “Undo completion”.
Nie autozapisywać przy otwarciu lub zmianie daty. Zamknięty okres może zmienić
wynik, punkty i kondycję; pokazać tę informację przed zapisem. Cofnięcie wymaga
potwierdzenia. Dopisanie wymaga jawnego kliknięcia zapisującego, bez dodatkowego
dialogu. Aktywny lub wstrzymany niezakończony cykl pozwala poprawiać wcześniejsze
uprawnione daty, także rozliczone okresy. COMPLETED/ARCHIVED tylko do odczytu;
daty poza granicami cyklu niedozwolone. To zatwierdzony kontrakt do egzekwowania
w domenie/persystencji przez JIV-131, nie deklaracja gotowej walidacji. Niedostępna data ma widoczny powód
bez aktywnej mutacji. Zapis wraca do konkretnego źródła, z odświeżonym wynikiem.

**Pause:** dwa starty na cykl, również przy wznowieniu tego samego dnia. Repozytorium
odrzuca nową pauzę przy nieaktywnym cyklu, wykonaniu od wskazanej daty wzwyż,
konflikcie zaobserwowanej daty/harmonogramu, zerowym limicie lub konflikcie ze Skip.
Konflikt Skip wymaga najpierw jawnego cofnięcia kolidującej jednostki; bez kasowania
jej w tle. „Dziś już wykonano — najpierw użyj Korekty” opisuje konflikt wykonania.
Wznowienie nie zużywa następnej pauzy; powtórzenie nie dubluje skutku. Nie można
wznawiać archiwum ani cofać daty przed start pauzy/zaobserwowaną granicę.

**Skip:** trzy neutralne jednostki na cykl; DAILY jedna na obowiązek, weekly
maksymalnie T na okres. `canChange` wymaga niezarchiwizowanego cyklu ACTIVE lub
PAUSED według najpóźniejszej zaobserwowanej daty. Nowe użycie w pauzie odrzucone;
cofnięcie istniejącego jest dopuszczone także w pauzie i przy zerowym limicie,
jeśli okres/jednostka nadal kwalifikuje się. Okres musi istnieć, jego start nie
może być przyszły, numer jednostki musi mieścić się w 1..T. Repozytorium dopuszcza
też korekty wcześniejszych okresów tego cyklu. COMPLETED/ARCHIVED blokuje dodanie
i cofnięcie Skip; rollback zegara nie otwiera zamkniętych uprawnień. Osiągnięcie
celu nie usuwa Skip ani nie blokuje go samo w sobie; UI nie wprowadza takiej reguły.
Przekroczenie limitu to `LIMIT_REACHED`/REJECT, bez dodatkowych konsekwencji.

## 6. Pauza: 1/60, 25/60, restart i wznowienie

Źródła: [HabitCycle](../../app/src/main/java/com/uniccomj/jivana/domain/model/HabitCycle.kt),
[kalendarz](../../app/src/main/java/com/uniccomj/jivana/domain/model/HabitCycleCalendar.kt),
[istniejący test](../../app/src/test/java/com/uniccomj/jivana/domain/model/HabitCycleTest.kt).
Pauza obejmuje `[startDate,resumeDate)`; dzień wznowienia jest aktywny.
Licznik to liczba aktywnych dat ≤ dziś, nie liczba wykonań.

- Pierwszy dzień przed pauzą: 1/60, pozostało 59. Pauza zaczęta dziś usuwa dziś
  z aktywnych dat: **0/60, pozostało 60**, również po restarcie. Dialog wyjaśnia
  „Pauza obejmie również dzisiaj; licznik pokaże 0 z 60”. Nie resetuje historii.
- Po 25 aktywnych datach pauza od kolejnej daty zachowuje **25/60 i 35 pozostałych**
  przez całą pauzę, również po siedmiu dniach i restarcie. Gdy dziś przed
  kliknięciem było już zaliczone jako 26. aktywna data, rozpoczęcie pauzy dziś
  daje 26→25. Pauza rozpoczęta w samej 25. aktywnej dacie daje 25→24; nie ukrywać
  tej konsekwencji zmiany kalendarza.
- **O1 rozstrzygnięte:** dzień wznowienia jest pierwszą kolejną aktywną datą:
  **26/60 i 34 pozostałe już przy wznowieniu**, następna aktywna data 27/60
  i 33 pozostałe. Restart odtwarza tę samą projekcję. Zachować obecny kalendarz
  i test `pauses freeze progress...`. Poprzedni zapis „25 po wznowieniu” jest
  zastąpiony akceptacją 2026-12-16, także w JIV-56/59/85.

## 7. Dialogi, zapis, dostępność i Back/Up

ConfirmationDialog DS: tytuł, nazwa, konkretny skutek, „Anuluj / Cancel” i czasownik.
Pauza: obejmuje dziś, projekcja licznika po zmianie, limit startów i zachowanie
historii. Skip: data/zakres okresu, **jedna jednostka**, pozostały limit i nowy R,
neutralność bez punktów. Cofnięcie Skip: wskazać jednostkę i możliwe ponowne
rozliczenie; istniejący panel cofa bez dialogu, decyzja z 16.12 wymaga potwierdzenia
użycia Skip, nie rozszerza automatycznie tego wymagania na cofnięcie.
Archiwizacja: zatrzymanie dalszego naliczania, zachowanie historii, brak przywracania
przez Back, możliwość utworzenia nowego nawyku. Brak dialogu wykonania i wznowienia.

W trakcie zapisu nie odrzucać danych widoku. Udany commit poprzedza zmianę stanu,
reakcję oraz informację sukcesu. Tylko nowo dodane rzeczywiste wykonanie emituje
istniejącą reakcję; undo, Skip, pause, resume, odczyt i retry tego samego wpisu
jej nie emitują. Po niepewnym wyniku ponowny odczyt, potem uprawnione retry;
idempotencję zachować zgodnie z istniejącą operacją i kluczem żądania.

Wszystkie etykiety w Android resources PL/EN; daty lokalizowane, liczby i plurale
formatowane zasobami. Przykłady: „Wykonaj / Complete”, „Korekta / Correct entry”,
„Pauza / Pause”, „Pomiń / Skip”, „Wznów / Resume”, „Punkty cyklu / Cycle points”,
„Cel ustawiony / Configured target”, „Próg tego okresu / This period’s threshold”.
To zaakceptowane copy funkcjonalne HOME_SPEC; motywacyjne teksty, fallbacki i ograniczanie
powtórzeń pozostają wyłącznie w JIV-83. Brak sieci nie jest błędem lokalnej funkcji.

Długa nazwa zawija się w całości; ⋮ zachowuje osobny cel, nie ściska tekstu.
200% tekstu nie skaluje pokoju ani nie obcina nazw, punktów, dialogów i CTA.
Przy 320 dp akcje przechodzą do kolumny, segmenty zostają informacją bez celu
dotyku; podpis może zajmować kilka wierszy. Dialog ma przewijalną treść i pionowe
akcje, dostępne także z IME. Nie stosować stałych wysokości kart ani poziomego
scrolla całego ekranu.

Semantyka: nagłówki sekcji, przyciski z nazwą i rolą, `disabled` i jego dostępne
objaśnienie, ✓ + tekst wykonania, pasek cyklu z zakresem 0..60; wskaźnik tygodnia
ogłaszany raz z G/T/C/K/R, bez siedmiu mylących kontrolek. Dekoracje pokoju bez
fokusu; Jive zachowuje semantykę renderera. Hidden ma tekstowe objaśnienie,
nie pustą fokusowalną postać. Saving i wynik/błąd jako spokojny live region,
bez wielokrotnego czytania całego Home. Minimum 48×48 dp; kontrast tekstu ≥4,5:1,
istotnych oznaczeń ≥3:1. Ograniczony ruch usuwa dekoracyjne przejścia UI;
nie zmienia istniejących animacji Jive’a.

Back/Up dziedziczy D08: najpierw IME, potem menu/dialog; anulowanie nic nie
zapisuje. Fokus dialogu zaczyna od tytułu, po zamknięciu wraca do źródła (po
archiwizacji do nagłówka empty). Korekta wraca do Home albo konkretnej daty
Progress; niezapisana edycja: Zostań/Odrzuć. W trakcie commita Back nie tworzy
nowej operacji i nie obiecuje rollback; wynik odczytać w miejscu powrotu.
Settings wraca do kontekstu otwarcia i scrolla; brak poprawnego źródła → Home.
Back z Progress/Jive → Home, z Home → system. Retap nie resetuje stosu/scrolla.
Po odtworzeniu procesu rewalidować ID, status i datę, bez automatycznego
potwierdzenia odzyskanego dialogu. Kontynuacja cyklu nie jest skutkiem Back.

## 8. Otwarte kwestie produktowe i granice zakresu

| ID | Do rozstrzygnięcia / właściciel | Wpływ |
| --- | --- | --- |
| O1 | **RESOLVED / APPROVED**, decyzja 10 | Zachować semantykę 25 w pauzie → 26 przy wznowieniu → 27 następnej aktywnej daty |
| O2 | **RESOLVED PRODUCT / APPROVED**, decyzje 11–14 | Kontrakt korekt ustalony; luka walidacji pozostaje technicznym blockerem JIV-131 |
| R1 | **RESOLVED / APPROVED — 2026-12-16** | Właściciel ostatecznie zaakceptował sześć poprawionych makiet z 87ecb00 i HOME_SPEC, bez dodatkowych uwag |

Następny cykl/ocena/podsumowanie należą do JIV-107/80; Home definiuje jedynie
punkt wejścia i bezpieczny stan zakończenia. Nie dodawać procentu skuteczności,
nowych osiągnięć, sklepu, kategorii ani ręcznego powrotu Jive’a. Pełne ekrany
Progress/kalendarza nie są projektowane ponownie. Zegar: istniejąca najpóźniejsza
zaobserwowana data chroni rozliczenia; naprawa błędnej przyszłej daty pozostaje
osobną decyzją, bez nowego mechanizmu w Home.

## 9. Asset handoff i JIV-117

Wykorzystać assety Stage 1 z PR #55, bez kopiowania ich do tej gałęzi z develop:
`jive_room_base` oraz lossless RGBA WebP: `jive_room_lamp`, `jive_room_bookshelf`,
`jive_room_shelf_plant`, `jive_room_shelf_plant_small`, `jive_room_hanging_plant`,
`jive_room_left_floor_plant`, `jive_room_floor_plant`, `jive_room_sofa`,
`jive_room_pouf`, `jive_room_rug`. To 10 slotów plus tło; okno pozostaje w tle.
Niezmieniony renderer Jive’a i obecne ikony nawigacji z DS; symbole ✓, pauza,
Skip, ołówek, ⋮ i kalendarz jako wektory zgodne z DS, bez rasteryzowania tekstu.

[Manifest source→export](https://github.com/jaskotel1/jivana-app/blob/e0cd877ee94aa35fd64ec5e362610fc3c60fb66e/docs/product/design-references/jive-room/exports.json)
rejestruje crop, trim, rozmiary, alpha i SHA-256. Źródła: `home-brief.png`,
`room-base.png`, `equipment-source.png`; ramka 1087×1446, viewport 81% ramki.
Metadata i użycie są opisane w [README Stage 1](https://github.com/jaskotel1/jivana-app/blob/e0cd877ee94aa35fd64ec5e362610fc3c60fb66e/docs/product/design-references/jive-room/README.md).
Nie rozciągać assetów, nie zmieniać kotwic roślin względem regału.

Fallbacki: hidden = te same assety bez renderera; return = istniejący renderer,
bez nowego eksportu. Nie zastępować zaakceptowanego pokoju płaskim tłem.
Ikona kategorii może być pominięta na rzecz pełnej nazwy tylko jako propozycja
do akceptacji JIV-119; ten dokument nie produkuje ani nie zatwierdza zestawu
kategorii. Dymek korzysta z jawnego fallbacku katalogu JIV-83; bez dostępnego
tekstu nie wymyśla losowego komunikatu. Status funkcjonalny pozostaje czytelny.

Stan JIV-117 względem Stage 1:

| Wymaganie | Już dostarczone / zaakceptowane | Pozostaje otwarte |
| --- | --- | --- |
| Jeden Playful Cozy, istniejący Jive | Pokój i 10 slotów, render ffcc5e2 zaakceptowany; brak nowej postaci/ekonomii | Integracja z zaakceptowanym HOME_SPEC; PR #55 nadal Draft poza develop |
| Źródła i metadata użycia | Źródła, manifest z wymiarami/alpha/hash, opis geometrii i warstw | Sprawdzenie kompletności przy docelowej integracji; nie tworzyć nowych eksportów bez potrzeby |
| Assets/fallback zgodne z HOME_SPEC | Baza pokoju oraz projekt sześciu widoków, w tym hidden i safe areas dymku, zaakceptowane; kontrakt return opisany | Weryfikacja rzeczywistego renderu przyszłej implementacji hidden/return i kontrolek; nie jest brakującą akceptacją HOME_SPEC |
| Małe/duże ekrany, night on/off i czytelność | Historyczne sprawdzenie API35 / 411 dp / 100%, wyposażenie i menu | Małe/szerokie układy, PL/EN 320 dp / 200%, systemowy night on/off z pełnymi kontrolkami; nie oznaczać całego AC jako spełnionego |

## 10. Zależności i pokrycie JIV-103

Snapshot Linear 2026-12-16 (odczyt relacji, nie tylko opisów):

| Story | Status | Zależności i następny krok |
| --- | --- | --- |
| JIV-103 | Akceptacja końcowa zakończona; Done po potwierdzonym merge PR #56 | blockedBy JIV-99 i JIV-101 — oba Done. Relacje do JIV-85/JIV-117 zachowane; O1/O2/R1 rozstrzygnięte |
| JIV-117 | Backlog | blockedBy JIV-100 (Done) i JIV-103 (akceptacja zakończona; zamknięcie po merge); related JIV-101 (Done); blocks JIV-85. Stage 1 tylko częściowo spełnia zakres |
| JIV-85 | In Review | blockedBy JIV-54/58/59/76/102/130 (wszystkie Done), JIV-83 (Backlog), JIV-103 (akceptacja zakończona; zamknięcie po merge) i JIV-117 (otwarte), a także JIV-131 i JIV-132 (Backlog, zakresy opisane poniżej). PR #55 Draft, Stage 1 zaakceptowany; Stage 2 niezlecony |

JIV-52/54/55/56/57/58/59/76/78/79 mają status Done; ich kontrakty pozostają
źródłem reguł. Nie usuwać żadnych istniejących relacji ani nie oznaczać całych
JIV-85/117 jako Done na podstawie akceptacji pokoju. JIV-85 nadal blocks
JIV-109, JIV-124 i JIV-125. Dodano dwie zależności zakresu Stage 2: **JIV-131 → JIV-85** (walidacja wykonania/korekty i granic cyklu) oraz **JIV-132 → JIV-85** (konfiguracja i trwały snapshot polityki limitów cyklu). Pozostałe relacje zachowane.

| Kryterium akceptacji JIV-103 | Pokrycie / dowód | Status |
| --- | --- | --- |
| Approved mockups pokazują pełną primary loop | Referencje sekcji 1, sześć pełnoekranowych PNG w galerii poniżej, macierz sekcji 4 i kontrakt sekcji 5–7 | Spełnione: sześć poprawionych makiet i HOME_SPEC zaakceptowane ostatecznie 2026-12-16 |
| Cel skonfigurowany oddzielony od progu | G/A/T/C/K/R, przykład 3×4/7→2, osobny PENDING/wynik; sekcje 2–4 | Spełnione dokumentacyjnie |
| Pierwszy dzień pauzy 1→0 wyjaśniony | Sekcja 6 i treść dialogu; bez zmiany dat. O1 rozstrzygnięte: 26 przy wznowieniu, 27 następnej daty | Spełnione dokumentacyjnie, kalendarz bez zmian |
| Wszystkie assety lub zatwierdzone fallbacki nazwane | Sekcja 9, manifest i zakres Stage 1; wyraźnie wydzielone JIV-83/119 | Spełnione dla HOME_SPEC: assety i fallbacki nazwane, sześć widoków zaakceptowane; produkcja katalogu JIV-83 i ikon JIV-119 pozostaje w ich własnym zakresie |

### Pełnoekranowe makiety — ostatecznie zaakceptowane

[Galeria 6 makiet Home](design-references/home-mockups/README.md):
[Empty](design-references/home-mockups/01-empty.png),
[DAILY przed](design-references/home-mockups/02-daily-before.png),
[DAILY po](design-references/home-mockups/03-daily-after.png),
[WEEKLY_TARGET](design-references/home-mockups/04-weekly-target.png),
[PAUSED](design-references/home-mockups/05-paused.png),
[HIDDEN](design-references/home-mockups/06-hidden.png).

Eksporty PNG 1233×3000 (artboard 411×1000, 3×), pełny ekran z dolną nawigacją.
Pokój w pięciu wariantach pochodzi bezpośrednio z rzeczywistego renderu ffcc5e2;
HIDDEN składa te same 10 assetów według niezmienionych współrzędnych tego commita,
bez Jive’a i cienia. Nie generowano nowego pokoju ani maskotki.
Dymek nad Jive’em, karty, okrągła akcja, segmenty weekly, wspólne punkty/postęp,
⋮ i stany akcji są widoczne w rzeczywistym układzie graficznym. Empty nie pokazuje
fikcyjnego cyklu, PAUSED eksponuje Wznów; HIDDEN zachowuje dostępne akcje.
Przykładowe copy motywacyjne ilustruje zaakceptowaną kompozycję; nie zastępuje katalogu JIV-83.

Źródło: review właściciela „JIV-103 — final visual handoff”, 2026-12-16,
HOME_SPEC `29da106`: **17 decyzji, kontrakty domenowe i zakres JIV-131/132
zaakceptowane**. Następnie właściciel w czacie „JIV-103 — akceptacja wizualna”
(2026-12-16) zaakceptował wszystkie sześć makiet pod warunkiem usunięcia
powielonych liczników, bez pozostałych uwag wizualnych.

Poprawka: w DAILY przed wykonaniem, WEEKLY_TARGET i HIDDEN usunięto powtórny
podpis „Pozostałe jednostki: Pauza 2 · Skip 3” spod przycisków. Liczniki
pozostają tylko przy Pauzie i Pomiń; informacje o powodach blokady w DAILY po
i PAUSED pozostają. Empty, DAILY po i PAUSED bez zmian. Punkty cyklu i liczba
pozostałych dni opisują inne wielkości i pozostają w jednej wspólnej karcie.
**Ostateczna akceptacja wizualna i dokumentacyjna — 2026-12-16:**
Marek Janczak, właściciel produktu, w czacie „JIV-103 — końcowa akceptacja”
zaakceptował poprawione makiety z commita `87ecb00` oraz HOME_SPEC bez dalszych
uwag. Obejmuje wszystkie sześć: Empty, DAILY przed wykonaniem, DAILY po wykonaniu,
WEEKLY_TARGET, PAUSED i HIDDEN. Warunek usunięcia powielonych liczników spełniony
i potwierdzony. Nie pozostaje oczekiwanie na akceptację właściciela dla JIV-103.
Zachowano kompozycję, kolory, pokój, funkcje i zależności JIV-131/132. Właściciel
upoważnił merge PR #56 po poprawnych kontrolach i ustawienie Done po potwierdzeniu merge. Nie są to zrzuty wdrożonej aplikacji ani nowe wyniki
testów Android. Dotychczasowa [plansza schematyczna](design-references/home-final-review.svg)
i macierz sekcji 4 zachowują przypadki brzegowe jako materiał pomocniczy.

## 11. Weryfikacja dokumentacyjna

Ryzyko wykonania: niskie (wyłącznie dokument); ryzyko błędnego handoffu: istotne
w uprawnieniach korekt, pauzie 25/26 i statusie akceptacji pokoju. Weryfikacja:
porównanie z wymienionymi implementacjami i istniejącym testem kalendarza,
przegląd referencji, aktualnych issue/relacji i PR #55; kontrola lokalnych linków,
`git diff --check` i zakresu zmian. Wyniki wykonanych kontroli oraz commit są
w opisie PR. Odczyt testu nie jest jego ponownym uruchomieniem.

Android/JVM/qualityCheck/buildy/emulatory: **NOT RUN**, zgodnie z zakresem
zadania dokumentacyjnego i [Risk-Based Testing](../development/testing-strategy.md)
oraz [Context & Token Efficiency](../development/context-token-efficiency.md).
Istniejący CI zachowuje konfigurację. Przed akceptacją późniejszej implementacji:
ukierunkowane testy kalendarza, korekt/uprawnień, limitów, zapisu/rollback/retry,
restartu i Back, rzeczywiste renderowanie PL/EN 320 dp / 200%, duże okno i oba
stany night mode, dostępność oraz uzgodniona regresja według ryzyka. Żaden z tych
przyszłych wyników nie jest tu deklarowany jako PASS. Merge PR #56 jest autoryzowany przez właściciela po poprawnych kontrolach;
nie upoważnia do implementacji następnych zadań ani zmian PR #55.


## 12. Parametry mechaniki — decyzja właściciela 2026-12-16

Źródło: Marek Janczak, czat „Konfigurowalność parametrów mechaniki MVP”.
Uzupełnienie 17 decyzji, bez ich cofania: aktualny balans pozostaje **3 neutralne
jednostki Skip i 2 rozpoczęcia pauzy na cykl**. Są to parametry początkowe, możliwe
do zmiany po praktycznych testach. Liczby 2/3 w przykładach i opisie aktualnej
implementacji nie są stałymi docelowych komponentów UI. Wszystkie etykiety,
plurale PL/EN, pozostałe jednostki, dostępność i komunikaty czerpią limit,
wykorzystanie i uprawnienia z konfiguracji oraz stanu domenowego danego cyklu.
Przykład: „Pozostało {remaining} z {limit}”, bez zaszytego mianownika.

Pierwotna decyzja zakładała zachowanie własnych zasad przez każdy rozpoczęty
cykl, także po restarcie i aktualizacji. Kontrakt wdrożony w
[JIV-132](https://linear.app/jivana/issue/JIV-132) zastąpił dawny HabitPausePolicy
przez [HabitCyclePolicySnapshot](../../app/src/main/java/com/uniccomj/jivana/domain/model/HabitCyclePolicySnapshot.kt).
Snapshot obejmuje `pauseStartLimit` i `skipLimit` i jest zapisywany w
[HabitCycleEntity](../../app/src/main/java/com/uniccomj/jivana/data/local/entity/HabitCycleEntity.kt).
Nowe wartości konfiguracyjne dotyczą nowych cykli. Home korzysta ze stanu i
uprawnień cyklu przy prezentacji limitów. JIV-132 jest zależnością tego zakresu
w JIV-85. To osobny zakres od walidacji korekt JIV-131. Bez implementacji kodu,
remote config i panelu administratora w tym PR. Brak nowej decyzji o konkretnej
wartości balansu lub terminie jej zmiany.
