# JIV-110 — Kondycja Jive’a, ukrycie i powrót

Plan i decyzje prezentacyjne zaakceptował właściciel w rozmowie JIV-110. Poniższe kompozycje i przykładowe teksty są do końcowej akceptacji wizualnej. Baza audytu to develop `3acb578`. Obowiązują [HOME_SPEC](HOME_SPEC.md), [Design System](jivana-design-system.md), [wariant A nawigacji](mvp-navigation-variant-a.md) i [reguły JIV-79](../development/jive-period-condition.md).

## Ekran Jive

Scena jest pierwszym elementem treści. Zachowuje zaakceptowane tło, dziesięć slotów, kadr, skalę postaci, punkt osadzenia, renderer i czasy animacji. Pod sceną pojawia się krótka wiadomość i miękka karta „Jak się ma Jive?”. Trzy wiersze mają ikonę 24 dp, słowny stan i jedno zdanie wyjaśnienia. Lawendowe i brzoskwiniowe powierzchnie Playful Cozy, zaokrąglenia i ciepły język utrzymują charakter pokoju. Znaczenie stanu pozostaje dostępne tekstowo. Karta używa wspólnego marginesu 16 dp, odstępu sekcji 24 dp, promienia 24 dp i wypełnienia 16 dp. Szeroka kolumna treści ma do 600 dp.

| Wymiar | Słownik PL / EN, od najniższego lub najmniej sennego poziomu | Wyjaśnienie i istniejące zachowanie |
| --- | --- | --- |
| Nastrój | Bardzo przygaszony / Very down · Przygaszony / Down · Smutny / Sad · Spokojny / Calm · Pogodny / Cheerful · Radosny / Joyful · Zachwycony / Delighted | DEVASTATED → VERY_SAD → SAD → NEUTRAL → HAPPY → VERY_HAPPY → ECSTATIC. Nastrój zmienia się wraz z rozliczonymi okresami. Warstwa mimiki i spojrzenia pozostaje w rendererze. |
| Energia | Bardzo mała / Very low · Mała / Low · Obniżona / Reduced · Zwykła / Usual | EXHAUSTED → VERY_TIRED → TIRED → NORMAL. Energia pokazuje dłuższy rytm aktywności, a renderer odzwierciedla ją tempem i postawą. |
| Senność | Czuwa / Awake · Senny / Sleepy · Bardzo senny / Very sleepy · Śpi / Asleep | AWAKE → SLEEPY → VERY_SLEEPY → SLEEPING. Senność zależy od dłuższego wzorca małej aktywności. Oczy i ruch zachowują aktualne zachowanie. |

Wymiary mogą się różnić jednocześnie, np. „Pogodny”, „Mała”, „Czuwa”. Bez procentów, punktacji kondycji ani zaleceń dotyczących zdrowia użytkownika. Przy braku historii po poprawnym odczycie objaśniamy początkowe stany domenowe i proponujemy pierwszy krok. Podczas pierwszego odczytu pokazujemy LoadingState do czasu otrzymania wiarygodnych danych, ponieważ bieżący kontroler startuje od domyślnego `JiveCondition()`. Błąd bez danych pokazuje ErrorState z ponowieniem. Przy ostatnich danych zachowujemy je z informacją o nieudanym odświeżeniu. HIDDEN usuwa postać, cień i efekty, ale zachowuje kartę trzech potwierdzonych wymiarów i oddzielnie objaśnia widoczność. Śpiący Jive pozostaje widoczny.

Jive jest dostępny z dolnej zakładki i pomocniczego „O kondycji / About Jive” przy scenie Home. Odnośnik po scenie ma osobny cel dotyku i nie jest główną akcją nawyku. „Wróć do nawyku / Back to your habit” oraz Back z korzenia Jive otwierają Home i zachowują kontekst. Ponowny wybór bieżącej zakładki zachowuje przewinięcie. Menu i powrót z Ustawień zgodnie z wariantem A. Wyjaśnienie pozostaje dobrowolne, a Home udostępnia właściwą akcję także przy ukryciu.

## Widoczność i powrót

