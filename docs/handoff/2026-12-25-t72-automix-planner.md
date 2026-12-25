# Handoff — T72 / #118: Automix planner, phrase-aligned, hapus loop mix

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T73 / #119

## Status

- [x] Planner Automix baru diport ke `com.chordly`.
- [x] 10 mix style tersedia dan dipilih dari tempo/key/vokal.
- [x] Mix phrase-aligned dan tidak mulai sebelum kuartal terakhir lagu.
- [x] Loop mix dihapus konsisten di Kotlin, native, third-party, dan CMake.
- [x] Test planner, guard penghapusan loop mix, dan benchmark ditambahkan.
- [x] Test/build/lint hijau dengan output nyata.
- [x] Commit kode dan handoff dibuat.

## Commit

- Kode + test T72: `a6bda61aa5f9712e33d224a42a0f8a5d3df6204e`
- Parent: `a87a525cf11e62bd89895c1a0ec61bb03a46145e`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, Connect, desktop, updater, lock screen, atau smart track buffering.

## Implementasi

### Planner shared

- `shared/src/commonMain/kotlin/com/chordly/playback/smart/MixPlanner.kt`
  - `MixPlanInput`, `MixPlan`, `MixGrid`, `MixPlanner.plan`.
  - Exit/entry phrase-aligned, batas stretch, Camelot key clash, vocal window clash, strong entry, soft pulse, same-album/seam.
  - `LAST_PART_SHARE = 0.75`: `mixOutSec` tidak pernah sebelum 75% lagu; outro mid-song diabaikan dan mix diarahkan ke akhir lagu.
- `MixStrategy.kt`
  - Strategy `groove`, `groove-clash`, `phrase`, `soft`, `refused`, dan `fallback`.
  - Tie-break stabil dengan `pairHash`.
- `MixStyles.kt`
  - 10 style: `SEAM`, `CROSSFADE`, `SOFT_LANDING`, `FILTER_HANDOVER`, `ECHO_OUT`, `BASS_SWAP`, `FILTER_SWEEP`, `EARLY_HANDOVER`, `QUICK_SWAP`, `BEAT_ECHO_OUT`.
  - Lane gain, EQ low/mid/high, HP/LP, echo.
- `TransitionPlan.kt`
  - `TransitionPlan` baru dengan `mixStyle`, `mixStyleName`, `inStartFraction`, policy reasons.
- `TrackAnalysis.kt`
  - Model lama dihapus; `VOCAL_ACTIVE_THRESHOLD`, `heuristicVocalOnModelScale`, `orZero` dipindah ke sini.
- File lama dihapus: `LoopMix.kt`, `TransitionPlanner.kt`, `TransitionPolicy.kt`.

### Analisis dan audio

- `app/.../playback/smart/TrackAnalyzer.kt`
  - Head pass menyimpan `levelWindows`; setiap region membuat `levelWindow`.
  - `loopRegion` dihapus.
  - Referensi planner diperbarui ke `MixPlanner`.
- `app/.../playback/TransitionFilterProcessor.kt`
  - EQ 3-band (low shelf 250 Hz, peak 1 kHz, high shelf 4 kHz), glide, reset; hook `incomingEq`/`outgoingEq`.
  - `LoopMixPort` dihapus.
- `app/.../playback/audio/PrecisionAudioSink.kt`
  - Semua loop-mix splice/generate/shift/silence dihapus; `streamOffsetUs` tetap untuk timing karaoke.
- `app/.../playback/CrossfadeController.kt`
  - Memakai `MixPlanner` + `MixStyles` lane.
  - Handoff di bass swap/incoming start; echo-out menunda start incoming.
  - Same-album gapless dan guard seek.
  - Tidak membawa kembali `AutoMixVisualFeed`/`QueueEntryIdentity`/artwork transition yang memang tidak ada di Chordly.
  - `loopPositionMs` dihapus.
- `app/.../playback/AudioCache.kt`
  - Cache writer commit per 1 MiB agar hasil preload cepat terlihat analysis; guard prefetch T71 dipertahankan.
- `app/.../playback/PlaybackService.kt`
  - Wiring loop mix dihapus; EQ filter ditambahkan.
  - Playhead selalu dari player; `announceMixPosition`/konstanta loop dihapus.
  - Perubahan T70 lock screen dan T71 smart buffer tidak disentuh ulang.
- `PlayerConnection.kt`, `StableSessionPlayer.kt`, `StableSessionControllerTest.kt`: komentar/nama loop-mix menjadi internal jump.

### Penghapusan loop mix

- Kotlin dihapus:
  - `app/src/main/java/com/chordly/playback/loopmix/` (`LoopMixPort`, `LoopMixRenderer`, `LoopMixSession`).
  - `shared/.../LoopMix.kt`.
