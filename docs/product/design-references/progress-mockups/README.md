# JIV-106 — Makiety Postępu

[Specyfikacja](../../PROGRESS_SPEC.md) · [Makiety uzupełniające w PL/EN](review.html)

Otwórz `review.html` lokalnie w przeglądarce, aby przełączyć język oraz standardowy lub kompaktowy układ. Makiety pokazują zatwierdzone przykłady układu i zachowania. Oryginały poniżej są zatwierdzonym wzorcem Playful Cozy, a nowe ekrany pokazują korekty treści, układu kalendarza i dostępności. Ikony w uzupełnieniach są znakami poglądowymi. Cztery oryginalne plansze określają produkcyjny wygląd Playful Cozy, w tym ikon i komponentów. HTML i podglądy PNG służą do dokumentowania układu i zachowania.

## Zatwierdzone plansze i uzupełnienia

| Plansza | Widoki | Zatwierdzone uzupełnienia |
| --- | --- | --- |
| [01 · DAILY i WEEKLY_TARGET](approved/01-daily-and-weekly.png) | [Postęp DAILY](review.html#daily), [Postęp WEEKLY_TARGET](review.html#weekly) | 1 września 2026 przypada we wtorek. Każdy dzień zachowuje numer. Status, dzisiejsza data i zaznaczenie są odrębne. Pasek 24/60 odpowiada 40%. Dodano wejścia do statystyk i archiwum obu harmonogramów, sekcję dat tygodniowych i rok w szczególe. |
| [02 · Punkty i archiwum](approved/02-points-and-archive.png) | [Historia punktów](review.html#points), [Archiwum i cykle](review.html#archive) | Gwiazda zamiast ikon monet. Przykład zawiera korektę +0 po resecie, osobną datę zdarzenia i okres. Saldo wynika z chronologicznych delt. Archiwalna historia zostaje dostępna w trybie do odczytu. |
| [03 · Rozliczenie tygodni i pusty Postęp](approved/03-settlement-and-empty.png) | [Rozliczenie tygodni](review.html#settlement), [Brak historii](review.html#empty) | Prawidłowe zakresy pn–nd, trwały wynik częściowego tygodnia i niezależny wynik otwarty. Warunkowy sukces ma obrys i symbol »✓, pełny ma wypełnienie i ✓. Pusty stan korzenia zachowuje Menu i pasek zakładek. |
| [04 · Statystyki i dzień](approved/04-statistics-and-day.png) | [Statystyki](review.html#statistics), [Szczegóły dnia](review.html#day) | Mianownik pokazuje okresy z obowiązkiem przed Skip, więc etykieta „Neutralne okresy poza skutecznością” nie sugeruje wyłączenia dni pokrytych przez Skip. Karta globalna dodaje zajęte i wolne miejsca. Historia dnia pomija nieznaną godzinę zapisu i pokazuje odrębny wpis przyznania punktów. |

[Aktywny nawyk bez historii](review.html#new-habit) · [Dzień w zakończonym cyklu](review.html#read-only) · [Warianty cyklu, pojemności i granic dat](review.html#states) · [Wczytywanie, błąd i pusty filtr](review.html#read).

## Podglądy PNG

- [DAILY](previews/daily-pl-standard.png) · [WEEKLY_TARGET](previews/weekly-pl-standard.png) · [Rozliczenie tygodni](previews/settlement-pl-standard.png).
- [Punkty](previews/points-pl-standard.png) · [Archiwum](previews/archive-pl-standard.png) · [Brak historii](previews/empty-pl-standard.png).
- [Statystyki](previews/statistics-pl-standard.png) · [Szczegóły dnia](previews/day-pl-standard.png) · 320 dp / 200% [PL](previews/day-pl-compact.png) i [EN](previews/day-en-compact.png).

## Dane użyte w przykładach

### Spacer, DAILY

Cykl startuje 30 sierpnia 2026. Pauza obejmuje 7–8 września, ze wznowieniem 9 września. Stan główny 24 września: 26 dat kalendarzowych minus 2 daty pauzy = 24 aktywne daty, w tym 23 zamknięte. Dzisiejsza data oczekuje na rozliczenie.

| Daty | Fakty |
| --- | --- |
| 30–31 sie, 1–6, 9 i 11 wrz | 10 wykonań i 10 pełnych sukcesów po zamknięciu. Skip z 10 wrz oraz pauza nie wydłużają i nie przerywają serii regularności. |
| 10 wrz | Neutralny Skip, brak wykonania, okres warunkowy pokryty w całości. Wchodzi do mianownika D2. |
| 12–14 wrz | Trzy niepowodzenia. Przy rozliczeniu 14 wrz następnego dnia F3 zapisuje RESET −100, saldo po zdarzeniu wynosi 0. |
| 15–20, 22–23 wrz | Osiem wykonań po resecie, łącznie +80 po zamknięciu. Przykładowe wykonanie z 17 wrz ma AWARD +10 zapisany 18 wrz. |
| 21, 24 wrz | 21 wrz jest niepowodzeniem, 24 wrz ma otwarty obowiązek bez wpisu w wyjściowym stanie. |

Statystyki wyjściowe: 18 pełnych sukcesów, 4 niepowodzenia i 1 okres pokryty przez Skip dają 18/23 (78%). Aktualna seria to 2, najdłuższa 10. Saldo wynosi 80. W wariancie historii z 25 września korekta dodaje wykonanie z 12 września, aktualizuje jego rozliczenie do rewizji 1 i zostawia wpis RESET oraz saldo 80. Od tej daty zmieniają się też statystyki. Makieta ledgera pokazuje fragment wcześniejszych przyznań. JIV-82 ma udostępnić wszystkie zapisane zdarzenia w kolejności rejestru.

### Trening, WEEKLY_TARGET

Start 1 września 2026, cel 3. Pauza obejmuje 25 września–4 października włącznie, wznowienie 5 października. Na 7 października daje to 24 aktywne daty we wrześniu i 3 w październiku. Suma wykonań to 10, saldo to 2 × 50 = 100.

| Tydzień pn–nd | A | T | C | K | Wynik |
| --- | ---: | ---: | ---: | ---: | --- |
| 31 sie–6 wrz | 6 | 3 | 3 | 0 | Pełny sukces |
| 7–13 wrz | 7 | 3 | 1 | 0 | Niepowodzenie |
| 14–20 wrz | 7 | 3 | 2 | 1 | Sukces warunkowy, R=2 |
| 21–27 wrz | 4 | 2 | 2 | 0 | Pełny sukces, wykonania 21 i 23 wrz, zatwierdzony 5 paź po wznowieniu |
| 28 wrz–4 paź | 0 | 0 | 0 | 0 | Neutralny tydzień pauzy |
| 5–11 paź | 7 | 3 | 2 | 0 | W toku, wykonania 5 i 6 paź |

W archiwum każdy cykl występuje raz w danym widoku. Historia archiwalna i globalna pojemność to odrębne przykłady, bez założenia wspólnego przebiegu tych samych nawyków. W domyślnym profilu dwa miejsca są przyznane przy 92 zamkniętych datach, z progiem 120 i 28 pozostałymi dniami. Przykład po maksimum pokazuje 247 dat i pięć przyznanych miejsc.

## Weryfikacja dokumentacyjna

| Kontrola | Wynik |
| --- | --- |
| Makiety w Edge (Chromium), 12 widoków | PASS w 6 konfiguracjach. PL/EN na ramce 400 px / 100%, 320 px / 200% oraz przy dodatkowym oknie 320 px / 200%. Sprawdzono cel każdego linku w indeksie, liczbę dat, wyrównanie 1 września do wtorku, przełączenie siatki na listę i brak poziomego przepełnienia w renderach. |
| Treść i artefakty | PASS. Sprawdzono lokalne odsyłacze, tożsamość czterech zatwierdzonych plansz z plikami źródłowymi i poprawność podglądów PNG. Zweryfikowano obliczenia dla 24/60, 18/23, obu serii, progu tygodnia, RESET oraz 92/120. |
| Kontrast | PASS dla sprawdzonych płaskich par projektu: tekst podstawowy, znaczący kontur, statusy i tekst CTA na obu końcach gradientu. Pomiar finalnych warstw na Androidzie należy do JIV-82. |
| Zakres zmian | PASS kontrola białych znaków oraz przegląd listy plików. |
| Gradle, Compose, regresja na Androidzie i TalkBack | NOT RUN w zadaniu dokumentacyjnym. Wymagania mobilne, powrót i interakcje odnoszą się do późniejszego odbioru JIV-82. |
