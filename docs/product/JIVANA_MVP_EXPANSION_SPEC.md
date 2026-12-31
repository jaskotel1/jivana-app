# Jivana — kontrakt rozwoju po audycie wpływu

Właściciel zaakceptował obsługę wielu nawyków w MVP, migrację z trwałymi miejscami, kolejność prac, osobny rejestr Coins, bezpłatne wakacje oraz zasady kupowanych pokojów. Ten dokument aktualizuje bieżący zakres. Wcześniejsze akceptacje i dowody zachowują swoje wersje. Ceny, nagrody i balans ekonomii wymagają odrębnych akceptacji. Szczegóły odznak opisuje JIV-120. [Roadmapa](proposed-mvp-roadmap.md) · [Backlog](linear-backlog-mapping.md).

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

## Osiągnięcia — 23 odznaki MVP (JIV-120)

Właściciel zatwierdził cztery rodziny i ich progi. [Katalog, przyznawanie, audyt i decyzje do rozstrzygnięcia](ACHIEVEMENTS_SPEC.md).

| Rodzina | Zatwierdzony zakres |
| --- | --- |
| Aktywność | Pierwsze zapisane wykonanie i 7/14/30/60/90/180/365 różnych lokalnych dat z ważnym wykonaniem. Jedna data liczy się raz, również przy wielu nawykach. |
| Regularność | Serie w jednym cyklu. 7/30 pełnych rozliczonych dni w DAILY/legacy albo 3/8 pełnych rozliczonych tygodni w WEEKLY_TARGET. |
| Wytrwałość | Pierwsza kwalifikująca się finalizacja danego nawyku, pierwszy rzeczywisty zapis w legalnym następcy po sfinalizowanym cyklu z wykonaniem oraz 2/3/6 finalizacji tego samego nawyku. Każdy cykl w progach ma 60 aktywnych dni i co najmniej jedno rzeczywiste wykonanie. „Drugi rozdział” jest przyznawany raz na nawyk. |
| Kolejne nawyki | Pierwsze wykonanie drugiego nawyku przy równoległej aktywności pierwszego, wspólny pomyślny tydzień 2/3/4/5 nawyków oraz seria trzech takich tygodni tej samej pary. Wspólny tydzień wymaga aktywności wszystkich uczestników od poniedziałku do niedzieli i pełnego sukcesu według każdego harmonogramu. Częściowe tygodnie i pauzy nie zwiększają serii, a porażka ją przerywa. Para zachowuje tę samą tożsamość po kontynuacji cyklu. |

Wczesna informacja zwrotna może od razu pokazać kandydata po zatwierdzonym zapisie. Przed trwałym przyznaniem obowiązuje 48 h stabilizacji i ponowna walidacja zamkniętego dowodu. Zweryfikowana finalizacja read-only ma osobną, natychmiastową ścieżkę. Historia zastana jest oceniana cicho. Cofnięcie przed utrwaleniem przelicza kandydata. Późniejsze korekty, F3/F4 i nowy cykl zachowują utrwaloną odznakę. Kolekcja z Jive rozróżnia postęp, oczekiwanie i trwałe przyznanie. Różnorodność kategorii, sezonowe wyzwania i specjalne trofea Jive’a należą do zakresu po MVP. [JIV-120](https://linear.app/jivana/issue/JIV-120) · [JIV-121](https://linear.app/jivana/issue/JIV-121) · [JIV-122](https://linear.app/jivana/issue/JIV-122) · [JIV-141](https://linear.app/jivana/issue/JIV-141).

## Ekonomia, pokoje i wakacje

Punkty są rejestrem cyklu JIV-76. Jive Coins to trwała waluta profilu na dodatkowe pokoje mieszkalne, wyposażenie, stroje i dekoracje. Wysokości nagród, ceny i balans zatwierdza osobno właściciel w JIV-127/89. Kupione przedmioty i przyznane odznaki zachowują własne źródła prawdy po porażce lub zmianie cyklu.

Zaakceptowany pokój Stage 1 jest bezpłatnym pokojem startowym. Każdy pokój ma własne tło, sloty i zapis wystroju. Własność jest trwała i użytkownik przełącza pokoje, odtwarzając pełny wystrój każdego. Przyszłe gablotki korzystają z kolekcji trwałych odznak i trofeów.

Wybór bezpłatnej lokalizacji i jej bezpłatnego stroju jest dostępny, jeśli co najmniej jeden rozpoczęty, niezakończony cykl istnieje i wszystkie takie cykle są PAUSED. Sesję można rozpocząć jawnym wyborem przy widocznym Jivie. HIDDEN ma pierwszeństwo i prezentuje kryjówkę z informacją o przerwie. Zapisany wybór można ponownie pokazać, gdy Jive stanie się widoczny i warunek pauzy nadal obowiązuje. Wznowienie któregokolwiek nawyku, start nowego aktywnego cyklu lub utrata ostatniego kwalifikującego się cyklu kończy sesję. Skip pozostaje zdarzeniem rozliczeniowym. Po sesji Jive wraca do wcześniejszego pokoju i stroju wraz z pełnym wystrojem. [ADR 0002](../decisions/0002-separate-points-coins-and-environments.md) · [JIV-135](https://linear.app/jivana/issue/JIV-135).

## Funkcje społecznościowe — przyszły etap

1. **Ranking długości serii [JIV-93](https://linear.app/jivana/issue/JIV-93).** Używać najdłuższej [serii regularności](#seria-regularności) tego samego nawyku w zamkniętym oknie. Porównywać kanoniczny nawyk, harmonogram, zgodny cel i okno. Wymagać minimalnego pokrycia i liczności kohorty. Percentyl może towarzyszyć długości serii.
2. **Ranking skuteczności w ligach [JIV-94](https://linear.app/jivana/issue/JIV-94).** Osobny wynik, np. pełne sukcesy podzielone przez rozliczone okresy z obowiązkiem. Jedna zgłoszona kategoria/nawyk na osobę i sezon, reguły i zakres zamrożone po starcie, minimalna próbka i pokrycie. Okresy faktycznie bez obowiązku są poza mianownikiem. Neutralny Skip i sukces warunkowy nie zwiększają licznika pełnych sukcesów. Dla różnych harmonogramów porównywać zgodne kohorty lub normalizować przez percentyle tej samej miary. W obu rankingach określić częściowe okresy, remisy, wsteczne korekty i ochronę przed nadużyciami. Punkty cyklu i wielkość aktywnej listy nie są źródłem wyniku.
3. **Uczestnictwo i prywatność.** Dobrowolne konto i synchronizacja JIV-90 z osobnymi zgodami, agregacją lub pseudonimem, minimalizacją danych, idempotencją i usuwaniem dostępu po cofnięciu zgody. [JIV-134](https://linear.app/jivana/issue/JIV-134) obejmuje znajomych, zaproszenia i blokady. [JIV-133](https://linear.app/jivana/issue/JIV-133) obejmuje wyzwania indywidualne i grupowe z wynikiem znormalizowanym do uzgodnionego celu lub liczby uczestników. [JIV-136](https://linear.app/jivana/issue/JIV-136) pokazuje jawnie udostępniony pokój i trofea poza prywatną historią, saldem i stanem pauzy.
