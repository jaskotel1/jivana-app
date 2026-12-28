# JIV-80 · Zrzuty do odbioru

[Zaktualizowane zrzuty poprawek w PR #84](visual-refinements/README.md).

Zrzuty pochodzą z uruchomionego APK `devDebug` na emulatorze Android API 35 `Jivana_API35_411dp`. Dane syntetyczne podano do oddzielnych, tymczasowych instancji aplikacji. Obliczenia, odczyt bazy, nawigacja, scena i zapis decyzji odbyły się w aplikacji.

| Konfiguracja | Rozmiar | Gęstość | Tekst |
| --- | --- | --- | --- |
| Standardowa PL/EN | 1080 × 2400 px, 411 dp | 420 dpi | 100% |
| Wąska PL/EN | 840 × 1867 px, 320 dp | 420 dpi | 200% |

| Scenariusz | Zrzuty z emulatora |
| --- | --- |
| DAILY, 42/60 i 70% | [PL · scena i wynik](01-daily-pl.png) · [PL · szczegóły](02-daily-metrics-pl.png) · [EN · scena i wynik](09-daily-en.png) · [EN · szczegóły](10-daily-metrics-en.png) |
| WEEKLY_TARGET, 23 wykonania, 6/9 i 67% | [PL · scena i wynik](13-weekly-pl.png) · [PL · częściowy tydzień](14-weekly-partial-pl.png) · [EN · scena i wynik](11-weekly-en.png) · [EN · częściowy tydzień](12-weekly-partial-en.png) |
| WEEKLY_TARGET przy 320 dp i 200% | [PL · początek](15-compact-weekly-pl.png) · [PL · chmurka i metryki](16-compact-metrics-pl.png) · [PL · akcje](17-compact-actions-pl.png) · [EN · początek](18-compact-weekly-en.png) · [EN · chmurka i metryki](19-compact-metrics-en.png) · [EN · akcje](20-compact-actions-en.png) |
| Kontynuacja i niezależne dodanie nawyku | [Data startu](03-continuation-pl.png) · [Potwierdzenie](04-continuation-saved-pl.png) · [Katalog otwarty z S9](05-add-from-summary-pl.png) · [Potwierdzenie obu zapisów](06-add-confirmed-pl.png) |
| Przyszły start i odtworzenie procesu | [Wybrana data](27-future-start-en.png) · [Ta sama data po odtworzeniu procesu](28-restored-future-start-en.png) · [Zapis cyklu po odtworzeniu](29-scheduled-cycle-en.png) |
| Historia i ocena | [Widok historyczny](07-history-pl.png) · [Ocena zapisana przed kontynuacją](08-history-rating-pl.png) |
| Jive i trudny wynik | [HIDDEN utrzymywane przez inny cykl](21-hidden-en.png) · [Trudny cykl](22-difficult-pl.png) |
| Pojemność i archiwizacja | [Home z wieloma nawykami](23-home-multiple-pl.png) · [Nowe miejsce z grantu](30-grant-pl.png) · [Wykorzystany limit](24-cap-pl.png) · [Dialog archiwizacji](25-archive-dialog-pl.png) · [Home po archiwizacji](26-archive-home-fallback-pl.png) |

Zrzuty pokazują typowe dane i oba języki. Zrzuty układu 320 dp / 200% wykonano po poprawce `f089c14`. W widokach standardowych ta zmiana zachowuje poprzednie wyrównanie. Poszczególne części przewijanej treści pokazano na osobnych zrzutach ekranu.

[Audyt i wyniki testów](../../../development/jiv80-cycle-completion.md) · [Zatwierdzone referencje](../../design-references/cycle-completion-mockups/README.md).
