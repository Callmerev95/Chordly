# Baseline upstream v1.11

Dokumen ini mencatat baseline test/build/lint sebelum port upstream `v1.11` dimulai. Baseline dijalankan pada branch `sync/upstream-v1.11` tanpa perubahan kode produksi.

## Metadata

| Item | Nilai |
|---|---|
| Tanggal | 2026-12-17 14:29–14:35 WITA |
| Branch | `sync/upstream-v1.11` |
| HEAD | `7ae76c7da7ca59c54a1f0a09902307a8106f971e` |
| Basis | `rebrand/chordly` |
| Upstream target | tag `v1.11` = `2e7d9d3718bb143187a31696a71728050c5b863e` |
| JDK | Temurin 21.0.13+9 |
| Gradle wrapper | 8.11.1 |
| OS | macOS 26.2, arm64 |
| Android SDK | `/Users/rev/Library/Android/sdk` |

## Hasil

| Task | Command | Exit | Durasi | Hasil |
|---|---|---:|---:|---|
| Shared + app unit test | `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | 14s | `BUILD SUCCESSFUL`; task test `UP-TO-DATE` |
| Shared + app unit test (rerun paksa) | `./gradlew :shared:jvmTest :app:testDevDebugUnitTest --rerun-tasks` | 0 | 143s | `BUILD SUCCESSFUL` in 2m 22s |
| App dev assemble + TV compile | `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | 92s | `BUILD SUCCESSFUL` in 1m 31s; APK dev/debug terbentuk |
| App lint vital prod | `./gradlew :app:lintVitalProdRelease` | 0 | 4s | `BUILD SUCCESSFUL` in 3s |

### Jumlah test (rerun paksa)

Dihitung dari XML `shared/build/test-results/jvmTest/*.xml` dan `app/build/test-results/testDevDebugUnitTest/*.xml`:

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 26 | 156 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 185 | 1.613 | 0 | 0 | 1 |

### Catatan eksekusi

- Run pertama test menghasilkan `UP-TO-DATE`, lalu dijalankan ulang dengan `--rerun-tasks` agar test benar-benar dieksekusi. Angka test diambil dari hasil rerun.
- Tidak ada failure atau error. Satu test app di-skip.
- Log mentah disimpan di `/tmp/t46-baseline/` (`test.log`, `test-rerun.log`, `build.log`, `lint.log`) dan tidak di-commit.
- Tidak ada perubahan kode produksi, versi, `web/`, `backend/`, atau `main` pada T46.

### APK hasil assemble

| APK | Ukuran |
|---|---:|
| `app-dev-arm64-v8a-debug.apk` | 112 MB |
| `app-dev-armeabi-v7a-debug.apk` | 102 MB |
| `app-dev-x86_64-debug.apk` | 118 MB |
| `app-dev-universal-debug.apk` | 213 MB |

## Daftar model release 1.9.7

| Aset | Ukuran | SHA-256 |
|---|---:|---|
| `model_beat_this_final0_q8.onnx` | 23.138.816 byte | `7801f9c1adfd5ff193f37ececa3320bf1fda1ddee2bf7de341cea4c25ffd0acd` |
| `model_vocals_umxhq_int8.onnx` | 9.054.206 byte | `a2be987b55a29bc149d3a6ae99b08175d81f85ee292a8ea21f96c3a473bc94cb` |
| `model_stems_scnet_q8.onnx` | 26.844.182 byte | `2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5` |

Ukuran dan hash dua model pertama mengacu pada audit rilis `1.9.6`; model ketiga mengacu pada spesifikasi #90. Ketiga file tidak ada di checkout lokal.

## Mapping check

- Mapping aturan dan tabel source root ada di `docs/sync/upstream-v1.11-mapping.md` dan ringkasan keputusan di `docs/adr/0004-sync-upstream-v1.11.md`.
- Pemeriksaan awal package aplikasi upstream pada source Kotlin/Java di `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` tidak menemukan referensi package aplikasi. Satu referensi lama hanya ada di `wearos/README.md` (pre-existing, tidak diubah).
- Baseline ini menjadi titik pembanding untuk verifikasi per ticket dan verifikasi penuh T64 / #109.
