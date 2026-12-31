# JIV-120 — decyzje właściciela i referencje graficzne

Właściciel zaakceptował listę wszystkich 23 odznak oraz wygląd czterech plansz graficznych. Plansze są referencjami zaakceptowanej koncepcji, nie gotowymi assetami produkcyjnymi. Piąta plansza pokazuje wcześniejszy przykładowy ekran siedmiu odznak; zaktualizować do 23 odznak, zachowując układ gabloty. Nie kopiować typografii z podpisów na planszach do UI: obowiązuje istniejący Design System.

## Pełna lista

| Kategoria | Nazwa PL | Warunek | Poziom |
|---|---|---|---|
| Aktywność | Pierwszy krok | Pierwsze poprawne wykonanie | brązowy |
| Aktywność | 7 aktywnych dni | 7 różnych dat z wykonaniem | srebrny |
| Aktywność | 14 aktywnych dni | 14 różnych dat z wykonaniem | złoty |
| Aktywność | 30 aktywnych dni | 30 różnych dat z wykonaniem | platynowy |
| Aktywność | 60 aktywnych dni | 60 różnych dat z wykonaniem | platynowy |
| Aktywność | 90 aktywnych dni | 90 różnych dat z wykonaniem | kryształowy |
| Aktywność | 180 aktywnych dni | 180 różnych dat z wykonaniem | kryształowy |
| Aktywność | 365 aktywnych dni | 365 różnych dat z wykonaniem | legendarny |
| Regularność | Rytm dnia | 7 FULL_SUCCESS dni w serii danego cyklu | srebrny |
| Regularność | Rytm tygodnia | 3 FULL_SUCCESS tygodnie w serii danego cyklu | złoty |
| Regularność | Mistrz codzienności | 30 FULL_SUCCESS dni w serii danego cyklu | platynowy |
| Regularność | Mistrz tygodnia | 8 FULL_SUCCESS tygodni w serii danego cyklu | kryształowy |
| Wytrwałość | Domknięty cykl | Pierwszy ukończony 60-dniowy cykl konkretnego nawyku | złoty |
| Wytrwałość | Drugi rozdział | Pierwsze wykonanie w kolejnym cyklu tego samego nawyku | srebrny |
| Wytrwałość | Żelazna wytrwałość | 2 sfinalizowane kwalifikujące się cykle tego samego nawyku (120 dni cyklu) | platynowy |
| Wytrwałość | Siła przyzwyczajenia | 3 sfinalizowane kwalifikujące się cykle tego samego nawyku (180 dni cyklu) | kryształowy |
| Wytrwałość | Styl życia | 6 sfinalizowanych kwalifikujących się cykli tego samego nawyku (360 dni cyklu) | legendarny |
| Kolejne nawyki | Nowe wyzwanie | Pierwsze poprawne wykonanie drugiego nawyku przy równoległej aktywności pierwszego | brązowy |
| Kolejne nawyki | Podwójna motywacja | Pomyślnie rozliczony wspólny tydzień dwóch nawyków | srebrny |
| Kolejne nawyki | Mistrz równowagi | Seria 3 pomyślnie rozliczonych wspólnych tygodni tej samej pary nawyków | złoty |
| Kolejne nawyki | Siła trzech | Pomyślnie rozliczony wspólny tydzień trzech nawyków | platynowy |
| Kolejne nawyki | Harmonia | Pomyślnie rozliczony wspólny tydzień czterech nawyków | kryształowy |
| Kolejne nawyki | Mistrz nawyków | Pomyślnie rozliczony wspólny tydzień pięciu nawyków | legendarny |

