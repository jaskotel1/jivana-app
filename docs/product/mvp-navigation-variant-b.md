# JIV-99 — wariant B: cztery sekcje w dolnej nawigacji

**REJECTED FOR MVP — decyzja właściciela produktu, Marka Janczaka, 2026-12-10.** Rozważana alternatywa Home / Progress / Jive / Settings w dolnej nawigacji zostaje zachowana jako dokumentacja decyzji. Obowiązuje [wariant A — APPROVED](mvp-navigation-variant-a.md): trzy korzenie i Settings w widocznym menu każdego z nich. Poniższe diagramy i zachowanie czwartego korzenia nie są kontraktem implementacji MVP. Bez implementacji.

Opisy wyboru motywu poniżej są częścią historycznej alternatywy. W MVP Settings nie ma takiej preferencji zgodnie z [decyzją JIV-101](jivana-design-system.md).

[Wspólny kontrakt JIV-99](mvp-journey-navigation.md) definiuje screen IDs S0–S14, reguły MVP, F01–F11, stany, prezentację postępu i D01–D12. Wszystkie obowiązują w B; czwarta zakładka nie dodaje nowej funkcji ani ekonomii.

## Mapa ekranów i hierarchia nawigacji

Ekrany poniżej są docelową mapą informacji, nie obecnym routingiem. Linia przerywana oznacza funkcję po odrębnej akceptacji. Settings nie zastępuje zarządzania nawykiem na Home.

```mermaid
flowchart TD
  Launch["S0 Start i odtworzenie"] --> Intro["S1 Wprowadzenie lub pominięcie"]
  Launch --> Shell["4 korzenie: Home / Progress / Jive / Settings"]
  Intro -->|Pomiń| Home["S2 Home"]
  Intro -->|Wybierz pierwszy nawyk| Catalog["S3 Katalog lub własny nawyk"]
  Shell --> Home
  Shell --> Progress["S7 Progress"]
  Shell --> Jive["S10 Jive"]
  Shell --> Settings["S12 Settings: czwarta zakładka"]
  Home --> Catalog["S3 Katalog lub własny nawyk"]
  Catalog --> Form["S4 Konfiguracja i data"]
  Form --> Home
  Home --> Manage["S6 Pause / Resume / Skip / Archive"]
  Home --> Day["S5 Dzień i korekta"]
  Progress --> Day
  Progress --> History["S8 Okresy / punkty / archiwum"]
  Progress --> Summary["S9 Podsumowanie cyklu"]
  Home --> Summary
  History --> Summary
  Jive -.-> Achievements["S11 Osiągnięcia po JIV-120"]
  Settings --> Preferences["S13 Preferencje i informacje"]
  Settings -.-> Optional["S14 Dane / Premium po akceptacji"]
```

| Poziom | Odpowiedzialność | Widoczność dolnej nawigacji / powrót |
| --- | --- | --- |
| Korzenie Home, Progress, Jive, Settings | Cztery niezależne gałęzie; preferencje równorzędne nawigacyjnie z pozostałymi obszarami | Pasek widoczny; wybrana sekcja ma jednoznaczną etykietę i semantykę. Przełączanie nie dopisuje historii wyborów korzeni |
| Szczegóły Progress/Jive/Settings | Historia/okres/punkty, warunkowa kolekcja, preferencje/informacje | Pasek pozostaje; po przełączeniu i powrocie odtworzyć ostatni ważny szczegół, filtr i przewinięcie |
| Zadania skupione na zapisie | Tworzenie, konfiguracja, korekta, podsumowanie/kontynuacja; ewentualne zatwierdzone działanie na danych | Propozycja ukrycia paska na czas flow; jawne Up/Cancel i kontrola niezapisanej edycji. Wybór zakładki nie może ukradkiem porzucić draftu |

Wejście kontekstowe „Ustawienia powiadomień” wybiera tę samą gałąź Settings i jej właściwy szczegół, nie otwiera globalnej kopii z wariantu A. Up ze szczegółu pozostaje w Settings; jawny wybór zakładki pozwala wrócić do zachowanego Progress/Jive. Nie dodawać menu będącego drugim wariantem nawigacji do tych samych preferencji.

## Diagram pełnej podróży B

