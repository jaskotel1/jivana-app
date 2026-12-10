# Proponowana roadmapa — Product Experience, UI/UX & MVP Completion

Status: **materiał do przeglądu i akceptacji, bez rozpoczętej implementacji nowych stories**. Audyt: początkowo develop `db67da7`, końcowo `a1d5b42` po scaleniu JIV-79 w trakcie pracy, 2026-12-10. Rzeczywiste identyfikatory, priorytety, milestone'y i blokady są w [linear-backlog-mapping.md](linear-backlog-mapping.md).

Aktualizacja decyzji 2026-12-10: [JIV-99 — podróż MVP i rejestr decyzji](mvp-journey-navigation.md). **A — APPROVED**: Home / Progress / Jive i Settings w widocznym menu trzech korzeni. **B — REJECTED FOR MVP**, zachowany jako alternatywa. D01–D05 i D08 zaakceptowane; D06, D07 i D09–D12 kierunkowo, ze szczegółami w istniejących stories. Po domknięciu JIV-99 następne jest JIV-100; implementacja nawigacji pozostaje w JIV-130 po JIV-102. Audytowy PR #44 i pierwotny PR #45 zostały scalone; finalizacja decyzji jest wskazana w istniejącym PR #45, a historyczne snapshoty audytu zachowują pochodzenie.

Aktualizacja decyzji JIV-101 z 10 grudnia 2026 r. MVP ma [jeden stały motyw Playful Cozy](jivana-design-system.md) i jeden wariant pokoju Jive’a. Odniesienia do wyboru motywu poniżej dokumentują wcześniejsze propozycje.

## Kierunek produktu

Pierwszy cel to domknięcie jednej lokalnej, czytelnej ścieżki nawyku. Działające domenowe wykonania, daty, okresy, punktacja i korekty trzeba udostępnić użytkownikowi. Nie ma uzasadnienia, by zastępować istniejącego Jive'a albo powielać implementacje JIV-55/57/58/59/76/78/79.

Nienaruszalne reguły: jeden aktywny nawyk; DAILY i WEEKLY_TARGET 1–7; 60 aktywnych dni; dwa rozpoczęcia pauzy; trzy neutralne jednostki Skip; pełny DAILY/legacy +10, pełny WEEKLY_TARGET +50; F1/F2 bez potrąceń, F3 idempotentny reset danego cyklu, F4 ukrycie; FULL_SUCCESS kończy serię własnego cyklu. Neutralne wyniki nie udają wykonań. Historia, osiągnięcia i własność przedmiotów mają być chronione. Punkty cyklu nie są walutą sklepu. Wymagane PL/EN.

## Ocena propozycji czterech sekcji

| Sekcja | Proponowana odpowiedzialność | Zaleta | Ryzyko / decyzja |
| --- | --- | --- | --- |
| Home | Jeden aktywny nawyk, wykonanie/korekta, tydzień, cykl, saldo, podstawowe akcje i Jive | Jedno miejsce codziennego działania | Zbyt wiele diagnostycznych kontrolek i dominacja zarządzania; konieczna hierarchia CTA |
| Progress | Kalendarz, rozliczone okresy, statystyki, punkty i archiwum | Oddziela działanie od analizy historii | Nie dublować podsumowania i nie mylić tygodnia z datą wykonania |
| Jive | Wyjaśnienie kondycji, widoczności i powrotu; zatwierdzona kolekcja osiągnięć | Buduje zrozumienie relacji z maskotką | Pusta sekcja bez ukończonych treści; garderoba nie może być fikcyjną funkcją MVP |
| Profile | Lokalne preferencje, język/motyw, informacje o aplikacji, zatwierdzone dane/reminders/Premium | Czytelne miejsce dla ustawień | Nazwa sugeruje konto, którego nie ma; rozważyć „Settings” albo wejście z menu |

**Rekomendacja do zbadania:** makiety czterech sekcji porównać z prostszym wariantem Home / Progress / Jive + ustawienia w menu. Wybrać po ocenie kompletności treści, nawigacji Back, przewidywalności i dostępności. Ten dokument nie zatwierdza bottom navigation ani nazewnictwa sekcji.

## Kompletny proponowany User Flow

