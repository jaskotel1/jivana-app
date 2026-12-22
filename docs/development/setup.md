# Development setup

## Requirements

- JDK 17 to run Gradle and Android Gradle Plugin 9.3.3.
- Android SDK Platform 37.0 (`compileSdk 37.0`).
- An Android Studio version compatible with Android Gradle Plugin 9.3.3.

The application currently uses `targetSdk 36` and `minSdk 26`. Java source and
target compatibility remain set to Java 11.

## Open the project

1. Clone the repository.
2. Open the repository root in Android Studio.
3. Use JDK 17 as the Gradle JDK and allow Gradle sync to finish.
4. Select the `devDebug` build variant and an API 35 emulator for regular development.
5. Follow the [risk-based testing strategy](testing-strategy.md) to select verification.
   Installing SDK Platform 37.0 for compilation does not require an API 37 emulator.

Use the committed Gradle Wrapper, currently Gradle 9.5.0. A separate Gradle
installation is not required. On Windows, replace `./gradlew` with
`gradlew.bat` in the commands below.

## Build variants

The `environment` flavor dimension provides two product flavors:

- `dev` for development builds.
- `prod` for production-package builds.

They combine with the existing `debug` and `release` build types. `devDebug`
is the default choice for day-to-day development.

## Common commands

```shell
./gradlew :app:ktlintCheck :app:detekt :app:lintDevDebug
./gradlew testDevDebugUnitTest
./gradlew assembleDevDebug
```

See the root [README](../../README.md) for CI and branch workflow information.

## Compose UI tests

Shared Compose UI tests are located in `app/src/androidTest`; DEV Playground
tests use `app/src/androidTestDev`, and PROD navigation tests use
`app/src/androidTestProd`. They use JUnit 4 with AndroidX Test and require a
connected Android device or running emulator. Canvas engine unit tests are shared
in `app/src/test` and use DEV by default during MVP development.

Run only the relevant classes during implementation, normally on API 35. For example:

```shell
./gradlew :app:connectedDevDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.uniccomj.jivana.presentation.habitcreate.CreateHabitNavigationTest"
```

For major-feature merge gates and agreed integration checkpoints, run full DEV
debug instrumentation. Select the intended emulator with `ANDROID_SERIAL` and verify
the actual device/API in the report.

```shell
./gradlew connectedDevDebugAndroidTest
```

