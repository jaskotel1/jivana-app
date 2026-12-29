# JIV-82 — Odbiór wizualny Postępu

> **Stan przed dopracowaniem wizualnym (rewizja `15acf3f`).** Po akceptacji zakresu
> sześciu poprawek 29.12.2026 ta galeria pozostaje materiałem porównawczym.
> Nowe zrzuty rzeczywiste PL/EN (411 dp / 100%, 320 dp / 200%), w tym
> Home/Progress/Jive i porównania przed/po, wymagają ponownego uruchomienia
> na emulatorze API 35. Nie zastępujemy ich makietami.


Zrzuty z aplikacji `devDebug` uruchomionej na izolowanym emulatorze `Jivana_JIV82_API35` z Androidem API 35. Dane testowe odtwarzają pełne i warunkowe sukcesy, tygodniową pauzę, częściowy tydzień, skorygowany okres, reset i zakończony cykl. [Cztery zatwierdzone plansze Playful Cozy](../../design-references/progress-mockups/README.md).

## Standard · 1080 × 2400 px, 420 dpi, tekst 100%

| Widok | Polski | Angielski |
| --- | --- | --- |
| Postęp DAILY | [PL](pl-pl-01-daily.png) | [EN](en-us-01-daily.png) |
| Postęp WEEKLY_TARGET | [PL](pl-pl-02-weekly.png) | [EN](en-us-02-weekly.png) |
| Historia punktów | [PL](pl-pl-03-points.png) | [EN](en-us-03-points.png) |
| Archiwum i cykle | [PL](pl-pl-04-archive.png) | [EN](en-us-04-archive.png) |
| Rozliczenie tygodni | [PL](pl-pl-05-settlement.png) | [EN](en-us-05-settlement.png) |
| Statystyki | [PL](pl-pl-06-statistics.png) | [EN](en-us-06-statistics.png) |
| Szczegóły dnia | [PL](pl-pl-07-day.png) | [EN](en-us-07-day.png) |
| Brak historii | [PL](pl-pl-08-empty.png) | [EN](en-us-08-empty.png) |
| Wpis resetu | [PL](pl-pl-03-points-reset.png) | [EN](en-us-03-points-reset.png) |

## 320 dp · 840 × 1867 px, 420 dpi, tekst 200%

| Fragment | Polski | Angielski |
| --- | --- | --- |
| Górna część Postępu i wybór kontekstu | [PL](pl-pl-320dp-200-01-daily.png) | [EN](en-us-320dp-200-01-daily.png) |
| Miesiąc w formie przewijanej listy | [PL](pl-pl-320dp-200-01-calendar.png) | [EN](en-us-320dp-200-01-calendar.png) |
| Szczegóły dnia | [PL](pl-pl-320dp-200-07-day.png) | [EN](en-us-320dp-200-07-day.png) |
| Komunikat o skutkach zapisu i akcja korekty | [PL](pl-pl-320dp-200-07-day-action.png) | [EN](en-us-320dp-200-07-day-action.png) |

Pełne daty, znaczniki i akcje mieszczą się w jednej kolumnie przewijania. Wspólny pasek zakładek zawija niektóre polskie etykiety przy tej skali.

## Korekta po resecie

[Zapis korekty okresu sprzed resetu](en-us-03-points-correction.png) · [Zachowany historyczny reset](en-us-03-points-reset-after-correction.png). Korekta została wykonana w trybie samolotowym przez ekran Szczegóły dnia. Saldo cyklu pozostało na poziomie 80 pkt.

Pomiar pikseli z renderu 320 dp / 200% dał co najmniej 5,18:1 dla białego tekstu na gradiencie przycisku Korekta i 5,59:1 dla zielonego znacznika na tle wiersza wykonania.

[Postęp DAILY z systemową nawigacją trzyprzyciskową na API 35](en-us-01-daily-three-buttons.png).
