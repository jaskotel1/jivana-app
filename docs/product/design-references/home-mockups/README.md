# Home — końcowy handoff wizualny JIV-103

**APPROVED — OSTATECZNA AKCEPTACJA WIZUALNA — 2026-12-16.** Sześć pełnoekranowych makiet,
bez implementacji Compose. [HOME_SPEC](../../HOME_SPEC.md) pozostaje źródłem
kontraktów i macierzy stanów. 17 decyzji produktowych, kontrakty oraz JIV-131/132
zaakceptowane po review `29da106`. Źródło akceptacji wizualnej: Marek Janczak,
właściciel produktu, czat „JIV-103 — akceptacja wizualna”, 2026-12-16:
wszystkie sześć makiet zaakceptowane pod warunkiem usunięcia powielonych
liczników; brak pozostałych uwag wizualnych.

Usunięto powtórne podsumowanie „Pozostałe jednostki: Pauza 2 · Skip 3”
w DAILY przed, WEEKLY_TARGET i HIDDEN. Liczniki pozostały przy przyciskach.
Empty, DAILY po i PAUSED bez zmian. Pozostawiono informację o przyczynie
niedostępności pauzy/Skip; nie jest licznikiem. Brak innych zmian wizualnych
lub funkcjonalnych. JIV-131/132 zachowane.

Marek Janczak, właściciel produktu, w czacie „JIV-103 — końcowa akceptacja”
2026-12-16 ostatecznie zaakceptował wszystkie sześć poprawionych makiet z
commita `87ecb00` oraz HOME_SPEC, bez dodatkowych uwag. Poprzedni warunek
usunięcia liczników został potwierdzony; nie pozostaje oczekiwanie na review.
Zakres: Empty, DAILY przed, DAILY po, WEEKLY_TARGET, PAUSED i HIDDEN.
Merge PR #56 autoryzowany po kontrolach; JIV-103 Done po potwierdzonym merge.

| Empty | DAILY przed wykonaniem | DAILY po wykonaniu |
| --- | --- | --- |
| [![Empty](01-empty.png)](01-empty.png) | [![DAILY przed](02-daily-before.png)](02-daily-before.png) | [![DAILY po](03-daily-after.png)](03-daily-after.png) |

| WEEKLY_TARGET | PAUSED | HIDDEN |
| --- | --- | --- |
| [![WEEKLY_TARGET](04-weekly-target.png)](04-weekly-target.png) | [![PAUSED](05-paused.png)](05-paused.png) | [![HIDDEN](06-hidden.png)](06-hidden.png) |

## Źródła i zachowane proporcje

- Niezmienny punkt odniesienia: [rzeczywisty render ffcc5e2](https://github.com/jaskotel1/jivana-app/blob/ffcc5e2/docs/product/design-references/jive-room/verification/home-equipped.png).
- Pięć widocznych scen wykorzystuje bezpośrednio obszar pokoju tego PNG:
  x=0, y=136, szerokość 1080, wysokość 1164. Żadnego przerysowania Jive’a,
  przesuwania wyposażenia ani zmiany kadru. Artboard ma szerokość 411;
  scena zachowuje wysokość wynikającą z ramki 1087×1446 i viewportu 81%.
- HIDDEN: oryginalne `jive_room_base.webp` + 10 RGBA WebP z ffcc5e2;
  te same sloty, kotwice, proporcje i kolejność z `JiveRoomScene.kt`.
  Brak maskotki, cienia i efektów; brak nowego obrazu tła lub retuszu.
- Ikony dolnej nawigacji i Menu: oryginalne ścieżki `ic_nav_*.xml` z ffcc5e2.
  Biały pasek i lawendowa kapsuła zachowane. Karty i kontrolki korzystają
  z ról Playful Cozy: surfaceContainerLowest, primary, Success, Warning,
  disabled oraz systemowego kroju bezszeryfowego.
- Eksport: sześć PNG 1233×3000, artboard 411×1000 przy 3×. To statyczne
  kompozycje projektu, nie zrzuty emulatora ani deklaracja działania Compose.

## Odczyt makiet

Okrągła akcja ma 54 jednostki układu. Jasny stan przed wykonaniem i zielony
stan z białym ✓ po zapisie; cofnięcie pozostaje w Korekcie. DAILY po wykonaniu
zachowuje saldo 240, ponieważ bieżący okres nie został jeszcze rozliczony.
WEEKLY_TARGET pokazuje 2 wykonania, cel i próg 3 oraz otwarty tydzień, bez
udawania FULL_SUCCESS. PAUSED pokazuje zamrożone 25/60 i 35 pozostałych,
Wznów oraz niedostępne nowe Skip. HIDDEN zachowuje pokój i akcje; komunikat
bez ogonka nie sugeruje obecności niewidocznej postaci. Przykładowe copy dymków
nie stanowi implementacji ani kompletnej akceptacji katalogu JIV-83.

Limity 3 Skip / 2 starty pauzy są bieżącymi danymi przykładowego cyklu,
nie stałymi docelowych komponentów. Zasady konfiguracji pozostają w JIV-132.
Pozostałe stany i fallback dymku przy dużym tekście pozostają w HOME_SPEC.

Weryfikacja dokumentacyjna: oglądnięto wszystkie sześć eksportów pod kątem
czytelności, kolizji, ciągłości sceny, braku Jive’a w hidden, kompletności kart,
kontrolek i nawigacji; sprawdzono wymiary, odnośniki i zakres diffu.
Bez buildów, emulatorów, instrumentacji ani zmian PR #55. Akceptacja JIV-103 zakończona.


Weryfikacja poprawki liczników: porównanie pikselowe z poprzednim commitem
wykazało zmiany wyłącznie w podpisie pod przyciskami (5958 pikseli na makietę):
DAILY przed i HIDDEN x=98–688, y=2511–2545; WEEKLY_TARGET x=98–688,
y=2619–2653. Współrzędne eksportu 1233×3000. Pozostałe trzy obrazy identyczne.
