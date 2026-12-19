# Jivana — kontrakt rozwoju po audycie wpływu

Właściciel zaakceptował obsługę wielu nawyków w MVP, migrację z trwałymi miejscami, kolejność prac, osobny rejestr Coins, bezpłatne wakacje oraz zasady kupowanych pokojów. Ten dokument aktualizuje bieżący zakres. Wcześniejsze akceptacje i dowody zachowują swoje wersje. Szczegółowe progi odznak, ceny, nagrody i balans ekonomii wymagają odrębnych akceptacji. [Roadmapa](proposed-mvp-roadmap.md) · [Backlog](linear-backlog-mapping.md).

## Globalny licznik dat

- Profil startuje z jednym miejscem. Zamknięta lokalna data liczy się raz, gdy stanowi aktywną datę przynajmniej jednego cyklu. Próg nie zależy od wykonania, wyniku okresu, rodzaju harmonogramu ani skuteczności. Dzień bez obowiązku może należeć do kalendarza aktywnego cyklu.
- Pauza wyłącza daty w danym cyklu od dnia rozpoczęcia włącznie do dnia wznowienia wyłącznie. Dzień wznowienia jest aktywny. Pauza A i aktywny dzień B dają jeden dzień profilu. Gdy wszystkie cykle są w pauzie albo żaden cykl nie jest jeszcze aktywny, data nic nie wnosi. Skip nie przesuwa dat cyklu.
- Jeśli poniedziałek jest 60. kwalifikującą się datą, drugie miejsce jest dostępne od wtorku po przeliczeniu. Początkowa polityka przyznaje miejsca przy 60, 120, 180 i 240 dniach, do pięciu miejsc łącznie. Backfill uzupełnia zamknięte daty po powrocie do aplikacji i przed próbą zapisu nawyku. Historyczne lokalne daty nie zmieniają klucza po zmianie strefy. Kursor zamkniętych dat nie cofa się.
- Każdy niezarchiwizowany nawyk zajmuje miejsce, w tym przyszły, w pauzie lub zakończony do czasu decyzji. Archiwizacja zwalnia zajętość, przyznane miejsce pozostaje. Home przedstawia dostępne, zajęte i wolne miejsca oraz czas do następnego progu według domeny.
- Granice transakcji, konfiguracja i migracja są w [ADR 0001](../decisions/0001-habit-capacity-and-cycle-identity.md). Granica zamkniętej daty profilu jest niezależna od finalnego rozliczenia ostatniego okresu cyklu.

## Cykl, Home i widoczność

