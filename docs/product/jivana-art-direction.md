# JIV-100 — Playful Cozy: kierunek wizualny Jivana MVP

**APPROVED — decyzja właściciela produktu z 10 grudnia 2026 r.** Playful Cozy jest podstawą graficzną Jivana MVP. Ustalenie obejmuje przytulny, pastelowy świat 2D, fiolet, lawendę, brzoskwinię, krem i delikatną zieleń, zaokrąglone karty, przyjazną typografię, czytelne przyciski i pokój Jive’a. Home, Progress, Jive i tworzenie nawyku mają wyglądać jak części tej samej aplikacji. Zapis decyzji znajduje się w [JIV-100 w Linear](https://linear.app/jivana/issue/JIV-100/define-and-approve-jivana-visual-identity-and-art-direction).

Zaakceptowano charakter wizualny i te założenia. Przykładowe kolory, wymiary, układy i wariant ciemny są materiałem wejściowym do JIV-101. Makiety i ilustracje poglądowe pozostają referencjami. Projekty produkcyjne i eksporty należą do przypisanych zadań.

## 1. Referencje i elementy do zachowania

- [Plansza „Jivana: Pastelowy przewodnik UI z Jive’em”](https://chatgpt.com/s/m_6b1ad704410c819188b65028533fd490) pokazuje cztery widoki, próbki kolorów i ikon oraz propozycję pokoju z roślinami i ciepłym światłem. Punktem odniesienia są pastelowe zestawienia, miękkie kształty i spokojna kompozycja. Wizerunki Jive’a na planszy, kontrolki, wskaźniki i dane przykładowe nie są specyfikacją postaci, nawigacji ani mechanik.
- Istniejący fioletowy Jive na Canvasie jest stałym wejściem. Jego sylwetka, proporcje, geometria, paleta, pozy, czasy animacji, reakcje i przejścia pochodzą z obecnego renderera. Pokój, kadrowanie i kontrast dopasowuje się do postaci w jej pełnym zakresie ruchu. Przestrzeń projektowa 360 × 480 dotyczy renderera postaci. [Inwentaryzacja assetów i ruchu](asset-inventory.md) oraz [istniejący Jive na Home](screenshots/2026-12-10/49-final-baseline-home-daily-en.png).
- Zachowujemy wariant A z JIV-99: **Home / Główna**, **Progress / Postęp**, **Jive**. **Settings / Ustawienia** otwierają się z widocznego menu każdego korzenia i wracają do miejsca otwarcia. Katalog i formularz są ścieżką z Home. Profile i Habits nie są głównymi zakładkami. [Zatwierdzony kontrakt JIV-99](https://github.com/jaskotel1/jivana-app/blob/2bd54958c4ed2830c1ccfe7aa293e01d79eae05b/docs/product/mvp-journey-navigation.md).
- Hierarchia wizualna wspiera jeden aktywny nawyk i zachowuje istniejące stany, korekty, pauzę, Skip, archiwum, rozliczenia i kondycję Jive’a. Ikony i kolory opisują aktualny stan, bez ustanawiania nowych progów, punktacji, waluty, nagród ani reguł ukrycia.

## 2. Paleta jako zestaw ról

**Jasny motyw** opiera się na ciepłym kremie i spokojnych powierzchniach. Głęboki fiolet wyróżnia główne działanie, lawenda wskazuje wybór, brzoskwinia wnosi ciepło, a delikatna zieleń wspiera spokojne potwierdzenia. Zieleń może pojawić się też dekoracyjnie w pokoju. **Ciemny motyw** zachowuje ten sam podział ról na ciepłej, śliwkowej bazie. Jasna lawenda zastępuje głęboki fiolet przycisku, a pastele pojawiają się w przygaszonych kontenerach. Pokój ma spokojniejszą wersję oświetlenia, z czytelną sylwetką Jive’a. Wybrany motyw UI nie oznacza zmiany pory w symulacji ani kondycji postaci.

Poniższe pary sRGB to mierzalny punkt wyjścia, w kolejności **tekst lub kontur / tło**. Wartości porównano dla jednolitych, nieprzezroczystych próbek. JIV-101 ustali finalne tokeny i zweryfikuje pomiary na gotowych projektach komponentów, łącznie z warstwami, stanami i paskami systemowymi.

| Rola | Jasny motyw i kontrast | Ciemny motyw i kontrast | Użycie |
| --- | --- | --- | --- |
| Tło i tekst główny | `#30243A` / `#FFF8EF` · 13,85:1 | `#F9ECF3` / `#211A28` · 14,74:1 | Najważniejsza treść i nagłówki |
| Tekst drugorzędny | `#61506D` / `#FFF8EF` · 6,93:1 | `#D4C1DA` / `#2B2234` · 9,01:1 | Opis, jednostki i wskazówki. Ciemna próbka używa powierzchni karty |
| Główny przycisk | `#FFFFFF` / `#653B91` · 8,12:1 | `#2B163D` / `#DCC0FC` · 10,11:1 | Jedno główne działanie dla bieżącego stanu ekranu |
| Lawenda i wybór | `#432562` / `#E9DBF8` · 9,50:1 | `#F4E3FF` / `#4A345E` · 8,89:1 | Wybrany filtr lub zakładka wraz z ikoną i semantyką wyboru |
| Brzoskwinia | `#633726` / `#F8E0D3` · 7,88:1 | `#FFDCCB` / `#52362F` · 8,48:1 | Informacja lub uwaga, np. objaśnienie pauzy z etykietą |
| Delikatna zieleń | `#315343` / `#DCECDD` · 6,98:1 | `#D1EDD9` / `#30463B` · 8,15:1 | Potwierdzony stan z ikoną i tekstem |
| Błąd i działanie destrukcyjne | `#8B3044` / `#FBE5EA` · 6,72:1 | `#FFDDE4` / `#572B3A` · 9,23:1 | Błąd pola i ostrzeżenie o archiwizacji. Osobne role i komunikaty względem wyniku nawyku |
| Kontur pola | `#796789` / `#FFF8EF` · 4,84:1 | `#A995B4` / `#2B2234` · 5,54:1 | Czytelna granica pola. Fokus dostaje dodatkowy kontur i stan semantyczny |

Wzorzec dla JIV-101 to minimum **4,5:1 dla zwykłego tekstu** i **3:1 dla kluczowych elementów nietekstowych** wobec sąsiadujących barw. Etykiety i ikony uzupełniają kolor w kalendarzu, na przyciskach i w statusach. Tekst nad pokojem wymaga jednolitego panelu lub pomiaru nad najjaśniejszym i najciemniejszym fragmentem grafiki. Wyniki tabeli nie zastępują tej kontroli. [WCAG 2.2, kontrast tekstu i kontrast nietekstowy](https://www.w3.org/TR/WCAG22/#contrast-minimum).

## 3. Typografia, karty i kontrolki

| Obszar | Kierunek i propozycja do sprawdzenia w JIV-101 |
| --- | --- |
| Typografia | Przyjazny bezszeryfowy krój z otwartymi znakami, pełnym PL/EN i czytelnymi cyframi. Punkt wyjścia: istniejący krój systemowy, nagłówek 24/32 sp, tytuł karty 18/24 sp, tekst 16/24 sp, etykieta działania 14/20 sp, podpis 12/16 sp. Ozdobny krój logo podlega JIV-116. Testować „Wznów nawyk”, „Powiadomienia”, „Zarchiwizuj nawyk”, daty i wartości /60 |
| Rytm | Propozycja siatki 4 dp, odstępy 8/12/16/24 dp i marginesy 16–24 dp. Karta i pole rosną wraz z tekstem. Kalendarz ma miejsce na legendę i odpowiednią alternatywę z listą dat, jeśli ciasna siatka nie mieści etykiet lub celów dotyku |
| Karty i powierzchnie | Łagodne promienie około 20–24 dp dla kart i 12–16 dp dla mniejszych kontrolek, z oszczędnym cieniem lub konturem. Neutralna powierzchnia dla treści, akcent tylko dla informacji o wyraźnej roli. Zaokrąglenia nie wyznaczają same, co jest klikalne |
| Przyciski i fokus | Wypełniony CTA dla najważniejszej akcji. Przycisk obrysowany lub tekstowy dla akcji pomocniczej. Archiwizacja w zarządzaniu z jawnym potwierdzeniem i odrębnym stylem od wykonania. Cel dotyku minimum 48 × 48 dp, niezależnie od rozmiaru ikony. Fokus widać również bez rozróżniania barwy. [Wytyczne Compose](https://developer.android.com/develop/ui/compose/accessibility/api-defaults#minimum-touch-target-sizes) |
| Ikony i ilustracje | Czytelne sylwetki 2D, miękkie narożniki, wspólne zakończenia i ciężar linii, niewiele detali. Dla UI punkt wyjścia to siatka 24 × 24 dp, optyczne wycentrowanie i rozróżnialne znaki przy małym rozmiarze. Ikony stanów wymagają etykiety, ilustracje dekoracyjne pozostają poza odczytem TalkBack |
| Stany komponentów | Domyślny, wciśnięty, focus, wybrany, wyłączony, zapis w toku i błąd. W toku zapis blokuje duplikat i ma tekstowy status. Błąd wskazuje pole lub akcję ponowienia, a brak danych zachowuje właściwą ścieżkę. Neutralna pauza, Skip, otwarty okres i niepowodzenie mają odrębne słowne oznaczenia |

## 4. Przykłady ekranów

Każdy z czterech ekranów stosuje te same powierzchnie, typografię, rytm i hierarchię działań. Pokój zajmuje część wizualną Home i Jive. Progress przeznacza przestrzeń na dane, a formularz na etykiety i pola.

| Ekran | Przykład kompozycji i stanów | Przekazanie do zadania |
| --- | --- | --- |
| Home / Główna | Tytuł i widoczne menu, obszar Jive’a, potem karta nawyku z jednym głównym działaniem. Pusty Home prowadzi do dodania, aktywny do wykonania, a wstrzymany do wznowienia. Na małym ekranie pokój może się zmniejszyć, by działanie było łatwe do znalezienia. Ukrycie Jive’a zajmuje ten sam spokojny obszar z wyjaśnieniem i zachowuje akcję nawyku | JIV-103 i JIV-117. [Pusty Home](screenshots/2026-12-10/48-final-baseline-home-empty-en.png), [stan ukrycia](screenshots/2026-12-10/50-final-f4-hidden-en.png) |
| Progress / Postęp | Bieżący cykl, potem kalendarz i podsumowania okresów. Przykładowo „Dzień 28 z 60” opisuje kalendarz aktywnych dni. Znaczniki wykonanych dat i rozliczenia tygodnia mają oddzielne etykiety. Przy brakujących danych pokazać pusty stan zamiast 0%. Archiwum pozostaje czytelne i odróżnione od bieżącego cyklu | JIV-106/107. Widok kalendarza na planszy ilustruje styl. Procent skuteczności i model kolejnego cyklu nadal mają własne bramki JIV-99 |
| Jive | Ten sam język pokoju i ten sam renderer. Pod sceną oddzielne objaśnienia nastroju, energii i senności w formie tekstu z ikonami. W ukryciu spokojna informacja i „Wróć do nawyku”. Słupki z planszy nie ustanawiają wartości ani nowych liczników | JIV-110 projektuje kondycję i powrót. [Inwentaryzacja stanów Jive’a](asset-inventory.md#ruchy-i-przejścia) |
| Tworzenie nawyku | Katalog z miękkimi kartami i czytelnym wyborem, potem formularz z trwałymi etykietami pól, wyborem częstotliwości, datą i jednym przyciskiem zapisu. Brak wyników zachowuje możliwość własnego nawyku. Długa treść, klawiatura i błąd nie zasłaniają akcji. Cofnięcie zachowuje projektowy kontrakt draftu z JIV-99 | JIV-104 i JIV-119. [Audyt katalogu i formularza](screen-inventory.md#dostępne-widoki) |

Settings korzysta z tych samych stylów nagłówka, list i formularzy. Wejście z menu i powrót do źródła są częścią wariantu A.

## 5. Brief pokoju i ilustracji

- Pokój 2D ma miękką perspektywę i płytką scenę. Wystarczą ściana, podłoga lub dywan oraz 2–3 rekwizyty, np. obłe okno, roślina i lampa. Ciepłe światło skupia wzrok w okolicy Jive’a. Niska szczegółowość i umiarkowany kontrast tła ułatwiają odczyt sylwetki.
- Projektować w warstwach: neutralna baza, dekoracje i światło, miejsce renderera. Zachować wolną strefę wokół pełnej sylwetki i ruchu, z zapasem na wychylenia. Przy różnych proporcjach kadrować obrzeża pokoju. JIV-117 ustali obszar bezpieczny i warianty na podstawie rzeczywistych póz, małego ekranu i szerokiego okna. Sprawdzić również ukryty Jive i jednolite tło jako wariant awaryjny.
- Jasny i ciemny pokój mają wspólne kadrowanie i punkt osadzenia postaci, a różnią się światłem i nasyceniem otoczenia. Bez osobnej reakcji animowanego tła na wynik. Ilustracje pierwszego uruchomienia i zamknięcia cyklu podlegają temu samemu stylowi 2D, wspierają zatwierdzony tekst i pozostają czytelne także bez elementów dekoracyjnych.

## 6. Wymagania eksportu dla zadań produkcyjnych

| Rodzaj | Źródło i format dostawy | Sprawdzenie przed zatwierdzeniem |
| --- | --- | --- |
| Pokój Home, JIV-117 | Edytowalny plik z warstwami, osobne statyczne warianty jasny i ciemny w sRGB. Dla rastra WebP, ewentualnie PNG gdy wymaga tego jakość lub alfa. Warianty rozdzielczości według największego zatwierdzonego kadru w dp i obsługiwanej gęstości | Przekazać wymiary, dozwolone przycięcie, punkt osadzenia, obszar wolny od dekoracji i porównanie z aktualnym Canvasem w pełnym ruchu. Porównać jakość oraz rozmiar po kompresji na urządzeniu |
| Ilustracje, JIV-118 | Edytowalne źródło, osobne warstwy tła/obiektu, sRGB, eksport wektorowy dla prostych figur lub statyczny WebP/PNG z alfą tam, gdzie potrzeba | Zatwierdzony scenariusz, oba motywy, brak napisów w obrazie. Wersja z katalogiem eksportów i podpisem, czy obraz wnosi informację dla czytnika |
| Ikony kategorii, JIV-119 i warunkowe odznaki JIV-121 | Wektor źródłowy SVG o spójnym viewBox, docelowy VectorDrawable po sprawdzeniu przenośności. Odznaki dopiero po JIV-120. Różne rozmiary, motywy i stany w arkuszu porównawczym | Brak obciętych krawędzi i trudnych do odróżnienia sylwetek, brak osadzonych fontów, bitmap i efektów bez odpowiednika w docelowym formacie |
| Marka i launcher, JIV-116 | Edytowalne logo wektorowe, wariant jednobarwny, warstwy foreground/background/monochrome. Ikona adaptacyjna ma warstwy 108 × 108 dp i istotną treść w obszarze 66 × 66 dp | Sprawdzić maski launchera, wariant tematyczny, małą skalę i zasoby zgodności z docelowym Androidem. [Specyfikacja Android Adaptive Icons](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive) |

Dla każdego eksportu podać nazwę, wariant, wymiary lub viewBox, profil koloru, alfę, wersję, źródło/licencję i właściciela akceptacji. Trzymać tekst w zasobach PL/EN. Rozmiary plików i budżet dekodowania ustalają zadania produkcyjne na podstawie pomiarów. Plansza poglądowa służy wyłącznie do porównań kierunku i nie trafia do zasobów aplikacji.

## 7. Przekazanie do JIV-101

Wynikiem JIV-101 mają być zatwierdzone zestawy tokenów Material 3 dla obu motywów, skale typu i odstępów, komponenty nawigacji, kart, przycisków, dialogów i pól oraz macierz stanów. Projekt powinien pokazać te same komponenty na Home, Progress, Jive i w tworzeniu nawyku, łącznie z przypadkami brzegowymi z sekcji 4. Finalna typografia, wartości tokenów, motyw ciemny i makiety ekranów wymagają akceptacji w odpowiednich stories. [JIV-101 w Linear](https://linear.app/jivana/issue/JIV-101/specify-and-approve-the-jivana-design-system).

- Zweryfikować PL/EN, duży tekst, w tym 1,3× i 2×, wąskie okno, przewijanie, klawiaturę, fokus, kolejność TalkBack i dotyk. Zmierzyć rzeczywisty kontrast tekstu, stanów, widocznego menu oraz ikon systemowych na jasnym tle aplikacji przy obu ustawieniach systemowego trybu nocnego. [Zrzut audytu 23 pokazuje utratę kontrastu](screenshots/2026-12-10/23-system-dark-mode-app-still-light-pl.png).
- Potwierdzić oddzielenie CTA od archiwizacji oraz czytelność stanu błędu, pauzy, ukrycia, wybranego dnia i ładowania. Sprawdzić odniesienie do JIV-99 przy Back, menu, ekspozycji Settings i zachowaniu kontekstu. Projekt nie rozszerza zakresu o garderobę, sklep ani dodatkowe środowiska.
- Dotychczasowe zależności pozostają w Linear. JIV-101 korzysta z JIV-99/100. Dopiero zaakceptowany Design System przechodzi do implementacji w JIV-102, która nadal warunkuje JIV-130. Produkcja logo, pokoju, ilustracji, ikon i odznak jest przypisana odpowiednio do JIV-116/117/118/119/121.