```mermaid
flowchart TD
  Start["Uruchom aplikację"] --> Read{"Odczyt lokalny poprawny?"}
  Read -->|Nie| Retry["Błąd i Retry; bez fikcyjnego pustego Home"]
  Retry --> Read
  Read -->|Tak| First{"Brak danych i nieobejrzane wprowadzenie?"}
  First -->|Tak| Intro["Wprowadzenie lub Pomiń"]
  First -->|Nie| Home["Home: aktualny stan nawyku i Jive'a"]
  Intro -->|Pomiń| Home
  Intro -->|Wybierz pierwszy nawyk| Create
  Home -->|Brak nawyku| Create["Katalog / własny, konfiguracja, walidacja"]
  Create -->|Zapis| Home
  Create -->|Cancel| Home
  Home -->|Przyszły start| Scheduled["Data startu; bez dzisiejszego obowiązku"]
  Scheduled --> Home
  Home -->|Aktywny| Record["Wykonaj datę; jeden commit i feedback"]
  Record -->|Błąd lub sukces: odczyt stanu| Home
  Home -->|Korekta dzisiaj| TodayEdit["Ta sama korekta dnia: źródło Home"]
  TodayEdit -->|Odczyt wyniku i powrót| Home
  Home -->|Pause / Skip / cofnięcie / Archive| Manage["Uprawnienia, skutki i potwierdzenie"]
  Manage -->|Anuluj lub wynik| Home
  Home -->|Wstrzymany| Paused["Zatrzymany postęp i Resume"]
  Paused -->|Wznowienie bez auto-sukcesu| Home
  Home -->|Zakładka Progress| History["Wybór cyklu, daty, okresu lub archiwum"]
  History -->|Dozwolona data| Correct["Korekta; rewizje okresu i punktów"]
  Correct -->|Powrót do źródła| History
  History -->|Archiwum| ReadOnly["Historia tylko do odczytu"]
  Home -->|Ukryty Jive lub zakładka Jive| Explain["Kondycja i warunki powrotu; akcje nadal dostępne"]
  Explain -->|Wróć do nawyku| Home
  Home -->|60 aktywnych dni i finalne rozliczenie| Summary["Podsumowanie; opcjonalna ocena"]
  Summary -->|Wróć później| Source["Źródłowy Home lub cykl w Progress"]
  Summary -->|Jawna kontynuacja po JIV-80| Next["Jeden nowy cykl; stara historia zachowana"]
  Next --> Home
  Summary -->|Potwierdź archiwizację| Archived["Brak aktywnego; archiwum zachowane"]
  Archived --> Home
  Home -->|Zakładka Settings| Settings["Settings: preferencje i informacje"]
  History -->|Zakładka Settings| Settings
  Explain -->|Zakładka Settings| Settings
  Settings --> Detail["Szczegół języka / motywu / reminders"]
  Detail -->|Back| Settings
  Settings -->|Back z korzenia| Home
  Settings -->|Wybierz Progress lub Jive| Preserved["Zachowana gałąź wybranej zakładki"]
```

Ścieżki tworzenia, zapisu, korekty, Skip, Pause, ukrycia i końca są takie same jak w A i szczegółowo opisane w F01–F11. Różnica dotyczy wyłącznie Settings i jego stosu. Końca cyklu nie wywołuje zmiana zakładki; wynika z 60 aktywnych dat i finalnego rozliczenia domeny. Archiwum pozostaje dostępne przy pustym Home.

## Dostęp do najważniejszych funkcji

Liczby to aktywacje nawigacyjne z korzenia, bez kroków edycji/walidacji/potwierdzenia; nie wyniki testów czasowych.

| Funkcja | Wejście w B | Wynik / powrót |
| --- | --- | --- |
| Pierwszy nawyk | Home → Dodaj → katalog / konfiguracja | Zapis → Home bez kopii formularza w Back stack |
| Dzisiejsze wykonanie / korekta | Bezpośrednio Home; historyczna data: Progress → dzień | Kanoniczny wynik; korekta wraca do źródła, nie do Settings |
| Pause, Skip, Archive, Resume | Zarządzanie Home; Resume na paused Home | Wyjaśnienie i potwierdzenie; preferencje aplikacji nie zmieniają cyklu |
| Tydzień, kalendarz, archiwum i punkty | Zakładka Progress: 1 wybór, dalej szczegół | Zachowany filtr/cykl/miesiąc; archiwum bez edycji |
| Kondycja / ukrycie | Zakładka Jive: 1 wybór lub objaśnienie z Home | Dostępne także przy F4; „Wróć do nawyku” → Home |
| Koniec cyklu | Home → podsumowanie lub ponownie Progress → cykl | Jawna kontynuacja/archiwizacja, możliwe odroczenie |
| Język, motyw, reminders, informacje | Zakładka Settings: 1 wybór | Szczegół → Settings; Back z korzenia → Home, powrót do Progress przez jawny wybór zakładki |

