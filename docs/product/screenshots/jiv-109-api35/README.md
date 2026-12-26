# Odbiór onboardingu JIV-109

Właściciel zaakceptował wizualnie wszystkie cztery ekrany onboardingu, w tym wyrównanie kart i wyśrodkowanie „60” na kartce ekranu „Twój rytm” także przy 320 dp / 200%. Akceptacja dotyczy wersji ec4c62f w [PR #82](https://github.com/jaskotel1/jivana-app/pull/82) i jest [odnotowana w Linear](https://linear.app/jivana/issue/JIV-109#comment-c26880f2).

| Ekran | Zatwierdzony materiał |
| --- | --- |
| Powitanie | [PL, 411 dp / 100%](01-welcome.png) |
| Twój rytm | [PL, 411 dp / 100%](02-rhythm.png) · [EN, 411 dp / 100%](02-rhythm-en.png) · [PL, 320 dp / 200%](02-rhythm-pl-320dp.png) · [EN, 320 dp / 200%](02-rhythm-en-320dp.png) |
| Trudniejsze dni | [PL, 411 dp / 100%](03-support.png) |
| Pierwszy nawyk | [PL, 411 dp / 100%](04-first-habit.png) |

## Bramki przeglądu

- **PASS · Pełna regresja urządzeniowa DEV**. Nieprzefiltrowane uruchomienie pakietu devDebug przez AndroidJUnitRunner na emulatorze API 35. Preflight potwierdził Normal DEV data i Device time. Wynik JUnit to **216/216**.
- **PASS · Kontrole kompilacji dla ec4c62f**. ktlint, detekt, lint DEV, 489 testów JVM i kompilacja APK. [Android CI](https://github.com/jaskotel1/jivana-app/actions/runs/51995701720).
- **PASS · Ukierunkowana kontrola TalkBack EN na API 35**. Po przejściu z ekranu 2 do 3 nakładka Display speech output pokazała komunikat przekazany syntezie „Everyone has harder days”. Fizyczny odsłuch TTS: NOT RUN, emulator uruchomiono bez audio.
- **NOT RUN na tym etapie** · pełna regresja PROD i macierz wydaniowa pozostałych API. Należą do bramki wydania zgodnie ze [strategią testowania](../../../development/testing-strategy.md).

Akceptacja wizualna i regresja DEV stanowią podstawę przekazania PR do przeglądu. JIV-109 pozostaje w In Review. Scalenie wymaga osobnej końcowej zgody właściciela.