- Źródłem widoczności pozostaje `JiveCondition.hidden`. F4+ ukrywa Jive’a, jeżeli co najmniej jeden kwalifikujący się cykl ACTIVE lub PAUSED utrzymuje tę dyrektywę. F1/F2 ograniczają nastrój bez zmiany punktów, F3 obniża nastrój do minimum i resetuje tylko punkty własnego cyklu. Historia resetów, osiągnięcia i przedmioty pozostają zgodne z domeną.
- Zamknięty FULL_SUCCESS kasuje serię tylko własnego cyklu i podnosi sufit nastroju o jeden poziom. Jive jest widoczny, gdy żaden kwalifikujący cykl go nie ukrywa. Widoczna postać używa rzeczywistej kondycji. Otwarte wykonanie DAILY lub WEEKLY_TARGET, sukces warunkowy, Pause, Resume i neutralny Skip nie uprawniają do RETURN. Brak kwalifikujących cykli, archiwizacja lub rekalkulacja korekty mogą zmienić widoczność bez motywacyjnego RETURN.
- Trwały `FailureEffectKind.RESTORE` istnieje. [FailureRecoveryPersistence](../../app/src/main/java/com/uniccomj/jivana/data/repository/FailureRecoveryPersistence.kt) zapisuje go dla epizodu F4+ zakończonego FULL_SUCCESS, z identyfikatorem cyklu i okresu, rewizją oraz stanem aktywności. Efekt może powstać podczas rekalkulacji historii. Ponowna aktywacja wpisu może zachować pierwotną rewizję i czas. [RoomFailureRecoveryRepository](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomFailureRecoveryRepository.kt) udostępnia historię per cykl i odświeża rozliczenia przy odczycie. [RoomHabitHistoryRepository](../../app/src/main/java/com/uniccomj/jivana/data/repository/RoomHabitHistoryRepository.kt) dostarcza atomową projekcję kondycji, lecz nie przekazuje efektu ani przyczyny zmiany do Home. Samo `hidden: true → false`, sam czas wpisu i osobne równoległe kolektory nie dowodzą przyczyny.
- **Decyzja techniczna przed Stage 2.** Zalecany jest sygnał w kontrakcie odczytu prezentacji oparty na już zatwierdzonej rewizji, z identyfikatorem efektu i okresu, przyczyną rozliczenia oraz potwierdzoną zmianą globalnej widoczności w tej samej spójnej obserwacji. Trzeba ustalić, gdzie obecny przepływ może wiarygodnie przekazać przyczynę i związek obu projekcji. Odczyt historii RESTORE sam w sobie tego nie zapewnia. Do czasu potwierdzenia źródła prezentujemy aktualny zwykły status, bez komunikatu RETURN. Brak powiązania zgłaszamy jako otwarty warunek akceptacji implementacji, a nie jako pokryty przypadek. Nie zmieniamy reguł ani zapisu punktów i kondycji.
- **Czas prezentacji.** Wiarygodny RETURN ma pierwszeństwo i pozostaje widoczny przez bieżącą wizytę, bez timera. Zastępuje go pierwsze późniejsze zdarzenie dotyczące bieżącego nawyku, które samo kwalifikuje się do komunikatu (np. potwierdzony zapis, pauza, nowe rozliczenie), zmiana aktywnego kontekstu lub nowe HIDDEN. Zwykłe odświeżenie, zmiana rozmiaru, rekompozycja i zmiana języka zachowują bieżący wybór i aktualizują jego lokalizację. Opuszczenie Home kończy prezentację. Ponowne wejście i restart inicjują zwykły aktualny stan, bez szukania zaległego RETURN w historii i bez odtwarzania reakcji. Na nieobserwowanym przejściu przy zimnym starcie pokazujemy aktualny stan.
- **RETURN i COMPLETED.** Jeśli to samo zatwierdzone rozliczenie jednocześnie kończy cykl i wiarygodnie przywraca widoczność, RETURN wygrywa miejsce dymku. Karta nawyku pokazuje „Cykl zakończony”, 60/60 i saldo. Jeśli cykl tylko przestał kwalifikować się do ukrycia albo związek przyczynowy jest niepewny, wygrywa COMPLETED. Gdy COMPLETED jest pierwszym późniejszym rozliczeniem już po pokazaniu RETURN, zastępuje RETURN. W obu wariantach brak aktywnego przycisku wykonania.

## Jeden komunikat na Home

Kolejność dla jednej spójnej obserwacji: **HIDDEN → kwalifikujący się RETURN → PAUSED / COMPLETED / EMPTY / SCHEDULED → nowo potwierdzony zapis, Skip albo wynik okresu → bieżący kontekst/ryzyko → neutralny fallback**. Przy zapisie, który od razu osiąga próg otwartego tygodnia, komunikat o osiągnięciu progu ma pierwszeństwo przed ogólnym potwierdzeniem zapisu. Statusy karty nawyku, błędy odczytu i komunikaty przy zapisie pozostają funkcjonalną treścią ekranu. Nie dodają drugiego dymku. Jeśli jednocześnie HIDDEN + PAUSED, pojawia się jeden neutralny komunikat ukrycia z kontekstem pauzy. „Wznów” pozostaje na karcie nawyku. Przy braku miejsca komunikat ukrycia pozostaje dostępny pod sceną. Stan loading lub błąd nie generuje sukcesu, porażki ani ukrycia z braku danych.

