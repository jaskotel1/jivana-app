# DEV Test Lab (JIV-137)

## Uruchomienie w Android Studio

1. Otwórz katalog główny Jivany. Zsynchronizuj Gradle z JDK 17+ i zainstaluj SDK wskazane w [instrukcji projektu](setup.md).
2. W **Build Variants** ustaw `app → devDebug`. Wybierz emulator lub urządzenie testowe, najlepiej API 35, i uruchom konfigurację **app**.
3. Na Home przewiń do przycisków developerskich pod obsługą nawyku. Wybierz **DEV Test Lab**. Panel pokaże **Zwykłe dane DEV**.
4. Wybierz **Wejdź do LAB**, potwierdź i naciśnij **Zamknij aplikację**. Uruchom Jivanę ponownie z launchera lub Android Studio. Otwórz panel i sprawdź etykietę **Izolowane dane LAB**.
5. Wybierz scenariusz, naciśnij **Przygotuj scenariusz** i potwierdź zastąpienie zawartości LAB. Włącz **Stan rozliczeń**, aby zobaczyć zamknięte okresy, salda, stan profilu i potwierdzony RETURN.

Każde przygotowanie odtwarza dane od początku w strefie Europe/Warsaw, o 09:00 czasu lokalnego. Nazwy, daty, harmonogramy, wyniki, limity i progi są powtarzalne. Cykle posługują się tożsamościami wygenerowanymi przez zwykły zapis domenowy. Wspólne reguły zapisują wyniki scenariuszy w Room. W trakcie przygotowania lub rozliczania panel blokuje akcje i pokazuje postęp. Po błędzie można ponowić operację.

Scenariusz tworzy nawyki, przechodzi przez kalendarz i wywołuje istniejące operacje. Metadane scenariusza i zegar zapisują się atomowo z rozliczeniem w osobnej bazie wewnątrz katalogu `no_backup`. Proces uruchomiony z danymi LAB nie inicjuje Firebase. Aktualna aplikacja nie uruchamia synchronizacji danych nawyków. Gdy pojawi się synchronizacja, proces LAB musi pozostać wyłączony z jej mechanizmów.

## Czas, restart i dane

**Warunki początkowe**

Aktywne LAB z dowolnym scenariuszem i otwartym panelem.

**Kroki**

1. Ustaw datę i godzinę poza północą. Przesuń czas o +1, +7, +30 i +60 dni, odczytując datę i stan rozliczeń po zakończeniu każdej operacji.
2. Zamknij proces przez Force stop i ponownie uruchom Jivanę. Sprawdź najpierw Home, potem panel.
3. Cofnij datę przez **Ustaw datę i godzinę**. Sprawdź zapisane rozliczenia i liczbę RESET.
4. Wybierz **Przywróć czas urządzenia** i potwierdź. Następnie anuluj **Resetuj dane LAB**, otwórz go ponownie i potwierdź.
5. Użyj **Wyjdź z LAB**, zamknij aplikację i uruchom ją ponownie.

**Oczekiwany rezultat**

Skoki dotyczą lokalnych dni. Zegar symulowany zatrzymuje się na wybranym czasie, a rozliczenie i odświeżenie następują w tej samej sesji. Przy zmianie czasu letniego godzina z luki przechodzi o długość luki do przodu, a dla godziny powtórzonej wybierany jest wcześniejszy offset. Po zimnym starcie zegar jest przywrócony przed pierwszym odczytem i rozliczeniem. Cofnięcie zachowuje zatwierdzoną historię. Powrót do czasu urządzenia nadal pokazuje **Izolowane dane LAB** i zachowuje dane. Anulowany reset niczego nie usuwa. Potwierdzony reset czyści nawyki, cykle, historię, punkty, miejsca profilu i metadane scenariusza wyłącznie w LAB. Wyjście przełącza bazę dopiero po nowym starcie i przywraca normalne dane DEV.

## DAILY · dni 59/60/61

