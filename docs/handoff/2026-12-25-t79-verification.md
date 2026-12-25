# Handoff — T79 / #125: Verifikasi penuh app/TV/wearos + smoke device

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T80 / #126 (belum dimulai)

## Status

- [x] Verifikasi statis package, locale, model, brand UI, updater, dan Connect.
- [x] Test app/shared/sharedUi hijau dengan output nyata.
- [x] Build dev/debug, TV/Wear compile, AndroidTest compile hijau.
- [x] Lint vital prod release hijau.
- [x] Build prod release app/TV/Wear hijau.
- [x] APK app debug/prod, TV prod, Wear prod tersedia dan lolos audit versi/signature/isi.
- [x] Handoff dan checklist smoke manual tersedia.
- [ ] Smoke device oleh user via ADB — **menunggu smoke manual user**.
- [ ] #125 ditutup — tetap OPEN sampai user melaporkan hasil smoke.
- [ ] T80 / #126 — jangan mulai sebelum smoke selesai.

Versi tetap `1.9.7` / code `47`; tidak ada bump versi. Tidak ada perubahan kode aplikasi pada T79; hanya dokumen verifikasi ini.

## Verifikasi statis

- Package/class upstream di source Android: **0 temuan**. Package declaration hanya `com.chordly`, direktori pihak ketiga yang diizinkan, dan helper test `android.net.TestUri`.
- Manifest utama: `.ChordlyApplication`, theme `Theme.Chordly`; applicationId tetap `com.callmerev.chordly` (+ varian `.dev`, `.tv`, `.dev.tv`, wear).
- Locale app: **21 locale**, termasuk `values-fa` dan `values-sv`; locale sharedUi: **20 locale** (parity sesuai baseline T78).
- Model on-demand terdaftar:
  - `model_beat_this_final0_q8.onnx`
  - `model_vocals_umxhq_int8.onnx`
  - `model_stems_scnet_q8.onnx`
- Tidak ada file `.onnx` dibundel ke APK app/TV/Wear.
- Brand lama di string resource UI app/sharedUi: **0 hit**. Identifier teknis legacy (protokol addon, deep link party, backup/test) tetap dipertahankan sesuai `CONTEXT.md`.
- Update checker tetap memakai `Callmerev95/Chordly-release`; prefix aset `app-prod` dan `tv-prod`.
- Fitur Connect: **0 file/kelas/referensi** yang diport; `connect()` umum dan Listen Together tidak dihitung sebagai Connect.
- Loop mix: `LoopMixRemovalTest` lolos; tidak ada library/target `loopmix` di source, native, atau APK.

## Test dan build otomatis

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), macOS arm64.

