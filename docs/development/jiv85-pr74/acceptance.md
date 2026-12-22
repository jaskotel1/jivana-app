# Odbiór JIV-85 Stage 2 · PR 2

**Motorola Edge 60 Pro** · zaktualizuj Jivanę `devDebug` według [instrukcji instalacji z zachowaniem danych](../setup.md#podpis-aktualizacji-na-motoroli). Na Home otwórz **DEV Test Lab → Wejdź do LAB**, zatwierdź i uruchom aplikację ponownie. Zweryfikuj etykietę **Izolowane dane LAB**. Przygotowanie scenariusza zastępuje dane tej sesji LAB. Zwykłe dane DEV są dostępne po wyjściu.

| Sprawdzenie | Kroki i oczekiwany wynik |
| --- | --- |
| DAILY i komunikat po zapisie | Przygotuj **DAILY · dni 59/60/61**, wróć na Home, dotknij koła wykonania. Jest jedna chmurka, stan „Wykonano dzisiaj” i pojedynczy zapis. Wejście na inną zakładkę i powrót pokazują bieżący stan. |
| Motywacja WEEKLY_TARGET | Użyj **WEEKLY_TARGET · ostatni tydzień**, a zależność od czasu i progu sprawdź w scenariuszach **Motywacja · DAILY i sobota 0/3** oraz **Motywacja · DAILY i środa 3/3**. Przełączaj A/B na Home, porównuj chmurkę z odczytem ryzyka w LAB. Osiągnięcie otwartego progu i zamknięty wynik mają różne znaczenie. |
| Globalny HIDDEN | Przygotuj **Punkty · RESET · HIDDEN · RETURN** i użyj cztery razy przycisku **+1 dzień na Home (LAB)** na dole Home. Oba nawyki ukrywają Jive’a. Zapisz wykonanie A na Home i przesuń czas z tego samego przycisku o dzień. Po rozliczeniu A postać pozostaje ukryta wskutek stanu B. W HIDDEN + PAUSED sprawdź jedną chmurkę bez ogonka oraz dostępność „Wznów”. |
| RETURN w zwykłym Home | Wybierz B, wykonaj go i użyj **+1 dzień na Home (LAB)**. Przewiń do pokoju w tej samej wizycie. Oczekuj jednego RETURN, następnie zwykłego stanu po wybraniu innej zakładki i powrocie. Sprawdź również ponowny start aplikacji. |
| RETURN i koniec cyklu | Przygotuj **RETURN i koniec cyklu · dzień 60**, zapisz dzień 60 i użyj **+1 dzień na Home (LAB)**. Karta powinna pokazać „Cykl zakończony”, 60/60 i saldo. Chmurka w tej samej wizycie pokazuje RETURN. |
| RETURN tygodniowy | Przygotuj **RETURN · cztery nieudane tygodnie**. Zapisz trzy wykonania w trzech kolejnych datach, przesuwając czas przez **+1 dzień na Home (LAB)**. Jive pozostaje ukryty po otwartym 3/3. Przejdź do następnego poniedziałku na Home i sprawdź RETURN po rozliczeniu. |
| Faktyczny grant i dodanie nawyku | Przygotuj **Odblokowanie miejsca**, sprawdź brak komunikatu przed progiem, dodaj 1 dzień i przewiń Home do pojemności. Powinna pojawić się pojedyncza informacja o nowym miejscu. Wróć po opuszczeniu Home lub restarcie i potwierdź, że widać aktualne miejsca bez powtórki grantu. Dodaj nawyk przez zwykły przycisk **Dodaj kolejny nawyk**. Po zajęciu miejsc karta wyjaśnia blokadę. |
| Wiele cykli | Po utworzeniu B przełączaj nawyki. Porównaj stan cykli, punkty i wykonania. Zamknij aplikację i potwierdź ostatni wybór po restarcie. Zarchiwizowanie wybranego nawyku ma zachować historię i wybrać następny dostępny nawyk. |
| Dostępność | Sprawdź PL i EN, standardowy rozmiar oraz duży tekst. Jeśli pełna chmurka nie mieści się w bezpiecznym obszarze, cały tekst występuje raz pod pokojem. Sprawdź przewijanie, odnośnik **O kondycji**, kontrast oraz odczyt TalkBack. Na znanym punkcie JIV-117 przy 320 dp i 200% zweryfikuj też zawijanie etykiet dolnego paska. |

Po sprawdzeniu wybierz **Wyjdź z LAB**, zamknij aplikację i uruchom ją ponownie. W DEV Test Lab oczekiwane są **Zwykłe dane DEV** i **Czas urządzenia**.

PR 2 obejmuje integrację Home. Docelowy ekran zakładki Jive należy do JIV-111, kontynuacja i podsumowanie cyklu do JIV-80, a dopracowanie UI/UX Home do JIV-138.


## Zrzuty z emulatora API 35

- [DAILY](pl-daily.png) i [po wykonaniu](pl-daily-saved.png)
- [WEEKLY_TARGET](pl-weekly-target.png)
- [Globalny HIDDEN przy dwóch cyklach](pl-hidden-two-cycles.png)
- [RETURN po rozliczeniu tygodnia](pl-return-weekly.png) i [zwykły stan po zimnym starcie](pl-weekly-after-restart.png)
- [RETURN z ukończonym cyklem 60/60](pl-return-completed.png)
- [Potwierdzony grant](pl-grant.png) i [wybrany drugi nawyk po utworzeniu](pl-multi.png)
- Fallback 320 dp / 200% w [PL](pl-320-hidden-paused-fallback.png) i [EN](en-320-hidden-paused-fallback.png)
- Szerokie okno przy trybie nocnym systemu [wyłączonym](en-wide-night-no-daily.png) i [włączonym](en-wide-night-yes-daily.png)

Weryfikacja `8c2e6b7` na emulatorze API 35 zakończyła się wynikiem 195/195 w pełnej regresji devDebug. Przeszło także 478 testów JVM. Odbiór tego buildu na Motoroli pozostaje otwarty.
