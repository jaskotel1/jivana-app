# JIV-99 — wariant A: trzy sekcje i Settings w menu

**APPROVED — decyzja właściciela produktu, Marka Janczaka, 2026-12-10.** Home / Główna, Progress / Postęp i Jive w dolnej nawigacji. Settings / Ustawienia dostępne przez widoczne, opisane Menu na każdym z trzech korzeni. Bez osobnych głównych zakładek Profile i Habits. Zatwierdzony kontrakt architektury, bez implementacji.

[Wspólny kontrakt JIV-99](mvp-journey-navigation.md) zawiera formalny zapis akceptacji i komentarz Linear oraz screen IDs S0–S14, reguły MVP, scenariusze F01–F11, macierz stanów i prezentację postępu. D01–D05 i D08 są zaakceptowane; D06, D07 i D09–D12 kierunkowo, ze szczegółami w przypisanych stories. Dokładny procent skuteczności, reguły osiągnięć, model kolejnego cyklu i nieprzygotowane projekty graficzne nie są zatwierdzone. [Wariant B — REJECTED FOR MVP](mvp-navigation-variant-b.md) pozostaje zapisem alternatywy z innym miejscem Settings.

## Mapa ekranów i hierarchia nawigacji

Diagram przedstawia docelowe miejsca informacji, nie istniejące trasy. Linia przerywana oznacza wejście warunkowe, zależne od osobnego zatwierdzenia. Dialogi i wybór daty nie są nowymi głównymi ekranami.

```mermaid
flowchart TD
  Launch["S0 Start i odtworzenie"] --> Intro["S1 Wprowadzenie lub pominięcie"]
  Launch --> Shell["3 korzenie: Home / Progress / Jive"]
  Intro -->|Pomiń| Home["S2 Home"]
  Intro -->|Wybierz pierwszy nawyk| Catalog["S3 Katalog lub własny nawyk"]
  Shell --> Home
  Shell --> Progress["S7 Progress"]
  Shell --> Jive["S10 Jive"]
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
  Home --> Menu["Menu dostępne na każdym korzeniu"]
  Progress --> Menu
  Jive --> Menu
  Menu --> Settings["S12 Settings: ekran globalny"]
  Settings --> Preferences["S13 Preferencje i informacje"]
  Settings -.-> Optional["S14 Dane / Premium po akceptacji"]
  Jive -.-> Achievements["S11 Osiągnięcia po JIV-120"]
```

| Poziom | Odpowiedzialność | Widoczność dolnej nawigacji / powrót |
| --- | --- | --- |
| Korzenie Home, Progress, Jive | Trzy równorzędne obszary codziennej pętli; każdy ma własny zachowany stos/kontekst | Dolna nawigacja widoczna. Przełączenie zakładki nie tworzy historii kolejnych kliknięć zakładek |
| Szczegóły Progress/Jive | Historia, okres, punkty i warunkowa kolekcja należą do odpowiedniego korzenia | Pasek pozostaje; po przełączeniu i powrocie odtworzyć szczegół/filtr, jeśli cel nadal istnieje |
| Zadania skupione na zapisie | Tworzenie/konfiguracja, edycja dnia, podsumowanie/kontynuacja | Propozycja ukrycia paska na czas flow; jawny Up/Cancel. Nie pozwalać ukrytemu przełączeniu zakładki ominąć decyzji o porzuceniu draftu |
| Menu | Lokalny modal z Settings, nie czwarty korzeń i nie druga lista historii | Back zamyka menu. Nie zastępuje dostępu do zarządzania nawykiem na Home |
| Globalne Settings i ich podstrony | Jeden stos otwarty nad miejscem wejścia z Home/Progress/Jive; bez zakładki Profile | Pasek ukryty, tytuł i Up widoczne. Zamknięcie stosu przywraca korzeń, szczegół i przewinięcie źródła |

Menu na ekranach korzeni jest stałą, opisaną akcją, np. „Menu” / „Menu”, a nie niewidocznym gestem lub kliknięciem postaci. W tym zakresie nie dodaje się do niego niezatwierdzonego sklepu/konta. Z ekranu szczegółowego można wrócić do korzenia i użyć Menu; odnośnik kontekstowy preferencji może otworzyć to samo Settings bez nowej kopii.