## Systemowy Back, Up i odtworzenie

1. Najpierw IME, dialog i kontrola niezapisanych zmian; anulowanie nie zmienia danych. Up/Back z edycji nie zatwierdzają operacji. Po udanym zapisie formularz nie wraca na Back z Home.
2. Ze szczegółu wróć do poprzedniego ekranu tej gałęzi. S5 otwarte z Home wraca do Home, a z Progress do Progress. Zachowuj cykl, datę, filtr i przewinięcie; po korekcie odśwież dane.
3. Ze szczegółu Settings → Settings. Z korzenia Settings/Progress/Jive Back → Home. Nie wracaj systemowym Back do wszystkich poprzednio wybieranych zakładek; nie stosuj wyjątku „Settings wraca do wywołującej zakładki” z A.
4. Z Home Back → systemowe wyjście/tło. Brak dodatkowego potwierdzenia zamknięcia aplikacji, jeśli nie ma niezapisanej edycji.
5. Każda z czterech gałęzi zachowuje ostatni prawidłowy kontekst. Retap aktywnej zakładki niczego nie resetuje ani nie duplikuje. Użytkownik może jawnie wybrać bieżący cykl/dzisiaj w Progress.
6. Cold start domyślnie Home; odtworzenie systemowe może przywrócić wybraną gałąź. Stan musi zostać sprawdzony po trwałych ID: archiwizacja lub nowy cykl nie mogą skierować zapisu w inny kontekst. Nieaktualny cel → wyjaśnienie i korzeń gałęzi, przy braku prawidłowego korzenia Home.
7. Zmiana języka/motywu zachowuje stos; anulowany gest Back nie porzuca draftu. Po Back podczas zapisu nie twórz ponowienia, lecz pokaż rzeczywisty wynik po odczycie. JIV-130 realizuje kontrakt dopiero po D08 i JIV-102.

## Stany, prezentacja i ryzyka UX w B

| Sytuacja | Zachowanie wariantu B |
| --- | --- |
| Brak nawyku / pusta historia / brak wyników | Cztery korzenie pozostają; Home prowadzi do tworzenia, Progress objaśnia brak historii, katalog zachowuje custom. Settings nie otwiera onboardingu automatycznie |
| Błędy odczytu/zapisu | Wspólna macierz błędów; nie zastępować błędu zerowym saldem/statystyką. Settings udostępnia tylko preferencje niewymagające błędnego odczytu |
| ACTIVE / SCHEDULED | Home ma działanie lub datę przyszłego startu; Progress pokazuje faktyczne daty i okresy. Wybór Settings nie tworzy obowiązku |
| PAUSED | Resume na Home, zamrożony postęp, historia czytelna. Nie dodawać dzisiejszego wykonania/Skip; poprzednie ukrycie zachowane |
| COMPLETED / ARCHIVED | Home i Progress prowadzą do podsumowania; archiwum do odczytu. Settings nie przechowuje historii cyklu i nie ma bocznej akcji resetującej cykl |
| Ukryty Jive | Jive nadal pełnoprawną zakładką, z objaśnieniem; Home zachowuje właściwe działania. Brak Premium/ustawienia „odkryj” |
| Postęp / saldo | Dokładnie reguły sekcji 6 kontraktu: daty oddzielone od wyników tygodni, aktywne dni od sukcesów, neutralne okresy poza mianownikiem. Preferencje nie zmieniają wyniku |

Zalety B: Settings odkrywalne od startu i o jedną aktywację bliżej; jeden model czterech korzeni bez globalnego wyjątku. Ryzyka: Settings może wyglądać na równie częsty cel co nawyk, cztery etykiety mają mniej miejsca w PL i przy dużym tekście, a niegotowe funkcje mogą skłaniać do fałszywych przełączników. Nie wypełniać zakładki sklepem/kontem, aby uzasadnić jej obecność. Po wejściu z Progress do Settings Back prowadzi do Home; powrót do Progress wymaga świadomego wyboru zakładki, dlatego zachowanie musi być czytelne i sprawdzone w przeglądzie.

B odrzucono dla MVP; jego przywrócenie wymaga nowej decyzji właściciela. Formalna decyzja i zakres D01–D12 znajdują się we wspólnym kontrakcie. Wybór A nie zatwierdza wyglądu ani nie odblokowuje JIV-130 przed JIV-102. Projekty i realizacje ekranów pozostają przypisane do istniejących stories z tabeli handoff.
