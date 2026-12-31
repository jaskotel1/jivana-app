# Porównanie formatów · JIV-121

| Zestaw 23 plików | Bajty |
| --- | ---: |
| PNG RGBA 512 × 512 (master) | 7561128 |
| PNG RGBA 384 × 384 (porównanie) | 5387561 |
| Lossless WebP RGBA 384 × 384 (Android) | 2879448 |
| Oszczędność WebP przy tej samej rozdzielczości | 2508113 (46,6%) |

Każdy WebP ma bitstream VP8L. libwebp 1.3.2 z Android Studio po dekodowaniu
odtwarza wszystkie 23 bufory RGBA z identyczną alfą i kolorem każdego widocznego piksela.
Porównanie zeruje niewidoczne kanały RGB przy A=0.
Oba formaty porównawcze korzystają z tego samego bufora 384 × 384.
Sumy oznaczają rozmiar samych plików, przed pakowaniem APK.

Minimalny zmierzony margines całej odznaki z cieniem: 22 px w pliku 384 × 384.
Pole bezpieczne zawiera wszystkie piksele o niezerowej alfie. Dokładne marginesy
i skróty SHA-256 dla wszystkich plików znajdują się w [manifeście](manifest.tsv).
