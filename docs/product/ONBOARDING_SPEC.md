# ONBOARDING_SPEC — JIV-108

**Status: specyfikacja zaakceptowana przez właściciela 26.12.2026.** Akceptacja obejmuje cztery ekrany Playful Cozy, teksty PL/EN, nawigację, persystencję, brief produkcyjny i decyzje O1–O4. Zapis odbioru znajduje się w JIV-108. Scalenie PR #80 wymaga osobnej zgody. Baza audytu: `develop` `e563b25` ([PR #79](https://github.com/jaskotel1/jivana-app/pull/79)).

Źródła: [JIV-108 i zapis decyzji wizualnej](https://linear.app/jivana/issue/JIV-108/design-and-approve-the-first-launch-and-first-habit-onboarding-journey), [JIV-109](https://linear.app/jivana/issue/JIV-109), [JIV-118](https://linear.app/jivana/issue/JIV-118), [podróż MVP, F01/D03](mvp-journey-navigation.md), [wariant A](mvp-navigation-variant-a.md), [nawigacja w kodzie](mvp-navigation-implementation.md), [Design System](jivana-design-system.md), [HOME_SPEC](HOME_SPEC.md), [rozwój MVP](JIVANA_MVP_EXPANSION_SPEC.md) i [kondycja Jive’a](JIVE_CONDITION_SPEC.md).

## 1. Zaakceptowane plansze

Oryginalne plansze PNG 1312 × 1199 obejmują po dwa widoki, od lewej do prawej. Obowiązuje ich kompozycja Playful Cozy. Teksty produkcyjne są w sekcji 2, a oryginalny pokój i Jive w sekcji 5 mają pierwszeństwo przy realizacji sceny. Systemowe paski i godzina na planszach przedstawiają stan urządzenia.

[Plansza 1 — ekrany 1 i 2](design-references/onboarding/01-02-pierwsze-kroki.png)

![Po lewej Jive w pokoju i powitanie. Po prawej kalendarz 60 oraz karty harmonogramów.](design-references/onboarding/01-02-pierwsze-kroki.png)

[Plansza 2 — ekrany 3 i 4](design-references/onboarding/03-04-pauza-i-pierwszy-nawyk.png)

![Po lewej Pauza i Pomiń oraz informacja o trudniejszych dniach. Po prawej jedno otwarte i cztery zamknięte miejsca oraz wybór pierwszego nawyku.](design-references/onboarding/03-04-pauza-i-pierwszy-nawyk.png)

## 2. Kolejność i copy PL/EN

Wspólny nagłówek zawiera cztery kropki i tekst kroku. Krok 1 zaczyna się sceną, następnie tytułem, opisem i lawendową kapsułą. W krokach 2–4 po tytule następują hero, karty i objaśnienia w kolejności z plansz. Karty, kapsuły i kropki są informacyjne. Dolne CTA zamyka kolejność czytania.

| Element | PL | EN |
| --- | --- | --- |
| Numer kroku | %1$d z %2$d | %1$d of %2$d |
| Opis postępu dla czytnika | Krok %1$d z %2$d | Step %1$d of %2$d |
| Etykieta strzałki (2–4) | Wstecz | Back |
| Akcja w nagłówku (1–4) | Pomiń wprowadzenie | Skip introduction |
| CTA 1–3 | Dalej | Next |
| CTA 4, pierwsze uruchomienie | Wybierz pierwszy nawyk | Choose your first habit |
| CTA 4, ponowne czytanie | Zakończ wprowadzenie | Finish introduction |
| Wejście z informacji o aplikacji | Przeczytaj wprowadzenie | Read the introduction |
| Odczyt | Wczytujemy wprowadzenie… | Loading the introduction… |
| Błąd odczytu | Nie udało się wczytać wprowadzenia. | Couldn’t load the introduction. |
| Błąd zapisu stanu | Nie udało się zapisać postępu wprowadzenia. | Couldn’t save your introduction progress. |
| Błąd odczytu miejsc po zakończeniu | Nie udało się sprawdzić dostępnych miejsc na nawyki. | Couldn’t check your available habit slots. |
| Brak wolnego miejsca po zakończeniu | Wszystkie dostępne miejsca na nawyki są zajęte. | All available habit slots are in use. |
| Akcje stanów błędu i zakończonego handoffu | Spróbuj ponownie · Przejdź do Głównej | Try again · Go to Home |

| Krok / element | PL | EN |
| --- | --- | --- |
| 1 · Tytuł | Cześć, jestem Jive! | Hi, I’m Jive! |
| 1 · Opis | Towarzyszę Ci w budowaniu dobrych nawyków. Moja kondycja odzwierciedla Twój rytm z wielu dni. | I’m here as you build healthy habits. How I’m doing reflects your routine over time. |
| 1 · Kapsuła z sadzonką | Małe kroki, bez presji. | Small steps, no pressure. |
| 2 · Tytuł | Twój rytm, %1$d aktywnych dni | Your rhythm, %1$d active days |
| 2 · Karta DAILY | Codziennie · Cel to jedno wykonanie dziennie. | Daily · Aim to do your habit once a day. |
| 2 · Karta WEEKLY_TARGET | Cel tygodniowy · Np. 3 wykonania w tygodniu, w wybrane dni. | Weekly goal · For example, 3 completions a week, on days you choose. |
| 2 · Informacja | Aktywny dzień przybliża Cię do końca cyklu, także bez wykonania. Dni pauzy nie liczą się do cyklu. | An active day moves your cycle forward, even without a completion. Paused days don’t count toward the cycle. |
| 3 · Tytuł | Każdy ma trudniejsze dni. | Everyone has harder days |
| 3 · Karta Pause | Pauza · Zatrzymuje dni cyklu od dnia rozpoczęcia. Licznik rusza w dniu wznowienia. | Pause · Stops the cycle day count from the day you start your pause. Counting resumes on the day you return. |
| 3 · Etykieta limitu Pause, domyślnie | 2 rozpoczęcia na cykl | 2 pause starts per cycle |
| 3 · Karta Skip | Pomiń · Pominięcie zwalnia z części celu. Dzień nadal liczy się do cyklu, a pominięcie nie jest wykonaniem. | Skip · A skip excuses part of your goal. The day still counts toward your cycle, and the skip adds no completion. |
| 3 · Etykieta limitu Skip, domyślnie | 3 jednostki na cykl | 3 skip units per cycle |
| 3 · Informacja | Po kilku niepowodzeniach z rzędu punkty danego cyklu mogą się wyzerować, a Jive może się schować. Twoja historia pozostaje. Jive może wrócić po pełnym sukcesie w rozliczonym okresie. | After several setbacks in a row, points for that cycle may reset and Jive may hide. Your history stays. Jive can return once a period closes with its full goal met. |
| 4 · Tytuł | Zacznij od jednego nawyku. | Start with one habit |
| 4 · Karta miejsc | 1 miejsce na start · Co %1$d aktywnych dni profilu odblokujesz na stałe kolejne miejsce, aż do %2$d miejsc łącznie. | 1 slot to start · Every %1$d active profile days, you permanently unlock another slot, up to %2$d in total. |
| 4 · Informacja | Każdy dzień liczy się raz po zakończeniu, jeśli przynajmniej jeden cykl jest tego dnia aktywny. Gdy wszystkie nawyki są w pauzie, licznik nie rośnie. | After a day ends, it counts once if at least one cycle was active that day. If all habits are paused, the total stays the same. |
| 4 · Kapsuła z sadzonką | Wybierz nawyk, od którego chcesz zacząć. | Choose a habit you’d like to start with. |

Znak „·” w tabelach oddziela pola lub osobne akcje. Tytuły kart i opisy mają własne zasoby. Teksty, liczby i opisy dostępności są w Android `values` (EN) i `values-pl` (PL). Nagłówek i cyfra kalendarza korzystają z tej samej długości cyklu (MVP 60). Limity dla nowego cyklu pochodzą z `HabitCyclePolicyDefaults.newCycle`; stosować plurale PL/EN oraz czytelne zdanie dla limitu zero. Informacja o miejscach opisuje początkową politykę (krok 60, limit 5). To tekst edukacyjny, więc również podczas ponownego czytania układ 1+4 ilustruje start, a bieżącą dostępność pokazuje Home. W trybie ponownego czytania karta i ilustracja pozostają, a kapsułę z zaproszeniem do wyboru zastępuje tekst „Zawsze możesz wrócić do tych wskazówek.” / “You can revisit these tips anytime.”

## 3. Reguły przekazywane wprowadzeniem

- **Jive** odzwierciedla powtarzające się wzorce. Jedna gorsza data może wpłynąć na nastrój po rozliczeniu, lecz nie resetuje punktów. Teksty pomagają wrócić do własnego nawyku. Unikamy instrukcji typu „uratuj Jive’a”, obwiniania i obietnic wyrobienia nawyku dokładnie po 60 dniach.
- **Cykl** trwa 60 aktywnych dat od startu, z wyłączeniem pauz. Aktywna data mierzy upływ cyklu, wliczając datę bez wykonania, datę z neutralnym Skip czy aktywną datę bez obowiązku. Wykonanie to faktyczny zapis na dany dzień. Koniec cyklu dla użytkownika wymaga też finalnego rozliczenia okresu.
- **DAILY** rozlicza obowiązek za każdy zaplanowany aktywny dzień. **WEEKLY_TARGET** pozwala skonfigurować od 1 do 7 wykonań tygodniowo, maksymalnie jedno wykonanie na datę. W krótszym okresie domena ustala efektywny próg proporcjonalnie i zaokrągla w górę przed zastosowaniem Skip. Przykład: cel 3 i 4 aktywne daty w tygodniu dają próg 2. Wpisy w otwartym okresie mogą doprowadzić do osiągnięcia progu, a pełny wynik powstaje przy rozliczeniu.
- **Pause** domyślnie daje dwa rozpoczęcia na cykl. Wyłącza lokalne daty od dnia rozpoczęcia włącznie do dnia wznowienia wyłącznie. Dlatego licznik może tego dnia przejść z 1/60 na 0/60, a dzień wznowienia ponownie liczy się jako aktywny. Pauza zachowuje historię i stan Jive’a, blokuje bieżące wykonanie oraz nowy Skip według uprawnień cyklu. Wznowienie nie tworzy wykonania ani punktów. Powrót tego samego dnia nadal zużywa jedno rozpoczęcie.
- **Skip** domyślnie daje trzy neutralne jednostki na cykl. W DAILY jednostką jest dzienny obowiązek, w WEEKLY_TARGET jednostka obniża efektywny cel okresu i nie wybiera daty. Osiągnięcie tylko obniżonego progu tygodnia daje sukces warunkowy po rozliczeniu. Sam Skip nie dodaje wykonania ani punktów i nie przesuwa dat cyklu. Dopuszczone cofnięcie zwalnia jednostkę. Pełny sukces oparty na rzeczywistych wykonaniach pozostaje możliwy przy zapisanym Skip. Limity bieżącego cyklu są utrwalone przy jego utworzeniu. [Kontrakt Skip/Pause](../development/habit-skip.md).
- **Seria niepowodzeń** dotyczy rozliczonych okresów danego cyklu. F1/F2 pogarszają nastrój bez odjęcia punktów. F3 raz resetuje saldo tego cyklu w danej serii. F4 i dalsze niepowodzenia tej serii utrzymują ukrycie bez dodatkowego resetu. Historia, inne cykle, odblokowane miejsca, przyznane osiągnięcia i przedmioty pozostają. Punkty cyklu są odrębne od Coins. Pełny sukces daje istniejące +10 za DAILY/legacy lub +50 za WEEKLY_TARGET, także w skróconym tygodniu. Wynik otwarty, neutralny lub warunkowy nie daje nagrody za pełny sukces. [Kontrakt rozliczeń](../development/failure-recovery.md).
- **Powrót Jive’a** jest możliwy po rozliczeniu FULL_SUCCESS, który czyści serię własnego cyklu i pozwala stopniowo odbudować nastrój. Jive pozostaje ukryty, jeśli inny kwalifikujący się cykl nadal utrzymuje HIDDEN. Pauza, wznowienie, Skip, samo wykonanie w otwartym okresie i sukces warunkowy nie powodują RETURN. Archiwizacja, zakończenie cyklu lub rekalkulacja mogą zmienić widoczność; dymek RETURN wymaga potwierdzonego związku z pełnym sukcesem.
- **Miejsca** — profil ma 1 miejsce na start. Zamknięta lokalna data wnosi 1 dzień profilu, jeśli jest aktywna w co najmniej jednym cyklu. Dwa aktywne cykle dają 1 dzień, aktywny i w pauzie także 1, same pauzy albo brak aktywnych dat dają 0. Liczba wykonań i Skip nie zmieniają kwalifikacji daty. Progi 60/120/180/240 zamkniętych dat dają odpowiednio 2/3/4/5 miejsc. Gdy 60. data wypada w poniedziałek, następne miejsce jest dostępne od wtorku po przeliczeniu. Przeliczenie uzupełnia zamknięte daty po powrocie i przed zapisem. Każdy niezarchiwizowany nawyk zajmuje miejsce, w tym przyszły, w pauzie i zakończony. Archiwizacja zwalnia zajętość, a przyznana pojemność jest trwała. [Kontrakt dat](JIVANA_MVP_EXPANSION_SPEC.md#globalny-licznik-dat) i [ADR pojemności](../decisions/0001-habit-capacity-and-cycle-identity.md).


## 4. Nawigacja i lokalny zapis

Tryby prezentacji to pierwsze wprowadzenie i ponowne czytanie. Stos Navigation Compose korzysta z istniejącej powłoki wariantu A. Wprowadzenie i kreator są widokami skupionymi, bez dolnych zakładek. Nazwy stanów poniżej opisują zachowanie, a wybór technicznego mechanizmu zapisu należy do JIV-109.

| Stan / zdarzenie | Zachowanie i zapis |
| --- | --- |
| Zimny start | Najpierw odczytaj lokalny stan wprowadzenia. Przy braku zapisu sprawdź istniejące nawyki, historię, archiwum lub wiarygodny marker wcześniejszego korzystania. Pokaż stan wczytywania bez chwilowego Home lub kroku 1. Brak zapisu, danych i wiarygodnego markera → krok 1 z możliwością pominięcia. Odczyt nie wymaga internetu. |
| Wcześniejsze korzystanie, bez zapisu wprowadzenia | Nawyki (także zaplanowane), historia, archiwum lub wiarygodny marker wcześniejszego korzystania kierują na Home z dostępem do ponownego czytania. Zapisz osobny trwały wynik „pominięte po aktualizacji”. Domyślne rekordy techniczne i katalog nie są sygnałem wcześniejszej aktywności. |
| Błąd odczytu na starcie | Pokaż błąd i „Spróbuj ponownie”. Błąd nigdy nie jest interpretowany jako świeża instalacja. |
| Dalej na 1–3 | Przejdź do następnego kroku po zapisaniu go jako bieżącego w trybie pierwszego uruchomienia. Fokus ląduje na nowym nagłówku, treść zaczyna się od góry. |
| Wstecz lub Back na 2–4 | Cofnij dokładnie o krok. Przycisk i Back systemu mają ten sam efekt. Utrwal cofnięty krok w trybie pierwszego uruchomienia. Anulowany gest systemowego Back nie zmienia stanu. |
| Back z kroku 1 | Przy pierwszym uruchomieniu deleguj wyjście do systemu. Wejście w trybie ponownego czytania wraca do informacji o aplikacji w stosie Ustawień. |
| „Pomiń wprowadzenie” na dowolnym kroku | W trybie pierwszego uruchomienia utrwal końcowy stan „pominięte” i przejdź do Home. Ponowne czytanie kończy się powrotem do źródła w Ustawieniach bez zapisu markerów pierwszego uruchomienia. |
| Przerwanie przed zakończeniem | Rotacja, zmiana języka i odtworzenie procesu zachowują bieżący krok. Zimny start po przerwaniu pierwszego wprowadzenia otwiera ostatni zapisany krok, także po cofnięciu. Przywracany krok opiera się na trwałym stanie jako źródle prawdy. Powrót z tła zachowuje bieżący widok. |
| „Wybierz pierwszy nawyk” | Utrwal końcowy stan „obejrzane”, a dopiero po potwierdzonym zapisie zakończ wprowadzenie. Gdy stan domenowy potwierdza wolne miejsce, otwórz istniejące `habits/create` ze źródłem Home. W stosie pozostaje Home pod katalogiem. |
| Brak miejsca lub błąd odczytu przy przejściu | Przy potwierdzonym braku wolnego miejsca otwórz Home z czytelną informacją. Przy błędzie odczytu użytkownik ma opcję ponowienia sprawdzenia lub przejścia do Home. Wprowadzenie jest już obejrzane nawet przy braku miejsca albo błędzie odczytu. Zapis nawyku nadal korzysta z transakcyjnej walidacji miejsca, także gdy stan zmieni się po otwarciu katalogu. |
| Błąd zapisu kroku lub zakończenia | Pozostań na bieżącym kroku i poinformuj o błędzie. Ponów tę samą operację albo ponownie odczytaj stan, jeśli wynik zapisu jest niepewny. Zablokuj wielokrotne wywołanie podczas zapisu. Zakończenie, ponowienie i rekreacja nie duplikują wpisów na stosie ani nie cofają końcowego markera. |
| Katalog i konfigurator | Użyj tego samego katalogu, szablonów, własnego nawyku, wariantu DAILY/WEEKLY_TARGET, wyboru daty i walidacji co Home. Back z formularza wraca do katalogu z edycją. Wyjście z całego procesu z draftem korzysta z istniejącego dialogu Zostań/Odrzuć. Sukces lub porzucenie kończy proces na Home ze stanem domenowym. Zapis nawyku, anulowanie, błąd zapisu i archiwizacja nigdy nie zmieniają ukończenia wprowadzenia. |
| Restart po ukończeniu lub pominięciu | Świeży start otwiera Home, nawet bez nawyku. Przy odtworzeniu procesu z prawidłowym wpisem katalogu użyj jego istniejącego kontraktu odtwarzania i draftu. Jeśli proces zakończył się pomiędzy zapisem ukończenia a otwarciem katalogu, następny zimny start otwiera Home z jego zwykłą akcją dodawania. Nie uruchamiaj samoczynnie drugiego zapisu ani katalogu. |
| Ustawienia → Informacje o aplikacji → „Przeczytaj wprowadzenie” | Dopuszczona jest tymczasowa akcja bezpośrednio w Ustawieniach do czasu udostępnienia informacji o aplikacji. Każde świadome otwarcie zaczyna od 1. Back z 2–4 cofa krok. Back z 1, pominięcie z dowolnego kroku i „Zakończ wprowadzenie” na 4 wracają do źródła w tym samym stosie Ustawień (informacje o aplikacji lub tymczasowa akcja w Ustawieniach), z odtworzeniem fokusu na wejściu. Odtworzenie procesu zachowuje krok tylko przy poprawnie zachowanym stosie, a zwykły zimny start stosuje reguły pierwszego uruchomienia. Brak ważnego źródła → Ustawienia, a gdy ich kontekstu nie można odtworzyć → Home. |

Trwały zapis obejmuje ostatni krok w toku lub wynik końcowy; jest lokalny i niezależny od danych tworzenia. Dotyczy wyłącznie pierwszej ścieżki. Utrwalony wynik nie jest wyliczany z liczby nawyków. Inicjalizacja dla wcześniejszych instalacji działa idempotentnie; migracja nawyków, historii, dostępnych miejsc i rejestrów pozostaje poza zakresem. Krok spoza zakresu bez ważnego markera końcowego uruchamia bezpieczny krok 1 po potwierdzeniu, że profil kwalifikuje się do pierwszego wprowadzenia. Przy błędzie odczytu działa ścieżka błędu. Dotychczasowy [AppNavHost](../../app/src/main/java/com/uniccomj/jivana/presentation/navigation/AppNavHost.kt) otwiera Home, ma już `habits/create` i wejście do Ustawień. Docelowe wejście „Informacje o aplikacji” należy do zakresu Ustawień JIV-113/114. Tymczasowa akcja korzysta z tego samego trybu ponownego czytania. Dalsze nawyki dodaje się zwykłą ścieżką Home zależną od wolnego miejsca, z istniejącym powrotem do kontekstu źródła.

## 5. Playful Cozy, dostępność i brief JIV-118

### Układ i dostępność

- Zachować kremowe tło, lawendowe i brzoskwiniowe powierzchnie, ilustracyjne ikony, zaokrąglone karty, delikatne gradienty i miękkie cienie. Fioletowe wypukłe CTA korzysta z wykończenia wspólnego z Home i Jive. Użyć ról motywu oraz istniejącego [HomeCozyCta i tokenów](../../app/src/main/java/com/uniccomj/jivana/core/ui/components/HomeCozyControls.kt), w tym czytelnych stanów pressed, focus, disabled i zapisu. Pozostaje jasny Playful Cozy także w ciemnym trybie systemu.
- Jedna przewijalna pionowa treść, margines bazowy 16–20 dp, wyśrodkowany kontener na szerokim oknie. Na wąskim ekranie lub przy dużym tekście nagłówek może rozłożyć postęp i pominięcie na dwa wiersze, a opis i ikona karty mogą ułożyć się pionowo. CTA jest dostępne w kolejności czytania i przewijania. Bez ograniczania liczby wierszy tekstu, elips, skalowania kroju w dół ani zakrywania treści przez stałe CTA. Paski systemowe, insets, font scale i ustawienia nawigacji pochodzą z urządzenia.
- Co najmniej 48 × 48 dp dla strzałki, pominięcia, CTA oraz ponowienia. Tekst co najmniej 4,5:1, istotne ikony, obrysy i stany co najmniej 3:1. Na gradiencie mierzyć najgorszy fragment pod tekstem po złożeniu warstw. Paski systemowe dziedziczą ochronę aplikacji, z kontrolą tekstu i ikon zgodnie z Design Systemem.
- Semantyka nagłówka i kolejność fokusu: Wstecz (jeśli dostępne), pojedynczy opis kroku, pominięcie, nagłówek, treść, CTA. Kropki nie przyjmują fokusu, a numer kroku przekazuje znaczenie niezależnie od barwy. Grafiki powielające treść mają `contentDescription = null`. W scenie 1 użyć co najwyżej jednej semantyki Jive’a. Kalendarzowa liczba jest tekstem Compose, a czytnik odczytuje ją tylko z tytułu. Błąd ogłaszany raz, z widocznym fokusem klawiatury i dostępną akcją ponowienia.
- Odbiór wdrożenia obejmuje rzeczywiste widoki 1–4 i ponowne czytanie w PL/EN na API 35 `devDebug` przy standardowej szerokości i 100% tekstu oraz 320 dp / 200%. Sprawdzić przewijanie, duże okno, TalkBack, klawiaturę, gesty i trzy przyciski, ciemny tryb systemu i kontrast wszystkich stanów.

### Zestaw ilustracji

Podane rozmiary, proporcje i formaty to zaakceptowane parametry briefu JIV-118. Styl i układ wynikają z [plansz](#1-zaakceptowane-plansze). Źródła ikon w repozytorium: [drawable](../../app/src/main/res/drawable). Nowe hero: edytowalne warstwowe źródło, eksport WebP lossless z alfa, sRGB, podany rozmiar 3×, `drawable-nodpi`. Nowe małe znaki: edytowalny wektor i Android VectorDrawable XML w `drawable`, przezroczysty viewport. Wymiary wektorów w tabeli opisują viewport i domyślną wielkość wyświetlania. Kolorowane kafle, gradienty powierzchni i tło ekranu to Compose. Wszystkie eksporty pozostają bez słów, etykiet, numerów i pasków systemu.

| Krok / grafika | Przeznaczenie | Rozmiar i bezpieczny obszar | Źródło i integracja |
| --- | --- | --- | --- |
| 1 · Powitanie w pokoju | Poznanie Jive’a w zaakceptowanym pokoju, nad tytułem | Szerokość treści, nominalnie 360 dp. Współrzędne bazowe 1087 × 1446, viewport `1087 / (1446 × .81)` czyli ok. 0,93:1. Zachować pełną sylwetkę, włosy i marginesy animacji oraz istniejący kadr i kotwice. | Reuse [JiveRoomScene](../../app/src/main/java/com/uniccomj/jivana/presentation/home/JiveRoomScene.kt), `DefaultRoomSlots` i `jive_room_*.webp` zgodnie z [manifestem](design-references/jive-room/exports.json). Wpiąć istniejący [JiveHomeCharacter](../../app/src/main/java/com/uniccomj/jivana/presentation/components/JiveHomeCharacter.kt) w neutralnym stanie i w domyślnym stroju, z jego standardowym idle. Edukacyjna scena nie subskrybuje reakcji nawyków ani nie zmienia globalnego stanu. Przy ponownym czytaniu jest ilustracją wprowadzenia. Bez nowego eksportu, geometrii, timingu, scenografii lub renderera. |
| 1 i 4 · Sadzonka w kapsule | Wizualne powiązanie powitania i decyzji o pierwszym nawyku | 48 × 48 dp, 1:1, co najmniej 4 dp wolnego pola z każdej strony. | Jeden współdzielony wektor sadzonki według plansz, z paletą istniejącego `ic_cozy_leaf` jako odniesieniem. Obok osobnego tekstu Compose. |
| 2 · Hero kalendarza | Graficzne pokazanie długości cyklu | 360 × 192 dp, 15:8, eksport 1080 × 576 px. Min. 6% od każdej krawędzi dla obrysu, liści i cienia. Pusta płaszczyzna kartki w środku, pole na liczbę w znormalizowanym prostokącie x=34–63%, y=35–70%. | Nowa ilustracja pustego kalendarza, sadzonki i tła według planszy, z `ic_cozy_calendar` jako odniesieniem. Liczba Compose nad grafiką, ze wspólną lokalizowaną wartością. Przy dużym tekście przenieść ją poza grafikę, jeśli nie mieści się w bezpiecznym polu. |
| 2 · Ikona DAILY | Kalendarz z wykonaniem przy karcie dnia | 56 × 56 dp, 1:1, min. 4 dp wolnego pola. | Kompozycja istniejących `ic_cozy_calendar` i `ic_cozy_check` w Compose. Znacznik pozostaje czytelny na pastelowym kaflu. Bez nowego eksportu. |
| 2 · Ikona WEEKLY_TARGET | Kilka dat w tygodniu przy karcie celu | 72 × 48 dp, 3:2, min. 4 dp wolnego pola. | Nowy wektor trzech sąsiednich kafli, z dwoma znakami `ic_cozy_check` jako odniesieniem. Jest przykładem wizualnym, faktyczny przykład 3 wykonań jest w tekście. |
| 3 · Hero Pauzy i wsparcia | Kafle z pauzą i sercem oraz sadzonka, bez ukrytej postaci | 360 × 168 dp, 15:7, eksport 1080 × 504 px. Min. 6% wokół pełnych kafli, sadzonki i miękkiego cienia. | Nowa ilustracja według planszy. Odniesienie: `ic_cozy_pause`, `ic_nav_heart_filled` i wspólna sadzonka. W hero zachować czytelne kształty także przy pomniejszeniu. |
| 3 · Ikony Pauza i Pomiń | Powiązanie z akcjami Home | Po 48 × 48 dp, 1:1; obrys symbolu w centralnym polu 40 × 40 dp. | Reuse `ic_cozy_pause` i `ic_cozy_skip` po weryfikacji ich istniejącego paddingu, na osobnych pastelowych kaflach Compose. |
| 4 · Hero miejsc | Jedno otwarte miejsce z sadzonką i cztery z kłódkami | 360 × 168 dp, 15:7, eksport 1080 × 504 px. Min. 6% z każdej strony, w szczególności po prawej tak, by piąte miejsce pozostało w kadrze. | Nowa ilustracja według planszy, wspólna sadzonka i znak kłódki z piktogramu miejsc. Kolejność 1+4 ilustruje początek; zero danych bieżącego użytkownika. |
| 4 · Piktogram karty miejsc | Skrócony symbol odblokowywania miejsc | 100 × 44 dp, 25:11, min. 4 dp wolnego pola. Przy wąskiej karcie przenieść nad tekst. | Nowy wektor z układem 1+3 z planszy, `ic_cozy_check` jako odniesienie dla otwartego miejsca i jednoznaczne kłódki na pozostałych. Hero i żywy tekst pokazują pełny limit pięciu miejsc. |
| 2–4 · Informacja | Wprowadzenie do objaśnienia pod kartami | Około 24 dp, 1:1, osobno od pola tekstowego. | Istniejący standardowy symbol informacji M3 w Compose, z kolorem semantycznym. Ma znaczenie dekoracyjne i nie jest przyciskiem. |

Hero 2–4 używają `Image` z `painterResource`, `ContentScale.Fit` i proporcją kontenera; skalują się z zachowaniem całej ilustracji. Przed przekazaniem zapisać mapę ekran → nazwa pliku/zasobu → źródło i wersja → prawa/licencja → format, alfa, rozmiar i pole bezpieczne → wynik rzeczywistej kontroli i decyzja właściciela. Zweryfikować alfa na kremowej i lawendowej powierzchni, mały rozmiar ikon, ostrą krawędź przy 3× i brak wbudowanych napisów. Eksporty na koniec cyklu mają własny brief JIV-107. Żadne nowe animacje, pliki produkcyjne ani tymczasowe zamienniki ilustracji nie są częścią tego PR.

## 6. Pokrycie akceptacji JIV-108 i zatwierdzone decyzje

| Kryterium Linear | Pokrycie | Stan |
| --- | --- | --- |
| Approved flow reaches existing catalog/configuration without parallel habit creation. | §2 CTA i §4 handoff, kontrola miejsca, konflikt, anulowanie, zapis oraz powrót do Home. | Kontrakt ścieżki zaakceptowany. |
| Accessible screens explain the mascot without shame. | §1 dwie zaakceptowane plansze, §2 tekst PL/EN, §3 zasady kondycji i §5 dostępność. | Układ, PL/EN i wymagania zaakceptowane. Weryfikacja dostępności gotowych ekranów w JIV-109. |
| Persistence, skip/back/re-entry and asset needs are specified. | §4 macierz stanów, §5 mapa wszystkich ilustracji, eksportów i użycia. | Kontrakt stanów i brief zaakceptowane. |

| Decyzja | Akceptacja właściciela z 26.12.2026 |
| --- | --- |
| O1 · Aktualizacja instalacji | Istniejące nawyki, historia, archiwum lub wiarygodny marker wcześniejszego korzystania pomijają automatyczne wprowadzenie. Przy braku danych i wiarygodnego markera pokaż wprowadzenie z możliwością pominięcia. |
| O2 · Moment zapisu i wznowienie | Zapisuj ostatni krok w toku i wznawiaj od niego przy zimnym starcie. Zapisuj ukończenie niezależnie od utworzenia nawyku. Świadome CTA lub pominięcie zamyka ścieżkę, a zimny start po zapisie końca przed wejściem do katalogu otwiera Home. |
| O3 · Wejście do ponownego czytania | Docelowo Ustawienia → Informacje o aplikacji. Do czasu dostępności docelowej sekcji dopuszczona jest tymczasowa akcja w Ustawieniach. Zakończenie, pominięcie lub Back z kroku 1 wracają do źródła. |
| O4 · Dostosowania produkcyjne i PL/EN | Zaakceptowano teksty PL/EN, brief ilustracji, proporcje, formaty eksportu i dostosowania produkcyjne. Obejmuje to skrócony piktogram 1+3 obok hero 1+4, cyfrę kalendarza w Compose oraz oryginalny kadr pokoju ze sceną nad tytułem. |

O1–O4 zamykają decyzje produktowe JIV-108. JIV-109 i produkcja ilustracji JIV-118 czekają na osobne zlecenie właściciela. JIV-109 potrzebuje zatwierdzonych eksportów albo jawnej decyzji o fallbacku. Końcowy odbiór wdrożenia i grafik należy do zadań wykonawczych.

## 7. Risk-Based Testing

[Strategia testowania](../development/testing-strategy.md). Kontrola tej zmiany jest statyczna. Ryzyko wykonawcze samej zmiany jest niskie, a ryzyko błędnego handoffu wysokie dla zapisu końca, istniejących profili oraz semantyki dat i odzyskiwania.

| Ryzyko / sprawdzenie | Wynik kontroli dokumentacyjnej |
| --- | --- |
| Zamknięcie przed założeniem nawyku, restart i duplikat | **PASS.** Prześledzono świeży Start → krok 1 → 4 → potwierdzony marker → katalog → anulowanie → restart Home. Pominięcie 1–4 również kończy się Home. Błąd markera pozostawia bieżący krok, a przerwanie po markerze prowadzi na Home. |
| Odtworzenie i źródło | **PASS.** Prześledzono krok 3 → Back → 2 → restart; zapisany jest 2. Ponowne czytanie z Ustawień → zakończenie, pominięcie lub Back z 1 wracają do informacji bez zapisu ukończenia. Końcowy przegląd objął cztery sygnały wcześniejszego korzystania (nawyki, historię, archiwum lub wiarygodny marker), świeży start i powrót również do tymczasowej akcji w Ustawieniach. Błąd odczytu zachowuje ścieżkę ponowienia zgodnie z wariantem A/D03. |
| Kopia kreatora lub ominięcie walidacji | **PASS.** Porównano trasę i zachowanie formularza z AppNavHost i kontraktem JIV-130. Użycie istniejącego kreatora i sprawdzenie dostępności przy zapisie pozostają jawne także po równoległej zmianie pojemności. |
| Niewłaściwe daty, naliczenie lub obietnica RETURN | **PASS.** Porównano przypadki z HOME_SPEC, ADR 0001, specyfikacją MVP i Jive. Poniedziałek jako data 60 odblokowuje po zamknięciu, dwa cykle tworzą najwyżej jeden dzień profilu, Pause wyłącza datę startu pauzy, Skip nie jest wykonaniem, a drugi cykl F4+ utrzymuje ukrycie po sukcesie pierwszego. |
| Wierność źródłom i bilingwalny handoff | **PASS.** Porównano cztery widoki z załączonymi planszami i pary PL/EN z mechaniką. Zidentyfikowano skrót 1+3 w małym piktogramie planszy i zestawiono go z pełnym limitem 1+4 w hero i tekście. Zweryfikowano w repo ścieżki do pokoju, renderera i ikon, integralność obu PNG, lokalne linki oraz zakres i odstępy diffu. |
| Zatwierdzenie | **PASS.** Właściciel zaakceptował specyfikację i O1–O4. Zestawiono tabelę decyzji z przebiegami w §4, copy w §2 i briefem w §5. |
| Gradle, JVM, Android, pomiary kontrastu, żywy TalkBack oraz produkcyjna wierność renderu | **NOT RUN** w lokalnej kontroli dokumentacji. Zmiana zawiera Markdown i referencyjne PNG. Przyszłe wyniki aplikacji nie są częścią oceny makiet. |

Przed odbiorem JIV-109 testy ukierunkowane obejmą start bez danych i aktualizację z danymi (w tym wyłącznie historycznymi), zapis kroku i końca, awarię/retry, podwójne tapnięcie, przerwanie procesu przed i po zapisie, Home bez miejsca, katalog z draftem, Back/Up/gest anulowany, re-entry z Ustawień i tryb offline. Przy zmianie schematu objąć testem migrację. Wykonać rzeczywiste kontrole dostępności z §5 oraz sprawdzenia dalszych punktów integracji zgodnie z ryzykiem i strategią DEV. Dowody JIV-118 obejmą manifest, porównanie grafik z planszami oraz akceptację właściciela dla eksportów. Przed wydaniem stosuje się pełne bramki wydania ze strategii.
