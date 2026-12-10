# Inwentaryzacja grafik i animacji

Baza: develop początkowo `db67da7`, końcowo `a1d5b42` po scaleniu JIV-79, 2026-12-10. Zakres: wszystkie śledzone pliki graficzne/fonty/media w `app/src` oraz wspólny proceduralny renderer. Surowe wymiary, bajty i SHA-256 zapisano w [asset-metadata.json](evidence/asset-metadata.json). JIV-79 nie zmienił tych 14 grafik ani 10 źródeł renderera. Zrzuty audytowe są materiałem dowodowym, nie nowymi assetami produktu. Żadnego istniejącego assetu nie zmieniono w ramach audytu.

## Pliki graficzne

W repozytorium aplikacji jest 10 statycznych WebP launchera i 4 XML ikony/adaptacyjnych warstw. Każdy WebP ma jedną klatkę i nie ma czasu animacji. Na współczesnym audytowanym Androidzie manifest wybiera wariant adaptacyjny; rastry są wariantami zgodności z innymi konfiguracjami. Rysunek foreground przedstawia standardowego Androida, nie markę Jivana. Gotowość: technicznie podłączone, **PLACEHOLDER marki — wymagają projektu i akceptacji**.

| Ścieżka | Format | Rozdzielczość / viewport | Bajty | Klatki / czas | Użycie i gotowość |
| --- | --- | --- | ---: | --- | --- |
| `app/src/main/res/drawable/ic_launcher_background.xml` | XML | 108dp × 108dp; viewport 108 × 108 | 5776 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | XML | 108dp × 108dp; viewport 108 × 108 | 1731 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml` | XML | adaptacyjne × wg konfiguracji | 348 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-anydpi/ic_launcher_round.xml` | XML | adaptacyjne × wg konfiguracji | 348 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-hdpi/ic_launcher.webp` | WEBP | 72 × 72 | 1404 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-hdpi/ic_launcher_round.webp` | WEBP | 72 × 72 | 2898 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-mdpi/ic_launcher.webp` | WEBP | 48 × 48 | 982 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-mdpi/ic_launcher_round.webp` | WEBP | 48 × 48 | 1772 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-xhdpi/ic_launcher.webp` | WEBP | 96 × 96 | 1900 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-xhdpi/ic_launcher_round.webp` | WEBP | 96 × 96 | 3918 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher.webp` | WEBP | 144 × 144 | 2884 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher_round.webp` | WEBP | 144 × 144 | 5914 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp` | WEBP | 192 × 192 | 3844 | 1 / statyczny | Launcher; placeholder marki |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp` | WEBP | 192 × 192 | 7778 | 1 / statyczny | Launcher; placeholder marki |

## Jive: grafika tworzona przez kod

Nie ma bitmap/sprite sheetów Jive'a, animowanych WebP, filmów, Lottie, fontów ani osobnego pliku logo aplikacji. Jive jest rysowany przez Compose Canvas w przestrzeni projektowej 360 × 480 jednostek i skalowany do kontenera. Liczba klatek nie jest zakodowana w pliku: pozy są próbkowane w czasie według zegara Compose i możliwości urządzenia. Nie należy przypisywać tej animacji stałych 30/60 FPS ani wymiarów eksportowanego WebP.

| Źródło proceduralne | Bajty | Użycie | Gotowość |
| --- | ---: | --- | --- |
| `app/src/dev/java/com/uniccomj/jivana/presentation/jiveplayground/JivePlaygroundScreen.kt` | 10676 | Tylko DEV, demonstracja | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/components/JiveHomeCharacter.kt` | 2640 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveAnimationClock.kt` | 2418 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveAnimator.kt` | 11936 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveCharacter.kt` | 10507 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveGeometry.kt` | 4010 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveOutfit.kt` | 1869 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JivePose.kt` | 2821 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveVisualState.kt` | 623 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |
| `app/src/main/java/com/uniccomj/jivana/presentation/jiveplayground/JiveVisualStateResolver.kt` | 3573 | Wspólny silnik Home i DEV | Istniejąca baza do zachowania; pełna macierz urządzeń nie jest zatwierdzona tym audytem |

### Ruchy i przejścia

