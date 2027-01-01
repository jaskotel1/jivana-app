# JIV-122 · Galeria z emulatora API 35

Zrzuty pochodzą z kompilacji DEV. Test Compose podstawia powtarzalne dane do tych samych komponentów, których używa aplikacja. Zrzuty pokazują rzeczywiste wymiary ekranu i ustawienie rozmiaru tekstu.

[Raport](README.md)

| Język i ustawienia | Kolekcja | Zdobyte | Do zdobycia | Szczegóły | Pusta kolekcja |
| --- | --- | --- | --- | --- | --- |
| PL · 411 dp / 100% | [Kolekcja](screenshots/pl/411dp-100/collection.webp) | [Zdobyte](screenshots/pl/411dp-100/earned.webp) | [Do zdobycia](screenshots/pl/411dp-100/locked.webp) | [Szczegóły](screenshots/pl/411dp-100/detail.webp) | [Pusta kolekcja](screenshots/pl/411dp-100/empty.webp) |
| EN · 411 dp / 100% | [Kolekcja](screenshots/en/411dp-100/collection.webp) | [Zdobyte](screenshots/en/411dp-100/earned.webp) | [Do zdobycia](screenshots/en/411dp-100/locked.webp) | [Szczegóły](screenshots/en/411dp-100/detail.webp) | [Pusta kolekcja](screenshots/en/411dp-100/empty.webp) |
| PL · 320 dp / 100% | [Kolekcja](screenshots/pl/320dp-100/collection.webp) | [Zdobyte](screenshots/pl/320dp-100/earned.webp) | [Do zdobycia](screenshots/pl/320dp-100/locked.webp) | [Szczegóły](screenshots/pl/320dp-100/detail.webp) | [Pusta kolekcja](screenshots/pl/320dp-100/empty.webp) |
| EN · 320 dp / 100% | [Kolekcja](screenshots/en/320dp-100/collection.webp) | [Zdobyte](screenshots/en/320dp-100/earned.webp) | [Do zdobycia](screenshots/en/320dp-100/locked.webp) | [Szczegóły](screenshots/en/320dp-100/detail.webp) | [Pusta kolekcja](screenshots/en/320dp-100/empty.webp) |
| PL · 320 dp / 200% | [Kolekcja](screenshots/pl/320dp-200/collection.webp) | [Zdobyte](screenshots/pl/320dp-200/earned.webp) | [Do zdobycia](screenshots/pl/320dp-200/locked.webp) | [Szczegóły](screenshots/pl/320dp-200/detail.webp) | [Pusta kolekcja](screenshots/pl/320dp-200/empty.webp) |
| EN · 320 dp / 200% | [Kolekcja](screenshots/en/320dp-200/collection.webp) | [Zdobyte](screenshots/en/320dp-200/earned.webp) | [Do zdobycia](screenshots/en/320dp-200/locked.webp) | [Szczegóły](screenshots/en/320dp-200/detail.webp) | [Pusta kolekcja](screenshots/en/320dp-200/empty.webp) |

## Wyniki

- 411 dp / 100% · 21 testów celowanych API 35, w tym 15 testów migracji, 3 testy repozytorium i 3 testy Compose.
- 320 dp / 100% · 2 testy Compose (PL i EN).
- 320 dp / 200% · 2 testy Compose (PL i EN).
- 508 testów JVM, ktlint, detekt oraz kompilacja DEV debug.

Pierwszy przebieg testu wejścia z Jive osiągnął limit oczekiwania Espresso przez działającą animację pokoju. Powtórzenie użyło kontrolowanego zegara Compose i potwierdziło wejście przy widocznym oraz ukrytym Jivie.
