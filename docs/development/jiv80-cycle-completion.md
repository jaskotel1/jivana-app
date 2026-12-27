# JIV-80 · Zakończenie cyklu

Implementacja rozpoczęta na `origin/develop` w rewizji `81b2db3`. Kontrakt stanowią zaakceptowane D1–D7, makiety JIV-107 z rewizji `8dee1e6` oraz przekazanie oprawy JIV-118. [Specyfikacja](../product/CYCLE_COMPLETION_PLAN.md) · [Makiety PL/EN](../product/design-references/cycle-completion-mockups/README.md) · [Oprawa](../product/design-references/jiv-118/README.md).

## Audyt domeny przed implementacją

| Obszar | Stan na bazie i wykorzystanie w JIV-80 |
| --- | --- |
| JIV-88 · tożsamość i pojemność | Room zapisuje jednego następcę źródłowego `cycleId` i potwierdzenie żądania w jednej transakcji. Następca korzysta z tego samego `habitId`, odrębnego ledgera i limitów aktualnych w chwili zapisu. S9 używa tej samej granicy startu co zapis, obejmującej zamknięte daty profilu. Osobny formularz tworzenia nadal weryfikuje pojemność w transakcji i ma własny token. Historia używa potwierdzonego `cycleId`. |
| JIV-57 · zamknięcie okresów | `HabitPeriodPersistence` zapisuje okresy, synchronizuje ledger i skutki porażek w tej samej transakcji, a potem zapisuje finalizację. Granica to dzień po 60. aktywnej dacie zgodnie z kalendarzem cyklu. WEEKLY_TARGET stosuje proporcjonalny próg i zamyka ostatni okres na końcu cyklu. S9 bierze okresy i finalne saldo z tych zapisów. |
| JIV-78 · niepowodzenia | Końcowa i najdłuższa seria niepowodzeń pochodzą z `CalculateFailureRecoveryUseCase`. Pełny sukces zeruje serię danego cyklu, a okres neutralny lub warunkowy zachowuje ją. Najdłuższa seria regularności korzysta z istniejącej projekcji okresów. Bieżące HIDDEN pochodzi ze wspólnego snapshotu Home, również gdy utrzymuje je inny cykl. |
| JIV-85 · Home | Zatwierdzony snapshot odróżnia finalizację od ukończenia wyprowadzonego z kalendarza. Wybrany nawyk otrzymuje akcję S9 dopiero po zapisie wyniku. S9 korzysta z tych samych grantów i potwierdzenia ich wyświetlenia oraz z istniejącej sceny, renderera i mierzonej chmurki. Zarchiwizowanie pozwala Home zastosować istniejący fallback. |
| JIV-131 · korekty | Uprawnienia i zakres korekty sprawdza istniejąca transakcja dla konkretnej pary `habitId` i `cycleId`. Zmiany po finalizacji są odrzucane. S9 ma własną bramkę dla archiwizacji zakończonego źródła, dzięki której stary ekran nigdy nie zarchiwizuje następcy. |
| JIV-132 · polityka cyklu | Stats pokazują wykorzystanie względem snapshotu limitów z zakończonego cyklu. Nowy cykl otrzymuje aktualny snapshot i zaczyna z niewykorzystanymi limitami. |

Brakującymi elementami były metadana oceny, wejście do wyniku, prezentacja i obsługa decyzji. Migracja Room 13→14 dodaje tabelę oceny z kluczem obcym do finalizacji. Pierwszy zapis oceny jest trwały. Zapis oceny, rozliczone okresy i ledger pozostają niezależne.

## Ryzyko i zakres weryfikacji

- **Dane i czas.** Zamknięcie daty, granica 60 aktywnych dni z pauzą, częściowy tydzień, pełny sukces względem obowiązków przed Pomiń, zakończenie z saldem zero i historia po ponownym otwarciu bazy. Testy `CycleContinuationRepositoryTest` i `HabitMigrationTest`.
- **Zapisy równoległe.** Pokrywające się żądania, odrzucony zapis potwierdzenia, spóźniona archiwizacja, zachowanie `habitId` i pusty ledger następcy. Dodanie nawyku i kontynuacja testowane w obu kolejnościach.
- **Nawigacja i render.** Home → S9 → data → potwierdzenie, własny formularz nawyku, powrót ze źródła oraz odczyt historyczny w Postępie. DEV API 35, standardowe i 320 dp / 200% w PL/EN. Podstawowe semantyki, dostępność akcji, przewijanie, widoczność Jive’a i rzeczywiste paski w zrzutach.
- **Zakres Postępu.** Lista zakończonych cykli zapewnia dostęp do konkretnego wyniku przez `cycleId`. Za pełny widok Postępu i jego pozostałe dane odpowiada JIV-82.

[Strategia Risk-Based Testing](testing-strategy.md).
