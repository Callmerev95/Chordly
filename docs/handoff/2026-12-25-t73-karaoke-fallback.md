# Handoff — T73 / #119: Karaoke fallback, timing attempt kedua, retime

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T74 / #120

## Status

- [x] Fallback vocals-only untuk perangkat rendah memori/tidak sanggup stems.
- [x] Timing attempt kedua pada 4 thread dan timing tanpa sesi opening.
- [x] Retime semua perangkat dengan aturan baru (`RULES = 2`).
- [x] Model/engine Karaoke memilih stems atau vocals; hash/nama aset tetap.
- [x] UI player dan Settings menampilkan status vocals-only dan shortfall.
- [x] Test JVM ditambah/diadaptasi; test/build/lint hijau dengan output nyata.
- [x] Commit kode/test dan handoff dibuat.

## Commit

- Kode + test T73: `950b1d7ad0326a64169c868b5c82b08d82b028ab`
- Parent: `2a2ade499dc49daf0021bc664992fae13645ca5d`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, Connect, desktop, updater, T70 lock screen, T71 smart buffering, atau T72 planner/loop-mix.

## Implementasi

### Shared Karaoke

- `shared/src/jvmSharedMain/kotlin/com/chordly/playback/karaoke/StemSeparator.kt`
  - `threads: () -> Int`; session dibuka ulang saat jumlah thread berubah.
  - `Result` membawa `millis` dan `threads`.
  - `session.dynamic_block_base = 4` saat `threads > 2`.
- `shared/src/jvmSharedMain/kotlin/com/chordly/playback/karaoke/VocalStems.kt`
  - `vocalStems(mask, frames)`: mask vokal menjadi vocals, sisanya `other`, drums/bass nol.
  - Menangani mask lebih pendek/panjang dari frame stems.
- `shared/src/jvmTest/kotlin/com/chordly/playback/karaoke/VocalStemsTest.kt`
  - Adaptasi test upstream ke package `com.chordly`.

### Karaoke playback

- `app/src/main/java/com/chordly/playback/karaoke/KaraokeDevice.kt`
  - `Engine.Stems` / `Engine.Vocals`, `vocalsOnly`, `shortfalls`, `stemThreads`.
  - Hardware kurang memori/core/64-bit langsung `Vocals`; tidak perlu unduh stems.
  - `record(audioSeconds, millis, threads)`: 2 thread di bawah target dapat satu retry di 4 thread bila core >= 8; tetap lambat menjadi `TooSlow` dan stems dihapus.
  - Retime `RULES = 2`: prefs verdict lama dibersihkan sekali saat `install`; verdict baru dengan model/version cocok dipertahankan.
  - Helper internal murni (`hardwareShortfalls`, `timingDecision`, `storedVerdict`, `engineFor`) untuk test JVM tanpa Android runtime.
- `app/src/main/java/com/chordly/playback/karaoke/KaraokeMasks.kt`
  - Engine vocals memakai `VocalTracker` 1 thread + `VocalSpectrogram.available`; jika library tidak ada, `markUnsupported()`.
  - Engine stems memakai `KaraokeDevice.stemThreads`; timing `prepared + result.millis` dengan `result.threads`.
  - Saat `TooSlow`: `separator.close()` + `AutomixModels.deleteStems()`, window yang sudah selesai tetap dipakai.
  - `stop()` melepas separator dan vocal tracker.
  - Log debug timing dari snapshot upstream tidak disalin.
- `app/src/main/java/com/chordly/playback/smart/AutomixModels.kt`
  - `karaokeModels(engine)`: `Stems` -> `STEMS`, `Vocals` -> `VOCALS`.
  - `wantedModels(karaokeFeature, engine)`: stems hanya saat fitur aktif dan engine `Stems`.
  - `isReady`, `deleteStems`; `downloadKaraoke` memakai model engine aktif.
  - Release URL tetap `Callmerev95/Chordly-release`; nama, ukuran, SHA-256 ketiga model tetap.
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
  - `stemLevels()` vocals-only: semua backing 1, hanya slider vocals yang berlaku.
  - `combine` menyertakan `KaraokeDevice.engine` agar perubahan engine memicu `syncKaraoke()`.
  - Area T70/T71/T72 tidak disentuh.

### UI dan setting

- `sharedUi/.../player/PlayerHost.kt`: `PlayerSettingsSource.karaokeVocalsOnly`.
- `app/.../ui/player/AndroidPlayerHost.kt`: override dari `KaraokeDevice.vocalsOnly`.
- `sharedUi/.../player/KaraokeControl.kt`: vocals-only hanya menampilkan slider vocals.
- `app/.../ui/screens/SettingsSheet.kt`: subtitle vocals-only dan daftar shortfall beserta ukuran yang diukur.
- `app/src/main/res/values/strings.xml`: 7 string base baru dengan `translatable="false"` dan komentar `ponytail`; parity 21 locale tetap T78 / #124.

### Test JVM

- `app/src/test/java/com/chordly/playback/karaoke/KaraokeDeviceTest.kt`
  - Low-RAM/memori rendah -> `Engine.Vocals`; hardware cukup -> `Stems` kecuali `TooSlow`.
  - Retry 2 -> 4 thread; tetap lambat -> `TooSlow`; core < 8 tidak retry.
  - Retime membuang verdict aturan lama, mempertahankan verdict baru.
- `app/src/test/java/com/chordly/playback/smart/AutomixModelsTest.kt`
  - Pemilihan model per engine dan model yang diinginkan per fitur/engine.
  - Nama aset, hash, dan URL release Chordly tetap.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 1m 55s`; shared + app unit test lulus, termasuk test baru |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL in 2m 26s`; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 3m 39s` |

Catatan:
- `git diff --check` bersih.
- Grep package upstream di area karaoke yang diubah tidak menemukan package aplikasi upstream.
- Warning kompilasi yang tersisa adalah warning lama (deprecation/metadata dependency); task tetap sukses.
- Lint analyzer mencetak peringatan metadata dependency Kotlin yang sudah ada; task tetap `BUILD SUCCESSFUL`.

## Hotspot untuk T74 / #120 — Library/Home

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/HomeScreen.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/LibraryScreen.kt`
- Halaman list library baru di `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/`
- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/LibrarySearchTest.kt` (bila ada/akan dibuat)
- String UI Home/Library dan komponen chip/list/grid; jaga string dan branding Chordly.

## Langkah pertama T74 / #120

1. Baca `docs/adr/0005-sync-upstream-v1.12.md`, `docs/sync/upstream-v1.12-mapping.md`, dan handoff ini.
2. Tampilkan diff upstream v1.12 untuk area Library/Home dan bandingkan manual dengan implementasi Chordly.
3. Port search field di Show all Playlists/Albums, list view default + toggle grid, sort + item count satu baris, chips Library, dan pill Home tanpa menimpa state/string/kustomisasi Chordly.
4. Adaptasi/tambah test JVM Library/Home, lalu jalankan verifikasi wajib:
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :shared:jvmTest :app:testDevDebugUnitTest`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:lintVitalProdRelease`
5. Commit kode/test T74, tulis handoff T75 / #121, komentari dan tutup #120 tanpa push.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
