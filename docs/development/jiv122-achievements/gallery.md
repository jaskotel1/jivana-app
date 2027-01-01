# JIV-122 · Galeria odbiorowa na API 35

Porównanie wykorzystuje bazowy APK DEV z commita `1256f95` i APK z poprawkami w PR #91. W obu wersjach te same przygotowane dane zasilają produkcyjne komponenty Compose. Zrzuty przedstawiają pełne kadry emulatora. Szczegóły zapisano po potwierdzeniu tytułu i zmiany ekranu, z przechwyceniem wyrenderowanej klatki.

[Raport i wyniki](README.md#odbiór-wizualny-pr-91)

## Przed i po

| Ustawienie | Szczegóły przed · 96 dp | Szczegóły po · 120 dp | Gablota przed | Gablota po |
| --- | --- | --- | --- | --- |
| PL · 411 dp / 100% | [Przed](before/pl/411dp-100/detail-locked.webp) | [Po](screenshots/pl/411dp-100/detail.webp) | [Przed](before/pl/411dp-100/locked.webp) | [Po](screenshots/pl/411dp-100/locked.webp) |
| EN · 411 dp / 100% | [Przed](before/en/411dp-100/detail-locked.webp) | [Po](screenshots/en/411dp-100/detail.webp) | [Przed](before/en/411dp-100/locked.webp) | [Po](screenshots/en/411dp-100/locked.webp) |
| PL · 320 dp / 200% | [Przed](before/pl/320dp-200/detail-locked.webp) | [Po](screenshots/pl/320dp-200/detail.webp) | [Przed](before/pl/320dp-200/locked.webp) | [Po](screenshots/pl/320dp-200/locked.webp) |
| EN · 320 dp / 200% | [Przed](before/en/320dp-200/detail-locked.webp) | [Po](screenshots/en/320dp-200/detail.webp) | [Przed](before/en/320dp-200/locked.webp) | [Po](screenshots/en/320dp-200/locked.webp) |

## Gablota i szczegóły odznak

| Ustawienie | Kolekcja | Grupa zdobytych | Postęp w gablocie | Zdobyta | Oczekująca | Niezdobyta | Pusta kolekcja |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PL · 411 dp / 100% | [Kolekcja](screenshots/pl/411dp-100/collection.webp) | [Grupa zdobytych](screenshots/pl/411dp-100/earned.webp) | [Postęp w gablocie](screenshots/pl/411dp-100/locked.webp) | [Zdobyta](screenshots/pl/411dp-100/detail-earned.webp) | [Oczekująca](screenshots/pl/411dp-100/detail-pending.webp) | [Niezdobyta](screenshots/pl/411dp-100/detail.webp) | [Pusta kolekcja](screenshots/pl/411dp-100/empty.webp) |
| EN · 411 dp / 100% | [Kolekcja](screenshots/en/411dp-100/collection.webp) | [Grupa zdobytych](screenshots/en/411dp-100/earned.webp) | [Postęp w gablocie](screenshots/en/411dp-100/locked.webp) | [Zdobyta](screenshots/en/411dp-100/detail-earned.webp) | [Oczekująca](screenshots/en/411dp-100/detail-pending.webp) | [Niezdobyta](screenshots/en/411dp-100/detail.webp) | [Pusta kolekcja](screenshots/en/411dp-100/empty.webp) |
| PL · 320 dp / 100% | [Kolekcja](screenshots/pl/320dp-100/collection.webp) | [Grupa zdobytych](screenshots/pl/320dp-100/earned.webp) | [Postęp w gablocie](screenshots/pl/320dp-100/locked.webp) | [Zdobyta](screenshots/pl/320dp-100/detail-earned.webp) | [Oczekująca](screenshots/pl/320dp-100/detail-pending.webp) | [Niezdobyta](screenshots/pl/320dp-100/detail.webp) | [Pusta kolekcja](screenshots/pl/320dp-100/empty.webp) |
| EN · 320 dp / 100% | [Kolekcja](screenshots/en/320dp-100/collection.webp) | [Grupa zdobytych](screenshots/en/320dp-100/earned.webp) | [Postęp w gablocie](screenshots/en/320dp-100/locked.webp) | [Zdobyta](screenshots/en/320dp-100/detail-earned.webp) | [Oczekująca](screenshots/en/320dp-100/detail-pending.webp) | [Niezdobyta](screenshots/en/320dp-100/detail.webp) | [Pusta kolekcja](screenshots/en/320dp-100/empty.webp) |
| PL · 320 dp / 200% | [Kolekcja](screenshots/pl/320dp-200/collection.webp) | [Grupa zdobytych](screenshots/pl/320dp-200/earned.webp) | [Postęp w gablocie](screenshots/pl/320dp-200/locked.webp) | [Zdobyta](screenshots/pl/320dp-200/detail-earned.webp) | [Oczekująca](screenshots/pl/320dp-200/detail-pending.webp) | [Niezdobyta](screenshots/pl/320dp-200/detail.webp) | [Pusta kolekcja](screenshots/pl/320dp-200/empty.webp) |
| EN · 320 dp / 200% | [Kolekcja](screenshots/en/320dp-200/collection.webp) | [Grupa zdobytych](screenshots/en/320dp-200/earned.webp) | [Postęp w gablocie](screenshots/en/320dp-200/locked.webp) | [Zdobyta](screenshots/en/320dp-200/detail-earned.webp) | [Oczekująca](screenshots/en/320dp-200/detail-pending.webp) | [Niezdobyta](screenshots/en/320dp-200/detail.webp) | [Pusta kolekcja](screenshots/en/320dp-200/empty.webp) |

## Wejścia z Home i Jive

Na Home test wykonuje akcję potwierdzenia na przygotowanym nawyku. Kadr pokazuje kartę wykonanego nawyku i informację o oczekującej odznace. W Jive kadr pokazuje przycisk wejścia do gabloty.

| Ustawienie | Home po wykonaniu | Wejście z Jive |
| --- | --- | --- |
| PL · 411 dp / 100% | [Komunikat Home](screenshots/pl/411dp-100/home-notice.webp) | [Przycisk w Jive](screenshots/pl/411dp-100/jive-entry.webp) |
| EN · 411 dp / 100% | [Komunikat Home](screenshots/en/411dp-100/home-notice.webp) | [Przycisk w Jive](screenshots/en/411dp-100/jive-entry.webp) |
| PL · 320 dp / 200% | [Komunikat Home](screenshots/pl/320dp-200/home-notice.webp) | [Przycisk w Jive](screenshots/pl/320dp-200/jive-entry.webp) |
| EN · 320 dp / 200% | [Komunikat Home](screenshots/en/320dp-200/home-notice.webp) | [Przycisk w Jive](screenshots/en/320dp-200/jive-entry.webp) |