| Animacja / efekt | Źródło | Czas | Klatki | Gdzie dostępny |
| --- | --- | --- | --- | --- |
| Idle | `JiveMotion.sample`, `JiveAnimator.kt` | Pętla oddechu 3,6 s; osobne mruganie 4,7 s | Proceduralne, brak stałej liczby | Home i DEV |
| Happy | ten sam silnik | 1,1 s; powrót do Idle | Proceduralne | DEV oraz istniejąca reakcja po rzeczywistym zapisie; brak użytkowego przycisku zapisu na Home |
| Walking | ten sam silnik | Pętla 1,2 s | Proceduralne | DEV, nie użytkowa nawigacja |
| Sad | ten sam silnik | Pętla oddechu 5 s | Proceduralne | DEV |
| Przerwalne przejście | `JiveAnimator.kt` | 0,32 s | Proceduralne | Zmiana ruchu i kondycji |
| Nastrój | `JiveVisualStateResolver.kt` | Parametry twarzy/pozy + wspólne przejście | Nie jest 7 osobnymi plikami animacji | 7 stanów: Neutral, Happy, Very happy, Ecstatic, Sad, Very sad, Devastated |
| Energia | resolver + animator | Modyfikatory prędkości, amplitudy i pozy | Nie osobne klatki | Normal, Tired, Very tired, Exhausted |
| Senność | resolver + animator | Otwarcie oczu i ruch w spoczynku | Nie osobne klatki | Awake, Sleepy, Very sleepy, Sleeping |

Gotowość tej bazy: wspólne działające renderowanie i istniejące testy, lecz nie kompletny produkt personalizacji. Audyt nie upoważnia do zmiany postaci, palety, proporcji lub czasów. Nowy brakujący ruch wymaga odrębnej specyfikacji i akceptacji; nie należy zamieniać stanów nastroju w nowy zestaw assetów tylko dlatego, że nie istnieją jako WebP.

### Ubrania i akcesoria

`JiveOutfit.kt` definiuje Default (bez warstw), Hoodie (korpus, kaptur i rękawy) oraz Sport (koszulka, spodenki i opaska). Elementy są przypięte do stawów BODY/LEFT_ARM/RIGHT_ARM/HEAD i rysowane wspólnymi transformacjami. Są to trzy opcje DEV, nie trwały ekwipunek ani zakupione stroje. Brak zapisu wyboru, warunków odblokowania i użytkowego ekranu garderoby. Garderoba pozostaje PLACEHOLDER/Post-MVP do zatwierdzenia zakresu.

## Braki i kolejność produkcji

| Zasób | Obecny stan | Warunek przed tworzeniem | Klasyfikacja |
| --- | --- | --- | --- |
| Logo i adaptacyjna ikona Jivana, monochrome | Brak; standardowy launcher Androida | Zatwierdzony kierunek marki i eksporty Android | MVP P1 |
| Ikony kategorii nawyków | Brak; tekstowe przyciski | Projekt katalogu + styl ikon | MVP P2 |
| Główne otoczenie Home | Jednolity kolor, bez ilustracji | Zatwierdzony Home i art direction; zachować Jive'a | MVP P1, jeśli wymagane w zatwierdzonym projekcie |
| Ukryty Jive / powrót | Brak dedykowanego otoczenia; implementacja bazowej flagi w PR #43 | Zatwierdzona makieta i komunikaty; nowa animacja nie jest domyślnie wymagana | MVP P1 projekt doświadczenia |
| Ilustracje onboardingu i ukończenia cyklu | Brak | Zatwierdzone scenariusze i copy | MVP P2 |
| Odznaki osiągnięć | Brak | Najpierw reguły osiągnięć i zatwierdzenie kolekcji | Warunkowe MVP P2 |
| Alternatywne otoczenia i wyposażenie | Brak | Decyzja o personalizacji i JIV-92 | Post-MVP P3 |
| Grafiki sklepu / ekwipunku | Brak | Zatwierdzona odrębna ekonomia JIV-89 | Post-MVP P3 |
| Materiały Google Play | Brak w repozytorium | Gotowe ekrany, zatwierdzona marka i kryteria wydania | Release P2 |

## Lokalizacja zasobów

Main na końcowym baseline: 110 kluczy EN i 109 PL (JIV-79 dodał komunikat ukrycia w obu językach); DEV: 34 EN i 32 PL. Różnice to `app_name` oraz DEV `jive_playground_title`, jawnie `translatable=false`, a nie wykryte brakujące tłumaczenia funkcjonalne. Jest to kontrola kluczy, nie lingwistyczny certyfikat PL/EN. Brak własnych fontów oznacza świadome korzystanie z fontu systemowego, nie brak binarnego zasobu do automatycznego uzupełnienia.

Przed implementacją nowych ekranów należy zatwierdzić briefy, formaty, gęstości, marginesy bezpieczeństwa, licencje i warianty light/dark. Ten audyt nie tworzy ani nie optymalizuje nowych grafik.