**Ułożenie.** Dymek widocznego Jive’a jest nad postacią. HIDDEN używa tej samej bezpiecznej strefy i powierzchni DS bez ogonka. Cała zmierzona treść, z paddingiem, musi mieścić się przy rzeczywistym rozmiarze i kroju tekstu. Sprawdzić najgorszą klatkę ruchu, Menu i znaczące elementy wyposażenia. Gdy nie mieści się choćby w jednym wymiarze, cały pojedynczy komunikat przechodzi pod pokój, przed kartę nawyku, jako rosnący panel bez ogonka. Pełne zawijanie, bez skracania i skalowania w dół. „O kondycji” jest osobnym elementem w przepływie treści. Wąskie okna składają dodatkowe kontrolki pionowo, działania pozostają osiągalne przewijaniem.

**Dostępność.** Porządek odczytu Menu → postać lub objaśnienie ukrycia → komunikat → odnośnik → działania. Ikony dekoracyjne nie dublują etykiet. Zmiany komunikatu po zatwierdzonym zdarzeniu ogłaszamy raz, bez zmiany fokusu. Przeniesienie tego samego tekstu ze sceny pod pokój nie jest nowym zdarzeniem. Cele dotyku ≥48 × 48 dp, kontrast tekstu ≥4,5:1 i istotnych oznaczeń ≥3:1. Przy 200% tekstu wiersze mogą przejść do pionu. Ograniczony ruch upraszcza dekoracyjne przejścia UI z zachowaniem istniejących animacji postaci. Stały jasny Playful Cozy przy obu trybach nocnych systemu.

## Przykładowe teksty PL/EN — materiał wejściowy dla JIV-83

Głos Jive’a jest ciepły i prosty. Pierwsza osoba pasuje do wypowiedzi widocznej postaci. Informacje o ukryciu i operacjach używają neutralnego głosu aplikacji. Żart nie dotyczy porażki, długu ani potrzeby opieki nad Jive’em. ALARM informuje jasno o sytuacji bez alarmistycznej formy. Źródłem zdarzenia i intensywności pozostaje JIV-81. Poniższe teksty ilustrują intencję, a katalog JIV-83 zapewni pokrycie wspieranych par, plurale, formatowanie, fallback i zasoby PL/EN offline.