### Zasady
- Profilowe dni aktywności to unikatowe lokalne daty z rzeczywistym, poprawnym wykonaniem, nie samo upłynięcie czasu; przy kilku nawykach ta sama data liczy się raz. Nie trzeba zachowywać ciągłości. Pojemność nawyków według JIV-88 pozostaje bez zmian.
- Zachować reguły aktualnej specyfikacji dotyczące DAILY, WEEKLY_TARGET, danych legacy, kanonicznych rozliczeń, korekt, antyduplikacji i reguły neutralności Pause/Skip/CONDITIONAL_SUCCESS: neutralne okresy nie dodają wygranej do serii, ale jej nie przerywają; porażka ją przerywa.
- Każdy cykl liczony w progach wytrwałości musi być sfinalizowany i zawierać co najmniej jedno rzeczywiste poprawne wykonanie. Cykl przerwany nie jest liczony. Progi dotyczą dni cyklu, nie liczby wykonanych dni. Zachować identyfikatory habitId/cycleId, nie sumować cykli różnych nawyków.
- Doprecyzować w raporcie różnicę między wcześniejszym zapisem odznaki Domknięty cykl per cykl a najnowszym zatwierdzonym warunkiem pierwszego ukończonego cyklu danego nawyku. Nie zmieniać bez uzasadnienia tożsamości odznak i zachowania kolekcji. Osiągnięcia per nawyk mogą wystąpić dla wielu różnych habitId; w siatce grupować wpisy (np. Rytm dnia ×3).
- Dla osiągnięć wielu nawyków audytować wykonalność wspólnego tygodnia pon.–niedz., mieszanych harmonogramów, okresów częściowych, neutralnych, zmiany składu aktywnych nawyków, przejść między cyklami, archiwizacji i korekt. Wymagać rzeczywistego wykonania i pełnego sukcesu odpowiednich zamkniętych okresów każdego kwalifikującego się nawyku. Ta sama para nawyków dla 3-tygodniowej serii. Jeśli kontrakt wymaga nowej decyzji produktowej, wypisać opcje do akceptacji właściciela zamiast zgadywać.
- Zachować 48 h stabilizacji i weryfikację kandydatów przed przyznaniem; finalizacja read-only daje odznakę natychmiast zgodnie ze specyfikacją. Natychmiastowy feedback dla kandydata, bez udawania trwałego przyznania. Przyznane odznaki pozostają w kolekcji po korektach i porażkach. Nie zmieniać punktów, kondycji Jive'a, limitów ani reguł domeny.
- Odznaki za różnorodność kategorii, sezonowe wyzwania i specjalne trofea Jive'a: po MVP.

## UI i grafiki
- Kolekcja z Jive, także gdy jest ukryty, bez nowej zakładki. Sekcje: Oczekują na potwierdzenie → Zdobyte → Do zdobycia. Zdobyte w dwukolumnowej gablocie, grupowanie powtarzalnych wpisów; dla 320 dp/200% dopuszczalny czytelny układ adaptacyjny. Zapewnić sensowne grupowanie/nawigację 23 typów oraz dostęp do szczegółów i postępu.
- Zachować zaakceptowane referencje: głębia 2.5D, metaliczne brąz/srebro/złoto/platyna, nasycone emalie, kryształy i rosnący prestiż. Nie zastępować prostymi ikonami. Nie zmieniać sylwetek i podstawowych symboli. W JIV-121 przygotować 23 osobne assety bez podpisów i z przezroczystym tłem; wspólne w PL/EN, nazwy w zasobach tekstowych; testy czytelności, jakości, marginesów, rozmiaru i wydajności przed integracją.
- Zaktualizować makiety PL/EN z istniejącym Playful Cozy, standard 411 dp/100%, 320 dp/100% i 200%; pokazać gablotę, stany puste/zablokowane/oczekujące/zdobyte, szczegóły i obsługę większej kolekcji. Plansza 05 to kierunek, nie gotowy render.

## Celebracja (nowe zadanie)
Osobna story w Linear, jeżeli równoważne zadanie jeszcze nie istnieje, związana z JIV-121 i JIV-122. Zaprojektować animację trwałego przyznania odznaki, ok. 3 s, z delikatnym przyciemnieniem tła, skalowaniem/obrotem medalu, metalicznym refleksem, iskrami/konfetti i komunikatem „Nowe osiągnięcie!”; „Super!” i „Zobacz kolekcję”; mocniejszy wariant legendarny. Compose z osobnych assetów, bez osobnego filmu na medal. Pomijalna, nieblokująca, respektująca ograniczenie animacji, dostępna PL/EN. Nie wywoływać pełnej celebracji dla kandydata w 48 h stabilizacji ani przy cichym backfillu; zapobiec ponownemu odtwarzaniu przy restarcie i obrocie; doprecyzować kolejkę dla kilku przyznanych odznak. Nie implementować w JIV-120.

## Handoff JIV-120 / PR #89
Uaktualnić istniejący Draft PR #89 na feature/JIV-120-achievements-spec → develop. Zapisać akceptację listy i plansz przez właściciela. Uzupełnić ACHIEVEMENTS_SPEC.md, galerię makiet i briefy JIV-121/JIV-122 oraz Linear JIV-120. Przygotować lub zaktualizować story celebracji. Nie implementować domeny, Android UI ani produkcyjnych assetów. Zweryfikować odnośniki, dokumentację, CI i zakres diffu. Pozostawić JIV-120 In Review oraz PR bez merge; poprosić właściciela o akceptację zaktualizowanych makiet i rozstrzygnięcie ewentualnych niejednoznaczności przed Ready for Review. Nie rozpoczynać kolejnych zadań.