| Command | Exit | Hasil nyata |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 28s`; test dijalankan ulang setelah hasil lama dihapus |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin :wearos:compileDevDebugKotlin :app:compileDevDebugAndroidTestKotlin` | 0 | `BUILD SUCCESSFUL in 8s` |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 1s` (task lint dieksekusi; warning metadata dependency lama tetap ada) |
| `./gradlew :app:assembleProdRelease :tv:assembleProdRelease :wearos:assembleProdRelease` | 0 | `BUILD SUCCESSFUL in 12m 48s`; warning R8 metadata Kotlin lama tetap muncul |
| `./gradlew :sharedUi:jvmTest` (tambahan parity locale) | 0 | `BUILD SUCCESSFUL in 2s` |

Jumlah test dari XML:

| Suite | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 40 | 246 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 231 | 1.975 | 0 | 0 | 1 |
| `:sharedUi:jvmTest` | 19 | 113 | 0 | 0 | 0 |

Suite kunci:

- `LocaleStringsTest`: 21 test, 0 failure, 0 error, 0 skipped.
- `SharedLocaleStringsTest`: 1 test, 0 failure, 0 error, 0 skipped.
- `LocalizationTest`: 4 test, 0 failure, 0 error, 0 skipped.
- `AutomixModelsTest`: 4 test, 0 failure, 0 error, 0 skipped.
- `LoopMixRemovalTest`: 3 test, 0 failure, 0 error, 0 skipped.
- `VocalStemsTest`: 2 test, 0 failure, 0 error, 0 skipped.

## APK untuk smoke manual

| Varian | Path | Package | Version | Ukuran |
|---|---|---|---|---:|
| App debug universal | `app/build/outputs/apk/dev/debug/app-dev-universal-debug.apk` | `com.callmerev.chordly.dev` | 1.9.7 / 47 | 143M |
| App prod universal | `app/build/outputs/apk/prod/release/app-prod-universal-release.apk` | `com.callmerev.chordly` | 1.9.7 / 47 | 88M |
| TV prod | `tv/build/outputs/apk/prod/release/tv-prod-universal-release.apk` | `com.callmerev.chordly.tv` | 1.9.7 / 47 | 73M |
| Wear prod | `wearos/build/outputs/apk/prod/release/ChordlyWear-prod-release.apk` | `com.callmerev.chordly` | 1.9.7 / 47 | 4.5M |

Verifikasi APK:

- `aapt2 dump badging`: semua APK `versionCode='47'`, `versionName='1.9.7'`, package sesuai tabel.
- `apksigner verify --verbose --print-certs`: ketiga APK prod **signed**, verifies, v2 true, 1 signer, cert `CN=Chordly, OU=Dev, O=Callmerev95`.
- Scan isi APK prod: `paxsenix`, `musixmatch`, `DownloadTestReceiver`, package upstream, dan `.onnx`: **0 hit**.
- Scan `loopmix` pada APK app/TV: **0 hit**.

## Checklist smoke manual user via ADB

Smoke dilakukan manual oleh user. Agent tidak mengklaim smoke lulus. Isi status `PASS`/`FAIL` + catatan.

Contoh install:

```bash
adb install -r app/build/outputs/apk/prod/release/app-prod-universal-release.apk
adb install -r tv/build/outputs/apk/prod/release/tv-prod-universal-release.apk
adb install -r wearos/build/outputs/apk/prod/release/ChordlyWear-prod-release.apk
```

- [ ] **Install via ADB** app/TV/Wear; pastikan versi `1.9.7` dan package benar. App dev debug opsional untuk berdampingan (`com.callmerev.chordly.dev`).
- [ ] **Lock screen player**: putar lagu lalu kunci layar; aktifkan izin Display over other apps; cek cover, kontrol, lirik. Setel PIN/pattern/biometric dan pastikan keamanan lock screen tidak bisa dilewati.
- [ ] **Smart track buffering**: mainkan track, seek, cek handover/unduhan penuh; coba kondisi offline/disconnect.
- [ ] **Automix planner**: aktifkan Automix, cek planner dan transisi; pastikan tidak ada loop mix.
- [ ] **Karaoke fallback**: aktifkan Karaoke, cek fallback vocals-only dan timing attempt kedua/retime; pastikan model stems terunduh saat dibutuhkan.
- [ ] **Library/Home**: search library, list view, chips, dan pill Home; cek state tetap benar setelah buka-tutup.
- [ ] **Player tablet/landscape**: rotasi/tablet, full-screen cover, mesh live, kontrol tetap terbaca.
- [ ] **Holidays**: Santa cap, snowfall, dan Christmas playlist muncul sesuai konfigurasi musiman.
- [ ] **Lyrics instrumental break**: lirik menampilkan `♪` pada jeda instrumental.
- [ ] **Discord Rich Presence**: aktifkan lalu restart app; pastikan Rich Presence terhubung.
- [ ] **Addon rate-limit**: picu addon saat rate-limit; pastikan tidak memblokir pemakaian app.
- [ ] **Locale Persian/Swedish**: ganti bahasa ke Persian dan Swedish; cek string lock screen/Library/Christmas tidak mentah.
- [ ] **Update checker**: pastikan pengecekan update tetap ke server release Chordly (`Callmerev95/Chordly-release`), bukan organisasi upstream; app/TV memakai prefix aset masing-masing.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Jangan bump versi sebelum T80 / #126.
- Jangan push; jangan mulai T80 sebelum smoke manual selesai.
- Jangan klaim smoke lulus tanpa laporan manual user.