**Warunki początkowe**

Scenariusz **DAILY · dni 59/60/61**, 3 marca 2027, dzień 59, przygotowany nawyk A.

**Kroki**

1. W **Stanie rozliczeń** wybierz **Wykonaj dzisiaj**. Przesuń +1 dzień, wykonaj nawyk ponownie i sprawdź dzień 60.
2. Przesuń +1 dzień. Odczytaj zamknięty okres, punkty, pojemność i finalizację.
3. Wybierz **Rozpocznij kolejny cykl** w odczycie LAB. Porównaj stan nowego cyklu z zakończonym.
4. Przygotuj ponownie ten sam scenariusz. Porównaj datę, saldo i dzień cyklu ze stanem początkowym.

**Oczekiwany rezultat**

Pełny sukces nalicza +10 dopiero po zamknięciu dnia. Dzień 60 widoczny jest jeszcze przed finalizacją. W dniu 61 poprzedni cykl ma saldo końcowe i profil ma 60 zamkniętych dat kwalifikujących. Nowy cykl ma własne saldo 0 i należy do tego samego nawyku.

## WEEKLY_TARGET · ostatni tydzień

**Warunki początkowe**

Scenariusz **WEEKLY_TARGET · ostatni tydzień**, 3 marca 2027, nawyk A z celem 3.

**Kroki**

1. Zapisz wykonanie w dniu 59 oraz w dniu 60, przesuwając zegar co jeden dzień.
2. Przesuń o kolejny dzień. Sprawdź wynik skróconego tygodnia i saldo końcowe.
3. Przygotuj ponownie scenariusz. Porównaj skok +7 z siedmioma skokami +1 od tego samego stanu i bez dodatkowych wykonań.

**Oczekiwany rezultat**

Otwarty okres nie nalicza nagrody. Pełny sukces ostatniego skróconego okresu dodaje +50 według zapisanego celu. Przy identycznych wejściach obie ścieżki skoku dają te same zamknięte okresy i saldo.

## Odblokowanie miejsca i równoległe cykle

**Warunki początkowe**

Scenariusz **Odblokowanie miejsca**, 4 marca 2027, dzień 60, jeden zajęty slot.

**Kroki**

1. Sprawdź, że **Utwórz nawyk B** jest niedostępne. Przesuń +1 dzień, odczytaj nowe miejsce, utwórz B i rozpocznij następny cykl A.
2. Przygotuj **Równoległe cykle · Pause / Resume / Skip**. Wykonaj nawyk w jednej karcie LAB i sprawdź drugą. W kolejnym dniu wstrzymaj jeden cykl i odczytaj profil po zamknięciu daty.
3. Wstrzymaj oba cykle w innym dniu, zamknij tę datę i wznów je osobno. Na niezaliczonym aktywnym dniu A użyj **Pomiń**. Sprawdź rozliczenie po +1 dniu i cofnięcie pominięcia, jeśli okres pozostaje dostępny do korekty.

**Oczekiwany rezultat**

B korzysta z miejsca uzyskanego po 60 rzeczywistych zamkniętych datach. Salda, harmonogramy i akcje są osobne dla A i B. Profil liczy wspólną aktywną datę raz, a pełną pauzę pomija. Wznowienie przywraca liczenie aktywnych dni. Neutralny Skip w DAILY nie daje punktów i korzysta z zapisanej puli cyklu.

## Punkty · RESET · HIDDEN · RETURN

**Warunki początkowe**

Scenariusz **Punkty · RESET · HIDDEN · RETURN**, 7 marca 2027, cykle A oraz B z dodatnim saldem.

**Kroki**

1. Przesuń dzień kolejno do 9 marca. Sprawdź po rozliczeniu F3 salda i liczbę RESET w obu cyklach.
2. Przesuń do 11 marca. Wykonaj A w tym dniu i przesuń +1 dzień.
3. Wykonaj B 12 marca, przesuń +1 dzień, odczytaj dowód RETURN. Otwórz panel ponownie i wykonaj zimny restart procesu.
4. Przygotuj scenariusz ponownie. Wybierz **Resetuj punkty cyklu** w A i porównaj saldo z B.