1. **Pierwszy start:** zatwierdzony onboarding wyjaśnia rolę Jive'a i aktywne dni → wybór propozycji lub własnego nawyku → konfiguracja DAILY / cel 1–7 i start → zapis istniejącą ścieżką → Home. Przerwanie i powrót zachowują stan zgodnie z zaakceptowaną regułą.
2. **Codzienne użycie:** Home pokazuje właściwą lokalną datę, status i jedną główną akcję → rzeczywisty zapis → pojedyncza istniejąca reakcja → aktualny postęp. Powtórzone kliknięcie nie tworzy drugiego wykonania.
3. **Tydzień:** użytkownik zapisuje rzeczywiste daty, a interfejs pokazuje postęp i czas do końca okresu. Skonfigurowany cel i proporcjonalny próg częściowego tygodnia są oddzielne. Otwarty tydzień nie jest porażką; rozliczenie nie tworzy dodatkowej reakcji ani wykonania.
4. **Korekta:** wejście z Home/Progress na dozwoloną datę → potwierdzenie skutku, jeśli potrzebne → istniejący use case → rewizje okresu/rejestru → spójny widok. Brak uprawnienia do edycji przyszłej, paused lub zarchiwizowanej daty nie jest obchodzony przez UI; ewentualna zmiana reguły wymaga decyzji.
5. **Skip:** jawne wyjaśnienie wpływu na próg i pozostałe jednostki → potwierdzenie → wynik warunkowy/neutralny, bez pełnej nagrody → możliwość cofnięcia według istniejących zasad.
6. **Pauza:** wyjaśnienie wyłączenia bieżącego dnia i zamrożenia aktywnych dat → potwierdzenie → widoczny stan i limit → wznowienie. Wznowienie nie jest wykonaniem, nagrodą ani automatycznym powrotem Jive'a. Zaległy tydzień rozlicza domena najwyżej raz.
7. **Kondycja i powrót:** Home/Jive wyjaśniają osobno nastrój, energię i senność. F3 nie usuwa historii. F4 nie jest animacją snu. Powrót wynika z FULL_SUCCESS zamkniętego okresu; zapis w otwartym okresie wymaga osobnego, jasnego feedbacku. Zgodnie z zatwierdzonym JIV-79 pułap odbudowuje się po jednym istniejącym poziomie i nigdy nie przewyższa bazowego scoringu okresów.
8. **Progress:** użytkownik odczytuje daty, zamknięte tygodnie, neutralne dni i punkty z istniejących źródeł. Korekta nie usuwa historycznego RESET; interfejs objaśnia rewizję i mianownik skuteczności.
9. **Zakończenie:** po 60. aktywnym dniu i finalnym rozliczeniu → zatwierdzone podsumowanie, opcjonalna ocena łatwości → zaakceptowana kontynuacja lub archiwizacja. Nowy cykl musi mieć własny identyfikator i saldo oraz zachować poprzednią historię. Aktualna unikalność `habitId` wymaga świadomej decyzji w JIV-80.
10. **Profile/Settings:** lokalny wybór języka/motywu, dostępne preferencje i informacje; działania na danych tylko według zaakceptowanej polityki. Reminders respektują pauzę, wykonanie, zakończenie, odmowę zgody i strefę. Brak konta Jivana nie blokuje lokalnego używania.

## Kolejność i bramki

| Etap | Praca | Warunek wyjścia |
| --- | --- | --- |
| 0 — dowody i przegląd | Niniejszy audyt, screen/asset inventory, porównanie 43 issues, backlog | Rzeczywisty PR dokumentacji i zweryfikowane stories; przegląd materiału |
| 1 — produkt i UX | Kompletna podróż, wybór nawigacji, granice MVP, błędy/puste stany i polityka danych | Zapisana decyzja właściciela, bez niejawnego rozszerzania zasad |
| 2 — tożsamość i komponenty | Art direction → specyfikacja Design System → zatwierdzona implementacja | Akceptacja projektu poprzedza implementację; istniejący Jive jest stałym wejściem |
| 3 — Home i pętla działania | Zatwierdzony Home i potrzebne materiały → istniejący JIV-85 | Zapis/korekta, tygodnie, cykl, punkty, pauza/Skip/archiwum dostępne w UI; zachować istniejące blokady JIV-83 |
| 4 — domknięcie i historia | Projekt cyklu → JIV-80; projekt Progress → JIV-82 | Zachowane identyfikatory, jawne mianowniki i obsłużony następny cykl. JIV-82 obecnie zależy od JIV-80 |
| 5 — pierwsze użycie i Jive | Onboarding, zatwierdzone informacje o kondycji/ukryciu/powrocie, JIV-81/JIV-83 | Nie dublować już scalonego JIV-79; tylko nowe brakujące doświadczenia |
| 6 — ustawienia i nagrody | Profile/Settings, zatwierdzone osiągnięcia, istniejące JIV-84 i zakres JIV-51/JIV-53 | Akceptacja reguł przed implementacją, brak nowej waluty i fikcyjnego konta |
| 7 — odbiór i wydanie | Macierz QA, dostępność/PL/EN/layouty, benchmarki → istniejący JIV-87 → materiały Play | Każdy warunek ma dowód; blokery są widoczne; brak automatycznej publikacji |
| Post-MVP | JIV-89/JIV-92, garderoba, alternatywne otoczenia i pozostałe JIV-88/90/91/93/94 | Osobne decyzje o zakresie, własności i ekonomii; nie blokują domknięcia jednej podstawowej pętli |

W fazach mogą powstawać projekty równolegle; implementacja musi respektować rzeczywiste `blockedBy` w Linear. Nie wolno rozpocząć pracy wizualnej na podstawie niezatwierdzonego kierunku. Zadanie projektowe jest ukończone dopiero po odnotowaniu akceptacji, nie po samym dołączeniu makiety.

## Priorytety i decyzje

**P0 (Linear 1/Urgent):** podróż i architektura, specyfikacja/implementacja podstawowych komponentów, projekt Home i istniejący JIV-85 domykający wykonania. **P1 (2/High):** kompletność pozostałych doświadczeń, podstawowa marka, zatwierdzone osiągnięcia i jakość użytkowa. **P2 (3/Medium):** dodatkowe materiały, benchmarki i przygotowanie wydania. **P3 (4/Low):** rozszerzenia Post-MVP. Nie każdy prerequisite wizualny musi być oznaczony P0.

Wymagają decyzji: ostateczna nawigacja, MVP osiągnięć i prezentacja Premium, zasady danych/backup/telemetrii, następny cykl, komunikaty o częściowym dniu pauzy i skróconym tygodniu oraz przyszła personalizacja. Wymagają graficznej akceptacji: art direction, Design System, projekty głównych ekranów, logo/launcher, wymagane tła, ikony, ilustracje i badge'e.

**Pierwsze rekomendowane nowe zadanie:** Define and approve the complete MVP journey and navigation architecture, po przeglądzie audytu. Najbliższą brakującą implementacją konsumencką jest istniejący JIV-85 po spełnieniu zatwierdzonych bramek. Nie zaczynać od sklepu, stroju ani nowej postaci.
