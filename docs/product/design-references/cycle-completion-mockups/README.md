# JIV-107 — Makiety zakończenia i kontynuacji cyklu

**Do osobnej akceptacji wizualnej.** Plansze pokazują cały ekran wraz z przewijaną treścią, paskiem aplikacji i obszarami systemowymi. To statyczne projekty Playful Cozy, a daty i wartości są danymi przykładowymi. [Zaakceptowane decyzje i handoff](../../CYCLE_COMPLETION_PLAN.md) · [Design System](../../jivana-design-system.md).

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

Poniżej pierwsza plansza, w pełnej wysokości.

![Podsumowanie DAILY z istniejącym Jive’em, 70% i niezależnymi akcjami po cyklu](01-daily-pl.png)

Karty mogą rosnąć do wysokości treści. Przy 320 dp i 200% tekstu metryki przechodzą do pojedynczej kolumny, opisy i daty zawijają się, a akcje zachowują pełną wysokość dotyku. Szczegół wyników obejmuje serię niepowodzeń. Opcjonalna ocena łatwości ma własny zapis w dalszej części przewijanej treści przed sekcją działań. W ścieżce „Dodaj nawyk” używamy zatwierdzonego katalogu i formularza, po udanym zapisie wracamy do S9. Artefakty działają jako podstawa kolejnego przeglądu kompozycji tych stanów. Odczyt TalkBack, rzeczywiste paski systemowe, fokus i zachowanie dynamicznego układu wymagają weryfikacji po implementacji.

Źródła oprawy to kadry z już zaakceptowanych plansz [Jive widoczny](../jive-condition-mockups/07-home-completed-pl.png) i [Jive ukryty](../jive-condition-mockups/03-home-hidden-pl.png). Kadry zachowują proporcje. Tekst plansz stanowi materiał wejściowy dla lokalizacji PL/EN w JIV-80.