Wynik końcowy jest dostępny po 60. aktywnym dniu i rozliczeniu ostatniego okresu zgodnie z JIV-57. Kontynuacja tworzy kolejny cykl pod tym samym nawykiem. Archiwizacja zwalnia miejsce. „Dodaj nawyk” jest osobną akcją przy wolnym miejscu. Karta i historia wskazują właściwy cykl, saldo i snapshot. Progress odróżnia datę wykonania, rozliczenie okresu, postęp cyklu i globalny próg miejsc. [JIV-107](https://linear.app/jivana/issue/JIV-107) · [JIV-80](https://linear.app/jivana/issue/JIV-80).

Home utrzymuje jawnie wskazany nawyk, ładuje jego bieżący cykl i odtwarza wybór w trakcie nawigacji. Jeśli wybór przestanie istnieć, stosuje przewidywalny fallback do innego dostępnego nawyku albo pustego stanu. Ryzyko jest per cykl. HIDDEN i RETURN są globalne. RETURN wymaga zatwierdzonego FULL_SUCCESS o udokumentowanej przyczynie zmiany widoczności. Gdy drugi kwalifikujący się cykl nadal ukrywa Jive’a, sukces pierwszego nie przywraca widoczności. [HOME_SPEC](HOME_SPEC.md) · [JIVE_CONDITION_SPEC](JIVE_CONDITION_SPEC.md).

## Seria regularności

Te same zaakceptowane reguły dotyczą serii danego nawyku w Progress, odznakach i rankingu JIV-93. Dla DAILY jednostką jest rozliczony dzień, dla WEEKLY_TARGET rozliczony tydzień.

| Zdarzenie lub wynik | Wpływ na serię regularności |
| --- | --- |
| Pełny sukces (FULL_SUCCESS) | Wydłuża serię o jedną jednostkę. |
| Neutralny Skip lub sukces warunkowy (CONDITIONAL_SUCCESS) | Zachowuje serię bez jej wydłużania. |
| Pause | Zamraża serię na czas pauzy. |
| Niepowodzenie (FAILURE) | Przerywa serię. |

Sam Skip nie przyznaje punktów ani rzeczywistych wykonań. Przy sukcesie warunkowym do rzeczywistych wykonań zaliczają się wyłącznie zapisane wykonania. Scenariusz odbioru od zera: pełny sukces → 1, neutralny Skip → 1, sukces warunkowy → 1, Pause → 1, po wznowieniu pełny sukces → 2, niepowodzenie → 0. Seria porażek sterująca kondycją Jive’a nadal ma własne reguły JIV-78/79.

## Osiągnięcia — projekt do akceptacji JIV-120

| Rodzina | Wstępny projekt i źródło |
| --- | --- |
| Pierwsze wykonanie i unikalne dni | Pierwsze prawdziwe wykonanie, następnie przykładowo 7, 14 i 30 unikalnych dat z co najmniej jednym wykonaniem. Daty mogą być nieciągłe. Równoległe nawyki tej samej daty liczą się raz. Pause i Skip nie tworzą wykonania. |
| Serie regularności | Przyznawane za osiągnięcie progu [serii danego nawyku](#seria-regularności). Progi odznak wymagają akceptacji w JIV-120. |
| Ukończone cykle | Pierwszy i kolejne cykle z finalnym rozliczeniem po 60. dniu. Przedwczesna archiwizacja zachowuje historię. Można wyróżniać osobno długoterminową wytrwałość i realizację różnych kategorii, wykorzystując trwały identyfikator kategorii i uzgodnioną liczbę pełnych sukcesów. |

**Wczesna informacja zwrotna.** Pierwszy prawdziwy zapis może od razu pokazać odznakę oczekującą. Kandydat 7/14/30 może korzystać z daty jeszcze otwartej, z potwierdzeniem po jej zamknięciu. Propozycja dla JIV-120 to krótkie okno stabilizacji, np. 48 godzin po zatwierdzonym zapisie. Przed przyznaniem sprawdzić, czy data jest zamknięta i kwalifikujące się wykonanie nadal istnieje. Cofnięcie przed potwierdzeniem przelicza kandydata. Ponowny zapis może odtworzyć postęp, a trwałe przyznanie i okazanie nagrody mają po jednym kluczu idempotencji.

**Pochodzenie danych.** Oznaczyć źródło bieżącego zapisu, korekty wstecznej, importu i końcowego rozliczenia. Bieżące poprawne zapisy są źródłem szybkiej informacji zwrotnej. Starsza historia może zasilić odznakę po walidacji zamkniętego źródła, zgodnie z osobno zaakceptowaną regułą retroaktywności. Późniejsze zgodne korekty aktualizują statystyki. Przyznana odznaka zachowuje zapis z datą, wersją reguły i dowodem z chwili przyznania, także po F3/F4. Odznaki za wczesny postęp nie wypłacają Coins i nie stanowią dowodu do rankingu społecznościowego, co ogranicza skutki wielokrotnej korekty.

Kolekcja rozróżnia postęp, oczekiwanie i trwałe przyznanie. Odznaki premiują wysiłek i wytrwałość, bez warunku wcześniejszego ukrycia Jive’a. Późniejszy pokój może eksponować potwierdzone trofea i odznaki. Progi i okno stabilizacji pozostają robocze. [JIV-120](https://linear.app/jivana/issue/JIV-120) · [JIV-121](https://linear.app/jivana/issue/JIV-121) · [JIV-122](https://linear.app/jivana/issue/JIV-122).

## Ekonomia, pokoje i wakacje

Punkty są rejestrem cyklu JIV-76. Jive Coins to trwała waluta profilu na dodatkowe pokoje mieszkalne, wyposażenie, stroje i dekoracje. Wysokości nagród, ceny i balans zatwierdza osobno właściciel w JIV-127/89. Kupione przedmioty i przyznane odznaki zachowują własne źródła prawdy po porażce lub zmianie cyklu.

Zaakceptowany pokój Stage 1 jest bezpłatnym pokojem startowym. Każdy pokój ma własne tło, sloty i zapis wystroju. Własność jest trwała i użytkownik przełącza pokoje, odtwarzając pełny wystrój każdego. Przyszłe gablotki korzystają z kolekcji trwałych odznak i trofeów.

Wybór bezpłatnej lokalizacji i jej bezpłatnego stroju jest dostępny, jeśli co najmniej jeden rozpoczęty, niezakończony cykl istnieje i wszystkie takie cykle są PAUSED. Sesję można rozpocząć jawnym wyborem przy widocznym Jivie. HIDDEN ma pierwszeństwo i prezentuje kryjówkę z informacją o przerwie. Zapisany wybór można ponownie pokazać, gdy Jive stanie się widoczny i warunek pauzy nadal obowiązuje. Wznowienie któregokolwiek nawyku, start nowego aktywnego cyklu lub utrata ostatniego kwalifikującego się cyklu kończy sesję. Skip pozostaje zdarzeniem rozliczeniowym. Po sesji Jive wraca do wcześniejszego pokoju i stroju wraz z pełnym wystrojem. [ADR 0002](../decisions/0002-separate-points-coins-and-environments.md) · [JIV-135](https://linear.app/jivana/issue/JIV-135).

## Funkcje społecznościowe — przyszły etap

1. **Ranking długości serii [JIV-93](https://linear.app/jivana/issue/JIV-93).** Używać najdłuższej [serii regularności](#seria-regularności) tego samego nawyku w zamkniętym oknie. Porównywać kanoniczny nawyk, harmonogram, zgodny cel i okno. Wymagać minimalnego pokrycia i liczności kohorty. Percentyl może towarzyszyć długości serii.
2. **Ranking skuteczności w ligach [JIV-94](https://linear.app/jivana/issue/JIV-94).** Osobny wynik, np. pełne sukcesy podzielone przez rozliczone okresy z obowiązkiem. Jedna zgłoszona kategoria/nawyk na osobę i sezon, reguły i zakres zamrożone po starcie, minimalna próbka i pokrycie. Okresy faktycznie bez obowiązku są poza mianownikiem. Neutralny Skip i sukces warunkowy nie zwiększają licznika pełnych sukcesów. Dla różnych harmonogramów porównywać zgodne kohorty lub normalizować przez percentyle tej samej miary. W obu rankingach określić częściowe okresy, remisy, wsteczne korekty i ochronę przed nadużyciami. Punkty cyklu i wielkość aktywnej listy nie są źródłem wyniku.
3. **Uczestnictwo i prywatność.** Dobrowolne konto i synchronizacja JIV-90 z osobnymi zgodami, agregacją lub pseudonimem, minimalizacją danych, idempotencją i usuwaniem dostępu po cofnięciu zgody. [JIV-134](https://linear.app/jivana/issue/JIV-134) obejmuje znajomych, zaproszenia i blokady. [JIV-133](https://linear.app/jivana/issue/JIV-133) obejmuje wyzwania indywidualne i grupowe z wynikiem znormalizowanym do uzgodnionego celu lub liczby uczestników. [JIV-136](https://linear.app/jivana/issue/JIV-136) pokazuje jawnie udostępniony pokój i trofea poza prywatną historią, saldem i stanem pauzy.
