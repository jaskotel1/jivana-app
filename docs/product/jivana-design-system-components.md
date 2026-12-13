# JIV-101 — Specyfikacje komponentów i stanów

**APPROVED — właściciel produktu, Marek Janczak, 13 grudnia 2026 r.** [Formalna akceptacja i warunki implementacji](jivana-design-system.md#formalna-akceptacja-i-przekazanie-do-implementacji--2026-12-13) obejmują wszystkie 17 komponentów i ich stany. Wymiary w dp odnoszą się do układu, a skale w sp do tekstu. Wszystkie komponenty używają [jednego zestawu tokenów Playful Cozy](jivana-design-system.md). Właściciele ekranów dostają wspólne wzorce. Dane, uprawnienia i powrót wynikają z [kontraktu JIV-99](mvp-journey-navigation.md).

## Wspólne reguły

Margines głównej kolumny to 16 dp, odstęp między sekcjami 24 dp, odstęp między elementami karty 12 dp, a margines wewnętrzny karty 16 dp. W szerokim oknie główna kolumna ma do 600 dp i jest wycentrowana. Przy formularzu i dialogu wysokość rośnie z treścią. Obszar pomiędzy paskami przewija się. W obliczeniach wysokości trzeba uwzględnić pasek systemowy i klawiaturę, aby nie przykrywały pól ani głównego działania.

Konsekwencję stanu ogłaszaj po faktycznym wyniku. Stan wyłączony zachowuje czytelną etykietę i, jeśli przyczyna ma znaczenie, dostępny opis obok. Przycisk w trakcie zapisu zachowuje rozmiar, zmienia etykietę na status oraz blokuje drugi zapis. Semantyka zaznaczenia i skupienia jest niezależna od koloru. Przerywany lub ograniczony ruch może usunąć dekoracyjne przejścia i pulsowanie. Wbudowane animacje Jive’a zachowują obecne zachowanie.

## Przyciski i pola

| Komponent | Kompozycja i wymiar | Warianty, zachowanie i dostępność |
| --- | --- | --- |
| **PrimaryButton** | Wypełnienie `primary`, etykieta `labelLarge`. Promień 16, minimum 48 wysokości, padding 20 w poziomie i 12 w pionie. Na wąskim ekranie pełna szerokość dla głównego CTA | Domyślny, wciśnięty, fokus, wyłączony, zapis w toku. CTA Home „Wykonaj” lub „Wznów” według stanu. Po zapisanym wykonaniu stan „Wykonano” i odrębna akcja korekty. Etykieta może zawinąć się bez obcięcia |
| **SecondaryButton** | Obrys 1 dp w roli `outline`, czytelna etykieta `primary`. Te same minima dotyku i możliwość zawinięcia. Wariant tekstowy dla cofnięcia lub działania o mniejszej wadze | Domyślny, wciśnięty, fokus, wyłączony. „Anuluj”, „Zarządzaj”, „Zmień wykonanie”, „Spróbuj ponownie” lub „Wróć do nawyku”, zależnie od kontekstu. Ikona jest pomocnicza |
| **DestructiveButton** | Na liście zarządzania tekst z ikoną i nazwą. W dialogu używa wypełnienia `error` i tekstu `onError`, minimum 48 × 48 | Domyślny, fokus, wciśnięty, w toku i błąd. Archiwizacja wymaga potwierdzenia, po którym nie jest automatycznie odwracana przez Back. Etykieta o skutku, np. „Zarchiwizuj”, opisuje działanie także bez koloru |
| **TextField** | Obrys 1 dp, minimum 56 wysokości, padding 16. Zawsze dostępna etykieta, pod polem `bodyMedium` na pomoc i błąd. W fokusu obrys 2 dp | Puste, wpisane, fokus, wyłączone, błąd. Tekst błędu i oznaczenie pola są czytane przez TalkBack. Po próbie zapisu fokus trafia do pierwszego błędnego pola. Podpowiedź nie zastępuje etykiety |
| **FrequencySelector** | Grupa opcji „Codziennie / Daily” i „Cel tygodniowy / Weekly target”. Cały wiersz od 48 wysokości. Nazwa, radio i opis. Przy celu tygodniowym pole liczby 1–7 z etykietą jednostki | Wybrany, niewybrany, fokus, błąd wartości, wyłączony podczas zapisu. Widoczność celu zależy od wybranej częstotliwości. Grupę i zaznaczenie ogłasza TalkBack. Wysokość rośnie przy zawinięciu tłumaczenia |
| **ConfirmationDialog** | `surfaceContainerHigh`, promień 24, padding 24, odstęp 12. Szerokość od 280 do 480, ograniczona szerokością ekranu po odjęciu 32. Tytuł, nazwa nawyku, skutki, „Anuluj” i akcja o konkretnej nazwie | Pauza, Skip, archiwizacja i potwierdzana korekta według JIV-99. Fokus startuje na tytule, Back anuluje według kontraktu. Po zamknięciu wraca do przycisku źródłowego. Przy dużym tekście treść przewija się, a akcje układają pionowo |

## Karty, oznaczenia i nawigacja

| Komponent | Kompozycja i wymiar | Warianty, zachowanie i dostępność |
| --- | --- | --- |
| **HabitCard** | Szerokość kolumny, `surfaceContainerLowest`, promień 24, padding 16, odstęp 12. Tytuł, status, krótka informacja o dniu lub tygodniu, główne działanie i „Zarządzaj” | ACTIVE, PAUSED, SCHEDULED, COMPLETED, konflikt danych i zapis. Tylko aktywny stan z dopuszczonym wykonaniem pokazuje „Wykonaj”. Wstrzymany pokazuje „Wznów”. Pauza, Skip i archiwizacja są akcjami drugorzędnymi według walidacji domeny |
| **CycleProgressCard** | Ten sam rozmiar karty, licznik `headlineMedium` i podpis „Dzień … z 60”, pasek 8 wysokości o zaokrąglonych końcach, opis aktywnych dni. Pasek ma semantyczną wartość, podpis pozostaje czytelny bez niego | Bieżący, zaplanowany, wstrzymany, rozliczanie po 60/60 i zamknięty. W pauzie opisz zamrożenie, a przy końcu cyklu stan rozliczania do wiarygodnego wyniku. Historyczny cykl do odczytu według JIV-99 |
| **WeeklyProgressCard** | Tytuł okresu, „Wykonania 2 z 3”, etykieta „Tydzień otwarty” i osobny wiersz progu po Skip lub rozliczeniu. Wartości w `titleLarge`, tekst pomocniczy w `bodyMedium` | Otwarte `PENDING`, zamknięty pełny lub warunkowy sukces, porażka albo neutralny okres. Faktyczna liczba wykonań ma odrębną etykietę od celu i wyniku tygodnia. Otwarte 3 z 3 nie otrzymuje oznaczenia rozliczonego sukcesu ani +50 |
| **JiveConditionCard** | Karta z trzema niezależnymi wierszami: nastrój, energia, senność. Ikona 24, nazwa, słowny stan. Gdy stan jest objaśniany na Jive, przycisk „Wróć do nawyku” pozostaje na końcu sekcji | Widoczność, ukrycie F4+, ładowanie i błąd przedstawione oddzielnie. Ukrycie pokazuje powód i drogę do działania. Tekst nie zmienia kondycji w punkty, paski procentowe ani obietnicę natychmiastowego odzyskania |
| **StatusChip** | Niewielka zaokrąglona kapsuła, padding 8 w poziomie i 4 w pionie, ikona 16–20 plus etykieta `labelMedium`. Element informacyjny bez roli przycisku. Jeśli użyty jako filtr, minimum dotykowe 48 × 48 i stan wyboru | Plan, otwarte, pauza, neutralny Skip, sukces, warunkowy wynik, niepowodzenie i ukrycie. Ikona lub znak oraz etykieta rozróżniają stany. Ostrzeżenie o błędzie systemu jest odrębną rolą |
| **HabitCalendarDay** | Cel dotyku 48 × 48, data `bodyMedium`, wybrany dzień z obrysem/fokusem i lawendowym tłem. Mały znacznik obok liczby, a pod siatką tekstowa legenda. Rzeczywista data i stan są odczytywane razem | Dziś, wybrany, wykonany, bez wpisu, w pauzie, przyszły, tylko odczyt. Brak wpisu w otwartym okresie opisuj bez etykiety porażki. Neutralnego tygodniowego Skip nie przypisuj do dnia bez danych. Gdy 7 × 48 dp z marginesami nie mieści się, użyj listy dat z tymi samymi akcjami |
| **BottomNavigationBar** | Trzy równe miejsca, M3 minimum 80 wysokości ponad insetem, ikony 24 i etykiety `labelMedium`. Wybrany element ma `primaryContainer`, aktywną ikonę i semantykę wyboru | Home, Progress, Jive, z zachowaniem stosów według D08. Widoczność w szczegółach i skupionych flow wynika z wariantu A. Wysokość rośnie, jeśli etykiety trzeba zawinąć. Cele dotykowe nie nachodzą na siebie |
| **AppTopBar** | Minimum 56 wysokości poza paskiem statusu, ikona 24 i cel dotyku 48. Na trzech korzeniach widoczny opis menu, w szczegółach Up z nazwą. Tytuł `headlineSmall` albo `titleLarge` na małym ekranie | Korzeń, szczegół, menu otwarte, fokus, długa etykieta i tekst 2×. Menu stoi przed treścią w logicznej kolejności fokusu. Gdy tytuł zawija się, pasek rośnie. Settings wraca do konkretnego kontekstu otwarcia |

## Stany ekranów

| Komponent | Kompozycja i wymiar | Warianty, zachowanie i dostępność |
| --- | --- | --- |
| **LoadingState** | Etykieta `bodyLarge` i wskaźnik M3. Zachowuje położenie nagłówka i sekcji tam, gdzie jest znane. Ładowanie odczytu i zapis w toku mają odrębne komunikaty | Początkowy odczyt, odświeżanie i zapis. Stare dane mogą zostać z etykietą odświeżania. Brak 0/0, fikcyjnego salda i migającego szkieletu przy ograniczeniu ruchu |
| **EmptyState** | Ikona 24–32 jako element pomocniczy, nagłówek `titleMedium`, opis, pojedyncza akcja jeśli jest właściwa. Karta rośnie z tekstem | Brak nawyku, brak historii, brak wyników wyszukiwania. Brak historii kieruje do Home, wyszukiwarka pozostawia własny nawyk. Archiwum pozostaje dostępne, jeśli istnieje |
| **ErrorState** | Etykieta i opis w `errorContainer`, przycisk ponowienia od 48 wysokości. Błąd pola pozostaje przy polu. Strona błędu zachowuje miejsce na nagłówek i dostępne wyjścia | Błąd odczytu, zapisu, walidacji, brak uprawnień i dane nieaktualne. Ponowny odczyt przed retry niepewnego zapisu. Lokalna praca offline działa, a brak usługi dotyczy tylko zewnętrznej funkcji |

## Mapowanie na Compose do implementacji w JIV-102

| Specyfikacja | Prawdopodobny punkt integracji |
| --- | --- |
| Role i skale | Istniejące `JivanaTheme`, `MaterialTheme.colorScheme`, `MaterialTheme.typography` i `MaterialTheme.shapes`. Jeden `lightColorScheme` z jawnymi rolami. Semantyczny Success/Warning mapuje się na role kontenerów, a nie lokalne heksy na ekranie |
| Przyciski i edycja | M3 `Button`, `OutlinedButton`, `TextButton`, `OutlinedTextField`, `RadioButton`, selektor celu i `AlertDialog`. Przypisać typy akcji i stan komponentu z warstwy prezentacji |
| Karty i statusy | M3 `Card`, `Surface`, wskaźnik postępu i semantyczne wiersze. Informacyjna etykieta bez roli przycisku, interaktywny filtr z `selected` oraz etykietą |
| Nawigacja | M3 `TopAppBar`, `NavigationBar`, `NavigationBarItem` oraz menu. Insets przez elementy okna i layout aplikacji. JIV-130 realizuje zachowanie wariantu A po JIV-102 |
| Odczyt i feedback | M3 wskaźnik postępu i snackbar, spójne stany Empty/Error, akcje w warstwie prezentacji. Minimalny cel i kolejność fokusu zweryfikować w realnym drzewie semantyki |

Porównanie ekranów i scenariusze przeglądu są w [zatwierdzonym materiale przeglądowym](jivana-design-system-review.md).
