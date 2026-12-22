# Handoff — T55 / #100: Bluetooth/audio — auto-play, saran LDAC, haptics, AC-4 Dolby

Tanggal: 2026-12-18
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `bf0f7eae34ea2a0175577def8079c5c45dd12f4b`
Tiket berikut: T56 / #101

## Status

- [x] Auto-play opsional saat perangkat audio Bluetooth tersambung; default mati dan bisa dimatikan.
- [x] Device yang sudah terhubung saat service mulai tidak memicu auto-play; event berulang tidak memicu dua kali.
- [x] Auto-play menghormati pause manual, `controlsLocked`, dan status party; tidak membuka guard party.
- [x] Saran switch codec muncul saat AAC menawarkan LDAC; codec yang sudah lossless atau device salah tidak menampilkan saran.
- [x] Saran hanya membuka halaman pengaturan; tidak memaksa switch codec.
- [x] Haptics untuk play/pause/track change manual, dengan switch off global.
- [x] Event otomatis (auto/repeat/quality swap) dan remote/party/cast tidak memicu haptic playback.
- [x] Switch haptic di ponsel dicerminkan ke modul jam lewat payload now-playing.
- [x] Modul jam memakai haptic lokal untuk aksi manual dan menghormati switch; manifest tidak berubah.
- [x] AC-4 mencoba decoder platform/Dolby lebih dulu dan tetap punya fallback FFmpeg.
- [x] AC-4 ditandai Dolby Atmos dan label codec `AC-4`; E-AC-3 tidak regress.
- [x] String baru di base + 19 locale existing; `values-fa` dan `values-sv` tidak disentuh.
- [x] Test unit dan adaptasi package `com.chordly` ditambahkan.
- [x] Build, test, TV compile, lint, compile androidTest, dan compile modul jam hijau.
- [x] Commit kode dibuat.
- [x] Handoff ditulis dan akan di-commit terpisah.
- [x] #100 dikomentari dan ditutup.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest --rerun-tasks` | 0 | `BUILD SUCCESSFUL` in 2m 13s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` in 4m 17s |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 3m 32s |
| `./gradlew :app:compileDevDebugAndroidTestKotlin` | 0 | `BUILD SUCCESSFUL` in 37s |
| `./gradlew :wearos:compileDevDebugKotlin --rerun-tasks` | 0 | `BUILD SUCCESSFUL` in 13s |

Jumlah test (rerun paksa):

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 32 | 189 | 0 | 0 | 0 |
| `:sharedUi:jvmTest` | 15 | 91 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 202 | 1.745 | 0 | 0 | 1 |

Baseline T54: shared 32/189, sharedUi 15/91, app 198/1.720, 0 failure, 0 error, 1 skipped. Tidak ada regress; app bertambah 4 suite dan 25 test.

Test baru/adaptasi yang ter-run:

- `BluetoothAutoPlayTest`: 10 test, 0 failure; connect device, setting on/off, device sudah connected, add berulang, reconnect, manual pause, `controlsLocked`, party, non-BT sink, player ended/playing/kosong.
- `PlaybackHapticsTest`: 3 test, 0 failure; manual play/pause/track change, switch off, auto/remote/quality swap.
- `AudioSettingsTest`: 2 test, 0 failure; persistensi auto-play dan haptic + sinkronisasi `HapticsSettings`.
- `LosslessOutputTest`: tambah 4 test; AAC + LDAC, current lossless/kandidat salah, prioritas codec, wired tanpa saran.
- `BluetoothAudioTrackerTest`: tambah 1 test; daftar codec selectable dipertahankan.
- `AudioRendererSelectionTest`: 3 test, 0 failure; AC-4 dan E-AC-3 lewat selector platform, ALAC tetap FFmpeg-first.
- `AudioPipelineTest`: tambah label `AC-4` dan tag Dolby Atmos untuk AC-4.
- `SourcesTest`: tambah deteksi AC-4, summary Dolby Atmos, gate Atmos, dan row/stream add-on AC-4.

## Hotspot dan file yang diubah

- `app/.../data/settings/AppSettings.kt`
  - flow `autoPlayOnBluetoothConnection` default `false`, flow `hapticFeedbackEnabled` default `true`, key/setter/persist, sinkronisasi `HapticsSettings.enabled`.
- `app/.../playback/audio/bluetooth/BluetoothAutoPlay.kt` (baru)
  - gate murni untuk seed device, dedupe, setting, manual pause, party/`controlsLocked`, dan status player.
- `app/.../playback/PlaybackService.kt`
  - wiring gate ke `AudioDeviceCallback`, seed sink Bluetooth, `manuallyPaused`, telemetry `selectableCodecs` diabaikan untuk rekonfigurasi, haptic manual dengan token aksi, publish now-playing saat switch haptic berubah, renderer AC-4 platform-first.
  - `SessionPlayer` melaporkan aksi manual play/pause/track change.
