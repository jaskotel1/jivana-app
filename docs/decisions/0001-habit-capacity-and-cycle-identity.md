# ADR 0001 — Trwałe miejsca na nawyki i tożsamość cyklu

**Status: zaakceptowana decyzja właściciela po audycie wpływu.** Implementację śledzi [JIV-88](https://linear.app/jivana/issue/JIV-88). [JIV-107](https://linear.app/jivana/issue/JIV-107) zatwierdza szczegółowy kontrakt zakończenia i kontynuacji cyklu.

## Kontekst

Room v9 ma listę nawyków, transakcyjny limit jednego aktywnego rekordu i unikalny indeks habit_cycles.habitId. Historię wykonań identyfikuje para nawyk i data. Pauzy, limity, wyniki, rewizje, saldo i efekty porażki są identyfikowane przez cykl. Wielokrotne użycie jednego nawyku wymaga zachowania identyfikatorów i rozłącznych cykli.

## Decyzja

- Profile otrzymują jedno miejsce startowe. Centralna, walidowana polityka domenowa opisuje liczbę startową, maksymalny limit, liczbę aktywnych dni na próg i przyrost. Wartości początkowe to odpowiednio 1, 5, 60 i 1. Rozpoczęty próg przechowuje zastosowaną wersję odstępu i przyrostu.
- Data profilu jest aktywna, jeśli należy do kalendarza co najmniej jednego cyklu. Liczyć unikalne zamknięte daty lokalne, najwyżej raz. Dodatkowy próg skuteczności, wynik okresu, Skip, liczba wykonań i liczba równoległych cykli nie wpływają na przyznanie. Źródłem dni jest [kalendarz cyklu](../product/JIVANA_MVP_EXPANSION_SPEC.md#globalny-licznik-dat).
- Zapis kwalifikujących się dat ma unikalny klucz profilu i daty, kursor zamkniętej daty i trwałe przyznania z kluczem profilu i numeru progu. Rozliczenie kursora, dat i progów ma jeden skutek transakcyjny. Dodawanie nawyku korzysta z aktualnego przydziału przy zapisie i zachowuje idempotencję istniejącego tokenu.
- Niezarchiwizowany nawyk zajmuje miejsce od utworzenia. Archiwizacja zwalnia zajętość. Grant pozostaje po pauzie, porażce, zakończeniu, archiwizacji, restarcie i obniżeniu limitu. Przy podniesieniu limitu ponad dotychczasowe maksimum nowy próg zaczyna się od wejścia konfiguracji. Łączna liczba aktywnych dni dalej rośnie po osiągnięciu limitu.
- Zachować wiele kolejnych cykli przypisanych do habitId i maksymalnie jeden bieżący, niezakończony cykl na nawyk. Cykl ma własne cycleId, harmonogram obowiązujący w jego przedziale, punkty i snapshot Pause/Skip. Kontynuacja po finalnym rozliczeniu JIV-57 jest jawnym żądaniem i tworzy nowy cykl z nowym saldem. Operacje sprawdzają docelowy cycleId i granice dat w tej samej transakcji co zapis.
- Powiązać historyczne dane z jednoznacznymi, rozłącznymi przedziałami cyklu. Przejrzeć odczyt cyklu po habitId, łączenie pauz i Skip z datą w HabitHistoryDao, archiwizację oraz zakres materializacji harmonogramu. Gdy para habitId i data identyfikuje wykonanie jednoznacznie, można zachować istniejące klucze wykonań. Dane zamkniętych cykli pozostają dostępne do odczytu.

## Migracja i niezmienniki

Zarejestrować niedestrukcyjną migrację z v9 na kolejną wersję schematu oraz zachować ścieżki ze wspieranych starszych wersji. Zachować identyfikatory, lokalne daty, szereg pauz, harmonogramy i wykonania, rewizje wyników, ledger punktów z epokami i zapisanymi RESET, efekty recovery oraz wcześniejsze snapshoty Pause/Skip. Starsze cykle z migrowanymi wartościami 3/2 zachowują przydzielony snapshot. Harmonogram zakończonego cyklu musi być odtwarzalny mimo późniejszej konfiguracji.

Jednorazowo przeliczyć sumę unikalnych zamkniętych dat z wiarygodnych zapisanych kalendarzy, również archiwalnych, z ich rzeczywistą granicą końca. Przyznać wyliczone progi do limitu i zachować resztę rozpoczętego progu. Starsza historia bez wiarygodnych granic zostaje zachowana bez odgadywania dat do backfillu. Jeśli stary profil już ma więcej niezarchiwizowanych nawyków niż przyznanych miejsc, zachować wszystkie i blokować tworzenie do pojawienia się wolnego miejsca. ID, klucze obce i historia muszą przejść sprawdzenie po ponowieniu migracji i ponownym otwarciu bazy.

## Weryfikacja

JIV-88 sprawdza niedestrukcyjną migrację, granice 59/60/61, nakładanie cykli, pauzy otwarte i zakończone, nadrabianie offline, strefę, cofnięcie zegara, zmianę polityki i współbieżne zajęcie ostatniego miejsca. JIV-80/85 sprawdzają ponowienie kontynuacji, akcję ze starszego cycleId, dwie różne polityki cyklu i izolację JIV-131/132. Zakres podlega [Risk-Based Testing](../development/testing-strategy.md).