**Oczekiwany rezultat**

F3 zapisuje jeden RESET dla A i nie zmienia salda B. Od F4 seria zamkniętych porażek powoduje HIDDEN. Sukces A nie przywraca widoczności, kiedy B wciąż ją blokuje. Zamknięty sukces B przywraca Jive’a i ma jednoznaczny dowód RETURN. Po ponownym wejściu widoczny może być zapisany dowód, a świeży RETURN nie odtwarza się. Jawny RESET dotyczy tylko wybranego cyklu.

## Motywacja JIV-81

1. Przygotuj **Motywacja · DAILY i sobota 0/3** i otwórz **Stan rozliczeń**. O 17:59 DAILY ma CALM, a weekly ma ALARM przy dwóch okazjach do końca okresu. Sprawdź osobne identyfikatory, wykonalność pełnego celu i progu oraz kwalifikację do ponaglenia.
2. Ustaw 18:00, potem 22:00 tej samej daty. DAILY przechodzi w WATCHFUL i PUSHY. Wynik weekly pozostaje ALARM. Wstrzymaj DAILY, następnie zapisz jeden Skip w weekly. DAILY pokazuje PAUSED, a weekly przechodzi w PUSHY z osiągalnym progiem 2 i pełnym celem 3 poza zasięgiem.
3. Przygotuj **Motywacja · DAILY i środa 3/3**. Weekly pokazuje TARGET_REACHED i brak ponaglenia. Okres nadal jest otwarty. Porównaj to z neutralnym statusem po Skip. Sprawdź, że zmiana widoczności w scenariuszu RESET / HIDDEN / RETURN jest osobnym odczytem.
4. Z istniejących scenariuszy dni 59/60/61 i końca tygodnia odczytaj diagnostykę w ostatnim dniu oraz po rozliczeniu. Po cofnięciu daty do zamkniętego okresu nie pojawia się ponaglenie. W trybie czasu urządzenia otwarty panel odświeża diagnostykę po granicy czasowej.

## Podgląd katalogu JIV-83

Otwórz **Podgląd komunikatów Jive’a** w izolowanej sesji LAB. Wybierz bieżący snapshot i nawyk, aby porównać odczyt z intensywnością JIV-81. W trybie demonstracyjnym wybierz klucz, przewiń warianty i porównaj tekst zastępczy. Przełączenie PL/EN zachowuje identyfikator wariantu. Demonstracyjny RETURN pokazuje tekst bez zmiany widoczności ani zapisu zdarzenia. Podgląd nie korzysta z historii wariantów zwykłej sesji.

## Odbiór UI po integracji

W bazie z JIV-88 dostępne są odczyty i operacje LAB dla wielu nawyków. Zwykłe tworzenie kolejnych nawyków, selektor Home, przyznanie miejsca w UI i jeden dymek RETURN w tej samej wizycie wymagają [JIV-85 Stage 2](https://linear.app/jivana/issue/JIV-85). Po integracji powtórz powyższe przypadki w zwykłym Home, uwzględniając odtworzenie wyboru, akcje po `habitId/cycleId` i RETURN połączony z finalizacją 60/60. Po ponownym przygotowaniu scenariusza RETURN rozpocznij nową wizytę na Home, aby ustalić punkt odniesienia dla świeżego dowodu. Odbiór kontynuacji z normalnego Home wymaga [JIV-80](https://linear.app/jivana/issue/JIV-80).

Nowe scenariusze dopisz do katalogu w `src/devDebug` z własnym stabilnym kluczem, zapisaną datą startową i sekwencją wywołań publicznych operacji. Po dodaniu współdzielonych modułów można użyć tej samej ścieżki dla odznak, Jive Coins, sklepu, pokojów i wakacji.
