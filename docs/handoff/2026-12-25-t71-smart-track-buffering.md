# Handoff — T71 / #117: Smart track buffering

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T72 / #118

## Status

- [x] Port smart track buffering ke package `com.chordly`.
- [x] Setting Smart track buffering, off default.
- [x] Simpan track penuh saat diputar, termasuk DASH/HLS.
- [x] Seek, offline, reconnect, dan handover stream ditangani.
- [x] Indikasi storage/data ada di subtitle setting.
- [x] Off default tetap jalur streaming lama.
- [x] Test JVM smart buffering dan test off default ditambahkan.
- [x] Test/build/lint hijau dengan output nyata.
- [x] Commit kode dan handoff dibuat.

## Commit

- Kode + test T71: `5ac512e48633506ca94781b5390b578afee73057`
- Parent: `27880f9e`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, Connect, desktop, updater, atau lock screen.

## Implementasi

### Smart buffering

- `app/src/main/java/com/chordly/data/settings/SmartBufferingPreference.kt`
  - key `smart_track_buffering`, default `false`.
- `app/src/main/java/com/chordly/playback/SmartBufferProtocol.kt`
  - parsing `Content-Range`, `clen`, profil bitrate, ukuran range/seek-ahead, deteksi segmen, redaksi URL log.
- `app/src/main/java/com/chordly/playback/SmartBufferFetcher.kt`
  - fetch ranged/whole, resume file parsial, validasi status/range/panjang, retry dan holding saat playback starving.
- `app/src/main/java/com/chordly/playback/SmartBufferHandover.kt`
  - `HandoverEngine` dan `BufferedPlayback`: random-access lokal, seek absolut, fallback upstream, pindah ke lokal tanpa rebuild source.
- `app/src/main/java/com/chordly/playback/SmartTrackBuffer.kt`
  - lifecycle salinan per playback URI/rendition, pin reader, part→final rename, cleanup aman,
  - cache segmen DASH/HLS lewat `downloadSegment()`/`onSegmentOpened()`, prefetch manifest, batas ukuran dan ruang disk.
- `app/src/main/java/com/chordly/download/OfflineDash.kt`
  - `Plan` dengan metadata rendition, `plans()`, `resolvePlan()`, parsing representation yang tahan satu rendition rusak.

### Integrasi

- `app/src/main/java/com/chordly/data/settings/AppSettings.kt`
  - flow `smartTrackBuffering`, baca/simpan lewat `SmartBufferingPreference`, setter `setSmartTrackBuffering`.
- `app/src/main/java/com/chordly/ui/screens/SettingsSheet.kt`
  - row di kategori `PLAYBACK`, switch, subtitle peringatan storage/data.
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
  - `SmartTrackBuffer.init/release`,
  - rekam resolved stream di seam resolver,
  - wrap data source dengan `SmartTrackBuffer.DataSourceFactory`,
  - lifecycle current track/rendition, state ended, setting on/off, hold saat buffering, manifest segment tracking, cleanup.
- `app/src/main/java/com/chordly/playback/AudioCache.kt`
  - prefetch penuh track berikutnya berhenti saat buffer track aktif mengisi bandwidth,
  - prefetch direct tidak mengambil head URL manifest.
- `app/src/main/res/values/strings.xml`
  - dua string baru `translatable="false"` + komentar `ponytail`; parity 21 locale tetap tugas T78 / #124.

### Test

- `SmartBufferingPreferenceTest` — default off, persistensi, key stabil.
- `SmartBufferProtocolTest` — parsing, profil bitrate, format, redaksi URL.
- `SmartBufferFetcherTest` — range/whole, resume, validasi response, retry, 416, seek range.
- `SmartTrackBufferTest` — copy whole, segment DASH/HLS, lifecycle rendition, token.
- `SmartTrackBufferRegressionTest` — semua kualitas, disconnect/reconnect, handover, rapid switch, cancelling, batas ukuran.
- `SmartTrackBufferSeekTest` — seek offline/parsial/ahead, pinned reader saat rename.
- `SmartTrackBufferSegmentLifecycleTest` — DataSource close/reopen, segment lokal offline, rendition change.
- `SmartBufferDataSourceIntegrationTest` — seek, dua reader, reconnect, source substitution, dan test off default: tanpa copy langsung ke upstream tanpa membuat buffer.
- `OfflineDashTest` — plans per representation dan kegagalan satu rendition.

Test device-only dan benchmark upstream tidak diport.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL`; shared 41 suite / 255 test, app 226 suite / 1.951 test, 0 failure, 0 error, 1 skipped |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL`; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` |

Test smart buffering + OfflineDash yang dijalankan terarah sebelumnya juga `BUILD SUCCESSFUL`.

## Hotspot untuk T72 / #118

- Automix planner:
  - `shared/src/commonMain/kotlin/com/chordly/playback/smart/MixPlanner.kt`
  - `MixStrategy.kt`
  - `MixStyles.kt`
  - `TransitionPlan.kt`
  - `TrackAnalysis.kt`
  - `app/src/main/java/com/chordly/playback/smart/`
  - `app/src/main/java/com/chordly/playback/CrossfadeController.kt`
  - `native/loopmix/`
  - `native/third_party/signalsmith-*`
  - `app/src/main/cpp/CMakeLists.txt`
- T72 menghapus loop mix di Kotlin, native, dan CMake secara konsisten: `LoopMix*`, target `chordly_loopmix`, dan pemuatan `System.loadLibrary("chordly_loopmix")`.
- Jangan sentuh Connect/desktop/updater; jangan port migrasi repo update checker.
- Jangan ubah versi; bump di T80.
- Jangan ganggu smart buffering yang baru masuk atau lock screen T70.
- Verifikasi source `app` tetap wajib cek `:tv:compileDevDebugKotlin`.

## Langkah pertama T72 / #118

1. Baca `docs/adr/0005-sync-upstream-v1.12.md`, `docs/sync/upstream-v1.12-mapping.md`, dan handoff ini.
2. Bandingkan perubahan Automix planner upstream `v1.11.1..v1.12` dengan implementasi Chordly saat ini.
3. Port `MixPlanner`/`MixStrategy`/`MixStyles`/`TransitionPlan` dan perubahan terkait; hapus `LoopMix*` di Kotlin, native, dan CMake secara konsisten.
4. Adaptasi test shared/app dan jalankan verifikasi:
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :shared:jvmTest :app:testDevDebugUnitTest`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:lintVitalProdRelease`
5. Commit kode/test T72, tulis handoff T73 / #119, komentari dan tutup #118 tanpa push.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Satu sesi = satu tiket; jangan push.
