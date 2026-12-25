# JIV-106 — Postęp, historia i punkty cyklu

**Do końcowego odbioru właściciela.** Osiem widoków z czterech plansz zatwierdzono wizualnie 25 grudnia 2026 r. Układ i stylistyka plansz obowiązują. Dane, etykiety, dostępność i uzupełnienia opisane poniżej są materiałem do odbioru. [JIV-106](https://linear.app/jivana/issue/JIV-106) · [Oryginały, uzupełnione makiety i scenariusze danych](design-references/progress-mockups/README.md).

Baza przeglądu to `develop` na `07d6df6`, z [PR #77](https://github.com/jaskotel1/jivana-app/pull/77) i [PR #78](https://github.com/jaskotel1/jivana-app/pull/78). Obowiązujące reguły zebrano z [kontraktu MVP](JIVANA_MVP_EXPANSION_SPEC.md), [Home](HOME_SPEC.md), [kondycji Jive’a](JIVE_CONDITION_SPEC.md), [zakończenia cyklu](CYCLE_COMPLETION_PLAN.md) i zgłoszeń w sekcji [Zależności](#zależności-i-przekazanie-jiv-82).

## A. Główny ekran Postęp

Kolejność z planszy to pasek „Postęp”, wybór nawyku, wybór cyklu, karta postępu cyklu, sekcja odpowiednia dla harmonogramu oraz linki do punktów, statystyk i archiwum. Statystyki mają osobny widok w gałęzi Postęp z zachowanym kontekstem nawyku i cyklu. Globalna karta miejsc pozostaje w Statystykach. Archiwum dostępne z obu harmonogramów i ze stanu, w którym są wyłącznie dane historyczne.

| Element | Dane i zachowanie |
| --- | --- |
| Nawyk | Jeden wybór naraz. Zachowaj istniejący wybór Postępu po powrocie. Przy pierwszym wejściu pokaż bieżący cykl dostępnego nawyku, a gdy są wyłącznie cykle historyczne, udostępnij archiwum. Domyślna kolejność przy kilku nawykach jest do decyzji P3. Zmiana nawyku aktualizuje listę jego cykli. |
| Cykl | Identyfikuj parą `habitId` / `cycleId`. Etykieta pokazuje numer w historii danego nawyku i stan, a pozycja w selektorze także lokalny zakres albo start. Opcje dla zaplanowanego, aktywnego, wstrzymanego, rozliczanego, zakończonego i archiwalnego cyklu. Zmiana cyklu aktualizuje równocześnie wszystkie zależne karty. |
| Postęp cyklu | `N / 60 aktywnych dni`. Źródłem jest kalendarz cyklu ograniczony do daty obserwacji i granic cyklu. Dziś może już wejść do N, a pauza i archiwizacja zatrzymują postęp odpowiednio do danych domeny. Skip nie odejmuje aktywnej daty. Dzień bez obowiązku legacy może nadal być dniem aktywnym. |
| Rzeczywiste wykonania | Liczba unikalnych zapisanych dat w tym cyklu, z dzisiejszą ważną datą włącznie. Skip, Pause, sukces okresu i nagroda punktowa same w sobie nie tworzą wykonania. Nadwykonania w WEEKLY_TARGET liczą się jako wykonania. |
| Punkty cyklu | Saldo z odczytu ledgera dla wybranej pary ID, dla zakończonego cyklu zgodne z utrwalonym saldem końcowym. Etykieta „punkty cyklu” / “cycle points” i ikona gwiazdy. Historia otwiera się w tym samym cyklu. |
| Stan końcowy | W 60. aktywnej dacie możliwe `60 / 60` z otwartym okresem. Po upływie daty, ale przed potwierdzeniem finalizacji, pokaż „Rozliczanie cyklu” / “Finalizing cycle”. Podsumowanie końcowe i status zakończenia w historii wymagają zamknięcia ostatniego okresu i zapisu finalizacji. |

W cyklu zaplanowanym pokaż datę startu oraz `0 / 60`. Podczas pauzy wyświetl „Pauza od {data}” / “Paused since {date}” i osiągnięte N; koniec przy otwartej pauzie pozostaje nieznany. Stany pauzy i zapisane dane dostępne również offline. Po zmianie zakresu odczytu zachowaj nagłówek i wybrany kontekst, a wyniki pokaż dopiero po uzyskaniu spójnego odczytu.

## B. Kalendarz DAILY i LEGACY_WEEKDAYS

Miesiąc używa lokalnych dat biznesowych. Siatka ma siedem kolumn od poniedziałku do niedzieli zgodnie z planszą i tygodniem rozliczeniowym. Pierwszą datę wyrównaj do jej dnia tygodnia, np. 1 września 2026 wypada we wtorek. Puste komórki wyrównujące układ są dekoracyjne. Każda wyświetlona data bieżącego miesiąca zachowuje numer, a symbol leży obok lub pod nim. Zaznaczenie ma osobny obrys oraz semantykę wyboru. Dziś ma własne oznaczenie, niezależne od statusu i zaznaczenia.

Przy pierwszym wejściu w kalendarz pokaż miesiąc dziś dla bieżącego cyklu lub miesiąc najbliższej jego granicy, jeśli dziś wypada poza nim. Strzałki zmieniają miesiąc o jeden i są dostępne w miesiącach przecinających udokumentowany przedział cyklu. W granicznym miesiącu daty przed startem i po końcu lub archiwizacji pozostają widoczne jako daty poza cyklem. Otwarta pauza nie tworzy prognozowanego okresu ani przewidywanych porażek w kolejnych miesiącach. Po powrocie ze szczegółów przywróć miesiąc, datę, fokus i pozycję.

| Data | Widoczny znak i etykieta PL / EN | Szczegół |
| --- | --- | --- |
| Zapisana | ✓ Wykonano / Completed | Otwórz. W trakcie okresu pokaż oddzielnie „W toku”. Jeżeli zachowano Skip, pokaż go jako drugi fakt w szczególe. |
| Zamknięty obowiązek bez wykonania, wynik `FAILURE` | − Niepowodzenie / Unsuccessful | Otwórz. Warunek to rozliczenie, więc sam brak wpisu dziś nie wystarcza. |
| Obowiązek objęty neutralnym Skip, bez wykonania | » Pominięto / Skipped | Otwórz. Zamknięty okres DAILY może mieć wynik `CONDITIONAL_SUCCESS` i być w całości pokryty przez Skip. |
| Data w przedziale pauzy | ‖ Pauza / Paused | Otwórz do odczytu. |
| Otwarty obowiązek bez wykonania lub przyszła aktywna data | ◷ W toku / Pending albo „Zaplanowano” / “Scheduled” dla przyszłej | Dziś otwórz. Przyszłość oznacz informacyjnie, bez korekty. |
| Data w cyklu bez obowiązku (legacy) | ○ Bez obowiązku / No obligation | Informacja w komórce lub liście. Bez akcji korekty. |
| Poza granicami cyklu | × Poza cyklem / Outside cycle | Numer pozostaje czytelny. Bez akcji i bez przypisanego wyniku. |

Legenda zawiera słowa i symbole. W przypadku aktualnego Skip i rzeczywistego wykonania pierwszeństwo w komórce ma sygnał wykonania, a szczegół i czytnik podają oba fakty. Daty z informacją bez akcji pozostają dostępne do odczytu. Minimalna powierzchnia dla siedmiu dotykowych kolumn to `7 × 48 = 336 dp` przed odstępami. Przy 320 dp lub gdy cyfry, markery albo cele dotykowe nie mieszczą się przy danym skalowaniu, użyj pionowej listy miesiąca z tym samym przełączaniem, pełnymi datami i etykietami statusu. Kalendarz pozostaje w jednej kolumnie przewijania ekranu.

## C. WEEKLY_TARGET

Na głównym widoku po karcie cyklu widoczne są „Cel tygodniowy”, „Rozliczenie tygodni” oraz sekcja „Daty wykonań” w tym samym cyklu. Daty jako osobna lista lub kalendarz ze znacznikami rzeczywistych wpisów. Każda istniejąca kwalifikująca się data, także dzień bez zapisu dostępny do korekty, prowadzi z widoku dat do szczegółu. Pole tygodnia otwiera rozliczenie okresu. Dzień bez wpisu w aktywnym tygodniu ma etykietę „Brak zapisu” / “No entry”. Ewentualne niepowodzenie dotyczy całego rozliczonego tygodnia.

| Wartość | Kontrakt |
| --- | --- |
| G, A, T | G to zapisany cel tygodniowy. A to liczba aktywnych dat w tygodniu pn–nd należących do cyklu, po wyłączeniu pauzy i z uwzględnieniem końca cyklu. `T = ceil(G × A / 7)`; pełny tydzień ma A=7 i T=G. |
| C, K, R | C liczy rzeczywiste wykonania. K to zachowane neutralne jednostki Skip w okresie, według snapshotu cyklu. `R = max(T − K, 0)`. Pokazuj G, T i A w tygodniu częściowym, a przy K>0 także R i liczbę jednostek Skip. Skip nie zmienia A, G ani rzeczywistych dat. |
| Segmenty | T segmentów, z wypełnieniem dla `min(C,T)`, osobnym znakiem » dla pokrycia przez Skip (`min(K, max(0,T−C))`) i konturem dla pozostałych. C podaj w pełni, np. „4 wykonania · próg 3”. Skip nadal może istnieć przy wypełnionych segmentach. Etykietuj go tekstem. Przy T=0 pokaż powód neutralności. |
| Domknięcie | Po zakończeniu okresu, również po końcu ostatniego częściowego tygodnia cyklu. Zamknięcie mieszanego tygodnia podczas pauzy oczekuje na wznowienie zgodnie z projekcją rozliczeń; obowiązuje też końcowa granica rozliczenia cyklu. Tydzień bez aktywnych dni jest neutralny. Upływ czasu, powrót i ponowne odczyty korzystają z tego samego wyniku domenowego. |

| Wynik | Warunek | Oznaczenie |
| --- | --- | --- |
| `FULL_SUCCESS` | Okres rozliczony, C≥T i A>0 | Wypełniony znak ✓ i „Pełny sukces” / “Full success”. |
| `CONDITIONAL_SUCCESS` | Okres rozliczony, R≤C<T | Obrysowany znak »✓ i „Sukces warunkowy” / “Conditional success”. Przy C=0 i pełnym pokryciu użyj „Pokryto przez Skip” / “Covered by skips”, z jawnym wynikiem warunkowym w szczególe. |
| `FAILURE` | Okres rozliczony, C<R | Znak − i „Niepowodzenie” / “Unsuccessful”. |
| `PENDING` | Okres z obowiązkiem oczekuje na rozliczenie | Zegar i „W toku” / “In progress” lub „Rozliczenie po wznowieniu” / “Settles after resuming”. Osiągnięty próg przy PENDING nie oznacza zatwierdzonego sukcesu. |
| Neutralny / `NOT_APPLICABLE` | A=0 lub brak obowiązku | ‖ „Neutralny · Pauza” / “Neutral · Paused” albo ○ „Bez obowiązku” / “No obligation”. Pełny tydzień pauzy może nie mieć wiersza w Room. Oznaczenie wynika z przedziału w cyklu i kalendarza pauz. Sama nieobecność wiersza nie wystarcza. |

Tygodniowy szczegół podaje lokalny zakres, G, A, T i w razie potrzeby K/R, C, wynik i faktyczne daty wykonań lub przejście do nich w wybranym okresie. Dla tygodnia z pauzą nie przesuwaj zapisanej daty i nie przypisuj poszczególnym dniom wyniku całego tygodnia. Dla dwóch cykli przecinających ten sam tydzień klucz okresu obejmuje `cycleId` i lokalny poniedziałek. Rozliczenia, realizacje i saldo obu cykli pozostają odrębne.

## D. Statystyki i serie

**Skuteczność = pełne sukcesy ÷ rozliczone okresy z obowiązkiem przed Skip.** To obowiązująca decyzja D2 z [JIV-107](CYCLE_COMPLETION_PLAN.md#akceptacja-końcowa--2026-12-19). Mianownik obejmuje pełne, warunkowe, nieudane oraz w całości pokryte przez Skip okresy z obowiązkiem. Poza mianownikiem są okresy otwarte, bez obowiązku i w całości objęte Pause. W UI „{n} z {d} rozliczonych dni/tygodni to pełne sukcesy”. Przy zerowym mianowniku „Brak okresów do oceny” / “No periods to assess” zamiast procentu i paska. Jeśli mianownik jest dodatni i brak pełnego sukcesu, prawdziwe 0% jest poprawne. Makieta zaokrągla do pełnego procentu, a ułamek obok zachowuje dokładną wartość.

Serię licz chronologicznie z ostatnich obowiązujących rewizji rozliczeń. Jednostka to rozliczony dzień dla DAILY/legacy lub tydzień dla WEEKLY_TARGET. Karta pokazuje bieżącą i najdłuższą serię regularności wybranego cyklu (pytanie P2 o zakres). W historii „seria na koniec cyklu”, żeby odróżnić ją od bieżącego nawyku. Przy braku rozliczeń pokaż stan braku danych; po pierwszym rzeczywistym rozliczeniu zero może być prawidłowe.

| Wynik | Seria regularności | Odrębna seria porażek JIV-78/79 |
| --- | --- | --- |
| Pełny sukces | +1 i ewentualna aktualizacja maksimum | Czyści bieżącą serię porażek własnego cyklu. |
| Sukces warunkowy / neutralny Skip | Zachowuje długość bez wydłużenia | Nie zwiększa ani nie czyści serii. |
| Pauza, brak obowiązku | Pauza zamraża; okres bez obowiązku nie zmienia serii | Nie zwiększa ani nie czyści serii. |
| Niepowodzenie | Kończy bieżącą serię, najlepsza pozostaje w statystyce | +1, zgodnie z projekcją porażek własnego cyklu. |
| Oczekiwanie | Zachowuje wartość z rozliczonych okresów | Bez wpływu do rozliczenia. |

Korekta może zmienić bieżącą i najdłuższą serię po ponownym odczycie rozliczeń. Reset salda sam nie zeruje serii regularności ani historii. Reguła serii jest wspólna z [JIV-120](https://linear.app/jivana/issue/JIV-120); progi odznak i nagrody należą do osobnego projektu. W zakończonym podsumowaniu zgodnym z JIV-80 seria porażek ma jawną, odrębną nazwę.

## E. Globalny postęp profilu

Karta „Miejsca na nawyki” w Statystykach, z widoczną etykietą „Postęp całego profilu” / “Overall profile progress”. Zmiana nawyku lub cyklu nie zmienia tych danych.

- Pokaż odblokowane, zajęte i wolne miejsca, używając `grantedSlots`, `occupiedSlots` i `freeSlots`. Planowany, aktywny, wstrzymany i zakończony jeszcze niezarchiwizowany nawyk zajmuje miejsce. Archiwizacja zwalnia zajętość, przyznane miejsce pozostaje. Starszy profil może mieć zajętych więcej miejsc niż odblokowanych; zachowaj prawdziwe wartości i zero wolnych.
- Liczba kwalifikujących się **zamkniętych** dat to `qualifyingDays`. Każda lokalna data liczy się raz, jeśli była aktywna w co najmniej jednym cyklu. Dwa równoległe cykle dają jedną datę; pauza we wszystkich nie daje żadnej. Wykonanie, sukces i Skip nie warunkują kwalifikacji. Historia sprzed migracji liczy się według zweryfikowanego backfillu.
- Próg i liczba dni do kolejnego miejsca wynikają ze snapshotu `nextThreshold`. Domyślnie jedno miejsce początkowe i kolejne przy 60, 120, 180 i 240 zamkniętych dniach, do pięciu miejsc. Przykład domyślny 92/120, 28 dni do miejsca. `nextThreshold.completedDays` i `requiredDays` opisują aktualny odcinek (tu 32/60). Ewentualny łączny próg i pasek omawia P4. Nie wyprowadzać celu z numeru miejsca ani z cyklu przy zmienionym snapshocie polityki.
- Gdy osiągnięto maksimum, pokaż „Wszystkie miejsca odblokowane” / “All habit slots unlocked”, bez kolejnego progu, fałszywego licznika pozostałych dni lub obietnicy odblokowania. Gdy progu chwilowo nie da się ustalić, sam brak odczytu nie oznacza maksimum.


## F. Historia punktów

Nagłówek z nazwą nawyku i cyklu, karta „Punkty cyklu” / “Cycle points” z bieżącym saldem, lista zdarzeń i objaśnienie resetu. W historii zakończonego cyklu etykieta „Saldo końcowe” / “Final balance”. Gwiazda i symbol historii należą do prezentacji punktów. Symbole monet i nazwa Coins są zarezerwowane dla odrębnej waluty profilu.

| Zdarzenie | Wiersz i dane |
| --- | --- |
| `AWARD` | „Przyznano punkty” / “Points awarded”, znak +, kwota i powiązany okres. Domyślna nagroda pełnego sukcesu to +10 DAILY/LEGACY i +50 WEEKLY_TARGET także w tygodniu częściowym. Wartość z rejestru używa stawki zapisanej dla okresu. Nadwykonania i wynik warunkowy nie tworzą osobnej nagrody. |
| `ADJUSTMENT` | „Korekta punktów” / “Points adjustment”, delta ± lub 0, okres, źródłowa rewizja i wynik, jeżeli zapisano. Zero może dokumentować korektę bez zmiany salda, w tym okres objęty historycznym resetem. |
| `RESET` | „Reset punktów cyklu” / “Cycle points reset”, strzałka powrotu, delta z rejestru i widoczne historyczne zdarzenie także po korekcie. F3 dotyczy tylko danego cyklu, F1/F2 nie odejmują punktów, F4 steruje kondycją. Delta nie jest konstruowana z bieżącego salda. Przy historycznym rozliczeniu mogą istnieć zachowane nagrody po granicy resetu. |

Kolejność podstawowa to sekwencja rejestru. Wiersze można pokazać od najnowszego wpisu po wyliczeniu każdego historycznego salda jako sumy narastającej delt od początku cyklu. Saldo przy wierszu jest saldem po tym zdarzeniu, także przy starszej korekcie i cofnięciu zegara. Data zdarzenia z `createdAt` i lokalna data źródłowego okresu mają odrębne etykiety, np. „Zapis 24 wrz · okres 23 wrz”. Nie utożsamiać daty zdarzenia z dniem wykonania. Zachowaj wszystkie wpisy w chronologii rejestru, w tym wcześniejsze przyznania, RESET i korekty zerowe. Gdy cykl jeszcze nie ma zdarzeń, spójne zero z ledgera może towarzyszyć etykiecie „Brak zmian punktów”.

Treść objaśnienia PL: „Reset dotyczy punktów tego cyklu. Historia wykonań, osiągnięcia i odblokowane przedmioty pozostają. Korekta nie usuwa zapisanego resetu.” EN: “The reset applies to this cycle’s points. Your completion history, achievements and unlocked items are kept. A correction does not remove a recorded reset.” Późniejsze rewizje okresów rozliczonych do granicy resetu nie odzyskują usuniętych punktów. Okresy rozliczone po tej granicy korzystają ze zwykłych zasad. Widok wyjaśnia rozliczenia lokalne, bez akcji resetowania, ekonomii sklepu i przeliczania na Coins. [Ledger i semantyka resetu](../development/cycle-points.md) · [Punkty i waluta](../decisions/0002-separate-points-coins-and-environments.md).

## G. Szczegóły dnia i korekty

1. Nagłówek ma nazwę nawyku i numer cyklu. Pierwsza karta pokazuje pełną lokalną datę, faktyczny status zapisu i odrębny wynik okresu. Dla tygodnia dopisz zakres i użyj etykiety „Wynik tygodnia” / “Weekly outcome”. Dzisiejsze wykonanie może istnieć przed rozliczeniem.
2. Przy wyniku pokaż powiązane punkty z rejestru, dla WEEKLY_TARGET oznaczone jako punkty okresu. Kwota dnia nie jest częścią tygodniowej nagrody przypisaną każdemu dniowi. RESET bez klucza okresu pozostaje w historii punktów wybranego cyklu.
3. „Historia dnia” pokazuje rzeczywisty zapis daty bez godziny, odpowiadające mu zdarzenia Skip/Pause oraz powiązane zdarzenia rejestru, gdy dostępne. Wykonanie jest bieżącym faktem z tabeli dat. Godzina kliknięcia i pełny dziennik dopisań/cofnięć nie istnieją w tym źródle. Rewizja bieżącego okresu i audyt ledgera są różnymi danymi. Gdy sekcja nie ma zdarzeń, krótki stan „Brak zdarzeń dla tej daty” albo pominięcie pustej sekcji zgodnie z kontekstem P5.
4. CTA „Korekta” / “Correction” pojawia się dla uprawnionej daty i korzysta z istniejącego `HabitCorrectionDialog` z wybraną datą i zapisu przez `SetHabitCompletionUseCase(habitId, date, completed, cycleId)`. Niezakończony cykl pozwala zapisać albo cofnąć wykonanie, także w rozliczonym okresie i dla uprawnionej wcześniejszej daty podczas bieżącej pauzy. Daty sprzed startu, po końcu, przyszłe, pauzowane, nieuprawnione harmonogramem i cykle COMPLETED/ARCHIVED mają tekstowy powód braku korekty. Brak limitu wieku dozwolonej daty. Nie dodawać edycji Skip/Pause z Postępu.
5. Dopisanie wymaga jawnego „Oznacz jako wykonane” / “Mark completed”; cofnięcie dodatkowego potwierdzenia. Anuluj, Up i Back przy zamknięciu formularza zostawiają dane bez zmiany. Oczekujący zapis blokuje ponowne wysłanie i zachowuje ostatni odczyt. Po zatwierdzeniu wróć do tego szczegółu z odświeżonym zapisem, rozliczeniem, statystykami i ledgerem; po błędzie zostaw kontekst i komunikat. Ponów po odczycie stanu operacji i walidacji. Repozytorium pozostaje ostatnią instancją walidacji, również gdy w trakcie dialogu cykl zakończy się lub zostanie zarchiwizowany. [HOME_SPEC, decyzje 11–14](HOME_SPEC.md) · [JIV-131](https://linear.app/jivana/issue/JIV-131).

Brzmienie komunikatu o skutkach dla rozliczonego okresu do potwierdzenia w P1. Mechanizm z bazy ponownie projektuje wynik, ledger i skutki domenowe według istniejących reguł. Zachowanie RESET jest niezależne od użytego komunikatu.

## H. Archiwum i zakończone cykle

Zachowaj dwie sekcje z makiety: zakończone cykle oraz archiwalne nawyki. Filtr „Wszystkie nawyki” / “All habits” lub konkretny nawyk; wybór cyklu następuje w obrębie wybranego nawyku i jest oparty o jego ID. Przy wielu cyklach pokaż każdy z numerem, zakresem i statusem. Nawyk zarchiwizowany może mieć cykl sfinalizowany lub przerwany wcześniej. W obu przypadkach historia jest do odczytu. Przerwanej historii nie przedstawiaj jako zaliczonego cyklu. Jeżeli cykl ma zapisaną finalizację i należy do archiwalnego nawyku, szczegóły pozostają dostępne z obu kontekstów, a wiersze mają jedną tożsamość cyklu i wskazują stan końcowy (grupowanie P6).

- Zakończony cykl pokazuje 60/60 aktywnych dni, lokalny zakres, rzeczywiste wykonania i wejście do utrwalonego wyniku JIV-107/JIV-80. Docelowe podsumowanie zapewnia skuteczność D2, rozbicie okresów, saldo końcowe, Skip/Pause i wyraźnie odrębne serie. Ze szczegółów można przeglądać daty, okresy i punkty cyklu. Finalne dane pozostają stałe po otwarciu kontynuacji.
- Przerwany cykl pokazuje osiągniętą liczbę aktywnych dni, zachowaną historię i status archiwizacji. Przy brakujących starszych metadanych pokaż dostępne fakty bez wymyślania rozliczeń, godzin i wyników. Otwarty ostatni okres starszego archiwum prezentuj zgodnie z kanonicznym odczytem.
- Kontynuacja i opcjonalna ocena łatwości należą do JIV-80, w zatwierdzonej ścieżce decyzyjnej. Zakończenie, kontynuacja i archiwizacja zachowują poprzedni `cycleId`, wyniki i ledger; kolejny cykl pod tym samym `habitId` otrzymuje nowe ID, saldo zero i własny snapshot. Widok historyczny nie uruchamia ponownie działań kończących cykl. Przy niedostępnym ekranie S9 pokaż dostępne dane tylko do odczytu, bez niedziałającej akcji. [Specyfikacja S9](CYCLE_COMPLETION_PLAN.md).
- Powrót z przeczytanego cyklu przywraca wcześniejszy filtr, zaznaczoną pozycję i przewinięcie archiwum. Powrót do głównego Postępu zachowuje jego odrębny stan, w tym miesiąc. Dla ważnego, lecz zarchiwizowanego w międzyczasie celu, przełącz uprawnienia na odczyt i zachowaj historię. Przy rzeczywiście brakującym ID pokaż komunikat i wróć do najbliższego istniejącego kontekstu.

## Nawigacja i stany wspólne

- Korzeń korzysta z istniejącego Menu oraz „Główna · Postęp · Jive”. W szczegółach Postępu ta sama dolna nawigacja pozostaje, Postęp jest zaznaczony, a Up wraca do poprzedniego widoku w tej gałęzi. S9 otwierany w trybie historycznym podlega zatwierdzonemu zachowaniu S9. Back z korzenia Postępu wraca do Głównej. Back z otwartego dialogu lub selektora najpierw go zamyka. Ponowne dotknięcie wybranej zakładki pozostawia stos i pozycję. Opcjonalne wejście z Home do szczegółu wymaga decyzji P3 i wraca do źródła, zgodnie z D04/D08. [Wariant A](mvp-navigation-variant-a.md) · [JIV-130](mvp-navigation-implementation.md).
- Zapisuj kontekst widoku jako identyfikatory, miesiąc, datę, kotwicę przewijania i filtr na odpowiednim wpisie stosu. Wybór odkłada się niezależnie od innych zakładek. Po odtworzeniu zweryfikuj dane i uprawnienia. Testuj zakładki, obrót, przywrócenie procesu przez system i zimny start osobno; zimny start zachowuje kontrakt wejścia przez Główną.
- Po potwierdzonym braku jakiegokolwiek nawyku lub historii pokaż ilustrację, tekst „Jeszcze nie ma historii” i CTA „Wróć na Główną”. Jeżeli istnieje tylko archiwum, pokaż drogę do archiwum. Jeśli istnieje aktywny lub zaplanowany nawyk bez zapisów, zachowaj selektory, prawdziwy postęp i kontekst rozpoczęcia. Pokazuj już rozliczone niepowodzenia niezależnie od braku wykonań. Brak punktowych zdarzeń, brak okresów do oceny i brak wyników filtra mają własne stany.
- Podczas pierwszego odczytu „Wczytywanie postępu…” / “Loading progress…”, bez liczb zastępczych. Podczas odświeżania utrzymaj dane tylko w pasującym kontekście i oznacz status. Przy błędzie bez danych pokaż błąd z Retry. Przy błędzie z dostępnymi danymi pokaż lokalny błąd sekcji oraz ostrożnie oznacz ostatni poprawny odczyt, jeśli należy do tego samego cyklu. Mutacje zależne od niepewnego odczytu są niedostępne. Offline samo w sobie nie jest błędem.
- Ładowanie, błąd i zapis ogłaszaj jednokrotnie, bez przejmowania fokusu poza niezbędnym dialogiem. Po zamknięciu dialogu skupienie wraca na akcję otwarcia. Po powrocie z dnia, tygodnia i historii punktem fokusu jest wiersz lub karta źródłowa.

## Wygląd, lokalizacja i dostępność

Zachowaj kremowe tło, lawendowe powierzchnie interakcji, miękkie cienie, gradienty, wypukłe przyciski i ilustracyjne ikony z zaakceptowanych plansz. Wykorzystaj systemowy krój i role tekstowe, odstępy 4/8/12/16/24/32 dp, promienie 12/16/24 dp, jasne powierzchnie oraz istniejące elementy JIV-139/JIV-111. W JIV-82 wykorzystaj istniejące `CozyCard`, `CardHeading`, karty i kontrolki z Design Systemu, `PrimaryButton`, `SecondaryButton`, `ConfirmationDialog` oraz wspólną powłokę nawigacji. Zachowaj rysunkowe proporcje ikon oryginału, a nowych znaków stanu użyj także jako kształtów odróżnialnych w skali szarości. Mapowanie ilustracji na zasoby skalowalne do zatwierdzenia w P7. [Design System](jivana-design-system.md) · [Komponenty](jivana-design-system-components.md) · [JIV-139](../development/jiv139-home-visual-polish.md) · [JIV-111](../development/jiv111-jive-section/README.md).

- Przy 320 dp i 200% powrót, selektory, etykiety i CTA pozostają widoczne w jednej pionowej kolumnie. Legenda i metryki mogą ułożyć się pionowo. Datum w układzie listy ma pełną nazwę i opis. Przyciski/pola/wiersze dotykowe mają minimum 48 × 48 dp, bez nakładania. Dolny pasek używa istniejącego zachowania przy zwiększeniu fontu i zachowuje systemowe insets. Bez poziomego przewijania.
- Tekst na złożonym tle ma min. 4,5:1, znaczący kontur, fokus i ikona min. 3:1. Przy wielobarwnych znakach status ma czytelny kontur i etykietę. Jasny Playful Cozy pozostaje aktywny także przy ustawieniu ciemnego motywu systemowego zgodnie z zatwierdzonym kontraktem. Zweryfikuj na urządzeniu odcienie po nałożeniu gradientu i stanów, klawiaturę, gesty oraz trzyprzyciskową nawigację.
- Android string resources i plurals dla obu języków. Pełne daty, zakresy, liczby, procenty i jednostki formatuj lokalnie, z rokiem gdy zakres przecina granicę roku lub mógłby być niejednoznaczny. Zachowaj długie własne nazwy nawyków i semantykę wyboru. Pozostałe etykiety i warianty PL/EN są w [makietach](design-references/progress-mockups/review.html).
- Przykładowy fokus daty „czwartek, 17 września 2026, wykonano, otwórz szczegóły” / “Thursday, 17 September 2026, completed, open details”. Tydzień ogłasza zakres, rzeczywiste C, próg T i wynik. Pasek/segmenty mają jedną wartość w semantyce, gwiazdy i dekoracje pomijane. Historia punktów czyta typ, kwotę ze znakiem, okres, datę zdarzenia i saldo. Selektor czyta aktualny wybór, przycisk Up ma nazwę i właściwą rolę. Ruch dekoracyjny respektuje preferencję ograniczenia animacji.

## Rozbieżności i pytania do właściciela

| ID | Pytanie oraz rekomendacja do odbioru |
| --- | --- |
| P1 | Czy zatwierdzić komunikat „Korekta może zmienić wynik okresu i punkty według reguł cyklu. Zapisany reset pozostaje.”? Aktualizacja JIV-106 w Linear zawiera „Bez zmian punktów, historycznych RESET i kondycji”. HOME_SPEC §3/§5, CYCLE_COMPLETION_PLAN i kod zachowują rewizje oraz dopuszczają zmianę punktów i ponowną projekcję skutków. Rekomendacja: zaakceptować brzmienie zgodne z mechanizmem i doprecyzować wpis w Linear przed JIV-82. |
| P2 | Czy seria regularności w Statystykach ma być ograniczona do wybranego cyklu? Zatwierdzona plansza i CYCLE_COMPLETION_PLAN §3 prowadzą do metryk cyklu, a JIV-120 i kontrakt MVP mówią o serii danego nawyku. Rekomendacja: pokazać per cykl w Postępie i osobno ustalić przekrojowy zakres odznak. |
| P3 | Który nawyk wybrać przy pierwszym wejściu, gdy jest ich kilka, i czy MVP ma mieć dodatkowe wejście z Home? Rekomendacja: przywracać wybór Postępu, użyć wyboru Home jako pierwszej podpowiedzi tylko gdy istnieje, a w pozostałych przypadkach stabilnej kolejności z istniejącego selektora. Dodatkowe wejście z Home rozpatrzyć zgodnie z opcjonalnym zakresem w JIV-82; makiety pokazują podstawową ścieżkę z dolnego paska. |
| P4 | Czy karta miejsc ma zachować łączny pasek 92/120 z planszy? Rekomendacja: utrzymać tę prezentację przy niezmienionej polityce, ale wyprowadzić łączny próg wyłącznie z wiarygodnych danych. Gdy polityka się zmieni, pokazać osobno kwalifikujące się dni i postęp obecnego progu ze snapshotu. Potwierdzić także podpis globalny jako informację, gdy brak wskazanego celu nawigacji. |
| P5 | Czy wystarczy „Zapis wykonania” z datą i historia faktycznie zapisanych zdarzeń? Rekomendacja: usunąć godzinę kliknięcia i nie obiecywać pełnego audytu cofnięć, bo tabela wykonania zawiera tylko datę i ID. Ukryć pustą sekcję podczas braku odpowiednich zdarzeń, zachowując status daty. |
| P6 | Gdzie grupować sfinalizowany cykl zarchiwizowanego nawyku? Rekomendacja: jeden wiersz w sekcji „Zakończone cykle” przy filtrze „Wszystkie”, z oznaczeniem archiwalnego nawyku. Sekcja archiwalnego nawyku udostępnia jego pełną listę cykli po wejściu w grupę, bez powielania wiersza w tym samym widoku. |
| P7 | Czy zaakceptować wskazane zmiany wizualne i przypisać brakujące ilustracje do istniejących prac nad zasobami? Rekomendacja: gwiazda zamiast monet, pełny sukces w wypełnionym znaku i sukces warunkowy w obrysowanym znaku, numer niezależny od statusu, lista dat przy ciasnym układzie. Makiety uzupełniające używają uproszczonych symboli, a ilustracyjna forma produkcyjna wynika z oryginałów i zatwierdzonego zestawu ikon. |

## Zależności i przekazanie JIV-82

Status Linear sprawdzony 25 grudnia 2026 r. na etapie przygotowania specyfikacji.

| Stan | Zgłoszenia i znaczenie |
| --- | --- |
| Done | [JIV-99](https://linear.app/jivana/issue/JIV-99), [JIV-101](https://linear.app/jivana/issue/JIV-101) to formalne zależności projektu. [JIV-102](https://linear.app/jivana/issue/JIV-102) i [JIV-130](https://linear.app/jivana/issue/JIV-130) dostarczają komponenty i powłokę dla JIV-82. [JIV-139](https://linear.app/jivana/issue/JIV-139), [JIV-111](https://linear.app/jivana/issue/JIV-111), [JIV-140](https://linear.app/jivana/issue/JIV-140) i [JIV-85](https://linear.app/jivana/issue/JIV-85) to zaimplementowane punkty odniesienia. |
| Done | [JIV-57](https://linear.app/jivana/issue/JIV-57), [JIV-58](https://linear.app/jivana/issue/JIV-58), [JIV-59](https://linear.app/jivana/issue/JIV-59) dostarczają rozliczenia, Skip i Pause; [JIV-76](https://linear.app/jivana/issue/JIV-76), [JIV-78](https://linear.app/jivana/issue/JIV-78) i [JIV-79](https://linear.app/jivana/issue/JIV-79) ledger, serię porażek i skutki dla Jive’a. [JIV-88](https://linear.app/jivana/issue/JIV-88), [JIV-131](https://linear.app/jivana/issue/JIV-131), [JIV-132](https://linear.app/jivana/issue/JIV-132) dostarczają miejsca, cykle, uprawnienia i snapshoty zasad. |
| Done / Backlog | [JIV-107](https://linear.app/jivana/issue/JIV-107) ma zaakceptowany projekt zakończenia. [JIV-80](https://linear.app/jivana/issue/JIV-80) pozostaje formalnym blokerem JIV-82 w Linear; domena finalizacji i kontynuacji istnieje już z JIV-88, lecz docelowy interfejs S9, decyzje po cyklu i ocena należą do JIV-80. [JIV-118](https://linear.app/jivana/issue/JIV-118) (Backlog) jest zależnością ilustracji JIV-80. |
| Backlog | [JIV-82](https://linear.app/jivana/issue/JIV-82) oczekuje na odbiór JIV-106 i JIV-80. [JIV-120](https://linear.app/jivana/issue/JIV-120) dostarcza kontrakt serii, a progi i odznaki wymagają własnego odbioru. [JIV-119](https://linear.app/jivana/issue/JIV-119) dotyczy docelowych ikon nawyków. [JIV-124](https://linear.app/jivana/issue/JIV-124) i [JIV-87](https://linear.app/jivana/issue/JIV-87) są dalszymi odbiorami dostępności i E2E. |

**Odczyt do wdrożenia w JIV-82.** Obecna trasa `progress` to ekran wejściowy. Domena/persystencja mają Room v12, historię cykli z kalendarzem i snapshotem, rzeczywiste daty, rozliczenia z bieżącą rewizją, ledger i odczyt profilu. Odczyt historii po wszystkich nawykach wymaga scalenia istniejących źródeł w repozytorium lub dodania projekcji odczytu, ponieważ `observeActiveHabits` nie jest listą archiwum. Łączyć dane spójnie dla jednego cyklu, także po zmianie selektora i po korekcie. Dla danych legacy użyć istniejącego źródła i granic, bez podwójnego zliczania dat. Dla pełnej pauzy wyświetlić neutralność z kalendarza; dla zapisanych okresów użyć rozliczenia i bieżącej rewizji, z tą samą granicą lokalnego czasu co Home. Szczegóły, powrót, lokalizacja, dostępność i testy są częścią JIV-82. Dane oczekiwane w tym zakresie mieszczą się w istniejącym modelu, bez dodatkowej migracji. Jeśli P5 wymaga nowego audytu, potrzebna będzie odrębna decyzja o zakresie.

[Odczyt cyklu i finalizacji](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitCycleRepository.kt) · [Projekcja końcowa](../../app/src/main/java/com/uniccomj/jivana/data/repository/CycleLifecyclePersistence.kt) · [Historia wykonania i walidacja zapisu](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitHistoryRepository.kt) · [Rozliczenie i rewizje](../../app/src/main/java/com/uniccomj/jivana/data/repository/HabitPeriodPersistence.kt) · [Odczyt punktów](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomCyclePointsRepository.kt) · [Pojemność profilu](../../app/src/main/java/com/uniccomj/jivana/data/repository/HabitCapacityPersistence.kt).

## Pokrycie kryteriów akceptacji JIV-106

| Kryterium w Linear | Specyfikacja | Dowód projektowy i status |
| --- | --- | --- |
| Zatwierdzone stany obejmują pending, pełny i warunkowy sukces, failure, neutralność i archiwum | B, C, H, stany wspólne | Plansze 01–04 + uzupełnienie „Rozliczenie tygodni”, kalendarz i archiwum. Stany opisane, uzupełnienia do odbioru. |
| Daty kalendarza i wyniki tygodni są odrębne | A, B, C, G | DAILY z zachowanymi cyframi, WEEKLY z osobnymi sekcjami, szczegóły dnia i tygodnia. Do odbioru układ uzupełnień. |
| Historia punktów wyjaśnia zachowanie RESET po korekcie | F, G, P1 | Plansza 02, poprawiony ledger z rewizją i utrzymanym resetem. P1 do potwierdzenia. |
| PL/EN i oznaczenia dostępne bez koloru | B, C, wymagania dostępności | Uzupełnienia PL/EN i układ 320/200. Weryfikacja Compose, TalkBack i Android dla JIV-82. |

## Kontrole i scenariusze odbioru

Zgodnie z [Risk-Based Testing](../development/testing-strategy.md), kontrola projektu dotyczy treści, powiązań lokalnych, artefaktów, danych przykładowych i zakresu diffu. Największe ryzyko w późniejszym wdrożeniu to błędny cykl, mieszanie dat i okresów, zły mianownik skuteczności, reset historii przy korekcie lub utrata kontekstu po powrocie. Wynik kontroli makiet i plików zapisano w [rejestrze makiet](design-references/progress-mockups/README.md).

| Ryzyko | Scenariusz do wykonania w JIV-82 |
| --- | --- |
| Integralność cyklu i źródeł | Przełącz dwa nawyki, dwa cykle w jednym tygodniu i archiwum. Sprawdź zmianę po ponownym uruchomieniu, odczyt historii legacy, 59/60/61, ostatni częściowy tydzień, zapis próby edycji po finalizacji i porównanie wyniku z S9. |
| Rozliczenie | DAILY przed/podczas/po Pause, tydzień neutralny, mieszany odroczony do wznowienia, otwarte C≥T, nadwykonania, neutralny Skip, sukces warunkowy, prawdziwe 0% kontra brak mianownika. Zweryfikuj dwa miesiące i granicę roku. |
| Punkty, korekta i profil | Po F3 skoryguj okres sprzed i po granicy resetu, ponów odczyt i sprawdź zachowanie RESET, sumy i ponownie obliczone serie. Sprawdź dozwoloną korektę wcześniejszej daty przy pauzie i niezaliczaną dziś datę profilu. Granice 59/60 zamkniętych dat i maksimum miejsc. |
| Powrót, język i dostępność | Samodzielne ścieżki Back/Up z daty, tygodnia, korekty i archiwum. Zmiana zakładki, retap, obrót, odtworzenie procesu, utrata ID, offline, retry. PL/EN, standard i 320 dp / 200%, duża własna nazwa, TalkBack, klawiatura i kontrast w realnych konfiguracjach systemu. |

Gradle, emulator, Compose UI, pełna regresja i ocena TalkBack na Androidzie pozostają **NOT RUN** w zadaniu dokumentacyjnym. Końcowy odbiór obejmuje specyfikację, doprecyzowania wizualne i odpowiedzi właściciela na otwarte pytania. JIV-82 pozostaje w Backlogu do realizacji po wymaganych akceptacjach i osobnym zleceniu.