- Native/CMake dihapus:
  - `app/src/main/cpp/jni/loopmix_jni.cpp`.
  - `native/loopmix/`.
  - `native/third_party/signalsmith-linear/`, `signalsmith-stretch/`.
  - Target `chordly_loopmix` dan pemuatan `System.loadLibrary("chordly_loopmix")`.
- `native/third_party/README.md` dan `CONTEXT.md` diperbarui.
- `native/analyzer/tempo_analysis.cpp`: referensi komentar ke policy lama diganti ke `MixPlanner`.

### Setting dan string

- `AppSettings.kt`: `automixSameAlbum` default `false`, key `automix_same_album`.
- `SettingsSheet.kt`: sub-row “Mix album tracks” di bawah Automix saat Automix aktif.
- `strings.xml`: dua string base `translatable="false"` + komentar `ponytail`; parity 21 locale tetap T78 / #124.

### Test dan benchmark

- `shared/.../commonTest/.../MixPlannerTest.kt`: adaptasi test planner + assertion 10 style, phrase alignment, stretch window, kuartal terakhir.
- `app/src/test/java/com/chordly/LoopMixRemovalTest.kt`: guard file/target/source loop mix benar-benar hilang.
- `app/src/test/java/com/chordly/playback/smart/MixPlannerBenchmark.kt`: benchmark lokal (250 plan per kasus); contoh output:
  - groove 113011 ns/plan → early-handover
  - groove-clash-vocal 172441 ns/plan → beat-echo-out
  - phrase 42382 ns/plan → filter-handover
  - phrase-clash 59615 ns/plan → echo-out
  - soft 11860 ns/plan → soft-landing
  - unanalysed 1015 ns/plan → crossfade
- Test lama yang menguji planner/loop lama dihapus.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL`; shared 38 suite / 240 test, app 227 suite / 1.953 test, 0 failure, 0 error, 1 skipped |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL`; APK dev/debug terbentuk (arm64-v8a, armeabi-v7a, x86_64, universal), `:wearos:assembleDevDebug` ikut jalan, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` |

Verifikasi tambahan:

- Grep source `app/src/main`, `shared/src`, `native`, `tv/src`, `wearos/src` tidak menemukan `LoopMix`, `loopmix`, `chordly_loopmix`, `signalsmith`.
- `native/loopmix`, `native/third_party/signalsmith-*`, `app/.../playback/loopmix`, `loopmix_jni.cpp` sudah tidak ada.
- `git diff --check` bersih.
- Warning kompilasi yang tersisa adalah warning lama (deprecation/metadata dependency); task tetap sukses.
- `web/` dan `backend/` tidak disentuh; `web/` masih memiliki engine loop mix lama dan di luar scope.

## Hotspot untuk T73 / #119 — Karaoke fallback

- `app/src/main/java/com/chordly/playback/karaoke/KaraokeDevice.kt`
- `app/src/main/java/com/chordly/playback/karaoke/KaraokeMasks.kt`
- `shared/src/jvmSharedMain/kotlin/com/chordly/playback/karaoke/StemSeparator.kt`
- `shared/src/jvmSharedMain/kotlin/com/chordly/playback/karaoke/VocalStems.kt`
- `app/src/main/java/com/chordly/playback/smart/AutomixModels.kt`
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
- `app/src/main/java/com/chordly/ui/screens/SettingsSheet.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/KaraokeControl.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerHost.kt`
- `app/src/main/java/com/chordly/ui/player/AndroidPlayerHost.kt`
- `shared/src/jvmTest/kotlin/com/chordly/playback/karaoke/VocalStemsTest.kt`
- String locale karaoke baru: ikuti pola T70/T71/T72 (`translatable="false"` + `ponytail`) bila belum ada terjemahan; parity 21 locale diserahkan ke T78.

## Langkah pertama T73 / #119

1. Baca `docs/adr/0005-sync-upstream-v1.12.md`, `docs/sync/upstream-v1.12-mapping.md`, dan handoff ini.
2. Tampilkan diff upstream commit `cbe7555d` untuk file karaoke dan bandingkan dengan implementasi Chordly saat ini.
3. Port fallback vocals-only (engine perangkat rendah memori, `VocalStems`, engineering timing attempt kedua, retime) ke package `com.chordly`; jaga ukuran/hash `model_stems_scnet_q8.onnx` dan perilaku model on-demand.
4. Adaptasi setting `SettingsSheet`, `AutomixModels` karaoke, `PlaybackService`, UI `KaraokeControl` tanpa mengubah identitas Chordly dan tanpa menyentuh Connect/updater/desktop.
5. Adaptasi/tambah test karaoke JVM, lalu jalankan verifikasi wajib:
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :shared:jvmTest :app:testDevDebugUnitTest`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:lintVitalProdRelease`
6. Commit kode/test T73, tulis handoff T74 / #120, komentari dan tutup #119 tanpa push.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
