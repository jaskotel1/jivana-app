# JIV-110 — Kondycja Jive’a, ukrycie i powrót

Plan i decyzje prezentacyjne zaakceptował właściciel w rozmowie JIV-110. Właściciel potwierdził końcową akceptację projektu opisaną poniżej. Baza audytu to develop `3acb578`. Obowiązują [HOME_SPEC](HOME_SPEC.md), [Design System](jivana-design-system.md), [wariant A nawigacji](mvp-navigation-variant-a.md) i [reguły JIV-79](../development/jive-period-condition.md).

## Uzupełnienie po akceptacji audytu

Agregację wielocyklową JIV-79 stosują wspólnie Home i zakładka Jive. Jeżeli B nadal kwalifikuje się do ukrycia, sukces A nie przywraca widoczności. Zdarzenie do Home po zatwierdzonym rozliczeniu identyfikuje cykl, okres, rewizję, efekt, przyczynę oraz przejście globalnej widoczności. W tej samej spójnej obserwacji trzeba móc przypisać odzyskanie widoczności do pełnego sukcesu, także gdy rozliczenie kończy cykl. Korekta wsteczna i sama zmiana zestawu kwalifikujących się cykli prowadzą do zwykłego stanu.

W przyszłych bezpłatnych wakacjach HIDDEN ma pierwszeństwo i zachowuje prezentację kryjówki, także przy spełnionym warunku Pause. Widoczną scenę wakacyjną przywraca wyłącznie uprawniona sesja. Powrót z wakacji odtwarza pokój i strój, a dymek RETURN nadal wymaga potwierdzonego FULL_SUCCESS. [Reguła wakacji](JIVANA_MVP_EXPANSION_SPEC.md#ekonomia-pokoje-i-wakacje) · [JIV-135](https://linear.app/jivana/issue/JIV-135).

## Końcowa akceptacja produktowa i wizualna — 2026-12-18

Marek Janczak, właściciel produktu, zaakceptował w rozmowie JIV-110 zaktualizowaną specyfikację i [wszystkie 10 makiet](design-references/jive-condition-mockups/README.md) z commita `f4621e0` w [PR #60](https://github.com/jaskotel1/jivana-app/pull/60).

| Kryterium JIV-110 | Zatwierdzony wynik |
| --- | --- |
| Wygląd i czasy animacji | Zaakceptowany pokój, pozycja i wygląd Jive’a. Dymek RETURN omija włosy i sylwetkę. |
| Ukrycie i powrót | Widoczność według kwalifikujących się cykli. RETURN tylko przy potwierdzonym związku pełnego sukcesu po rozliczeniu z odzyskaniem widoczności. |
| Pause i Skip | Pauza, pominięcie i samo wznowienie nie przywracają Jive’a. HIDDEN + PAUSED ma jedną chmurkę. |
| Język bez obwiniania | Zaakceptowany jest kierunek komunikatów i przykłady PL/EN. Katalog wdraża JIV-83. |
| Animacje | Projekt wykorzystuje obecne animacje. Ewentualna nowa animacja wymaga odrębnego zadania. |

Kryterium wiarygodnego RETURN pozostaje częścią [JIV-85 Stage 2](https://linear.app/jivana/issue/JIV-85). Weryfikacja rzeczywistego renderu i dostępności nastąpi po integracji Stage 2 w [JIV-117](https://linear.app/jivana/issue/JIV-117).

## Ekran Jive

Scena jest pierwszym elementem treści. Zachowuje zaakceptowane tło, dziesięć slotów, kadr, skalę postaci, punkt osadzenia, renderer i czasy animacji. Komunikat kontekstowy pojawia się w chmurce w scenie. Pod sceną jest karta „Jak się ma Jive?”, dostępna wyłącznie w zakładce Jive. Trzy wiersze mają ikonę 24 dp, słowny stan i jedno zdanie wyjaśnienia. Lawendowe i brzoskwiniowe powierzchnie Playful Cozy, zaokrąglenia i ciepły język utrzymują charakter pokoju. Znaczenie stanu pozostaje dostępne tekstowo. Karta używa wspólnego marginesu 16 dp, odstępu sekcji 24 dp, promienia 24 dp i wypełnienia 16 dp. Szeroka kolumna treści ma do 600 dp.

| Wymiar | Słownik PL / EN, od najniższego lub najmniej sennego poziomu | Wyjaśnienie i istniejące zachowanie |
| --- | --- | --- |
| Nastrój | Bardzo przygaszony / Very down · Przygaszony / Down · Smutny / Sad · Spokojny / Calm · Pogodny / Cheerful · Radosny / Joyful · Zachwycony / Delighted | DEVASTATED → VERY_SAD → SAD → NEUTRAL → HAPPY → VERY_HAPPY → ECSTATIC. Nastrój zmienia się wraz z rozliczonymi okresami. Warstwa mimiki i spojrzenia pozostaje w rendererze. |
| Energia | Bardzo mała / Very low · Mała / Low · Obniżona / Reduced · Zwykła / Usual | EXHAUSTED → VERY_TIRED → TIRED → NORMAL. Energia pokazuje dłuższy rytm aktywności, a renderer odzwierciedla ją tempem i postawą. |
| Senność | Czuwa / Awake · Senny / Sleepy · Bardzo senny / Very sleepy · Śpi / Asleep | AWAKE → SLEEPY → VERY_SLEEPY → SLEEPING. Senność zależy od dłuższego wzorca małej aktywności. Oczy i ruch zachowują aktualne zachowanie. |

Wymiary mogą się różnić jednocześnie, np. „Pogodny”, „Mała”, „Czuwa”. Bez procentów, punktacji kondycji ani zaleceń dotyczących zdrowia użytkownika. Przy braku historii po poprawnym odczycie objaśniamy początkowe stany domenowe i proponujemy pierwszy krok. Podczas pierwszego odczytu pokazujemy LoadingState do czasu otrzymania wiarygodnych danych, ponieważ bieżący kontroler startuje od domyślnego `JiveCondition()`. Błąd bez danych pokazuje ErrorState z ponowieniem. Przy ostatnich danych zachowujemy je z informacją o nieudanym odświeżeniu. HIDDEN usuwa postać, cień i efekty, ale zachowuje kartę trzech potwierdzonych wymiarów. Widoczność objaśnia jedna chmurka w pokoju. Śpiący Jive pozostaje widoczny.

Jive jest dostępny z dolnej zakładki i pomocniczego „O kondycji / About Jive” przy scenie Home. Odnośnik po scenie ma osobny cel dotyku i nie jest główną akcją nawyku. „Wróć do nawyku / Back to your habit” oraz Back z korzenia Jive otwierają Home i zachowują kontekst. Ponowny wybór bieżącej zakładki zachowuje przewinięcie. Menu i powrót z Ustawień zgodnie z wariantem A. Wyjaśnienie pozostaje dobrowolne, a Home udostępnia właściwą akcję także przy ukryciu.

## Widoczność i powrót

- Źródłem widoczności pozostaje `JiveCondition.hidden`. F4+ ukrywa Jive’a, jeżeli co najmniej jeden kwalifikujący się cykl ACTIVE lub PAUSED utrzymuje tę dyrektywę. F1/F2 ograniczają nastrój bez zmiany punktów, F3 obniża nastrój do minimum i resetuje tylko punkty własnego cyklu. Historia resetów, osiągnięcia i przedmioty pozostają zgodne z domeną.
- Zamknięty FULL_SUCCESS kasuje serię porażek tylko własnego cyklu i podnosi sufit nastroju o jeden poziom. [Zasady serii regularności](JIVANA_MVP_EXPANSION_SPEC.md#seria-regularności) obowiązują w odrębnym liczniku. Jive jest widoczny, gdy żaden kwalifikujący cykl go nie ukrywa. Widoczna postać używa rzeczywistej kondycji. Otwarte wykonanie DAILY lub WEEKLY_TARGET, sukces warunkowy, Pause, Resume i neutralny Skip nie uprawniają do RETURN. Brak kwalifikujących cykli, archiwizacja lub rekalkulacja korekty mogą zmienić widoczność bez motywacyjnego RETURN.
- Trwały `FailureEffectKind.RESTORE` istnieje. [FailureRecoveryPersistence](../../app/src/main/java/com/uniccomj/jivana/data/repository/FailureRecoveryPersistence.kt) zapisuje go dla epizodu F4+ zakończonego FULL_SUCCESS, z identyfikatorem cyklu i okresu, rewizją oraz stanem aktywności. Efekt może powstać podczas rekalkulacji historii. Ponowna aktywacja wpisu może zachować pierwotną rewizję i czas. [RoomFailureRecoveryRepository](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomFailureRecoveryRepository.kt) udostępnia historię per cykl i odświeża rozliczenia przy odczycie. [RoomHabitHistoryRepository](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitHistoryRepository.kt) dostarcza atomową projekcję kondycji, lecz nie przekazuje efektu ani przyczyny zmiany do Home. Samo `hidden: true → false`, sam czas wpisu i osobne równoległe kolektory nie dowodzą przyczyny.
- **Decyzja techniczna przed Stage 2.** Zalecany jest sygnał w kontrakcie odczytu prezentacji oparty na już zatwierdzonej rewizji, z identyfikatorem efektu i okresu, przyczyną rozliczenia oraz potwierdzoną zmianą globalnej widoczności w tej samej spójnej obserwacji. Trzeba ustalić, gdzie obecny przepływ może wiarygodnie przekazać przyczynę i związek obu projekcji. Odczyt historii RESTORE sam w sobie tego nie zapewnia. Do czasu potwierdzenia źródła prezentujemy aktualny zwykły status, bez komunikatu RETURN. Brak powiązania zgłaszamy jako otwarty warunek akceptacji implementacji, a nie jako pokryty przypadek. Nie zmieniamy reguł ani zapisu punktów i kondycji.
- **Czas prezentacji.** Wiarygodny RETURN ma pierwszeństwo i pozostaje widoczny przez bieżącą wizytę, bez timera. Zastępuje go pierwsze późniejsze zdarzenie dotyczące bieżącego nawyku, które samo kwalifikuje się do komunikatu (np. potwierdzony zapis, pauza, nowe rozliczenie), zmiana aktywnego kontekstu lub nowe HIDDEN. Zwykłe odświeżenie, zmiana rozmiaru, rekompozycja i zmiana języka zachowują bieżący wybór i aktualizują jego lokalizację. Opuszczenie Home kończy prezentację. Ponowne wejście i restart inicjują zwykły aktualny stan, bez szukania zaległego RETURN w historii i bez odtwarzania reakcji. Na nieobserwowanym przejściu przy zimnym starcie pokazujemy aktualny stan.
- **RETURN i COMPLETED.** Jeśli to samo zatwierdzone rozliczenie jednocześnie kończy cykl i wiarygodnie przywraca widoczność, RETURN wygrywa miejsce dymku. Karta nawyku pokazuje „Cykl zakończony”, 60/60 i saldo. Jeśli cykl tylko przestał kwalifikować się do ukrycia albo związek przyczynowy jest niepewny, wygrywa COMPLETED. Gdy COMPLETED jest pierwszym późniejszym rozliczeniem już po pokazaniu RETURN, zastępuje RETURN. W obu wariantach brak aktywnego przycisku wykonania.

## Jeden komunikat kontekstowy na Home i w zakładce Jive

Kolejność na Home dla jednej spójnej obserwacji: **HIDDEN → kwalifikujący się RETURN → PAUSED / COMPLETED / EMPTY / SCHEDULED → nowo potwierdzony zapis, Skip albo wynik okresu → bieżący kontekst/ryzyko → neutralny fallback**. Przy zapisie, który od razu osiąga próg otwartego tygodnia, komunikat o osiągnięciu progu ma pierwszeństwo przed ogólnym potwierdzeniem zapisu. Statusy karty nawyku, błędy odczytu i komunikaty przy zapisie pozostają funkcjonalną treścią ekranu. Nie dodają drugiego dymku. Jeśli jednocześnie HIDDEN + PAUSED, pojawia się jedna chmurka o kryjówce i przerwie. Komunikat nie obiecuje powrotu po wznowieniu. „Wznów” pozostaje na karcie nawyku. W zakładce Jive chmurka objaśnia bieżący stan postaci, a po ukryciu mówi o kryjówce. Wejście do zakładki nie odtwarza RETURN z Home. Stan loading lub błąd nie generuje sukcesu, porażki ani ukrycia z braku danych.

**Ułożenie.** W standardowych układach na Home i w zakładce Jive każda chmurka kontekstowa mieści się wewnątrz pokoju. Widoczny Jive ma chmurkę z ogonkiem skierowanym ku postaci. HIDDEN używa chmurki bez ogonka. Cała chmurka, w tym ogonek, pozostaje poza zasięgiem całej sylwetki i włosów przez pełny zakres istniejących animacji. Unika Menu oraz istotnego wyposażenia. W razie kolizji w pierwszej kolejności dobieramy położenie w dostępnej części pokoju, z zachowaniem przypisania ogonka do postaci. RETURN na planszach standardowych korzysta z miejsca po lewej i nad głową, między Menu a lampą.

**Fallback dostępności.** Dopiero gdy pełny tekst z paddingiem i ogonkiem nie mieści się bezpiecznie przy rzeczywistych ograniczeniach, np. na wąskim ekranie przy dużej skali tekstu, przenosimy całą chmurkę do przewijanej treści tuż pod pokój. Fallback ma pełny zawijany tekst i formę panelu bez ogonka. Ten sam tekst jest dostępny dokładnie raz. „O kondycji” jest osobnym elementem przepływu treści na Home. Wąskie okna składają dodatkowe kontrolki pionowo, działania pozostają osiągalne przewijaniem.

**Dostępność.** Porządek odczytu Menu → postać lub objaśnienie ukrycia → komunikat → odnośnik → działania. Ikony dekoracyjne nie dublują etykiet. Zmiany komunikatu po zatwierdzonym zdarzeniu ogłaszamy raz, bez zmiany fokusu. Przeniesienie tego samego tekstu ze sceny pod pokój nie jest nowym zdarzeniem. Cele dotyku ≥48 × 48 dp, kontrast tekstu ≥4,5:1 i istotnych oznaczeń ≥3:1. Przy 200% tekstu wiersze mogą przejść do pionu. Ograniczony ruch upraszcza dekoracyjne przejścia UI z zachowaniem istniejących animacji postaci. Stały jasny Playful Cozy przy obu trybach nocnych systemu.

## Przykładowe teksty PL/EN — materiał wejściowy dla JIV-83

Jive mówi krótko i po swojemu. Może się ucieszyć, zmartwić, nadąsać albo zażartować z siebie. Emocje należą do postaci. Tekst nie obwinia użytkownika i nie sugeruje, że musi poprawić humor Jive’a. HIDDEN opisuje zachowanie w trzeciej osobie. Funkcjonalne etykiety, zapis i błędy są prostymi komunikatami aplikacji. Żart nie zmienia znaczenia zdarzenia. JIV-81 nadal dostarcza kontekst i intensywność, a JIV-83 odpowiada za docelowy katalog, plurale, formatowanie, fallback i zasoby PL/EN offline.

| Kontekst | Polski | English |
| --- | --- | --- |
| EMPTY / pierwsze kroki | Hej! Od jakiego małego kroku zaczniemy? | Hey! What little step shall we start with? |
| SCHEDULED | Ruszamy {data}. Będę wypatrywać! | We start on {date}. I’ll keep an eye out! |
| Bez obowiązku | Dziś wolne. Można rozprostować nogi! | A day off! Time to stretch my legs. |
| READY / CALM | To co, po jednym małym kroku? | How about one little step? |
| WATCHFUL | Masz chwilkę? Jeden krok w zupełności wystarczy na początek. | Got a minute? One little step is plenty to start. |
| PUSHY | Czasu zostało niewiele. Jeśli masz chwilę, zrób dziś mały krok. | Time’s getting short. If you have a moment, take one little step today. |
| ALARM, cel poza zasięgiem | Tym razem nie zdążymy do celu. Jeden krok wciąż się liczy. | We won’t reach the goal this time. One step still counts. |
| RECORDED DAILY / WEEKLY | Zapisane! Aż mi się chce podskoczyć. | All logged! I feel like doing a little hop. |
| WEEKLY — próg osiągnięty, okres otwarty | Masz już tyle kroków, ile trzeba. Na podsumowanie poczekamy do końca tygodnia. | You’ve got the steps you need. We’ll wrap things up at the end of the week. |
| FULL_SUCCESS | Udało się osiągnąć cały cel! Przybij piątkę. | You reached the whole goal! High five. |
| CONDITIONAL_SUCCESS | Tym razem pominięcie pomogło domknąć cel. Twoje kroki są zapisane. | A skip helped this time. The steps you took are all saved. |
| FAILURE / F1–F3 | Tym razem celu nie udało się osiągnąć. Od kolejnego kroku można zacząć od nowa. | The goal didn’t work out this time. There’s always another little step. |
| SKIP / neutralny wynik | Pominięcie zapisane. Zrobimy następny krok, kiedy będzie na niego czas. | Skip saved. We’ll take the next step when there’s time for it. |
| PAUSED | Chwila przerwy? Jasne, ja się tu rozgoszczę. | Taking a break? Sure, I’ll get comfy. |
| RESUME | Nawyk wznowiony. Możesz znów zrobić mały krok. | Your habit is back on. You can take a little step again. |
| HIDDEN / ACTIVE | Jive się nadąsał i nie chce na razie wychodzić ze swojej kryjówki | Jive’s a little grumpy and wants to stay in his hideout for now. |
| HIDDEN / PAUSED | Jive siedzi w kryjówce. Ty też masz chwilę przerwy. | Jive’s staying in his hideout for now. You’re on a break too. Take your time. |
| RETURN | No dobra, już się nie gniewam. Fajnie znów Cię widzieć! | All right, I’m done sulking. It’s good to see you again! |
| COMPLETED | Cykl zakończony. Zobacz swoją drogę. | Cycle complete. Look how far you’ve come. |
| Jive / widoczny | O, to Ty! Fajnie, że wpadasz. | Oh, it’s you! Glad you stopped by. |
| Jive / widoczny, śpi | Jive śpi. Chyba śni mu się coś miłego. | Jive’s asleep. Looks like he’s having a good dream. |
| Jive / HIDDEN, gdy wybrano wyjaśnienie | Jive schował się po kilku trudniejszych dniach lub tygodniach. Może wrócić, kiedy przy następnym podsumowaniu cały cel będzie osiągnięty. | Jive’s hiding after a few tougher days or weeks. He can come back when a check shows you’ve reached the whole goal. |
| Fallback poprawnego odczytu | Małe kroki też robią różnicę. | Little steps make a difference too. |
| Ładowanie / błąd odczytu / błąd zapisu | Sprawdzamy, jak się ma Jive… / Nie udało się sprawdzić, jak się ma Jive. / Nie udało się zapisać. | Checking how Jive’s doing… / Couldn’t check how Jive’s doing. / Couldn’t save. |

Warunki rozliczeń należą do doboru tekstu. Komunikat po zapisie potwierdza wpis, a tekst o liczbie kroków w otwartym tygodniu nie potwierdza jego wyniku. Pełny sukces i sukces z pominięciem mają odrębne komunikaty. W HIDDEN + PAUSED karta pokazuje „Wznów”, a chmurka zachowuje informację o kryjówce. Warianty makiet mogą zawijać ten sam tekst na różne sposoby. Przy 200% tekstu można dobrać dłuższy wariant demonstracyjny do sprawdzenia fallbacku.

Proponowany wybór wariantu zachowuje identyfikator stabilny dla klucza zdarzenia i kontekstu (np. cykl i okres), wspólny dla obu języków. Brak wspieranego wariantu prowadzi do neutralnego tekstu tego samego zdarzenia, następnie do jawnego domyślnego stanu pasującego do sytuacji. HIDDEN/HIDDEN + PAUSED i RETURN mają własny semantyczny fallback. Stan powrotu bez potwierdzonego zdarzenia wybiera zwykły komunikat bieżącego stanu. Brak AI, sieci, migracji i zależności od losowania przy wejściu.

## Przekazanie i akceptacja

- [Makiety pełnoekranowe](design-references/jive-condition-mockups/README.md) pokazują widoczną kondycję, ukrycie, awaryjne ułożenie oraz kolizje stanów. Zatwierdzenie dotyczy wyglądu i zachowania. Teksty stanowią materiał dla JIV-83.
- [JIV-83](https://linear.app/jivana/issue/JIV-83) odpowiada za zasoby, wybór i fallback po JIV-81. [JIV-85 Stage 2](https://linear.app/jivana/issue/JIV-85) odpowiada za jedno miejsce komunikatu, spójny odczyt, warunek RETURN oraz zachowanie Home. [JIV-111](https://linear.app/jivana/issue/JIV-111) odpowiada za zakładkę Jive, z tym samym stanem i rendererem. JIV-117 zamyka dowód końcowego renderu po Stage 2.
- W tej zmianie weryfikujemy treść, odnośniki, zakres diffu, źródła i czytelność makiet. W implementacji ryzyko obejmuje fałszywy RETURN po korekcie i archiwizacji, jednoczesne skutki końca cyklu, aktywny drugi kwalifikujący się cykl, restart, odczyt bez sieci oraz ściśnięcie treści. Testy ukierunkowane obejmą macierz priorytetów, PL/EN i reguły fallbacku, pomiar pełnego tekstu, fokus, Back i rzeczywisty render. API 35 / `devDebug` stanowi punkt wyjścia. Po stabilnej integracji Stage 2 wykonać pełną instrumentację DEV i render w PL/EN przy 320 dp / 200%, na standardowym i szerokim oknie, z systemowym night mode w obu położeniach. Dobrać kontrole PROD w razie zmiany jego konfiguracji lub ryzyka różnic między wariantami. Pełna regresja PROD obowiązuje przed wydaniem MVP. Wyniki wykonawcze tej zmiany mają status NOT RUN ze względu na zakres dokumentacyjny. [Risk-Based Testing](../development/testing-strategy.md).