Run targeted PROD checks only for a change to PROD configuration or a documented
risk of variant differences. Full DEV and PROD regression, both release builds and
the compatibility matrix belong to the [release gate](testing-strategy.md#before-mvp-and-every-subsequent-production-release).
Report omitted suites as NOT RUN with the reason.

## Languages

The application currently supports English and Polish. The default English
resources are in `app/src/main/res/values`, and Polish translations are in
`app/src/main/res/values-pl`.

## Firebase Analytics and Crashlytics

The application uses Firebase Analytics and Firebase Crashlytics. Both services
use separate Firebase Android app configurations for each environment flavor:

- DEV: package ID `com.uniccomj.jivana.dev`, configured by
  `app/src/dev/google-services.json`.
- PROD: package ID `com.uniccomj.jivana`, configured by
  `app/src/prod/google-services.json`.

Download each configuration file from its matching Android app in Firebase
Console. Both files are required for Gradle to build their respective flavors.
The repository already tracks the existing Firebase Android client configuration for DEV and PROD. The handoff leaves that baseline intact. Treat transferred copies and future configuration changes as local input and review the Git index before committing. Firebase client configuration and privileged credentials are separate. Check API restrictions in the owning Google Cloud project before treating a client key as publishable. [Firebase API key guidance](https://firebase.google.com/docs/projects/api-keys)

They contain client configuration and must never be replaced by Firebase Admin
SDK credentials or service account keys.

Firebase and Crashlytics use their standard automatic initialization. No user
identifiers, health data, or other personal data should be attached to
Crashlytics reports.


## Konfiguracja na nowym komputerze

- Wybierz [Android Studio zgodne z AGP 9.3.3](https://developer.android.com/studio/releases). W ustawieniach Gradle wskaż [JDK 17](https://developer.android.com/build/jdks). W terminalu ustaw `JAVA_HOME` na ten sam JDK. Synchronizację wykonuj wrapperem Gradle 9.5.0 z repozytorium.
- W SDK Manager zainstaluj Platform 37.0 i Build-Tools 37.0.0, Platform-Tools, Android Emulator oraz obraz systemu API 35 dla architektury swojego komputera. AVD API 35 służy do prób devDebug. Na Windowsie użyj krótkiej ścieżki bez polskich znaków, np. `C:\src\jivana-app`.
- Po otwarciu katalogu głównego Android Studio zapisze lokalny `sdk.dir` w `local.properties`. Na nowym komputerze wskaż jego własny SDK, zamiast kopiować ścieżkę ze starego.
- Przywróć plik Firebase DEV do `app/src/dev/google-services.json` z prywatnego pakietu albo pobierz konfigurację właściwej aplikacji z [Firebase Console](https://console.firebase.google.com/). Analogicznie przywróć PROD tylko przy pracy z tym wariantem i z odpowiednim dostępem. Konsola, GitHub i Linear mogą wymagać zalogowania od nowa.
- Wybierz `devDebug`. Na Windowsie wykonaj `.\gradlew.bat --version`, `.\gradlew.bat :app:assembleDevDebug` i `.\gradlew.bat :app:testDevDebugUnitTest`. APK jest w `app/build/outputs/apk/dev/debug/app-dev-debug.apk`. Skorzystaj z [handoffu](../../HANDOFF.md) dla aktualnej gałęzi.

### Podpis aktualizacji na Motoroli

Na komputerze źródłowym `:app:signingReport` potwierdził dla `devDebug` plik `%USERPROFILE%\.android\debug.keystore`. Zamknij Android Studio na komputerze docelowym i zachowaj prywatną kopię jego dotychczasowego klucza, jeśli istnieje. Umieść przeniesiony klucz w aktywnej lokalizacji debugowego keystore tej instalacji. Domyślnie jest to `%USERPROFILE%\.android\debug.keystore` na Windowsie i `~/.android/debug.keystore` na macOS i Linuksie. Sprawdź rzeczywisty wpis `Store` w raporcie i zbuduj APK ponownie.

```powershell
.\gradlew.bat :app:signingReport
# Użyj apksigner z build-tools zainstalowanego SDK
apksigner verify --print-certs app/build/outputs/apk/dev/debug/app-dev-debug.apk
adb devices -l
adb -s SERIAL_MOTOROLI shell pm path com.uniccomj.jivana.dev
adb -s SERIAL_MOTOROLI install -r app/build/outputs/apk/dev/debug/app-dev-debug.apk
```

Porównaj publiczny SHA-256 certyfikatu nowego APK z APK PR #73 zainstalowanym wcześniej na Motoroli albo z APK PR #74 z komputera źródłowego. Oba źródłowe APK zweryfikowano tym samym certyfikatem. Gdy stary APK jest dostępny wyłącznie na telefonie, odczytaj jego ścieżkę poleceniem `pm path`, skopiuj `base.apk` lokalnie przez `adb pull` i uruchom na nim `apksigner verify --print-certs`. Aktualizacja wymaga pakietu `com.uniccomj.jivana.dev` i zgodnego podpisu. W razie niezgodności zatrzymaj aktualizację i sprawdź raport podpisu. Użyj `install -r` do aktualizacji istniejącej instalacji. [Podpisywanie aplikacji Android](https://developer.android.com/studio/publish/app-signing)

Przenoś keystore i konfigurację Firebase w prywatnym, szyfrowanym nośniku lub kontenerze. Klucz debugowy jest prywatny. Przed commitem kontroluj listę plików w indeksie.
