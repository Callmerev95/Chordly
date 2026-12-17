# Mapping upstream v1.11 → Chordly

Dokumen ini mencatat aturan mapping path, namespace, class, dan build file dari upstream `v1.11` ke Chordly. Nama produk dan package upstream sengaja ditulis sebagai `<upstream-pkg>` agar tidak diulang di dokumen Chordly; substitusi `<upstream-pkg>` dengan path package upstream saat membaca tree `v1.11`.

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

## Inventaris path

Jumlah file di bawah prefix package upstream `v1.11` dibanding Chordly `7ae76c7d`. Angka ini menunjukkan divergensi, bukan target jumlah file setelah port.

| Source set | Upstream | Chordly |
|---|---:|---:|
| `app/src/main/java` | 357 | 334 |
| `app/src/test/java` | 200 | 185 |
| `app/src/debug/java` | 2 | 2 |
| `app/src/androidTest/java` | 8 | 5 |
| `shared/src/commonMain/kotlin` | 22 | 20 |
| `shared/src/commonTest/kotlin` | 9 | 9 |
| `shared/src/jvmSharedMain/kotlin` | 84 | 77 |
| `shared/src/jvmTest/kotlin` | 28 | 17 |
| `sharedUi/src/androidMain/kotlin` | 7 | 7 |
| `sharedUi/src/jvmMain/kotlin` | 8 | 8 |
| `sharedUi/src/jvmSharedMain/kotlin` | 81 | 72 |
| `sharedUi/src/jvmTest/kotlin` | 16 | 11 |
| `tv/src/main/java` | 38 | 38 |
| `tv/src/test/java` | 2 | 3 |
| `wearos/src/main/java` | 15 | 14 |

## Path hotspot terpetakan

| Area | Path upstream | Path Chordly |
|---|---|---|
| Home screen | `sharedUi/.../ui/screens/HomeScreen.kt` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/HomeScreen.kt` |
| Home layout | `shared/.../data/model/HomeLayout.kt` | `shared/src/commonMain/kotlin/com/chordly/data/model/HomeLayout.kt` |
| Home layout dialog | `app/.../ui/components/HomeLayoutDialog.kt` | `app/src/main/java/com/chordly/ui/components/HomeLayoutDialog.kt` |
| Queue player UI | `sharedUi/.../ui/player/PlayerQueue.kt`, `QueueSelection.kt`, `QueueSwipeRow.kt`, `QueueHeadingMotion.kt` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/` |
| Android Auto artwork | `app/.../playback/CarArtwork.kt` | `app/src/main/java/com/chordly/playback/CarArtwork.kt` |
| Android Auto manifest | `app/src/main/res/xml/automotive_app_desc.xml`, `app/src/main/AndroidManifest.xml` | path sama dengan package Chordly |
| Karaoke processor | `app/.../playback/KaraokeProcessor.kt`, `app/.../playback/karaoke/*` | `app/src/main/java/com/chordly/playback/` |
| Karaoke shared | `shared/.../playback/karaoke/KaraokeFft.kt`, `StemCut.kt`, `StemSeparator.kt`, `VocalCut.kt` | `shared/src/jvmSharedMain/kotlin/com/chordly/playback/karaoke/` |
| Karaoke UI | `sharedUi/.../ui/player/KaraokeControl.kt`, `KaraokeMix.kt`, `KaraokeStatus.kt` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/` |
| Karaoke native | `app/src/main/cpp/jni/vocal_jni.cpp` | `app/src/main/cpp/jni/vocal_jni.cpp` (simbol `Java_com_chordly_*`) |
| Updater | `app/.../data/AppUpdateChecker.kt`, `app/.../ui/components/UpdateAvailableDialog.kt` | `app/src/main/java/com/chordly/data/AppUpdateChecker.kt`, `app/src/main/java/com/chordly/ui/components/UpdateAvailableDialog.kt` |
| TV updater | `tv/.../ui/tv/dialogs/TvUpdateDialog.kt` | `tv/src/main/java/com/chordly/ui/tv/dialogs/TvUpdateDialog.kt` |
| Wear update | `wearos/.../wear/data/SelfUpdate.kt` | `wearos/src/main/java/com/chordly/wear/data/SelfUpdate.kt` |
| Locale Compose | `sharedUi/src/commonMain/composeResources/values-*` | path sama; saat ini Chordly punya 19 locale, upstream 21 (+`fa`, `sv`) |
| Locale app | `app/src/main/res/values-*`, `app/src/main/res/font/vazirmatn_*.ttf`, `app/src/main/res/xml/locales_config.xml` | path sama; jaga string branding Chordly |
| TV entry | `tv/.../TvActivity.kt` | `tv/src/main/java/com/chordly/TvActivity.kt` |
| Wear protocol | `wearos/protocol/<upstream-pkg>/wear/WearProtocol.kt` | `wearos/protocol/com/chordly/wear/WearProtocol.kt` |

## Aturan adaptasi

- **Test ikut diport.** Import dan assertion diadaptasi ke `com.chordly`; jangan bawa assertion yang mengunci package atau nama produk upstream.
- **Backup rules.** Exclusion baru dari upstream di-rename ke prefix `chordly_*`. Pertahankan exclusion legacy tester yang sudah ada di Chordly; jangan replace file mentah-mentah. Berlaku untuk `backup_rules.xml` dan `data_extraction_rules.xml`.
- **Manifest.** Pertahankan `.ChordlyApplication`, applicationId, FileProvider authority, dan media scheme Chordly. Port komponen baru secara selektif.
- **Build TV.** `tv` mengompilasi source `app/src/main/java` lewat `srcDir`; file dengan path sama di `tv/src/main/java` menggantikan file `app`. Cek `:tv:compileDevDebugKotlin` setiap perubahan source `app`.
- **Wear protocol.** `wearos/protocol` ikut source `:app` dan `:wearos`; capability Data Layer harus identik di kedua sisi.
- **Connect dan desktop.** Upstream v1.11 punya kode Connect di bawah `app/.../connect/` dan fitur desktop di luar tree tag ini. Keduanya di-skip; jangan port file, string, atau dependency khusus Connect. Desktop dikerjakan setelah `1.9.7`.
- **Web/backend.** `web/` dihapus upstream dan `backend/` berubah 4 file; keduanya di-skip dan tidak boleh diubah di sync ini.
- **Model release.** Asset upstream `beat_this_final0_q8.onnx` dan `vocals_umxhq_int8.onnx` dipetakan ke nama release `model_beat_this_final0_q8.onnx` dan `model_vocals_umxhq_int8.onnx`; stems baru menjadi `model_stems_scnet_q8.onnx`.
- **Verifikasi mapping.** Sebelum T64, pencarian package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` tidak boleh menemukan package aplikasi (kecuali komentar sejarah).
