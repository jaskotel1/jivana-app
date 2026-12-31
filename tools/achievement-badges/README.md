# Odtworzenie eksportów odznak JIV-121

Narzędzie wykorzystuje zatwierdzone plansze z JIV-120, [receptury wycięć](recipes.tsv) i JDK 21. Działa lokalnie i obok buildu Gradle. [Galeria, manifest i odbiór](../../docs/product/design-references/achievement-badges/README.md).

1. `recipes.tsv` określa ID, etykiety galerii, pozycję i kadr na planszy oraz punkty dolnej krawędzi medalu. Punkty krawędzi są w układzie kontrolnym 200 × 200 po dopasowaniu wykrytego obiektu. Pozwalają odseparować cień od dolnej krawędzi na spłaszczonej planszy.
2. `BadgeMatte` wyznacza obrys, usuwa kolor papieru z półprzezroczystej krawędzi i odtwarza alfa oryginalnego cienia na podstawie jego jasności. Nieprzezroczyste piksele wnętrza medalu zachowują sRGB ze źródła. Master PNG zachowuje skalę wejściową.
3. `BadgeExport` skaluje medal do wspólnego pola optycznego w obrazie 384 × 384, zapisuje PNG master i WebP Android, sprawdza pole bezpieczne i porównuje bufor RGBA po dekodowaniu WebP. `BadgeReview` generuje plansze na trzech tłach, porównania ze źródłami i zestawienie formatów. Kody i rozmiary z manifestu pochodzą z plików podczas zapisu.

Na Windows z Android Studio uruchom z korzenia repozytorium. Ścieżkę instalacji dobierz lokalnie. JAR i biblioteka JNI pochodzą z tego samego wbudowanego pluginu WebP Android Studio (libwebp 1.3.2 w eksporcie JIV-121).

```powershell
$studio = 'C:/Program Files/Android/Android Studio'
$webp = Join-Path $studio 'plugins/webp/lib'
$classes = Join-Path ([System.IO.Path]::GetTempPath()) ('jiv121-' + [guid]::NewGuid())
New-Item -ItemType Directory -Path $classes | Out-Null
$sources = @(
    'tools/achievement-badges/BadgeMatte.java'
    'tools/achievement-badges/BadgeExport.java'
    'tools/achievement-badges/BadgeReview.java'
)
& "$studio/jbr/bin/javac.exe" -encoding UTF-8 -cp "$webp/libwebp.jar.jar" -d $classes @sources
if ($LASTEXITCODE -ne 0) { throw 'Nie udało się skompilować narzędzia eksportu.' }

$run = @('-Djava.awt.headless=true', '-cp', "$classes;$webp/libwebp.jar.jar", 'BadgeExport', '.', "$webp/libwebp/win/webp_jni.dll")
& "$studio/jbr/bin/java.exe" @run
if ($LASTEXITCODE -ne 0) { throw 'Eksport odznak nie powiódł się.' }
```

Odtworzenie zapisuje mastery i dokumentację w `docs/product/design-references/achievement-badges` oraz 23 nazwane zasoby w `app/src/main/res/drawable-nodpi`. Na innych systemach użyj właściwego pliku JNI z pluginu WebP i separatora classpath danej platformy. Do porównań bajtowych używaj tej samej wersji JDK i libwebp. Plansze kontrolne korzystają też z lokalnego rastra fontów. Oryginały z katalogu `approved` są odczytywane jako referencje.
