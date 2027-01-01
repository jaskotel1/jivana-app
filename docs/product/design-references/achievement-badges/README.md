# JIV-121 · Zestaw 23 odznak

**Właściciel zaakceptował wizualnie wszystkie 23 odznaki.** Akceptacja dotyczy zestawu z commita `18a0aa0c6cdd72b77360cce1d6712d64dbbd4c93` w [PR #90](https://github.com/jaskotel1/jivana-app/pull/90). Zestaw powstał z pierwszych czterech zatwierdzonych plansz JIV-120. Każda grafika zawiera medal i jego miękki, półprzezroczysty cień. Podpisy w galerii są tekstem kontrolnym poza grafiką. Cztery oryginalne plansze oraz źródło decyzji właściciela są dostępne w [referencjach JIV-120](../achievements-mockups/README.md#plansze-właściciela--owners-reference-boards). [Zatwierdzony brief](../../ACHIEVEMENTS_SPEC.md#brief-jiv-121) · [JIV-121 w Linear](https://linear.app/jivana/issue/JIV-121).

## Galeria zaakceptowanych odznak

Każda plansza rozmiarów pokazuje wszystkie 23 eksporty przy **48, 56, 88 i 96 dp**. Otwórz PNG w 100% powiększenia, aby oglądać je w skali **1 px = 1 dp** dla mdpi. Obszar odnosi się do całego obrazu z bezpiecznym marginesem i cieniem. Tła kontrolne pochodzą z [Playful Cozy](../../jivana-design-system.md#jeden-zestaw-kolorów-material-3).

| Przegląd | Plansza |
| --- | --- |
| Kremowe tło aplikacji `#FFF8EF` | [Kremowe · 23 odznaki × 4 rozmiary](sizes-cream.png) |
| Lawendowy kontener `#E9DBF8` | [Lawendowe · 23 odznaki × 4 rozmiary](sizes-lavender.png) |
| Ciemne tło kontrolne `#30243A` | [Ciemne · 23 odznaki × 4 rozmiary](sizes-dark.png) |
| Zatwierdzony oryginał → eksport Android | [Plansza 01](compare-01.png) · [Plansza 02](compare-02.png) · [Plansza 03](compare-03.png) · [Plansza 04](compare-04.png) |

Na planszach porównania lewa strona pokazuje kadr zatwierdzonego oryginału, prawa pokazuje eksport Android z ujednoliconym rozmiarem optycznym i polem bezpiecznym. Eksporty są wspólne dla PL/EN.

## Manifest i koszt

[Manifest 23 plików](manifest.tsv) podaje ID, nazwę Android, planszę, wiersz i kolumnę, źródłowy kadr w pikselach, skrót planszy, pochodzenie, format, wymiary, bajty, SHA-256, marginesy i wynik kontroli. Współrzędne kadru są liczone od lewego górnego rogu, z wyłączną prawą i dolną granicą. Marginesy są zapisane od lewej, od góry, od prawej i od dołu. Brak odrębnej licencji w przekazanym pakiecie jest odnotowany przy źródle. [Decyzja właściciela z pakietu](../achievements-mockups/approved/OWNER_DECISION.md).

- [23 mastery PNG RGBA](masters) · 512 × 512 px · **7 561 128 B**. Kadry zachowują natywną siatkę pikseli po usunięciu tła i wyrównaniu na kwadratowej powierzchni.
- [23 zasoby Android lossless WebP](../../../../app/src/main/res/drawable-nodpi) · 384 × 384 px · **2 879 448 B** (2,75 MiB). To koszt rastrów dla aplikacji przed pakowaniem APK. Format `drawable-nodpi` jest już używany dla grafik Jivana. Przy 96 dp obraz 384 px mieści pełną próbkę dla gęstości 4×. UI określi docelowy rozmiar w dp.
- Równoważny PNG 384 × 384 px to **5 387 561 B**. WebP oszczędza **46,6%** przy tej samej alfie i identycznych kolorach wszystkich widocznych pikseli po dekodowaniu. [Pomiar i ustawienia](format-comparison.md).

## Kontrola przed przekazaniem

| Wynik | Zakres |
| --- | --- |
| PASS | 23 stabilne ID z zatwierdzonego katalogu. Zgodność z czterema planszami i niezmienione pliki referencyjne. |
| PASS | Kanał alfa, pole bezpieczne oraz kolor po dekodowaniu WebP. Minimalny zmierzony margines całej odznaki z cieniem to 22 px w rastrze 384 × 384. Najdłuższy wymiar medalu bez cienia wynosi ok. 324 px. |
| PASS | Przegląd 23 porównań z oryginałem i renderów 48/56/88/96 dp na trzech powierzchniach. Sprawdzono kontury, symbole i liczby, kadrowanie, wyrównanie i cienie. Drobne refleksy są najczytelniejsze w większych rozmiarach. |
| PASS | AAPT2 36.0.0 skompilował i połączył komplet 23 zasobów. Ponowny eksport odtworzył bajt w bajt 55 wygenerowanych plików. |
| PASS | Ponownie potwierdzono SHA-256 i zgodność bajtową 46 eksportów z commitem odbiorowym oraz zgodność czterech źródeł i siedmiu plansz galerii. Potwierdzono PNG RGBA 512 × 512 i lossless WebP VP8L 384 × 384. |
| NOT RUN | Render z poziomu ekranu Compose na urządzeniu. Galeria to kontrola rastrów w skali mdpi. Weryfikacja rzeczywistej gabloty, stanów, semantyki i gęstości należy do [JIV-122](https://linear.app/jivana/issue/JIV-122). |

Z materiału źródłowego ze spłaszczonym tłem można zachować wygląd i kolor wnętrza medalu. Kanał alfa krawędzi i cienia jest odtwarzany z obrazu wejściowego. Właściciel zaakceptował krawędzie i cienie we wszystkich 23 odznakach. Polecenia odtworzenia zawiera [opis pipeline’u](../../../../tools/achievement-badges/README.md).
