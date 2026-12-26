# JIV-118 · Odbiór i przekazanie ilustracji

Właściciel zatwierdził oba etapy 26.12.2026. Przyjęto sześć ilustracji onboardingu i ponowne wykorzystanie oprawy zakończenia cyklu z Home Stage 1. [Końcowy odbiór obu etapów w Linear](https://linear.app/jivana/issue/JIV-118/create-approved-onboarding-and-cycle-completion-illustrations#comment-a42a5139).

## Etap 1 · Onboarding

| Ilustracja | Krok | Wersja | Eksport |
| --- | --- | --- | --- |
| A · Sadzonka | 1 i 4 | v2 | VectorDrawable 48 × 48 dp |
| B · Kalendarz | 2 | v2 | WebP 1080 × 576 px |
| C · Cel tygodniowy | 2 | v2 | VectorDrawable 72 × 48 dp |
| D · Pauza i wsparcie | 3 | v2.1 | WebP 1080 × 504 px |
| E · Miejsca | 4 | v2.1 | WebP 1080 × 504 px |
| F · Piktogram miejsc | 4 | v2 | VectorDrawable 100 × 44 dp |

Trzy bezstratne WebP sRGB z alfą znajdują się w `drawable-nodpi`, a trzy XML z przezroczystym viewportem w `drawable`. Edytowalne SVG są w [source](source/). Źródła odrysowano dla Jivany na podstawie zaakceptowanych referencji JIV-108, bez importu cudzych zasobów. [Manifest onboardingu](onboarding-manifest.json) podaje ścieżki od katalogu głównego repozytorium i SHA-256 źródeł oraz eksportów. Wszystkie 12 plików skopiowano bajtowo z zaakceptowanego pakietu.

Ilustracje pozostają bez tekstów i cyfr. Cyfrę kalendarza wyświetli Compose w polu x=34–63%, y=35–70% lub poza ilustracją przy dużym tekście. Powitanie, karta DAILY i akcje Pauza oraz Pomiń korzystają z istniejących zasobów. [ONBOARDING_SPEC.md §5](../../ONBOARDING_SPEC.md#5-playful-cozy-dostępność-i-brief-jiv-118).

## Etap 2 · Zakończenie cyklu

Zaakceptowano pełny kadr `JiveRoomScene` z `DefaultRoomSlots` i istniejącym rendererem. HIDDEN usuwa postać, jej cień i efekty, zachowując pokój oraz chmurkę bez ogonka. Historia stosuje statyczną oprawę tego samego pokoju bez postaci i chmurki. W układzie 320 dp / 200% komunikat po stwierdzeniu kolizji występuje raz pod sceną. Akcje kontynuacji, archiwizacji i dodania pozostają w UI. Ten etap wnosi zero nowych grafik produkcyjnych.

[Manifest zakończenia cyklu](cycle-completion-manifest.json) wiąże 24 zatwierdzone makiety PL/EN z wariantami sceny i zapisuje sumy 11 zasobów pokoju. [CYCLE_COMPLETION_PLAN.md](../../CYCLE_COMPLETION_PLAN.md) · [Zaakceptowane makiety](../cycle-completion-mockups/README.md).

## Weryfikacja oparta na ryzyku

Zmiana dodaje zasoby współdzielone Androida. Główne ryzyka to przetworzenie plików przy kopiowaniu, pomyłka katalogu gęstości, niedozwolony XML i rozbieżność zawartości APK. Weryfikacja obejmuje porównanie SHA-256 z paczką odbiorową i kompilację zasobów oraz sprawdzenie zakresu zmian. Pozostałe warunki odbioru dotyczą widoków konsumenckich. Render rzeczywisty PL/EN wraz z 320 dp / 200%, TalkBack, kontrastem i pomiarem chmurki należy sprawdzić w integracjach JIV-109 i JIV-80. Obecny patch nie zmienia uruchamialnych ekranów, Room, nawigacji, konfiguracji wariantów ani animacji. Instrumentacja zmienionych ekranów i osobny przebieg PROD mają status NOT RUN w tym zakresie.

[Strategia testowania](../../../development/testing-strategy.md)
