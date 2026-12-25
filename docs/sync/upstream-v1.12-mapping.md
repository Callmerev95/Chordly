# Mapping upstream v1.12 → Chordly

Dokumen ini mencatat aturan mapping path, namespace, class, dan build file dari upstream `v1.12` ke Chordly. Nama produk dan package upstream sengaja ditulis sebagai `<upstream-pkg>` agar tidak diulang di dokumen Chordly; substitusi `<upstream-pkg>` dengan path package upstream saat membaca tree `v1.12`.

## Source roots

| Upstream | Chordly |
|---|---|
| `app/src/main/java/<upstream-pkg>/` | `app/src/main/java/com/chordly/` |
| `app/src/test/java/<upstream-pkg>/` | `app/src/test/java/com/chordly/` |
| `app/src/debug/java/<upstream-pkg>/` | `app/src/debug/java/com/chordly/` |
| `app/src/androidTest/java/<upstream-pkg>/` | `app/src/androidTest/java/com/chordly/` |
| `shared/src/commonMain/kotlin/<upstream-pkg>/` | `shared/src/commonMain/kotlin/com/chordly/` |
| `shared/src/commonTest/kotlin/<upstream-pkg>/` | `shared/src/commonTest/kotlin/com/chordly/` |
| `shared/src/jvmSharedMain/kotlin/<upstream-pkg>/` | `shared/src/jvmSharedMain/kotlin/com/chordly/` |
| `shared/src/jvmTest/kotlin/<upstream-pkg>/` | `shared/src/jvmTest/kotlin/com/chordly/` |
| `sharedUi/src/androidMain/kotlin/<upstream-pkg>/` | `sharedUi/src/androidMain/kotlin/com/chordly/` |
| `sharedUi/src/jvmMain/kotlin/<upstream-pkg>/` | `sharedUi/src/jvmMain/kotlin/com/chordly/` |
| `sharedUi/src/jvmSharedMain/kotlin/<upstream-pkg>/` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/` |
| `sharedUi/src/jvmTest/kotlin/<upstream-pkg>/` | `sharedUi/src/jvmTest/kotlin/com/chordly/` |
| `tv/src/main/java/<upstream-pkg>/` | `tv/src/main/java/com/chordly/` |
| `tv/src/test/java/<upstream-pkg>/` | `tv/src/test/java/com/chordly/` |
| `wearos/src/main/java/<upstream-pkg>/` | `wearos/src/main/java/com/chordly/` |
| `wearos/protocol/<upstream-pkg>/wear/` | `wearos/protocol/com/chordly/wear/` |

## Identifiers and build files

| Upstream | Chordly |
|---|---|
| Application class upstream (`*Application.kt`) | `ChordlyApplication.kt`, class `ChordlyApplication` |
| Manifest `android:name` Application upstream | `android:name=".ChordlyApplication"` |
| Package, import, FQCN upstream | `com.chordly` |
| Theme activity lock screen upstream | `@style/Theme.Chordly` |
| CMake project/target upstream | `chordly_*` |
| `System.loadLibrary` upstream | `System.loadLibrary("chordly_*")` |
| JNI symbol upstream | `Java_com_chordly_*` |
| Version extra upstream | `chordlyVersionCode` / `chordlyVersionName` |
| `namespace` upstream | `namespace = "com.chordly"` |
| `applicationId` upstream phone | `applicationId = "com.callmerev.chordly"` |
| `applicationId` upstream TV | `applicationId = "com.callmerev.chordly.tv"` |
| `applicationId` upstream wear / namespace wear | `applicationId = "com.callmerev.chordly"` / `namespace = "com.chordly.wear"` |
| Flavor dev applicationId upstream | `com.callmerev.chordly.dev` / `.dev.tv` |
| Release repo/URL/nama aset upstream | repo `Callmerev95/Chordly-release`, nama aset Chordly |
| Prefix aset TV upstream | `tv-prod` (`UPDATE_APK_PREFIX`) |
| Prefix exclusion backup upstream | `chordly_*` |

Directory pihak ketiga di dalam source tree tidak di-rename:

- `app/src/main/java/androidx/`
- `app/src/main/java/org/schabi/`
- `shared/src/jvmSharedMain/kotlin/com/my/kizzy/`

## Path hotspot terpetakan

| Area | Path upstream | Path Chordly |
|---|---|---|
| Lock screen access | `app/.../ui/lockscreen/LockScreenAccess.kt` | `app/src/main/java/com/chordly/ui/lockscreen/LockScreenAccess.kt` |
| Lock screen activity | `app/.../ui/lockscreen/LockScreenActivity.kt` | `app/src/main/java/com/chordly/ui/lockscreen/LockScreenActivity.kt` |
| Lock screen controller | `app/.../ui/lockscreen/LockScreenController.kt` | `app/src/main/java/com/chordly/ui/lockscreen/LockScreenController.kt` |
| Lock screen player | `app/.../ui/lockscreen/LockScreenPlayer.kt` | `app/src/main/java/com/chordly/ui/lockscreen/LockScreenPlayer.kt` |
| Lock screen now playing | `sharedUi/src/androidMain/.../ui/player/LockScreenNowPlaying.kt` | `sharedUi/src/androidMain/kotlin/com/chordly/ui/player/LockScreenNowPlaying.kt` |
| Smart buffering preference | `app/.../data/settings/SmartBufferingPreference.kt` | `app/src/main/java/com/chordly/data/settings/SmartBufferingPreference.kt` |
| Smart buffer fetcher | `app/.../playback/SmartBufferFetcher.kt` | `app/src/main/java/com/chordly/playback/SmartBufferFetcher.kt` |
| Smart buffer handover | `app/.../playback/SmartBufferHandover.kt` | `app/src/main/java/com/chordly/playback/SmartBufferHandover.kt` |
| Smart buffer protocol | `app/.../playback/SmartBufferProtocol.kt` | `app/src/main/java/com/chordly/playback/SmartBufferProtocol.kt` |
| Smart track buffer | `app/.../playback/SmartTrackBuffer.kt` | `app/src/main/java/com/chordly/playback/SmartTrackBuffer.kt` |
| Automix planner | `shared/.../playback/smart/MixPlanner.kt`, `MixStrategy.kt`, `MixStyles.kt`, `TransitionPlan.kt` | `shared/src/commonMain/kotlin/com/chordly/playback/smart/` |
| Automix legacy loop | `shared/.../playback/smart/LoopMix.kt`, `TransitionPlanner.kt`, `TransitionPolicy.kt` | dihapus di T72; sinkronkan dengan native dan CMake |
| Automix native | `app/src/main/cpp/jni/loopmix_jni.cpp`, `native/loopmix/*`, `native/third_party/signalsmith-*` | dihapus di T72; hapus target `chordly_loopmix` dan pemuatan library |
| Karaoke fallback | `app/.../playback/karaoke/KaraokeDevice.kt`, `KaraokeMasks.kt`, `shared/.../playback/karaoke/StemSeparator.kt`, `VocalStems.kt` | `app/src/main/java/com/chordly/playback/karaoke/`, `shared/src/jvmSharedMain/kotlin/com/chordly/playback/karaoke/` |
| Karaoke UI | `sharedUi/.../ui/player/KaraokeControl.kt` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/KaraokeControl.kt` |
| Library/Home | `sharedUi/.../ui/screens/HomeScreen.kt`, `LibraryScreen.kt`, halaman list library baru | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/` |
| Tablet/landscape | `sharedUi/.../ui/player/LandscapePlayer.kt`, `NowPlayingScreen.kt`, `ArtworkMeshBackdrop.kt`, `PlayerChrome.kt`, `PlayerControls.kt`, `PlayerHost.kt`, `PlayerState.kt` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/` |
| Player host | `app/.../ui/player/AndroidPlayerHost.kt`, `CanvasArtworkPlayer.kt` | `app/src/main/java/com/chordly/ui/player/` |
| Holidays/Lyrics | `app/.../playback/ChristmasProgress.kt`, `sharedUi/.../ui/components/SantaCap.kt`, `shared/.../data/lyrics/LyricGaps.kt`, `YouTubeLyrics.kt`, `sharedUi/.../PlayerLyrics.kt` | path sama dengan package Chordly |
| Discord/Addons | `app/.../auth/DiscordLoginScreen.kt`, `data/discord/DiscordRPC.kt`, `SuperProperties.kt`, `data/sources/addon/AddonClient.kt` | `app/src/main/java/com/chordly/...` |
| Gateway/RPC pihak ketiga | `shared/.../com/my/kizzy/gateway/DiscordWebSocket.kt`, `Rpc/KizzyRPC.kt` | path `com/my/kizzy` dipertahankan; jangan di-rename |
| Updater | `app/.../data/AppUpdateChecker.kt` | skip migrasi repo; pertahankan `Callmerev95/Chordly-release` dan prefix `tv-prod` |
| Locale Compose | `sharedUi/src/commonMain/composeResources/values-*` | path sama; 21 locale parity |
| Locale app | `app/src/main/res/values-*`, `locales_config.xml` | path sama; jaga string branding Chordly |
| Manifest app | `app/src/main/AndroidManifest.xml` | path sama; `.ChordlyApplication`, `Theme.Chordly`, izin/activity selektif |
| Native CMake | `app/src/main/cpp/CMakeLists.txt` | path sama; target `chordly_*` |
| Build version | `build.gradle.kts`, `tv/build.gradle.kts` | path sama; version bump hanya T80 |

## Inventaris path

Jumlah file di area upstream `v1.11.1..v1.12` dibanding perubahan yang relevan:

| Area | File berubah |
|---|---:|
| `app` | 94 |
| `sharedUi` | 37 |
| `shared` | 25 |
| `native` | 23 |
| `backend` | 2 (skip) |
| `tv` | 1 |
| root `build.gradle.kts` | 1 |
| `README.md` / `SECURITY.md` | 2 |

## Aturan adaptasi

- **Test ikut diport.** Import dan assertion diadaptasi ke `com.chordly`; jangan bawa assertion yang mengunci package atau nama produk upstream.
- **Backup rules.** Exclusion baru dari upstream di-rename ke prefix `chordly_*`. Pertahankan exclusion legacy tester yang sudah ada di Chordly; jangan replace file mentah-mentah. Berlaku untuk `backup_rules.xml` dan `data_extraction_rules.xml`.
- **Manifest.** Pertahankan `.ChordlyApplication`, applicationId, FileProvider authority, media scheme, dan theme Chordly. Port komponen baru secara selektif, termasuk izin dan activity lock screen.
- **Build TV.** `tv` mengompilasi source `app/src/main/java` lewat `srcDir`; file dengan path sama di `tv/src/main/java` menggantikan file `app`. Cek `:tv:compileDevDebugKotlin` setiap perubahan source `app`.
- **Wear protocol.** `wearos/protocol` ikut source `:app` dan `:wearos`; capability Data Layer harus identik di kedua sisi.
- **Connect dan desktop.** Fitur Connect dan desktop di-skip; jangan port file, string, atau dependency khusus Connect.
- **Web/backend.** `web/` dan `backend/` di-skip dan tidak boleh diubah di sync ini.
- **Updater.** Migrasi update checker ke organisasi upstream di-skip. Pertahankan `LATEST_RELEASE_URL`, `RECENT_RELEASES_URL`, `Callmerev95/Chordly-release`, dan `UPDATE_APK_PREFIX = "tv-prod"`.
- **Automix/loop mix.** Penghapusan loop mix harus konsisten di Kotlin, native, dan CMake; hapus `chordly_loopmix` dan referensi `LoopMix*` tanpa meninggalkan pemuatan library.
- **Model release.** Asset upstream `beat_this_final0_q8.onnx` dan `vocals_umxhq_int8.onnx` dipetakan ke nama release `model_beat_this_final0_q8.onnx` dan `model_vocals_umxhq_int8.onnx`; stems menjadi `model_stems_scnet_q8.onnx`.
- **Verifikasi mapping.** Sebelum T79, pencarian package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` tidak boleh menemukan package aplikasi (kecuali komentar sejarah).
