# JIV-107 — Makiety zakończenia i kontynuacji cyklu

**Wszystkie 24 plansze PL/EN zaakceptowane wizualnie przez właściciela produktu 2026-12-19 w czacie JIV-107.** Zatwierdzona rewizja wizualna to `8dee1e6`. [PR #62](https://github.com/jaskotel1/jivana-app/pull/62). Plansze pokazują cały ekran wraz z przewijaną treścią, paskiem aplikacji i obszarami systemowymi. To statyczne projekty Playful Cozy, a daty i wartości są danymi przykładowymi. [Zaakceptowane decyzje i handoff](../../CYCLE_COMPLETION_PLAN.md) · [Design System](../../jivana-design-system.md).

| Ekran | PL | EN | Zachowanie |
| --- | --- | --- | --- |
| DAILY: 42/60, 70% i wyniki pokryte Skip | [PL](01-daily-pl.png) | [EN](01-daily-en.png) | Up wraca do Home albo Postępu. Dwie niezależne akcje po cyklu. |
| WEEKLY_TARGET: skrócony ostatni tydzień | [PL](02-weekly-pl.png) | [EN](02-weekly-en.png) | 6/9 tygodni daje 67%. Ostatni okres ma próg 2, jedno wykonanie i jeden Skip, daje wynik warunkowy i 0 punktów. |
| Trudny cykl z końcowym saldem 0 | [PL](03-difficult-pl.png) | [EN](03-difficult-en.png) | Komunikat wspiera wybór dalszego kroku. Pokazana jest zwykła bieżąca widoczność Jive’a po zakończeniu. |
| Jive w kryjówce | [PL](04-hidden-pl.png) | [EN](04-hidden-en.png) | Inny aktywny cykl utrzymuje HIDDEN. Decyzje dotyczą nawyku pokazanego w nagłówku. |
| Trwałe przyznanie nowego miejsca | [PL](05-unlock-pl.png) | [EN](05-unlock-en.png) | Po zaprezentowaniu grantu wspólny stan Home i podsumowania odnotowuje trwały klucz. |
| Wyczerpany limit miejsc | [PL](06-cap-pl.png) | [EN](06-cap-en.png) | Zarządzanie prowadzi do potwierdzenia archiwizacji. Kontynuacja jest dostępna przy zajętych 5 z 5 miejsc. |
| Data startu nowego cyklu | [PL](07-next-pl.png) | [EN](07-next-en.png) | Jawny wybór dziś lub później. Up i Anuluj wracają do podsumowania. |
| Powrót do podsumowania po zapisie | [PL](08-next-saved-pl.png) | [EN](08-next-saved-en.png) | Potwierdzony przyszły start i nadal dostępne dodanie nawyku. |
| Potwierdzenie archiwizacji | [PL](09-archive-pl.png) | [EN](09-archive-en.png) | Anuluj lub Back zamyka dialog. Potwierdzenie zachowuje historię i zwalnia miejsce. |
| Historia cyklu tylko do odczytu | [PL](10-history-pl.png) | [EN](10-history-en.png) | Stary wynik i zapisana ocena pozostają widoczne. Wróć do Postępu przywraca kontekst źródła. |
| Home z cyklem zakończonym i drugim nawykiem aktywnym | [PL](11-home-two-habits-pl.png) | [EN](11-home-two-habits-en.png) | Podsumowanie jest dostępne z wybranej zakończonej karty. Drugi nawyk można wybrać bez odraczania decyzji. |
| WEEKLY_TARGET, 320 dp i 200% tekstu | [PL](12-compact-320dp-200-pl.png) | [EN](12-compact-320dp-200-en.png) | Pełny pokój, chmurka w kolejnym panelu dopiero po stwierdzeniu kolizji, metryki i wybór oceny w jednej kolumnie. |

Poniżej pierwsza plansza, w pełnej wysokości.

![Podsumowanie DAILY z istniejącym Jive’em, 70% i niezależnymi akcjami po cyklu](01-daily-pl.png)

Każda plansza wykorzystująca pokój zachowuje cały obszar sceny z zaakceptowanego [renderu Home Stage 1](../jive-room/verification/home-equipped.png), z pozycjami wszystkich dziesięciu elementów i zachowaną pozycją oraz skalą Jive’a. W standardowych planszach jedna chmurka jest wewnątrz pokoju, z ogonkiem u widocznego Jive’a i bez ogonka w HIDDEN. Przy 320 dp i 200% tekstu pełny komunikat nie mieści się bezpiecznie w strefie chmurki, więc występuje raz, bez ogonka, tuż pod sceną. Historyczny ekran używa tej samej sceny jako statycznej oprawy bez komunikatu Jive’a. [JIV-110](../../JIVE_CONDITION_SPEC.md).

Wersja z widoczną postacią zachowuje piksele zatwierdzonego renderu w całej scenie poza nakładkami interfejsu. W widokach szczegółowych pole przycisku Menu odtwarza tło z istniejącego zasobu pokoju. Widoki bez postaci składają pełną scenę z tych samych warstw i współrzędnych Stage 1. [Manifest zasobów](../jive-room/exports.json).

Ocena łatwości jest dostępna na wszystkich planszach podsumowania z otwartą decyzją. Przycisk zapisu staje się dostępny po wyborze odpowiedzi. W historii zapisana ocena jest tylko do odczytu. „Skuteczność / Success rate” zawsze ma jawny licznik i mianownik. Długie plansze pokazują cały pionowo przewijany widok z paskami aplikacji i Androida. Odczyt TalkBack, rzeczywiste paski, gest Back i zachowanie dynamicznego układu wymagają weryfikacji po implementacji.