- `app/.../playback/audio/bluetooth/BluetoothAudioTracker.kt`
  - `selectableCodecs` di telemetry, parsing capability typed/reflective.
- `app/.../playback/audio/bluetooth/CodecSettings.kt` (baru)
  - hanya membuka Developer options/About/device settings; tidak mengganti codec.
- `app/.../playback/audio/LosslessOutput.kt`
  - `betterBluetoothCodec`, ranking aptX Lossless > LDAC > LHDC, tanpa pemaksaan switch.
- `app/.../playback/PlaybackHaptics.kt` (baru)
  - policy murni manual vs auto/remote/quality swap dan mapping ke `Haptic`.
- `sharedUi/.../ui/haptics/Haptics.kt`, `Haptics.android.kt`, `Haptics.jvm.kt`
  - `Haptic.TrackChange`, `HapticsSettings`, `playPlayback` dengan gate 600 ms, `hapticsFor`, guard switch.
- `app/.../ui/screens/SettingsSheet.kt`
  - row Haptic feedback dan Auto-play on Bluetooth connection di grup Playback; guard haptic pilihan.
- `app/.../ui/screens/SourcesScreen.kt`, `app/.../ui/components/AudioPipelineDialog.kt`
  - saran/peringatan upgrade codec dan catatan pipeline; membuka pengaturan tanpa memaksa switch.
- Guard haptic langsung: `SettingsSheet.kt`, `DacVolumeHud.kt`, `PillSegmentedControl.kt`, `ReplayYearButton.kt`.
- AC-4/Dolby:
  - `shared/.../data/NerdStats.kt`
  - `shared/.../data/sources/StreamFormat.kt`
  - `app/.../data/sources/AddonSource.kt`
  - `app/.../data/sources/addon/AddonModels.kt`
  - `app/.../data/sources/DeviceCodecs.kt`
- Modul jam:
  - `wearos/protocol/.../WearProtocol.kt` (`KEY_HAPTIC_FEEDBACK`)
  - `wearos/.../wear/data/NowPlaying.kt`
  - `app/.../wear/WearBridge.kt`
  - `wearos/.../wear/ui/NowPlayingScreen.kt` (haptic lokal manual + gate switch via `View.performHapticFeedback`; tanpa perubahan manifest).
- String: 8 key baru di base + 19 locale existing.
- Test:
  - `app/src/test/java/com/chordly/AudioSettingsTest.kt` (baru)
  - `app/src/test/java/com/chordly/playback/AudioRendererSelectionTest.kt` (baru)
  - `app/src/test/java/com/chordly/playback/PlaybackHapticsTest.kt` (baru)
  - `app/src/test/java/com/chordly/playback/audio/bluetooth/BluetoothAutoPlayTest.kt` (baru)
  - `AudioPipelineTest.kt`, `LosslessOutputTest.kt`, `SourcesTest.kt`, `BluetoothAudioTrackerTest.kt`

## Catatan adaptasi `com.chordly`

- Namespace tetap `com.chordly`; applicationId, `ChordlyApplication`, manifest, `usesCleartextTraffic="false"`, media scheme `chordly://`, provider/authority, dan branding tidak diubah.
- Versi tetap `1.9.6` / code `46`; tidak ada bump versi.
- Modul jam tidak memakai `Vibrator` baru agar tidak perlu permission/ubah manifest; dipakai haptic `View` yang sudah ada dengan switch dicerminkan dari ponsel.
- AC-4 diadaptasi ke jalur deteksi lokal (`DeviceCodecs`, `StreamFormat`, add-on) selain tag `NerdStats` dan selector renderer.
- `DspChain.kt` dan `PrecisionAudioSink.kt` tidak diubah; diff upstream di sana sudah tercakup karaoke T51.
- `AudioOutputSheet.kt` tidak diubah; saran LDAC tampil di pipeline dialog dan Sources.
- Tidak menambah dependency baru.
- Tidak ada port T56–T61, perubahan HTTP lokal, Connect/desktop, `web/`, `backend/`, `native/`, manifest, atau versi.
- Pencarian package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/`: 0 hasil.
- Tidak men-stage file untracked lama (`Chordly_Icon_1024.png`, handoff sesi lama, `node_modules/`).

## Langkah pertama T56 / #101

1. Baca issue #101, `docs/sync/upstream-v1.11-mapping.md`, ADR-0004, dan handoff ini.
2. Review baseline lokal area add-on/proxy/manifest video audio sebelum mengubah.
3. Kerjakan hanya deliverable #101; jangan menyentuh perubahan di luar scope T56 dan jangan port T57–T61.
4. Verifikasi dengan test/build/lint/androidTest compile yang relevan sebelum commit dan handoff T56.
5. Jangan push dan jangan mulai tiket lain di luar urutan map.
