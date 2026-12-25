# Baseline upstream v1.12

Dokumen ini mencatat baseline test/build/lint sebelum port upstream `v1.12` dimulai. Baseline dijalankan pada branch `sync/upstream-v1.12` tanpa perubahan kode produksi.

## Metadata

| Item | Nilai |
|---|---|
| Tanggal | 2026-12-25 02:51–03:07 WITA |
| Branch | `sync/upstream-v1.12` |
| HEAD | `9a5dbf702b3da8f6fd397c04adb046f05ad6a095` |
| Basis | `rebrand/chordly` |
| Upstream target | tag `v1.12` = `115cde8e55dd189baed086b0a4f4f2ac4cf13348` |
| Upstream basis | tag `v1.11.1` = `99f43f42ae37dedf3f5f021b1ede437662198f7b` |
| JDK | Temurin 21.0.13+9 |
| Gradle wrapper | 8.11.1 |
| OS | macOS 26.2, arm64 |
| Android SDK | `/Users/rev/Library/Android/sdk` |

## Hasil

| Task | Command | Exit | Durasi | Hasil |
|---|---|---:|---:|---|
| Shared + app unit test | `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | 24s | `BUILD SUCCESSFUL` in 23s; `:shared:jvmTest` `UP-TO-DATE`, app test dieksekusi |
| Shared + app unit test (rerun paksa) | `./gradlew :shared:jvmTest :app:testDevDebugUnitTest --rerun-tasks` | 0 | 151s | `BUILD SUCCESSFUL` in 2m 30s |
| App dev assemble + TV compile | `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | 108s | `BUILD SUCCESSFUL` in 1m 47s; APK dev/debug terbentuk, `:wearos:assembleDevDebug` ikut dijalankan |
| App lint vital prod | `./gradlew :app:lintVitalProdRelease` | 0 | 7s | `BUILD SUCCESSFUL` in 6s |

### Jumlah test (rerun paksa)

Dihitung dari XML `shared/build/test-results/jvmTest/*.xml` dan `app/build/test-results/testDevDebugUnitTest/*.xml`:

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 41 | 255 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 215 | 1.839 | 0 | 0 | 1 |

### Catatan eksekusi

- `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home` dipakai karena `java` default tidak tersedia di PATH.
- Run pertama test lulus dengan `:shared:jvmTest` `UP-TO-DATE`; rerun paksa dijalankan agar semua test dieksekusi dan angka diambil dari hasil rerun.
- Tidak ada failure atau error. Satu test app di-skip.
- Log mentah disimpan di `/tmp/t69-baseline/` (`test.log`, `test-rerun.log`, `build.log`, `lint.log`) dan tidak di-commit.
- Warning kompilasi yang tersisa adalah warning yang sudah ada sebelum baseline (deprecation dan metadata dependency); task tetap sukses.
- Tidak ada perubahan kode produksi, versi, `web/`, `backend/`, atau `main` pada T69. Untracked lama tidak dihapus.

### APK hasil assemble

| APK | Ukuran (byte) |
|---|---:|
| `app-dev-arm64-v8a-debug.apk` | 104.777.888 |
| `app-dev-armeabi-v7a-debug.apk` | 98.028.402 |
| `app-dev-x86_64-debug.apk` | 107.258.769 |
| `app-dev-universal-debug.apk` | 145.845.451 |

## Daftar model release 1.9.8

| Aset | Ukuran | SHA-256 |
|---|---:|---|
| `model_beat_this_final0_q8.onnx` | 23.138.816 byte | `7801f9c1adfd5ff193f37ececa3320bf1fda1ddee2bf7de341cea4c25ffd0acd` |
| `model_vocals_umxhq_int8.onnx` | 9.054.206 byte | `a2be987b55a29bc149d3a6ae99b08175d81f85ee292a8ea21f96c3a473bc94cb` |
| `model_stems_scnet_q8.onnx` | 26.844.182 byte | `2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5` |

Ukuran dan hash dua model pertama mengacu pada audit rilis `1.9.7`; model ketiga mengacu pada spesifikasi #114. Ketiga file tidak ada di checkout lokal.

## Mapping check

- Aturan dan tabel mapping ada di `docs/sync/upstream-v1.12-mapping.md` dan ringkasan keputusan di `docs/adr/0005-sync-upstream-v1.12.md`.
- Branch `sync/upstream-v1.12` dibuat dari `rebrand/chordly` pada `9a5dbf702b3da8f6fd397c04adb046f05ad6a095`.
- Pemeriksaan package aplikasi upstream pada source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` belum dijalankan ulang karena belum ada source port yang masuk; verifikasi dilakukan sebelum T79.
- Baseline ini menjadi titik pembanding untuk verifikasi per ticket dan verifikasi penuh T79 / #125.
