# Macierz kompletności funkcjonalnej

Baza końcowa: develop `a1d5b42`, 2026-12-10, po scaleniu JIV-79 w trakcie audytu. Zrzuty 01–47 opisują wcześniejszy `db67da7`; aktualizacja jest jawna w [raporcie głównym](current-state-audit.md). Status opisuje podany, ograniczony zakres funkcji — nie sam fakt istnienia zadania Done. Dowody UI są w [inwentarzu ekranów](screen-inventory.md), źródła w `app/src/main` i `app/src/dev`.

## Definicje

- **COMPLETE** — wskazana operacja jest dostępna i działa end-to-end w bieżącym UI.
- **DOMAIN_ONLY** — istnieje model/use case/persistencja, bez użytkowej ścieżki UI.
- **PARTIAL** — część ścieżki działa, ale krytyczny element lub uzgodnione kryterium jest niekompletne.
- **PLACEHOLDER** — prototyp, stały podgląd albo trasa z samym tytułem.
- **MISSING** — brak implementacji danego obszaru.

## Macierz

| Obszar | Status | Potwierdzone | Luka / istniejący zakres do wykorzystania |
| --- | --- | --- | --- |
| Pierwsze uruchomienie / onboarding | MISSING | Aplikacja uruchamia Home bez przewodnika | Brak zapisu ukończenia, wyjaśnienia cyklu i Jive'a; potrzebny projekt i implementacja |
| Katalog offline | PARTIAL | 4 kategorie, 16 szablonów, EN/PL, rozwijanie list | Brak filtra oraz dwóch starterów wskazanych w JIV-54; zweryfikować kryteria Done |
| Utworzenie własnego DAILY / WEEKLY_TARGET | COMPLETE | Formularz, nazwa/opis, częstotliwość, cel 1–7, data, walidacja, powrót na Home | Ulepszenie prezentacji wymaga osobnego zatwierdzonego projektu; nie przebudowywać działającej domeny |
| Jeden aktywny nawyk | COMPLETE | UI blokuje tworzenie drugiego; archiwizacja udostępnia ponowne tworzenie; domena transakcyjna | Zachować limit; JIV-52 nie jest powodem do włączania wielu nawyków |
| Zarządzanie aktywnym nawykiem | PARTIAL | Nazwa, limit, pauza, Skip, archiwizacja | Brak wykonania/korekty, edycji użytkowej i czytelnego podsumowania; JIV-85 |
| Rzeczywiste wykonanie na datę | DOMAIN_ONLY | `SetHabitCompletionUseCase`, walidacje, trwały klucz nawyk/data | Brak przycisku i wyboru daty wykonania; JIV-55 domena, JIV-85 integracja |
| Korekta wykonania | DOMAIN_ONLY | Cofnięcie, ponowienie, rewizje okresu i punktów | Brak interfejsu korekty i objaśnienia skutków; JIV-85/JIV-82 |
| Bieżący postęp tygodnia | PARTIAL | Home pokazuje licznik i próg przez panel Skip | Brak użytkowego rytmu tygodnia, zapisu wykonania i historii tygodni; JIV-85/JIV-82 |
| Licznik i granice 60 aktywnych dni | COMPLETE | Tekst dnia/końca, wspólny kalendarz i trwały cykl | COMPLETE dotyczy licznika, nie całego doświadczenia zakończenia; JIV-56 |
| Rozliczenie okresów | DOMAIN_ONLY | DAILY, tygodnie częściowe, neutralne okresy, wyniki i rewizje | UI pokazuje jedynie bieżący/ostatni wynik w panelu Skip; brak pełnego przeglądu JIV-82 |
| Kalendarz | MISSING | Istnieją daty domenowe | Brak trasy i widoku; JIV-82 |
| Historia / archiwum użytkownika | DOMAIN_ONLY | Wpisy i źródłowa historia pozostają po archiwizacji | Brak możliwości przeglądania w aplikacji; JIV-82 |
| Statystyki skuteczności | MISSING | Surowe okresy pozwalają je policzyć | Brak użytkowego agregatu i jawnego mianownika; JIV-82/JIV-80 |
| Punkty cyklu i historia rejestru | DOMAIN_ONLY | AWARD/ADJUSTMENT/RESET, +10/+50, odczyt salda, audyt | Brak salda i historii w UI; JIV-76 → JIV-85/JIV-82 |
| Pause / Resume — podstawowa operacja | COMPLETE | Potwierdzenie, zapis, aktywna pauza, wznowienie, pozostały limit 2 | Czytelność pełnego dnia pauzy i numeracji wymaga dopracowania w JIV-85; nie zmieniać kalendarza |
| Neutralny Skip i cofnięcie | COMPLETE | Potwierdzenie, limit 3 jednostek, obniżony próg i cofnięcie | Należy uprościć tekst oraz hierarchię CTA; nie tworzyć kolejnej implementacji Skip |
| Archiwizacja | COMPLETE | Potwierdzenie, usunięcie z aktywnego Home, ponowne tworzenie | Odczyt archiwum nadal DOMAIN_ONLY; JIV-52/JIV-82 |
| Zakończenie cyklu jako doświadczenie | PARTIAL | Model COMPLETED i tekst stanu | Brak podsumowania, oceny i decyzji co dalej; JIV-80 |
| Rozpoczęcie następnego cyklu | MISSING | `startFirstCycle` nie tworzy drugiego cyklu istniejącego nawyku | Unikalność `habitId` w cyklach wymaga świadomego rozszerzenia w JIV-80, bez kasowania historii |
| Nastrój Jive'a | PARTIAL — integracja gotowa, UX niepełny | Scalony JIV-79: 7 stanów, pułapy F1–F3, najgorszy cykl, deterministyczna stopniowa odbudowa po zamkniętym FULL_SUCCESS | Brak użytkowych wyjaśnień i akcji wykonania/korekty; nie tworzyć ponownie adaptera |
| Energia | COMPLETE — scoring/renderer | 4 stany, zachowane reguły regeneracji; atomowy snapshot uwzględnia rzeczywistą aktywność WEEKLY_TARGET | Czytelne wyjaśnienia w planowanym Jive; brak zgody na zmianę progów |
| Senność | COMPLETE — scoring/renderer | 4 stany, niezależne reguły, oczy/ruch; aktualny snapshot pomija obowiązki pauzy i nie tworzy aktywności z wyniku tygodnia | Pełny odbiór doświadczenia nadal wymaga użytkowych akcji i QA |
| Ukrycie i powrót | PARTIAL — integracja UI gotowa | JIV-78/79 wyliczają flagę; Home usuwa Canvas i pokazuje komunikat PL/EN; testy obejmują powrót i korekty | Brak dopracowanego otoczenia/objaśnienia; FULL_SUCCESS nie da się wpisać w bieżącym UI. UI wykonania nadal JIV-85 |
| Animacje i reakcje renderera | COMPLETE | Idle, Happy, Walking, Sad; przejścia; sygnał po nowym zapisie; lifecycle/reduced motion | Reakcja konsumencka jest niedostępna bez UI wykonania. Nie oznacza to ukończenia pętli nawyku |
| Motywacja i komunikaty | MISSING | Brak katalogu wiadomości oraz oceny ryzyka | Istnieją JIV-81/JIV-83; nie tworzyć kopii |
| Garderoba | PLACEHOLDER | DEV Playground: Default, Hoodie, Sport | Brak ekwipunku, zapisu i użytkowej garderoby; zakres Post-MVP, wymaga decyzji |
| Personalizacja otoczenia | MISSING | Jednolity kolor tła / paleta Canvas | JIV-92 istnieje w Post-MVP; nie promować automatycznie |
| Nagrody | MISSING | Punkty cyklu istnieją jako niezależny rejestr | Punkty nie są sklepem ani walutą; JIV-89 pozostaje Post-MVP |
| Osiągnięcia | MISSING | Brak modeli, reguł i trwałego zapisu | Najpierw zatwierdzić reguły i projekt; zachować historię przy F3 |
| Powiadomienia | MISSING | Brak harmonogramowania, kanałów i preferencji | JIV-84 już pokrywa przypomnienia, limity, pauzę, uprawnienia i strefę |
| Profil | MISSING | Nie ma trasy ani danych profilu użytkowego | Najpierw projekt lokalnego Profile, bez zakładania konta |
| Ustawienia | PLACEHOLDER | Trasa Settings z samym tytułem, bez normalnego wejścia | Brak języka, motywu, preferencji i informacji o aplikacji |
| PL/EN | PARTIAL | Zasoby EN/PL oraz systemowa lokalizacja | Brak preferencji w aplikacji, pełnej weryfikacji tekstów i odmiany liczebników |
| Dark Mode | MISSING | Tylko `lightColorScheme` | Projekt i implementacja motywów, nie sama zmiana koloru systemu |
| Premium i reklamy | MISSING | Brak Billing/Ads integracji w zależnościach aplikacji | Istnieją JIV-51/JIV-53; potwierdzić ekspozycję w nowym układzie, nie tworzyć nowej ekonomii |
| Konto / synchronizacja / rankingi | MISSING | Aplikacja lokalna, brak tych ścieżek | JIV-88/JIV-90/JIV-91/JIV-93/JIV-94 pozostają Post-MVP |

## Wnioski dla backlogu

**P0:** zatwierdzić kompletną ścieżkę i nawigację, komponenty stanów i Home, a następnie podłączyć wykonanie/korektę przez JIV-85. Nie rozpoczynać od nowej garderoby, sklepu ani generowania innego Jive'a.

**P1:** Progress/historia, domknięcie cyklu, onboarding, wyjaśnienie kondycji, Profile/Settings, wizualna spójność i dopuszczone osiągnięcia. Realizować istniejące JIV-80/81/82/83/84/85/87 oraz oddzielne zadania projektowe z bramką akceptacji.

**P2:** dodatkowe ilustracje i ikony, benchmarki i materiały wydawnicze — po potwierdzeniu zakresu oraz gotowych ekranach. Rozbudowana personalizacja pozostaje P3/Post-MVP.

Szczegółowe priorytety, identyfikatory i rzeczywiste zależności znajdują się w [mapowaniu Linear](linear-backlog-mapping.md). Ten dokument nie zmienia zatwierdzonych limitów, nagród, zasad porażek ani granic 60 aktywnych dni.