| Kontekst | Polski | English |
| --- | --- | --- |
| EMPTY / pierwsze kroki | Zaczniemy od czegoś małego? | Shall we start with something small? |
| SCHEDULED | Zaczynamy {data}. Do zobaczenia! | We start on {date}. See you then! |
| Bez obowiązku | Dziś jest dzień bez zaplanowanego kroku. | There’s no step scheduled for today. |
| READY / CALM | Gotowy na mały krok? Jestem obok. | Ready for a small step? I’m right here. |
| WATCHFUL | Jeśli masz chwilę, to dobry moment na mały krok. | If you have a moment, this could be a good time for a step. |
| PUSHY | Okres dobiega końca. Jeśli możesz, zrób dziś jeden krok. | This period is nearly over. If you can, take one step today. |
| ALARM, cel poza zasięgiem | Tego celu już nie da się osiągnąć w tym okresie. Dzisiejszy krok nadal ma znaczenie. | This period’s goal is out of reach. A step today still matters. |
| RECORDED DAILY / WEEKLY | Krok zapisany. Dobra robota! | Step recorded. Nicely done! |
| WEEKLY — próg osiągnięty, okres otwarty | Masz już potrzebne wykonania. Rozliczenie nastąpi po zakończeniu tygodnia. | You’ve logged the steps you need. The week will settle once it ends. |
| FULL_SUCCESS | Okres zakończony pełnym sukcesem. Dobrze nam idzie! | Full success for this period. We’re finding our rhythm! |
| CONDITIONAL_SUCCESS | Wynik uwzględnia pominięcie. Zapisane kroki zostają. | This result includes a skip. Your recorded steps stay. |
| FAILURE / F1–F3 | Cel tego okresu nie został osiągnięty. Zacznijmy od kolejnego małego kroku. | This period’s goal wasn’t reached. Let’s start with the next small step. |
| SKIP / neutralny wynik | Pominięcie zapisane. Kolejny krok możesz zrobić w swoim tempie. | Skip recorded. Take your next step at your own pace. |
| PAUSED | Możesz wrócić w swoim tempie. | Come back at your own pace. |
| RESUME | Nawyk wznowiony. Możesz znów zrobić mały krok. | Your habit has resumed. You can take a small step again. |
| HIDDEN / ACTIVE | Jive jest ukryty. Pełny sukces po rozliczeniu pomaga mu wrócić. | Jive is hidden. A period settled as a full success helps him return. |
| HIDDEN / PAUSED | Jive jest ukryty. Po wznowieniu możesz wrócić do nawyku w swoim tempie. | Jive is hidden. Once you resume, you can get back to your habit at your own pace. |
| RETURN | Miło znów Cię widzieć! Wróciłem po rozliczeniu pełnego sukcesu. | Good to see you again! I’m back after a full-success result. |
| COMPLETED | Cykl zakończony. Możesz zobaczyć, jaką drogę już masz za sobą. | Cycle complete. Take a moment to see how far you’ve come. |
| Jive / widoczny | Miło, że zaglądasz. Zobacz, jak się dziś mam. | I’m glad you stopped by. See how I’m doing today. |
| Jive / widoczny, śpi | Jive śpi. Jego kondycję możesz sprawdzić poniżej. | Jive is asleep. You can see how he’s doing below. |
| Jive / hidden, wyjaśnienie | Jive jest ukryty po serii okresów bez osiągniętego celu. Po rozliczeniu pełnego sukcesu może wrócić. | Jive is hidden after several periods without reaching the goal. He can return after a period is settled as a full success. |
| Fallback poprawnego odczytu | Każdy mały krok się liczy. | Every little step counts. |
| Loading / błąd odczytu / błąd zapisu | Wczytywanie kondycji… / Nie udało się odświeżyć kondycji. / Nie udało się zapisać. | Loading condition… / Couldn’t refresh Jive’s condition. / Couldn’t save. |

Proponowany wybór wariantu zachowuje identyfikator stabilny dla klucza zdarzenia i kontekstu (np. cykl i okres), wspólny dla obu języków. Brak wspieranego wariantu prowadzi do neutralnego tekstu tego samego zdarzenia, następnie do jawnego domyślnego stanu pasującego do sytuacji. HIDDEN/HIDDEN + PAUSED i RETURN mają własny semantyczny fallback. Stan powrotu bez potwierdzonego zdarzenia wybiera zwykły komunikat bieżącego stanu. Brak AI, sieci, migracji i zależności od losowania przy wejściu.

## Przekazanie i akceptacja

- [Makiety pełnoekranowe](design-references/jive-condition-mockups/README.md) pokazują widoczną kondycję, ukrycie, awaryjne ułożenie oraz kolizje stanów. Zatwierdzenie dotyczy wyglądu i zachowania. Teksty stanowią materiał dla JIV-83.
- [JIV-83](https://linear.app/jivana/issue/JIV-83) odpowiada za zasoby, wybór i fallback po JIV-81. [JIV-85 Stage 2](https://linear.app/jivana/issue/JIV-85) odpowiada za jedno miejsce komunikatu, spójny odczyt, warunek RETURN oraz zachowanie Home. [JIV-111](https://linear.app/jivana/issue/JIV-111) odpowiada za zakładkę Jive, z tym samym stanem i rendererem. JIV-117 zamyka dowód końcowego renderu po Stage 2.
- [Risk-Based Testing](../development/testing-strategy.md). W tej zmianie weryfikujemy treść, odnośniki, zakres diffu, źródła i czytelność makiet. W implementacji ryzyko obejmuje fałszywy RETURN po korekcie i archiwizacji, jednoczesne skutki końca cyklu, aktywny drugi kwalifikujący się cykl, restart, odczyt bez sieci oraz ściśnięcie treści. Testy ukierunkowane obejmą macierz priorytetów, PL/EN i reguły fallbacku, pomiar pełnego tekstu, fokus, Back i rzeczywisty render. API 35 / devDebug stanowi punkt wyjścia. Po stabilnej integracji Stage 2 pełna instrumentacja DEV/PROD i render w PL/EN przy 320 dp / 200%, na standardowym i szerokim oknie, z systemowym night mode w obu położeniach. Wyniki wykonawcze tej zmiany dokumentacyjnej mają status NOT RUN.
