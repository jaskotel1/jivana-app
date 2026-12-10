# JIV-99 — kompletna podróż MVP i wybór nawigacji

**Status: PROPOZYCJA DO DECYZJI WŁAŚCICIELA PRODUKTU. Żaden wariant nie jest zatwierdzony.** Data: 2026-12-10. Dokumentacja projektowa; bez implementacji UI, routingu, assetów i logiki domenowej. JIV-99 pozostaje otwarte do decyzji, a JIV-130 nadal czeka na JIV-99 i JIV-102.

Materiały do wspólnego przeglądu:

- [Wariant A — Home / Progress / Jive + Settings w menu](mvp-navigation-variant-a.md): mapa ekranów, diagram nawigacji i pełnej podróży, Back, dostęp, stany i ryzyka.
- [Wariant B — Home / Progress / Jive / Settings w dolnej nawigacji](mvp-navigation-variant-b.md): te same funkcje, osobny diagram nawigacji i podróży oraz różnice zachowania.
- Niniejszy dokument: wspólny kontrakt podróży i stanów, prezentacja postępu, porównanie, rekomendacja, decyzje i powiązania Linear. Warianty należy czytać razem z tym kontraktem; nie są dwiema różnymi wersjami mechaniki nawyków.

## 1. Zweryfikowana baza i granica projektu