## Diagram pełnej podróży A

Cały cykl działa offline. Propozycje rozpoczęcia następnego cyklu, osiągnięć, danych i Premium czekają na wskazane w kontrakcie decyzje. Cofnięcie nawyku z archiwum nie jest częścią flow.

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
  Home -->|Menu| Menu["Menu każdego korzenia"]
  History -->|Menu z korzenia Progress| Menu
  Explain -->|Menu z korzenia Jive| Menu
  Menu --> Settings["Settings i preferencje"]
  Settings -->|Back do miejsca otwarcia| Origin["Ten sam korzeń / kontekst; dane odświeżone"]
```

Sukces zapisu rzeczywistej daty nie jest tożsamy z FULL_SUCCESS zamkniętego tygodnia ani natychmiastowym odkryciem Jive'a. Operacje korekty i Skip opisane w diagramie nie odblokowują edycji archiwum. Bez nawyku główne wejście do historii nadal istnieje przez Progress.

## Dostęp do najważniejszych funkcji

Liczby dotyczą aktywacji nawigacyjnych z korzenia, nie wszystkich kroków walidacji czy potwierdzenia. Nie są wynikiem pomiaru czasu.

| Funkcja | Wejście w A | Wynik / powrót |
| --- | --- | --- |
| Pierwszy nawyk | Home → Dodaj → S3/S4 | Zapis → Home; Cancel → źródłowy Home |
| Dzisiejsze wykonanie / korekta | Bezpośrednio Home; historyczna data: Progress → dzień | Po commit właściwy wynik; po korekcie ten sam kontekst źródła |
| Pause, Skip, Archive | Home → Zarządzaj; Resume wyeksponowane na paused Home | Potwierdzenie i odczyt; nie oddzielna zakładka |
| Tydzień, historia, punkty, archiwum | Progress: 1 wybór korzenia, potem wybrany szczegół | Powrót zachowuje cykl/miesiąc/filtr |
| Kondycja i ukrycie | Jive: 1 wybór korzenia; z Home także odnośnik objaśnienia | „Wróć do nawyku” → Home; ukrycie nie wyłącza zakładki |
| Koniec cyklu | Karta Home → S9; ponownie Progress → wybrany cykl → S9 | Odroczenie bez utraty podsumowania; kontynuacja tylko po osobnej bramce |
| Język, reminders, informacje | Z dowolnego korzenia Menu → Settings: 2 aktywacje | Back kończy globalny stos i wraca do miejsca otwarcia |

## Systemowy Back, Up i odtworzenie

1. Najpierw zamknij IME, potem otwarty dialog/menu. Cancel potwierdzenia nie zmienia danych. Edycja z niezapisanymi zmianami otrzymuje decyzję „Zostań / Odrzuć”.
2. S4 → katalog zachowuje draft; wyjście z całego tworzenia do Home nie zapisuje nawyku. Po udanym zapisie Back z Home nie otwiera ponownie zapisanego formularza.
3. Ze szczegółu dnia/okresu/punktów/archiwum wróć do poprzedniego kontekstu tej gałęzi. Ten sam szczegół otwarty z Home wraca do Home, a otwarty z Progress do Progress.
4. Z podstrony Settings → Settings. Z głównego Settings → dokładne miejsce otwarcia, np. Progress z poprzednim filtrem, nie zawsze Home. Po śmierci procesu odtwarzaj zapamiętany, nadal ważny kontekst; gdy nie istnieje, korzeń źródła z wyjaśnieniem, a przy braku poprawnego źródła Home.
5. Z korzenia Progress/Jive Back → Home. Z korzenia Home → systemowe wyjście/tło, bez sztucznego dialogu wyjścia. Nie cofać wszystkich wcześniejszych wyborów zakładek.
6. Wybór innej zakładki zachowuje jej ostatni poprawny kontekst; ponowny wybór już aktywnej nie resetuje przewinięcia ani nie duplikuje ekranu. „Dzisiaj / bieżący cykl” w Progress jest jawną akcją, nie ukrytym skutkiem retap.
7. Cold start domyślnie Home, po przywróceniu systemowym można odtworzyć wybraną gałąź; odczytaj aktualny lifecycle i ID przed pokazaniem edycji. Zmiana języka nie resetuje stosu. W trakcie commita Back nie tworzy nowej operacji; dane odświeżą się w miejscu powrotu.

Późniejsza [decyzja JIV-101](jivana-design-system.md) ustala jeden motyw Playful Cozy bez wyboru motywu w Settings. Wejście do Settings i powrót do źródła zachowują kontrakt D08. Realizacja JIV-130 następuje po JIV-102.

## Stany, prezentacja i ryzyka UX w A

| Sytuacja | Zachowanie wariantu A |
| --- | --- |
| Pusty Home / puste Progress / brak wyników | Home prowadzi do katalogu; Progress do Home/archiwum; brak wyników pozostawia custom. Wszystkie 3 korzenie i Menu dostępne |
| Błąd odczytu lub zapisu | Odpowiedź z sekcji 7 kontraktu; Menu/Settings pozostają dostępne tam, gdzie nie wymagają uszkodzonego odczytu. Nie uruchamiać onboardingu z powodu błędu |
| ACTIVE / SCHEDULED | Działania i postęp na Home; planowany start bez fałszywej porażki. Progress pokazuje historię i plan oddzielnie |
| PAUSED | Resume i zamrożony kalendarz na Home; historia w Progress; Jive zachowuje stan, także ukrycie. Settings nie wznawia cyklu |
| COMPLETED / ARCHIVED | Podsumowanie i dalsza decyzja na Home/Progress; archiwum w Progress do odczytu. Brak automatycznej kontynuacji lub drugiego nawyku |
| Ukryty Jive | Home nadal ma akcję wykonania/Resume według stanu; Jive wyjaśnia przyczynę i rozliczenie. Zakładki nie znikają |
| Postęp / saldo | Home: dzisiaj, tydzień, aktywne dni i bieżące saldo; Progress: kanoniczne okresy, mianownik do decyzji D07 i rewizje. Otwarcie Settings nie zmienia wybranego cyklu |

Zaleta A: więcej miejsca na trzy etykiety, jasne rozdzielenie działania / analizy / kondycji. Ryzyka: Settings słabiej odkrywalne, pojedyncza pozycja w Menu może być zbędną aktywacją, a globalny powrót do źródła zwiększa złożoność. Menu ma być widoczne na wszystkich trzech korzeniach; nie ograniczać go do Home ani do gestów. Odkrywalność wymaga weryfikacji w projektach i testach. Zmiana zatwierdzonej architektury wymaga nowej decyzji właściciela; B pozostaje odrzucone dla MVP.

Akceptacja architektury A nie zatwierdza koloru, ikon, tła ani zmian postaci. Właściwe projekty to JIV-101/103/104/106/107/108/110/113; implementacja nawigacji wyłącznie JIV-130 po spełnieniu zależności. PL/EN i dostępność pozostają warunkami akceptacji, nie gotowymi dowodami.


## Uzupełnienie kontraktu — akceptacja właściciela 2026-12-16

Źródło: Marek Janczak, czat „JIV-103 — Final product approval”, review
HOME_SPEC 7b8a7b1. Ten zapis zastępuje wcześniejsze otwarte szczegóły D04
w zakresie korekt; pozostałe historyczne decyzje i zakresy pozostają.
Dzień wznowienia aktywny: 25/60 w pauzie → 26/60 przy wznowieniu → 27/60
następnej aktywnej daty. Korekta wcześniejszych uprawnionych dat i rozliczonych
okresów dozwolona w niezakończonym cyklu, także podczas pauzy. COMPLETED/ARCHIVED
tylko do odczytu; wpisy poza granicami cyklu niedozwolone. Dopisanie przez Korektę:
jawny zapis bez dialogu; cofnięcie z potwierdzeniem. Bez zmiany punktów, RESET
lub kondycji. [HOME_SPEC](HOME_SPEC.md) zawiera 17 zatwierdzonych decyzji;
JIV-131 wdroży brakującą walidację, bez zmian kodu w tej aktualizacji.
