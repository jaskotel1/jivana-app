# JIV-110 — Zaakceptowane makiety pełnoekranowe

Marek Janczak zaakceptował wszystkie 10 makiet z commita `f4621e0` w rozmowie JIV-110 18 grudnia 2026 r. Makiety przedstawiają układ, hierarchię i treść stanów z [JIVE_CONDITION_SPEC](../../JIVE_CONDITION_SPEC.md). Pokazują całą przewijaną treść wraz z oboma paskami. Na urządzeniu dolny pasek pozostaje na swoim miejscu, a długa treść jest osiągalna przewijaniem.

| Makieta | Przedmiot akceptacji |
| --- | --- |
| [01 · Jive widoczny](01-jive-visible-pl.png) | Pokój, ciepły głos Jive’a i karta z trzema niezależnymi wymiarami |
| [02 · Jive ukryty](02-jive-hidden-pl.png) | Ten sam pokój bez postaci, chmurka o kryjówce w scenie i powrót do nawyku |
| [03 · Home HIDDEN](03-home-hidden-pl.png) | Neutralny panel na scenie bez ogonka, dostępne wykonanie |
| [04 · Home HIDDEN + PAUSED](04-home-hidden-paused-pl.png) | Jeden komunikat ukrycia z kontekstem pauzy, główna akcja „Wznów” |
| [05 · Home RETURN](05-home-return-pl.png) | Powrót w dotychczasowym rendererze, chmurka nad postacią po lewej, poza obrysem włosów |
| [06 · Home RETURN + COMPLETED](06-home-return-completed-pl.png) | RETURN w dymku, zakończenie cyklu w karcie, pozostałe działania zgodne z uprawnieniami |
| [07 · Home COMPLETED](07-home-completed-pl.png) | Status zakończenia, gdy projekcja nie daje podstaw do komunikatu RETURN |
| [08 · 320 dp / 200% PL](08-home-compact-pl.png) i [EN](08-home-compact-en.png) | Pełny komunikat HIDDEN + PAUSED pod sceną, reflow kart i dostępne „Wznów” |
| [09 · 320 dp / 200% EN RETURN + COMPLETED](09-home-compact-return-completed-en.png) | Długi RETURN pod sceną z odrębnym statusem zakończenia cyklu |

Plansze 01–07 mają szerokość 411 jednostek układu, a pozostałe 320. Eksport PNG jest w skali 2×. Materiał graficzny pochodzi z [renderu pokoju po integracji](../jive-room/verification/home-integrated.png), oryginalnego tła i dziesięciu warstw WebP użytych również w zaakceptowanym [HIDDEN JIV-103](../home-mockups/06-hidden.png). Widoczny Jive jest kadrem z istniejącego renderera. Makiety RETURN wykorzystują kadr Very Sad z istniejącego podglądu DEV z zachowaną skalą i posadowieniem. To przykład stopniowego powrotu, a rzeczywisty render nadal wynika z kondycji. Jasny artefakt z poprzedniego eksportu był fragmentem płaskiego tła podglądu zamkniętym przez kontur nóg i cień. W kompozycji makiety maska obejmuje również tę przestrzeń, dzięki czemu jest w niej widoczny dywan. Ikony dolnego paska bazują na zaakceptowanej makiecie Home. Teksty w makietach są przykładowe.

Pliki służą do akceptacji układu i treści. Zachowanie animacji, pomiar dopasowania, kontrast i obsługa dostępności na rzeczywistym urządzeniu zostaną zweryfikowane podczas integracji Stage 2.