[Audyt — PR #44](https://github.com/jaskotel1/jivana-app/pull/44) jest **MERGED** od 2026-12-10 12:22:40 UTC. Bazą tego zadania jest develop `99c9eb350d41bda85d8dd2b3d39e55b992187866`. JIV-95 ma Done. Zrzuty [audytu](screen-inventory.md) są dowodami istniejących ekranów, nie makietami wariantów A/B. Nie wykonano w JIV-99 nowego spaceru na emulatorze; aktualny kod/routing porównano z audytem.

| Fakt w kodzie i audycie | Konsekwencja dla projektu |
| --- | --- |
| `presentation/navigation/AppNavHost.kt` otwiera Home → `habits/create`; katalog i formularz są krokami `CreateHabitRoute` | Rozdzielenie kroków w mapie jest logiczne; nie wymaga tworzenia osobnego use case ani arbitralnej nowej trasy |
| `AppDestination` deklaruje `home`, `habits`, `habits/create`, `avatar`, `settings`; Habits/Avatar/Settings to niepołączone placeholdery | Progress i Jive są projektowanymi sekcjami, nie już działającymi ekranami; nie aktywować placeholderów jako gotowego produktu |
| Home ma zarządzanie cyklem, pauzę, Skip i archiwizację, lecz brak akcji wykonania/korekty | Realizacja tych akcji pozostaje w JIV-85; projekt nie tworzy kopii JIV-55 |
| JIV-79 jest scalony: atomowy snapshot, pułapy nastroju, agregacja i komunikat ukrycia na Home | Projektujemy wyjaśnienia i dostępność działań, nie nowy scoring/renderer |
| `HabitHistoryDao.setHabitCompleted` odrzuca zarchiwizowany nawyk, datę przed startem i datę objętą pauzą; repozytorium odrzuca przyszłą datę | Archiwum jest do odczytu; interfejs korekty nie obchodzi walidacji domeny |
| `HabitCycleCalendar` wyłącza datę początku pauzy; dzień wznowienia jest aktywny | Nie obiecywać zachowania numeru dnia sprzed wyłączenia dzisiejszej daty; wyjaśnić możliwe 1/60 → 0/60 |
| Jeden cykl na `habitId` w obecnej persistencji, brak konsumenckiego podsumowania | Kontynuacja jest docelowym flow JIV-107/JIV-80, nie przyciskiem, który można obecnie podłączyć bez decyzji/migracji |

Przejrzano także [stan produktu](current-state-audit.md), [macierz funkcjonalną](functional-gap-analysis.md), [assety](asset-inventory.md), [roadmapę](proposed-mvp-roadmap.md) i [mapowanie backlogu](linear-backlog-mapping.md). Bez zmiany ich historycznych snapshotów. Bieżące opisy i blokady JIV-99/130 oraz powiązanych projektów i implementacji odczytano z Linear.

## 2. Reguły obowiązujące w obu wariantach

To istniejące ustalenia, nie pytania do ponownego głosowania:

- Jeden aktywny nawyk. DAILY lub WEEKLY_TARGET z celem 1–7. Cykl ma 60 **aktywnych** dni, nie 60 dni kalendarzowych ani 60 wykonań.
- Dwa rozpoczęcia pauzy i trzy neutralne jednostki Skip na cykl. Pauza nie usuwa historii; Resume nie jest wykonaniem, nagrodą ani automatycznym powrotem Jive'a. Zmiany Skip/cofnięcie korzystają z aktualnych uprawnień domeny.
- FULL_SUCCESS: +10 DAILY/legacy, stałe +50 WEEKLY_TARGET, również w skróconym tygodniu; brak nagrody za nadwyżkę. CONDITIONAL_SUCCESS, neutralny Skip, Pause i FAILURE nie dostają standardowej nagrody.
- F1/F2: pogorszenie nastroju bez odjęcia punktów; F3: jeden idempotentny reset salda konkretnego cyklu; F4+: ukrycie bez kolejnych resetów tej samej serii. F3 nie kasuje historii ani historycznych osiągnięć/przedmiotów.
- F1→SAD, F2→VERY_SAD, F3+→DEVASTATED to pułapy. FULL_SUCCESS zamkniętego okresu podnosi pułap o jeden istniejący poziom; wynik nie przewyższa bazowego scoringu okresów. Wyniki neutralne/PENDING nie poprawiają pułapu.
- Najgorszy stan kwalifikujących się cykli ogranicza nastrój; dowolne F4+ ukrywa. Pauza zachowuje stan, zakończone/archiwalne/przyszłe cykle nie uczestniczą. To nie odblokowuje wielu aktywnych nawyków. Energia i senność działają niezależnie.
- Reakcja na nowy zapis pochodzi z istniejącego zdarzenia po commit. Odświeżenie, cofnięcie, ponowienie zapisu i rozliczenie tygodnia nie produkują dodatkowego wykonania ani reakcji.
- Punkty cyklu są oddzielone od przyszłej waluty sklepu. Bez nowego konta, synchronizacji, ekonomii, garderoby lub personalizacji w tym zadaniu. Brak internetu nie blokuje lokalnej podróży. PL/EN obowiązują w obu wariantach.

## 3. Wspólna mapa informacji i odpowiedzialności ekranów

Identyfikatory S są nazwami projektowymi, **nie nowymi stringami tras ani modelem danych**. Kontekst szczegółu obejmuje identyfikator nawyku/cyklu oraz datę/okres, nigdy samą nazwę nawyku.

| ID / ekran | Cel i wejścia | Zawartość / wyjścia | Projekt → realizacja |
| --- | --- | --- | --- |
| S0 Start / odtworzenie | Cold start, powrót aplikacji, przywrócenie stanu | Odczyt lokalny; pierwszy start → S1, kolejne → odtworzony prawidłowy kontekst lub Home. Błąd odczytu nie oznacza braku nawyku | JIV-108/99 → JIV-109/130 |
| S1 Wprowadzenie | Nowa instalacja; opcjonalny powrót z informacji o aplikacji | Rola Jive'a, 60 aktywnych dni, niekarzący język; „Wybierz pierwszy nawyk” → S3, „Pomiń” → S2. Ponowne czytanie z informacji wraca do Settings, bez tworzenia nawyku | JIV-108 → JIV-109 |
| S2 Home / dzisiejszy nawyk | Domyślny korzeń; zakończone tworzenie; powrót do działania | Jive/ukrycie, jedna główna akcja, stan zapisu, tydzień, cykl i saldo. Pusty → S3; historia → S7; kondycja → S10; zarządzanie → S6 | JIV-103 → JIV-85 |
| S3 Katalog | Pusty Home; świadomy wybór nowego nawyku po archiwizacji | Kategorie, wyszukiwanie i brak wyników, szablon lub własny nawyk → S4 | JIV-104 → JIV-105; reuse JIV-54 |
| S4 Konfiguracja + wybór daty | Szablon lub własny nawyk | Nazwa/opis, DAILY / tygodniowy cel, start; walidacja i zapis → S2. Back do katalogu zachowuje edycję, a wyjście z całego flow pyta o odrzucenie zmian | JIV-104 → JIV-105; istniejący create flow |
| S5 Szczegół dnia / korekta | Home „Zmień wykonanie”, data z S7/S8 | Data i aktualny zapis, status okresu, powód blokady; dopuszczona zmiana przez istniejący use case; powrót dokładnie do źródła z odświeżonym wynikiem | JIV-103/106 → JIV-85/82 |
| S6 Zarządzanie / potwierdzenia | Home; widoczna akcja Resume w pauzie | Pause, Resume, Skip/cofnięcie i Archive; limity, skutki, błędy. Bez drugiej implementacji tych operacji | JIV-103/106 → JIV-85/82; reuse JIV-58/59/52 |
| S7 Progress / wybór cyklu | Zakładka; Home „Zobacz postęp” | Bieżący cykl, kalendarz i okresy, statystyki, punkty; filtr cyklu, wejście do archiwum S8 i podsumowania S9 | JIV-106 → JIV-82 |
| S8 Historia / archiwum / szczegóły | S7; przejście z podsumowania | Lista zachowanych nawyków i cykli, szczegół okresu, daty i rewizje punktów. Archiwum do odczytu; korekta kwalifikującej się daty → S5 | JIV-106 → JIV-82 |
| S9 Podsumowanie cyklu | Home zakończony lub S7/S8 po finalnym rozliczeniu | Rzeczywiste wyniki i mianownik, punkty, opcjonalna ocena; „Wróć później”, nowy cykl tego nawyku albo jawna archiwizacja. Osiągnięcia tylko po odrębnej akceptacji | JIV-107 → JIV-80 |
| S10 Jive | Zakładka; Home „O kondycji” | Istniejąca postać lub stan ukrycia, oddzielne nastrój/energia/senność, wyjaśnienia i droga powrotu do działania. Brak obowiązku „karmienia” Jive'a | JIV-110 → JIV-111; reuse JIV-79/81/83 |
| S11 Osiągnięcia — warunkowe | S10, dopiero po zatwierdzeniu zakresu | Kolekcja i szczegół; brak sztucznych odblokowań/punktów. Bez decyzji JIV-120 nie ma pustego obiecującego przycisku | JIV-120 → JIV-121/122 |
| S12 Settings | A: menu każdego korzenia; B: czwarta zakładka | Język, motyw, reminders, informacje; tylko dostępne i zatwierdzone opcje. Nazwa „Settings”, bez fikcyjnego Profile/konta | JIV-113 → JIV-114 |
| S13 Preferencje / informacje | S12 | Język PL/EN, motyw, konfiguracja powiadomień i wyjaśnienie odmowy; informacje i ponowne wprowadzenie. Dźwięk tylko przy realnej, zatwierdzonej funkcji | JIV-113/108 → JIV-114/84/109 |
| S14 Dane / oferta Premium — warunkowe | S12 po własnych bramkach | Dane wyłącznie po JIV-112; oferta/restore zgodnie z JIV-51/53. Nie jest to sklep, waluta cyklu ani wymagane konto | JIV-112/113 → JIV-115/51/53 |

Wyjaśnienia warunkowe są częścią planowania granic, nie automatycznym dodaniem S11/S14 do najbliższego wydania. Nie ma osobnej głównej sekcji Habits: jeden nawyk obsługuje Home, a historia należy do Progress. Garderoba, sklep, alternatywne otoczenia, wiele nawyków, konto i rankingi pozostają Post-MVP.

## 4. Pełny kontrakt ścieżki użytkownika — wspólny dla A i B

Diagramy pełnej podróży znajdują się osobno w obu wariantach. Poniższe kroki są ich rozwinięciem, także dla ścieżek nieidealnych. Każdy punkt jest propozycją interakcji do decyzji, nie implementacją.

| Scenariusz | Przebieg i wynik | Anulowanie / sytuacja brzegowa |
| --- | --- | --- |
| F01 Pierwsze uruchomienie | S0 → krótkie S1 → S3 → S4 → zapis → Home. Propozycja: można pominąć wprowadzenie i trafić na pusty Home; brak zgody na powiadomienia i brak konta nie blokują | Rozdzielić „wprowadzenie obejrzane/pominięte” od „utworzono nawyk”. Back cofa krok, a z pierwszego kroku świeżego uruchomienia deleguje wyjście do systemu. Ponowne czytanie z informacji kończy się powrotem do źródłowych Settings i nie uruchamia kreatora; nie zmienia ukończenia pierwotnego flow. Istniejące dane nie wymuszają tworzenia nawyku. D03 |
| F02 Dodanie nawyku | Katalog lub custom → DAILY / WEEKLY_TARGET 1–7 → start dziś/przyszły → walidacja → jeden commit → Home ACTIVE lub SCHEDULED. Wyczyścić zakończony flow tworzenia ze stosu | Walidacja pozostawia dane i fokus błędu; zapis w toku blokuje duplikat. Jeśli w międzyczasie istnieje aktywny nawyk, odświeżyć Home i pokazać konflikt zamiast drugiego zapisu. Cancel całego flow z edycją wymaga potwierdzenia; sam powrót do katalogu zachowuje draft |
| F03 Codzienne wykonanie | Home pokazuje lokalną datę i stan → zapis rzeczywistej daty → wynik z Room → jedna istniejąca reakcja po nowym commit. Wykonany dzień ma stan „Wykonano”, a korekta jest osobną akcją | Błąd nie pokazuje sukcesu; po niepewnym wyniku odczytać kanoniczny stan przed ponowieniem. Tydzień otwarty pozostaje PENDING; osiągnięcie celu nie blokuje rejestrowania kolejnych prawdziwych dat, ale nie daje dodatkowych punktów. Maksymalnie jeden wpis na datę |
| F04 Korekta | Home „Zmień wykonanie” dla dziś albo Progress → kwalifikująca się data → S5 → potwierdzenie cofnięcia/dopisanie → istniejący zapis → rewizje okresu/punktów/kondycji → powrót do źródła | Nie edytować przyszłości, dat sprzed startu, objętych pauzą ani archiwum. Podczas aktualnej pauzy ewentualna korekta wcześniejszej aktywnej daty zależy od istniejącego kontraktu, nie od samego statusu Home. Dokładne okno korekt i korekty zakończonego, niezarchiwizowanego cyklu: D04/JIV-106/107; nie obiecywać nowego prawa edycji |
| F05 Skip / cofnięcie | S6 lub szczegół okresu → aktualne uprawnienia i limit → wyjaśnienie jednostki oraz wpływu na próg → potwierdzenie → wynik z domeny. Cofnięcie wskazuje konkretną jednostkę i ponownie odczytuje saldo/okres | Brak limitu/nieuprawniony okres: powód i powrót do historii. W pauzie nie można dodać Skip; cofnięcie istniejącego wyłącznie jeśli domena pozwala. Nie utożsamiać tygodniowej jednostki z wybraną datą, nie usuwać Skip automatycznie przy zapisie wykonania |
| F06 Pause / Resume | Zarządzanie → Pause: ostrzeżenie o wyłączeniu dzisiejszej daty, zamrożeniu i pozostałym limicie → potwierdzenie → PAUSED. Widoczny Resume → odczyt/przetworzenie istniejącą operacją → ACTIVE | Pauza zachowuje historię i stan Jive'a; możliwa zmiana licznika 1/60 → 0/60 jest objaśniona. Nie pokazywać fałszywej daty końca otwartej pauzy. Resume nie tworzy wykonania/punktów; bieżąca data staje się aktywna zgodnie z kalendarzem. Limit startów, nie limit dni pauzy |
| F07 Historia i punkty | Zakładka Progress → bieżący cykl lub archiwum → data/okres/rewizje salda → powrót do zachowanych filtra, miesiąca i przewinięcia | Brak historii to pusty stan, nie 0% porażek. Korekta z S5 odświeża także Home i Jive; reset pozostaje czytelnym zdarzeniem historycznym, nie znika z rejestru |
| F08 Ukryty Jive | Home nadal udostępnia właściwą akcję nawyku → S10 wyjaśnia stan i rozliczenie → „Wróć do nawyku” prowadzi do Home. Po FULL_SUCCESS domena aktualizuje widoczność i stopniową kondycję | Nie wymuszać wizyty w Jive i nie blokować wykonania przez ukrycie. Dla DAILY/weekly zapis w otwartym okresie nie musi od razu odkryć Jive'a. Pauza/Skip/Resume nie są przyciskiem naprawy. Zakończenie/archiwizacja może usunąć dyrektywę bez FULL_SUCCESS — komunikat nie nazywa tego nagrodą |
| F09 Koniec cyklu | Home przy 60 aktywnych datach oczekuje finalnego rozliczenia → nieblokująca karta S9 → podsumowanie kanonicznych okresów. „Wróć później” pozostawia zakończony stan i stały dostęp w Progress | Nie uruchamiać podsumowania po samych 60 dniach kalendarzowych lub po kliknięciu 60. wykonania. Nie ogłaszać „nawyk wykształcony”. Błąd finalizacji daje Retry i historię, bez częściowych statystyk udających finalne |
| F10 Następny cykl / archiwizacja | Docelowo S9 → jawna decyzja nowego cyklu tego samego nawyku → nowy cycleId/saldo, zachowana stara historia. Alternatywnie jawne Archive → pusty Home → osobny wybór nowego nawyku | Kontynuacja czeka na decyzje JIV-107 i implementację JIV-80; current `startFirstCycle` nie jest obejściem. Nie zapisywać nowego cyklu przy samym oglądaniu podsumowania. Cancel formularza nowego nawyku nie odwraca wcześniej potwierdzonej archiwizacji. Archiwum nie ma „przywróć” bez osobnej decyzji |
| F11 Preferencje / powiadomienie | Settings według wariantu → szczegół → powrót. Propozycja wejścia z reminderów: właściwy bieżący nawyk na Home, bez automatycznego wykonania; nieaktualny/archiwalny identyfikator → wyjaśnienie i historia/Home | Zmiana języka/motywu nie gubi miejsca ani draftu. Odmowa powiadomień daje stan wyłączony i lokalną pracę; ponowienie tylko po akcji użytkownika. Nie implementować nowych deep linków/publicznych tras w JIV-99. Kontrakt wejść JIV-84/130, D09 |

## 5. Macierz stanu nawyku oraz niezależnego ukrycia

| Stan | Home i główna akcja | Progress / historia | Jive / Settings |
| --- | --- | --- | --- |
| Brak nawyku, brak historii | Wyjaśnienie i „Dodaj nawyk” → katalog | Pusty stan z tą samą ścieżką, bez fikcyjnej statystyki | Neutralne wyjaśnienie istniejącej kondycji; bez auto-max. Settings dostępne |
| Brak aktywnego, historia archiwalna | „Dodaj nawyk”; link do zachowanej historii | Archiwum i wybór poprzednich cykli, odczyt | Nie utrzymywać ukrycia z wykluczonego cyklu; nie obiecywać maksymalnego nastroju |
| SCHEDULED / przyszły start | Data startu i „Zaczynamy [data]”; brak wykonania, Pause i nowego Skip przed uprawnieniem domeny. Archive pozostaje świadomą opcją; zaplanowany nawyk także zajmuje jedyne aktywne miejsce | Przyszłe daty oznaczone jako plan, nie błędy ani niewykonania | Cykl przed startem nie pogarsza kondycji ani nie ukrywa |
| ACTIVE | Dzisiaj: wykonaj / wykonano + korekta, postęp tygodnia, limity i zarządzanie | Bieżący cykl, dopuszczone korekty, okresy i punkty | Źródłowa kondycja, w tym ewentualne ukrycie; Settings nie zmienia stanu cyklu |
| PAUSED | Status, start pauzy i jej czas, zatrzymany postęp; główna akcja Resume. Nie oferować dzisiejszego wykonania ani dodania Skip | Wcześniejsza historia pozostaje; paused daty jawnie neutralne. Dopuszczone operacje historyczne tylko według domeny/D04 | Stan sprzed pauzy zachowany, także ukrycie. Nie pokazywać „nadrób dni pauzy” |
| 60/60, finalizacja w toku | „Kończymy rozliczenie”; nie uruchamiać nowego cyklu ani obiecywać wyniku | Odczyt z oznaczeniem aktualizacji, bez finalnych procentów | Żaden osobny licznik UI nie nadpisuje kwalifikacji cyklu |
| COMPLETED, bez archiwizacji | Podsumowanie / kontynuacja po JIV-80; brak nowego obowiązku na dzisiaj. Nie tworzyć drugiego aktywnego nawyku obok | Podsumowanie dostępne ponownie; zakres historycznej korekty D04/JIV-107. Bez automatycznego kasowania cyklu | Zakończony cykl wyłączony z agregacji; powrót widoczności nie jest automatycznym maksimum kondycji |
| ARCHIVED | Nie występuje jako aktywna karta. Nowy nawyk można dodać dopiero po odczycie potwierdzonego stanu | Dostępne archiwum i rewizje, bez edycji, Resume, Skip lub nowego cyklu starego nawyku | Wyłączony z bieżącej agregacji. Istniejące dane pozostają |
| Ukrycie F4+ — nakładka na ACTIVE/PAUSED | Wyjaśnienie zamiast postaci; działanie na nawyku nie znika | Dane, salda i rewizje dostępne | S10 dostępne. Nie mylić ukrycia ze snem, awarią grafiki, onboardingiem lub brakiem nawyku |

Stan archiwizacji definicji i status projekcji cyklu nie są synonimami: ukończony, potem zarchiwizowany cykl może nadal mieć status COMPLETED. Interfejs bierze pod uwagę także `archivedAt`, zamiast umożliwiać edycję po samej etykiecie cyklu.

## 6. Zasady prezentacji postępu

1. **Home odpowiada „co dziś?”**: lokalna data, rzeczywiste wykonanie dziś, a dla weekly liczba faktycznych dat w okresie / jego efektywny próg. Osobno skonfigurowany cel, np. 3/tydzień, oraz próg skróconego tygodnia, np. 2. Nie nazywać obu „original target”.
2. **Cykl to aktywny kalendarz**: „Dzień n z 60” i pozostałe aktywne daty, nie liczba sukcesów. W pauzie jawnie „postęp zatrzymany”; przy nieznanym końcu „data po wznowieniu”, zamiast fikcyjnego terminu. Przed startem data początku, po końcu podsumowanie.
3. **Progress rozdziela datę i okres**: znacznik rzeczywistego wykonania daty nie jest tygodniowym FULL_SUCCESS. PENDING nie jest FAILURE. FULL_SUCCESS, CONDITIONAL_SUCCESS, FAILURE, neutralny okres, Skip i Pause mają tekst/semantykę oprócz koloru. Skip jest jednostką/zdarzeniem, a nie automatycznym wykonaniem.
4. **Statystyki są podpisane**: pokazać osobne liczby pełnych, warunkowych i nieudanych zamkniętych okresów; wykluczyć neutralne okresy bez aktywnych dni. Propozycja D07: „pełne sukcesy / wszystkie kwalifikujące się zamknięte okresy”, warunkowe liczone osobno. Nie wdrażać nowego procentu ani uznawać tej definicji za zatwierdzoną przed decyzją. DAILY i weekly nie mieszać bez wskazania jednostki.
5. **Punkty są wynikiem rejestru**: saldo bieżącego wybranego cyklu, nagrody i rewizje/RESET w szczególe. Nie pokazywać 0 jako placeholderu podczas odczytu; nie obiecywać +50 przed zamknięciem tygodnia. F3 resetuje saldo, nie osiągnięcia, własność ani historię. Punkty nie otwierają sklepu.
6. **Kondycja nie jest procentem wykonania**: Home pokazuje najważniejszy komunikat, Jive wyjaśnia nastrój, energię i senność oddzielnie. Pauza nie psuje samodzielnie stanu i nie naprawia wcześniejszej serii. Wybranie starego cyklu w Progress nie zmienia bieżącej kondycji Jive'a.

## 7. Puste stany, błędy i bezpieczeństwo interakcji

| Sytuacja | Wspólna odpowiedź A/B | Czego nie robić |
| --- | --- | --- |
| Odczyt w toku / pierwszy start | Ograniczony stan ładowania, zachowana nawigacja tam, gdzie dane nie są potrzebne; po odczycie właściwy stan | Nie mylić z pustą bazą i nie uruchamiać drugiego tworzenia |
| Błąd odczytu Room / stary widok | Zrozumiały błąd, Retry; ostatnie dane wyraźnie oznaczone jako nieaktualne. Zapisy zależne od nieznanego stanu zablokowane | Nie prezentować 0/60, salda 0 lub Porażki jako danych domyślnych |
| Błąd zapisu / przerwana aplikacja | Zachować wprowadzone dane; odczytać stan i dopiero pozwolić ponowić. Ponowienie idempotentne według istniejącej operacji | Nie powtarzać reakcji/RESET, nie używać niezatwierdzonego „optymistycznego sukcesu” |
| Brak wyników w katalogu | Zmień filtr / wyczyść / własny nawyk; nie usuwać draftu | Nie przedstawiać braku wyników jako awarii lub braku internetu |
| Brak historii / brak zakończonych okresów | Tekst wyjaśniający; nawyk prowadzi do Home, archiwum pozostaje dostępne, jeśli istnieje | Nie obliczać 0% ani dzielić przez 0 |
| Brak uprawnienia / limit Pause lub Skip | Pokazać pozostały limit i konkretny powód; wrócić bez zmiany. Odświeżyć po konflikcie stanu | Nie sprzedawać odzyskania Jive'a i nie dodawać nowego limitu |
| Nieaktualny szczegół, inny cykl po kontynuacji | Odczyt po trwałym ID; dostępna historia albo wyjaśnienie i powrót do właściwego korzenia | Nie zapisywać pod nowym cyklem dlatego, że nazwa nawyku jest taka sama |
| Offline / odmowa notifications / brak oferty Play | Lokalny nawyk i historia działają; problemy z usługą dotyczą tylko tej funkcji | Nie blokować Home i nie udawać zakupu lub udzielonej zgody |
| Obrót, proces odtworzony, język/motyw | Zachować możliwy do odtworzenia kontekst/draft; ponownie walidować dane przed zapisem. Brak odzyskanego draftu wyjaśnić, nie zapisywać automatycznie | Nie obiecywać nowej trwałej bazy draftów bez D03 ani odtwarzać potwierdzonego wcześniej dialogu jako nowego zapisu |

Back/Up i anulowanie mają identyczne skutki danych: nie zapisują, nie archiwizują i nie cofają wykonania. Kolejność zamykania: klawiatura → modal/menu → kontrola niezapisanej edycji → ekran podrzędny → zasada korzenia wariantu. W trakcie zapisu Back nie anuluje skutecznego commita: po powrocie widoczny jest rzeczywisty wynik; nie wywołuje nowej operacji. Anulowany gest Back nie zmienia danych.

PL/EN mają pełne etykiety, opis wybranego korzenia, fokus po błędzie/powrocie oraz oznaczenia niewymagające koloru. Warianty muszą zachować dostęp do głównej akcji przy dużym tekście, TalkBack i zmianie motywu. JIV-101/123/124 doprecyzują i zweryfikują układ/kontrast, w tym system bars. To wymagania do weryfikacji, nie deklaracja gotowej zgodności.

## 8. Porównanie i rekomendacja — bez zatwierdzenia

| Kryterium | A: 3 zakładki + Settings w menu | B: 4 zakładki |
| --- | --- | --- |
| Priorytet codziennej pętli | Trzy stale widoczne sekcje skupione na działaniu, historii i Jive | Te same trzy funkcje; Settings zajmuje równorzędne miejsce |
| Dostęp do Settings z korzenia | 2 aktywacje: Menu → Settings, ze wszystkich trzech korzeni | 1 aktywacja: Settings |
| Dostęp Home → Progress/Jive | 1 wybór zakładki; tyle samo co B | 1 wybór zakładki |
| Powrót z Settings | Back do miejsca otwarcia; dodatkowy globalny stos do zaprojektowania | Back ze szczegółu do Settings; Back z korzenia do Home, nie do poprzednio wybranej zakładki |
| Długie etykiety PL / duży tekst | Więcej miejsca na 3 etykiety | Mniej miejsca na 4; potrzebna ocena rzeczywistych layoutów |
| Odkrywalność języka/reminders | Ryzyko ukrycia pod menu; ograniczane stałym, opisanym przyciskiem | Lepsza widoczność preferencji od początku |
| Wczesny zakres Settings | Nie wymaga traktowania rzadkich/warunkowych funkcji jako głównego celu | Wymaga wystarczającej treści bez pustych/fałszywych przełączników |
| Koszt implementacji | Globalny ekran Settings i precyzyjny powrót do źródła; 3 stosy korzeni | 4 stosy korzeni, spójne przełączanie zakładek; bez wyjątku globalnego Settings |
| Ryzyko pomylenia z kontem/sklepem | Brak Profile; Settings lokalne | Tak samo; czwarta zakładka nie jest profilem ani sklepem |

Liczby aktywacji są analizą mapy, nie pomiarem czasu ani wynikiem badania użytkowników. Oba warianty zapewniają ten sam zakres; nie przypisuje się im nieprzeprowadzonych testów użyteczności.

**Rekomendacja: wariant A**, ponieważ jeden aktywny nawyk uzasadnia priorytet Home / Progress / Jive, a ustawienia są pomocnicze. Warunek: Menu ma być dostępne i opisane na każdym z trzech korzeni, a powrót z Settings odtwarza źródło. Świadomą ceną są dodatkowa aktywacja i wyjątek stosu. Jeśli właściciel nadaje zmianie preferencji/reminderów ten sam priorytet co codziennej pętli lub menu okaże się nieodkrywalne, **B jest pełnoprawną alternatywą**. Nie wybierać A tylko dlatego, że ma mniej zakładek; akceptacja wymaga także kontraktu powrotu i stanów.

## 9. Rejestr decyzji do zatwierdzenia

Każda pozycja ma status **OCZEKUJE**. D01–D05 i D08 definiują kontrakt JIV-99. Pozostałe wymagają wskazania granic i właściciela; szczegółową decyzję można pozostawić istniejącemu następnemu story, co blokuje wyłącznie jego część. Wybór A nie zatwierdza automatycznie wszystkich rekomendacji poniżej.

| ID | Decyzja / propozycja | Właściciel dalszego doprecyzowania / blokada |
| --- | --- | --- |
| D01 | Wybrać A albo B; zaakceptować główne sekcje bez osobnego Habits/Profile | JIV-99; bez decyzji JIV-130 i projekty downstream pozostają zablokowane |
| D02 | Nazwy EN Home / Progress / Jive / Settings; propozycja krótkich etykiet PL Główna / Postęp / Jive / Ustawienia, pełny tytuł Strona główna | JIV-99, JIV-101/113; finalny copy i dopasowanie PL wymagają przeglądu |
| D03 | Opcjonalne wprowadzenie, pominięcie do pustego Home, re-entry z informacji; niezależność onboardingu od istnienia nawyku. Draft odtwarzany przy rekreacji, bez nowej trwałej bazy draftów w tym zakresie | JIV-108/109/104. Szczegóły persystencji wymagają projektu przed implementacją |
| D04 | Dwa wejścia do tej samej korekty: dziś na Home, data w Progress. Okno i potwierdzanie korekt, zwłaszcza zakończonego niearchiwalnego cyklu, doprecyzować bez obchodzenia domeny | JIV-106/107/85/82. Archiwum do odczytu jest istniejącym ograniczeniem, nie nową decyzją |
| D05 | Odrębne akcje wykonania i zarządzania; Pause/Skip/Archive z objaśnieniem, Resume widoczne w pauzie. Brak automatycznego Undo Skip przy wykonaniu | JIV-103/104/85; zatwierdzenie nie zmienia kalendarza, limitów ani reguł wyników |
| D06 | Nieblokujące podsumowanie, opcjonalna ocena, jawna kontynuacja / archiwizacja. Szczegóły tożsamości nowego cyklu i skutków korekt muszą zostać zatwierdzone w JIV-107 | JIV-107/80; wymagany zapis nowego cycleId/salda z ochroną historii, bez implementacji teraz |
| D07 | Podział dat/okresów/salda oraz proponowana definicja procentu pełnych sukcesów z sekcji 6; alternatywnie pozostawić na tym etapie same jawne liczniki | JIV-106/107/82/80. Nie wdrażać niezatwierdzonego mianownika |
| D08 | Back, retap, stan niezależnych korzeni, powrót do źródła szczegółów/Settings i rewalidacja po odtworzeniu zgodnie z dokumentami A/B | JIV-99/130; nie kopiować obecnego płaskiego stosu jako gotowego kontraktu |
| D09 | Reminders otwierają bieżący kontekst Home bez auto-wykonania; odmowa zgody nie blokuje lokalnego flow | JIV-84/113/130; uprawnienia i kontrakt wejść dopracować w istniejących zadaniach |
| D10 | Czy osiągnięcia wchodzą do tego MVP i gdzie wejście S11. Rekomendacja: pod Jive dopiero po JIV-120, bez osobnej głównej zakładki | JIV-120/122. Reguły odblokowań i badge'e nie są zatwierdzone w JIV-99 |
| D11 | Settings lokalne; dane/Premium tylko po własnych bramkach, brak konta. Sklep/garderoba/otoczenia/multiple habits/cloud/rankingi pozostają Post-MVP | JIV-112/113/51/53/127. Nie usuwać wcześniej ustalonej monetyzacji ani nie promować Post-MVP |
| D12 | Potwierdzić handoff do projektów wizualnych: bez nowych proporcji/animacji Jive'a; stan ukrycia nie blokuje działań. Przyjąć PL/EN i dostępność jako wymagania obu wariantów | JIV-100/101/103/110/123/124; wybór architektury nie jest zatwierdzeniem wyglądu ekranów |

### Zapis decyzji właściciela — do wypełnienia po przeglądzie

| Pole | Aktualny stan |
| --- | --- |
| Wybrany wariant | **BRAK DECYZJI** |
| Akceptowane ID decyzji / zastrzeżenia | **BRAK DECYZJI**; dopuszczalne rozdzielenie decyzji między istniejące stories |
| Osoba i data zatwierdzenia | — |
| Dowód decyzji / komentarz Linear | — |
| Wersja materiałów objęta decyzją | Niniejszy PR JIV-99 po wskazaniu konkretnej wersji przez właściciela |
| JIV-99 | Do przeglądu; **nie Done** |
| JIV-130 | Nadal zablokowane przez JIV-99 i JIV-102; bez rozpoczętej implementacji |

Przegląd lub merge dokumentacyjnego PR potwierdza przyjęcie materiałów, **nie zastępuje jawnej decyzji o wariancie i zakresie**. Po decyzji należy zapisać wybrany wariant, ID zaakceptowanych punktów oraz dowód w JIV-99 i dokumentacji. Dopiero wtedy można zamknąć JIV-99 zgodnie z workflow; JIV-102 i pozostałe blokady nadal obowiązują. Nie utworzono nowych issues i nie zmieniono zależności, aby ominąć tę bramkę.

## 10. Handoff i kryteria oceny projektu

| Powiązanie | Co przekazuje JIV-99 | Czego nadal wymaga kolejna praca |
| --- | --- | --- |
| [JIV-130](https://linear.app/jivana/issue/JIV-130/implement-the-approved-mvp-navigation-shell-and-back-behavior) | Zaakceptowany wariant, screen IDs i konteksty, Back/retap/odtworzenie | JIV-99 Done po decyzji oraz JIV-102; żadnej implementacji treści ekranów w shellu |
| [JIV-103](https://linear.app/jivana/issue/JIV-103/design-and-approve-home-empty-and-paused-states-and-daily-habit) → [JIV-85](https://linear.app/jivana/issue/JIV-85/show-active-habit-and-cycle-progress-on-home) | F02–F06/F08/F09, macierz stanów, hierarchia celu względem zarządzania | Zatwierdzony projekt Home, DS i wymagane assety/fallback; istniejące blokady JIV-85 |
| [JIV-104](https://linear.app/jivana/issue/JIV-104/design-and-approve-habit-discovery-and-configuration-ux) → [JIV-105](https://linear.app/jivana/issue/JIV-105/complete-catalog-search-and-missing-starter-template-acceptance) | Katalog, draft, walidacja, data startu i powrót | Projekt katalogu/formularza; nie odtwarzać działającej domeny JIV-54 |
| [JIV-106](https://linear.app/jivana/issue/JIV-106/design-and-approve-progress-history-and-cycle-points-presentation) → [JIV-82](https://linear.app/jivana/issue/JIV-82/show-habit-calendar-and-statistics) | S5/S7/S8, rozdzielenie dat i okresów, filtry/archiwum/korekty | D04/D07, wizualny projekt i istniejące blokady, w tym JIV-80 |
| [JIV-107](https://linear.app/jivana/issue/JIV-107/define-and-approve-cycle-completion-and-next-cycle-experience) → [JIV-80](https://linear.app/jivana/issue/JIV-80/summarize-and-continue-a-completed-habit-cycle) | F09/F10 i granice S9 | Model kontynuacji, ocena, korekty i migracja; brak autostartu cyklu |
| [JIV-108](https://linear.app/jivana/issue/JIV-108/design-and-approve-the-first-launch-and-first-habit-onboarding-journey) → [JIV-109](https://linear.app/jivana/issue/JIV-109/implement-the-approved-onboarding-and-completion-persistence) | F01/D03 i ponowne wejście | Zatwierdzony onboarding i lokalny zapis stanu; nie tworzyć drugiego kreatora nawyku |
| [JIV-110](https://linear.app/jivana/issue/JIV-110/design-and-approve-jive-condition-hidden-and-recovery-experiences) → [JIV-111](https://linear.app/jivana/issue/JIV-111/implement-the-approved-jive-section-and-condition-explanations) | F08 i niezależność ukrycia od dostępu do akcji | Projekt wyjaśnień/ukrycia; reuse JIV-79, komunikaty JIV-81/83 |
| [JIV-113](https://linear.app/jivana/issue/JIV-113/design-and-approve-profile-settings-and-application-information) → [JIV-114](https://linear.app/jivana/issue/JIV-114/implement-approved-profile-and-settings-preferences) | S12–S14, Settings zamiast fikcyjnego profilu, wejście A/B | D09/D11, JIV-112, projekt preferencji; reminders JIV-84 |
| [JIV-120](https://linear.app/jivana/issue/JIV-120/define-and-approve-mvp-achievements-and-collection-experience) | Warunkowa lokalizacja S11 bez nowej zakładki | Zatwierdzenie zakresu i reguł, potem JIV-121/122 |
| [JIV-123](https://linear.app/jivana/issue/JIV-123/define-the-mvp-acceptance-accessibility-and-visual-verification-matrix) / JIV-124 / JIV-87 | Scenariusze F01–F11, stany i kontrakt Back do przyszłej macierzy QA | Rzeczywiste testy zaimplementowanego produktu, PL/EN, accessibility i migracji |

Przed decyzją należy przejść na diagramach F01–F11 dla obu wariantów, w tym: Back z niezapisanej konfiguracji, wejście do Settings z Progress, historyczny szczegół po archiwizacji, ukryty Jive podczas pauzy, częściowy tydzień i ponowne otwarcie podsumowania. Diagramy nie dowodzą użyteczności ani gotowej implementacji. Przegląd projektu i walidacja dokumentów nie zastępują przyszłych testów JIV-130/85/82/87.

## 11. Weryfikacja dostarczonych materiałów

- Zweryfikowano scalenie PR #44, aktualny routing i walidacje domenowe oraz opisy/statusy i blokady powiązanych istniejących stories. Brak nowych issues lub zmiany reguł domeny.
- Parser Mermaid sprawdził **4 diagramy**: po diagramie nawigacji i pełnej podróży A/B. Kontrola **14 lokalnych odnośników** w trzech nowych dokumentach i odnośniku roadmapy przeszła. To kontrola składni/plików, nie test wizualnego projektu aplikacji ani badanie użytkowników.
- `qualityCheck --max-workers=1 --console=plain`: **PASS**. `git diff --check`: **PASS**. Zmiany dotyczą tylko dokumentacji; nie uruchamiano ponownie testów Android/unit ani nie przypisuje się temu zadaniu wyników historycznego audytu jako nowego wykonania.
- Narzędzia walidujące i raporty robocze pozostają w ignorowanym `app/build/`; nie dodano zależności aplikacji, kodu routingu ani nowych assetów produktu.
