# JIV-122 · Implementacja i odbiór osiągnięć

[Zatwierdzona specyfikacja P1–P6](../../product/ACHIEVEMENTS_SPEC.md) · [Manifest grafik JIV-121](../../product/design-references/achievement-badges/manifest.tsv) · [Zadanie JIV-122](https://linear.app/jivana/issue/JIV-122)

## Implementacja

Osiągnięcia korzystają z zapisów wykonania, kanonicznych rozliczeń, kalendarza cyklu i finalizacji. Aktywność profilu liczy unikalne lokalne daty. Serie pojedynczego nawyku używają jego jednostki rozliczenia i liczą się w obrębie cyklu. Tygodnie wspólne używają pełnego okresu poniedziałek–niedziela, a seria pary zachowuje tożsamość dwóch `habitId` również przy legalnym następcy.

Kandydat pojawia się po zatwierdzeniu dowodu. Do utrwalenia odwracalnego dowodu upływa 48 godzin w UTC i muszą zostać zamknięte jego lokalne daty. Kandydat jest sprawdzany po zmianie źródła, wznowieniu aplikacji i po upływie terminu podczas aktywnej sesji. Zwalidowana historia zastana zasila kolekcję bez sygnału celebracji. Odznaki za finalizacje są utrwalane po zweryfikowaniu kwalifikującej się finalizacji.

Jive otwiera gablotę także po ukryciu postaci. Home pokazuje zwięzły komunikat po zapisie kwalifikującego wykonania. Gablota grupuje przyznania według typu, zachowuje kolejność sekcji i umożliwia przejście do szczegółów. Dwie kolumny medalowe zmieniają się w jedną przy dużym tekście. W repozytorium pozostaje kontrakt obserwacji i potwierdzania trwałego sygnału dla JIV-141.

## Migracja Room 14 → 15

Automatyczna migracja Room dodaje cztery tabele. Eksport schematu potwierdza identyczne definicje wszystkich dotychczasowych tabel.

| Tabela | Dane |
|---|---|
| `achievement_records` | Kandydaci i trwałe przyznania z kluczem `(profileId, badgeId, scopeKey)`, dowodem, wersją reguły i czasami UTC |
| `achievement_sources` | Czas i pochodzenie źródła zarejestrowane w transakcji wykonania lub rozliczenia |
| `achievement_closure` | Utrwalona zamknięta data biznesowa oraz granica historii zastanej |
| `achievement_home_presentations` | Deduplikacja komunikatów Home po cofnięciu, ponowieniu lub restarcie |

Rewalidacja, przyznanie i zapis sygnału odbywają się w jednej transakcji Room. Korekty mogą usunąć albo zastąpić kandydata. Po utrwaleniu zmieniają bieżący postęp, a zapis przyznania zachowuje dowód i datę. Sygnał JIV-141 pozostaje do potwierdzenia przez przyszłego konsumenta.

## Weryfikacja oparta na ryzyku

| Ryzyko | Weryfikacja |
|---|---|
| Zmiana zapisów, granic i współbieżność | Macierz progów 23 definicji, stały zegar, zmiana strefy i cofnięcie zegara, ponowny zapis, równoległa rewalidacja, odtworzenie bazy i brak duplikatu sygnału |
| Rozliczenia i identyfikatory | Mieszane harmonogramy, progi od dwóch do pięciu nawyków, pauzy, częściowe i nierozliczone tygodnie, FAILURE, zmiana pary i kontynuacja cyklu |
| Dane istniejące i skutki F3/F4 | Migracja 14 → 15 i dotychczasowe ścieżki migracji, ciche przyznanie przed i po rozliczeniu zastanej historii, F3/F4, reset punktów i archiwizacja |
| Nawigacja i czytelność | Klikalność kart i medali, wejście z widocznego oraz ukrytego Jive’a, szczegóły i stany pusty, ładowania i błędu, rendery PL i EN przy 411 dp / 100%, 320 dp / 100% oraz 320 dp / 200% |

Preflight emulatora API 35 potwierdził **Normal DEV data** oraz **Device time**. Testy repozytorium i migracji używają izolowanych baz. Test 48 godzin używa kontrolowanego zegara i restartu połączenia z bazą. Próba 411 dp obejmowała wykonanie testów w trybie samolotowym.

Pełna regresja DEV czeka na akceptację wizualną. Szczegółowy audyt TalkBack pozostaje częścią audytu MVP.

[Zrzuty z emulatora i wyniki](gallery.md)

## Odbiór wizualny PR #91

Zaakceptowane poprawki zwiększają medal w szczegółach z 96 do 120 dp. Tytuł odznaki ma osobną hierarchię i może zawijać się przy dużym tekście. Gablota zachowuje wcześniejszy rozmiar medali w obu konfiguracjach. Wspólny pasek postępu używa lawendy `primaryContainer` i fioletu `primary`. Przy zerze cały pasek jest lawendowy. Wypełnienie jest proporcjonalne, bez znacznika na końcu.

Szerokość gabloty pochodzi z aktualnego kontenera okna. Kategorie przechowują niemutowalny zestaw, zapisywany przez Compose jako lista. Test przywrócenia stanu potwierdza zachowanie rozwiniętej kategorii. Android Lint potwierdza usunięcie obu ostrzeżeń dotyczących tych miejsc w gablocie.

| Ryzyko | Weryfikacja odbiorowa |
| --- | --- |
| Mylący odczyt postępu | Semantyka i piksele dla 0%, 50% i 100%. Próbka obejmuje pusty koniec paska. |
| Skala medalu i zawinięcie tekstu | Wymiary medalu w gablocie i szczegółach, PL/EN na API 35 przy 411 dp / 100% i 320 dp / 200%. |
| Błędny ekran na zrzucie | Przed zapisem test potwierdza tytuł szczegółów i zniknięcie listy. Zrzut pobiera wyrenderowaną klatkę. Powtórzono również galerię przy 320 dp / 100%. |
| Dostęp do kolekcji | Wejście z Jive przy widocznej i ukrytej postaci oraz przejście z komunikatu Home po wykonaniu nawyku. |

Preflight odbiorowy potwierdził **Normal DEV data** i **Device time** na API 35. APK zaktualizowano na emulatorze z zachowaniem jego danych. W pierwszej próbie test pikselowy objął margines dostępności komponentu. Kolejny przebieg lokalizuje faktycznie narysowany pasek, sprawdza jego kolory i wykrywa fiolet na pustym końcu. Przy dużym tekście test przewija ekran przed wznowieniem zamrożonego zegara Compose.

Pełna regresja DEV ma status NOT RUN do akceptacji wyglądu na Motoroli. Szczegółowy audyt TalkBack pozostaje do audytu MVP. Kontrole migracji 14 → 15 przeszły w poprzednim etapie. Poprawki odbiorowe dotyczą wyłącznie warstwy UI i testów.

[Galeria przed i po oraz trzy stany szczegółów](gallery.md)

### Wyniki odbioru

- API 35 przed poprawką · 4 testy galerii w PL/EN, po dwa dla 411 dp / 100% i 320 dp / 200%.
- API 35 po poprawce · 18 testów celowanych. 8 przy 411 dp / 100%, 8 przy 320 dp / 200% i 2 przy 320 dp / 100%.
- 509 testów JVM, ktlint, detekt, Android Lint i kompilacja DEV · PASS. Android Lint raportuje 0 błędów i 83 ostrzeżenia poza zmienionymi komponentami.
- Pakiet `com.uniccomj.jivana.dev` zawiera ARM64. Jego publiczny podpis jest zgodny z podpisem bazowego APK DEV. Ręczna weryfikacja na Motoroli czeka na instalację właściciela. [Instrukcja aktualizacji DEV](../setup.md#podpis-aktualizacji-na-motoroli)
