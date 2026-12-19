# ADR 0002 — Punkty, Jive Coins i dwa rodzaje środowisk

**Status: zaakceptowana decyzja właściciela po audycie wpływu.** Zatwierdzono granice odpowiedzialności. Ceny, nagrody i balans wymagają decyzji w [JIV-127](https://linear.app/jivana/issue/JIV-127) przed realizacją ekonomii w [JIV-89](https://linear.app/jivana/issue/JIV-89).

## Decyzja

- [Ledger JIV-76](../development/cycle-points.md) pozostaje przy cycleId. Rozliczenia, rewizje i reset F3 dotyczą wyłącznie tego cyklu. Jive Coins mają oddzielny trwały ledger profilu z kluczami zdarzeń i źródłami nagród. Proces zakupu atomowo sprawdza środki i własność, obciąża saldo oraz nadaje uprawnienie. Ponowienia muszą zwracać dotychczasowy wynik.
- Osiągnięcie zapisuje trwałe przyznanie właścicielowi według wersji definicji, poziomu i dowodu źródłowego. Oczekujący kandydat jest projekcją korekt. JIV-120 zatwierdza progi i stabilizację. F3 i zmiana cyklu dotyczą ich własnego ledgera, więc portfel, własność i przyznania pozostają niezależne.
- Użytkownik otrzymuje zaakceptowany pokój startowy raz i bezpłatnie. Model pokoju wiąże tło i sloty z roomId, niezależnie od należących do użytkownika uprawnień i zapisanej aranżacji danego pokoju. Zmiana pokoju odtwarza jego zapis. Dodatkowe pokoje, wyposażenie, stroje i dekoracje należą do katalogu Coins. Wybrane trofea są przyszłymi zapisami ekspozycji odwołującymi się do przyznania użytkownika.
- Katalog wakacji jest bezpłatny i obejmuje bezpłatny podstawowy strój przypisany do lokalizacji. Sesja przechowuje lokalizację i wcześniejszy pokój jako kontekst przywrócenia sceny. Wakacyjny strój jest nakładką renderera, a garderoba pozostaje osobną preferencją. Start i koniec sesji korzystają ze stanów cykli. HIDDEN ma pierwszeństwo. [JIV-135](https://linear.app/jivana/issue/JIV-135) korzysta z pokoju startowego i nie wymaga sklepu.
- Home i zakładka Jive konsumują wspólną globalną projekcję widoczności. Zdarzenie RETURN ma źródło w zatwierdzonej rewizji rozliczenia i niesie przyczynę odzyskania widoczności. Wybór pokoju, wakacje i ich koniec dotyczą wyłącznie prezentacji. [Specyfikacja kondycji](../product/JIVE_CONDITION_SPEC.md).

## Konsekwencje

Przed JIV-89 zatwierdzić konkretny katalog ekonomii. Przed JIV-92/128/129 zatwierdzić własność, reguły kompatybilności slotów i briefy. JIV-135 ma odrębną bramkę projektu wizualnego i katalogu bezpłatnych opcji. Weryfikacja obejmuje atomowość zakupu, brak podwójnego przyznania, zmianę pokoju i powrót z sesji po restarcie oraz zachowanie własności, aranżacji i przyznań po porażkach i migracji. [Specyfikacja produktu](../product/JIVANA_MVP_EXPANSION_SPEC.md).
