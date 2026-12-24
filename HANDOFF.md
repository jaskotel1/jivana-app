# Jivana — przekazanie prac

## Punkt startowy

- Repozytorium `jaskotel1/jivana-app`. `origin/develop` zawiera merge PR #73 (`fbf9ce3`).
- [Draft PR #74](https://github.com/jaskotel1/jivana-app/pull/74) celuje w `develop` z `feature/JIV-85-home-stage-2-motivation`. Ostatnia implementacja to `8c2e6b7`. Późniejsze commity dokumentacyjne przenoszą instrukcje i dowody.
- [Konfiguracja nowego komputera](docs/development/setup.md#konfiguracja-na-nowym-komputerze) i [odbiór na Motoroli Edge 60 Pro](docs/development/jiv85-pr74/acceptance.md).

## Decyzje i otwarte zadania

- [JIV-85](https://linear.app/jivana/issue/JIV-85) i [JIV-117](https://linear.app/jivana/issue/JIV-117) są In Progress. Merge #74 wymaga akceptacji właściciela. Po przyszłym scaleniu sprawdź automatyzację Linear, zanim zmienisz status.
- PR #73 ma tymczasową akceptację Home. Końcowe dopracowanie interfejsu prowadzi nieblokujące [JIV-138](https://linear.app/jivana/issue/JIV-138). Zachowaj scenę, 10 slotów wyposażenia, proporcje i animacje Jive’a oraz dolną nawigację. Zawijanie etykiet nawigacji przy 320 dp / 200% pozostaje punktem JIV-117.
- PR #74 integruje pojedynczy snapshot JIV-88, motywację JIV-81, katalog JIV-83, HIDDEN i jednokrotny RETURN z potwierdzonego rozliczenia. Grant pojemności potwierdzamy po wyświetleniu. Tworzenie weryfikuje pojemność w transakcji.
- [JIV-111](https://linear.app/jivana/issue/JIV-111) obejmuje docelową zakładkę Jive. [JIV-80](https://linear.app/jivana/issue/JIV-80) obejmuje podsumowanie i kontynuację cyklu.

## Dowody i kolejność prac

Dla `8c2e6b7` przeszły ktlint, Detekt, lint i build devDebug, 478 testów JVM, pełna regresja instrumentacyjna 195/195 na API 35 w trybie Normal DEV data i Device time oraz [Android CI](https://github.com/jaskotel1/jivana-app/actions/runs/51157437357). Osobne scenariusze LAB potwierdziły RETURN przy 60/60, RETURN tygodniowy, brak powtórki po restarcie i drugą ścieżkę utworzenia nawyku. Odbiór tego buildu na Motoroli i testy PROD mają status NOT RUN.

1. Przeczytaj `AGENTS.md`, pobierz `origin/develop` i gałąź PR #74. Sprawdź bieżący stan Draft i CI.
2. Przywróć lokalną konfigurację z prywatnego katalogu transferu. Potwierdź zgodność podpisu, zanim użyjesz aktualizacji APK na Motoroli.
3. Przeprowadź odbiór z instrukcji i zapisz uwagi w PR. Przed ewentualnym scaleniem zweryfikuj aktualny `develop` i ponów kontrole adekwatne do zmian.
4. Starsze katalogi weryfikacyjne JIV-88, JIV-81, JIV-137 i audyt sprzed PR #73 to lokalne kopie robocze starszych etapów. Punktem wznowienia jest gałąź PR #74. Konfiguracja Firebase i debugowy klucz podpisu są przenoszone osobno od repozytorium.
