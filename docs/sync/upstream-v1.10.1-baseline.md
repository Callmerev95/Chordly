# Baseline upstream v1.10.1

Dokumen ini mencatat baseline test/build sebelum port upstream `v1.10.1` dimulai. Baseline dijalankan pada branch `sync/upstream-v1.10.1` tanpa perubahan kode produksi.

## Metadata

| Item | Nilai |
|---|---|
| Tanggal | 2026-11-29 23:25 WITA |
| Branch | `sync/upstream-v1.10.1` |
| HEAD | `1f012b998b5e8b6d4225d246dc976e3fb9a16c8a` |
| Basis | `rebrand/chordly` |
| JDK | Temurin 21.0.13+9 |
| Gradle wrapper | 8.11.1 |
| OS | macOS 26.2, arm64 |
| Android SDK | `/Users/rev/Library/Android/sdk` |

## Hasil

| Task | Command | Exit | Durasi | Hasil |
|---|---|---:|---:|---|
| Shared JVM test | `./gradlew :shared:jvmTest` | 0 | 11s | `BUILD SUCCESSFUL`; task `UP-TO-DATE` |
| Shared JVM test (forced rerun) | `./gradlew :shared:jvmTest --rerun-tasks` | 0 | 28s | 25 suite, 151 test, 0 failure, 0 error, 0 skipped |
| App dev unit test | `./gradlew :app:testDevDebugUnitTest` | 0 | 110s | 125 suite, 1.335 test, 0 failure, 0 error, 1 skipped |
| App dev assemble | `./gradlew :app:assembleDevDebug` | 0 | 154s | `BUILD SUCCESSFUL`; APK dev/debug terbentuk |
| TV dev compile | `./gradlew :tv:compileDevDebugKotlin` | 0 | 86s | `BUILD SUCCESSFUL` |

### Catatan eksekusi

- `:shared:jvmTest` pertama kali `UP-TO-DATE`, lalu dijalankan ulang dengan `--rerun-tasks` agar test benar-benar dieksekusi. Angka test diambil dari hasil rerun.
- Jumlah test dihitung dari XML:
  - `shared/build/test-results/jvmTest/*.xml`
  - `app/build/test-results/testDevDebugUnitTest/*.xml`
- Tidak ada failure atau error. Satu test app di-skip.
- Compiler warnings yang muncul bersifat pre-existing (deprecation, opt-in, cast); tidak ada compiler error.
- Log mentah disimpan di `/tmp/t27-baseline/` dan tidak di-commit.

### APK hasil assemble

| APK | Ukuran |
|---|---:|
| `app-dev-arm64-v8a-debug.apk` | 112 MB |
| `app-dev-armeabi-v7a-debug.apk` | 102 MB |
| `app-dev-x86_64-debug.apk` | 118 MB |
| `app-dev-universal-debug.apk` | 213 MB |

## Mapping check

- Mapping aturan dan tabel source root ada di `docs/adr/0003-sync-upstream-v1.10.1.md`.
- Inventaris path upstream `v1.10.1` vs Chordly `1f012b99` juga ada di ADR tersebut.
- Pemeriksaan awal `com.music.bitchord` pada source `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` tidak menemukan referensi package aplikasi.
- Baseline ini menjadi titik pembanding untuk verifikasi per ticket dan verifikasi penuh T41 / #85.
