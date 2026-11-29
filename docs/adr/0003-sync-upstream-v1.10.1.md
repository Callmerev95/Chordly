# Sinkronisasi upstream v1.10.1: selective port, package tetap `com.chordly`

## Context

Chordly berada di `1.9.5` (versionCode 45) dan berbasis konten upstream `v1.10`. Upstream merilis `v1.10.1` pada tag `f4170ce2e101b8550592bd301bc367dc74984a9a`. Rentang `v1.10..v1.10.1` mencakup 142 commit, 207 file berubah, +11.289 baris, dan -2.139 baris.

Sinkronisasi ini menargetkan Chordly `1.9.6` (versionCode 46) untuk `app`, `tv`, dan `wearos`. Parent ticket adalah #70; fondasi dikerjakan di T27 / #71.

Upstream memakai package `com.music.bitchord` dan Application class `BitChordApplication`. Chordly sudah memakai `com.chordly` untuk namespace kode dan `com.callmerev.chordly` untuk applicationId. Perbedaan ini membuat merge atau rebase penuh berisiko menyeret rename package besar dan konflik rebrand.

## Decision

1. **Selective port per area, bukan merge/rebase.** Commit upstream diambil per tema, lalu diadaptasi manual ke struktur `com.chordly`.
2. **4A: `backend/` tidak diubah.** Client party tetap kompatibel dengan server lama. Enforcement token rejoin ditunda ke ticket terpisah di masa depan.
3. **5B: `web/` hanya penghapusan provider lirik Musixmatch dan PaxSenix.** Backend web tidak diubah.
4. **Identitas Chordly dipertahankan.** Namespace tetap `com.chordly`, applicationId tetap `com.callmerev.chordly` (dan varian `.dev`, `.tv`, `.dev.tv`, wear). Jangan mengikuti package upstream.
5. **Version bump hanya di T42 / #86.** Sampai T42, versi tetap `1.9.5` / code 45.
6. **Test upstream ikut diport dan diadaptasi** ke package `com.chordly`; assertion yang bergantung pada package upstream tidak dipertahankan mentah-mentah.
7. **Branch kerja:** `sync/upstream-v1.10.1`, dibuat dari `rebrand/chordly`.

## Mapping rules

### Source roots

| Upstream | Chordly |
|---|---|
| `app/src/main/java/com/music/bitchord/` | `app/src/main/java/com/chordly/` |
| `app/src/test/java/com/music/bitchord/` | `app/src/test/java/com/chordly/` |
| `app/src/debug/java/com/music/bitchord/` | `app/src/debug/java/com/chordly/` |
| `app/src/androidTest/java/com/music/bitchord/` | `app/src/androidTest/java/com/chordly/` |
| `shared/src/commonMain/kotlin/com/music/bitchord/` | `shared/src/commonMain/kotlin/com/chordly/` |
| `shared/src/commonTest/kotlin/com/music/bitchord/` | `shared/src/commonTest/kotlin/com/chordly/` |
| `shared/src/jvmSharedMain/kotlin/com/music/bitchord/` | `shared/src/jvmSharedMain/kotlin/com/chordly/` |
| `shared/src/jvmTest/kotlin/com/music/bitchord/` | `shared/src/jvmTest/kotlin/com/chordly/` |
| `sharedUi/src/androidMain/kotlin/com/music/bitchord/` | `sharedUi/src/androidMain/kotlin/com/chordly/` |
| `sharedUi/src/jvmMain/kotlin/com/music/bitchord/` | `sharedUi/src/jvmMain/kotlin/com/chordly/` |
| `sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/` | `sharedUi/src/jvmSharedMain/kotlin/com/chordly/` |
| `sharedUi/src/jvmTest/kotlin/com/music/bitchord/` | `sharedUi/src/jvmTest/kotlin/com/chordly/` |
| `tv/src/main/java/com/music/bitchord/` | `tv/src/main/java/com/chordly/` |
| `tv/src/test/java/com/music/bitchord/` | `tv/src/test/java/com/chordly/` |
| `wearos/src/main/java/com/music/bitchord/` | `wearos/src/main/java/com/chordly/` |

### Identifiers and build files

| Upstream | Chordly |
|---|---|
| `BitChordApplication.kt` dan class `BitChordApplication` | `ChordlyApplication.kt` dan class `ChordlyApplication` |
| Manifest `android:name=".BitChordApplication"` | `android:name=".ChordlyApplication"` |
| Package, import, dan FQCN `com.music.bitchord` | `com.chordly` |
| CMake project/target `bitchord_*` | `chordly_*` |
| `System.loadLibrary("bitchord_*")` | `System.loadLibrary("chordly_*")` |
| JNI symbol `Java_com_music_bitchord_*` | `Java_com_chordly_*` |
| `bitchordVersionCode` / `bitchordVersionName` | `chordlyVersionCode` / `chordlyVersionName` |
| `namespace = "com.music.bitchord"` | `namespace = "com.chordly"` |
| `applicationId = "com.music.bitchord"` | `applicationId = "com.callmerev.chordly"` |
| `applicationId = "com.music.bitchord.tv"` | `applicationId = "com.callmerev.chordly.tv"` |
| `applicationId = "com.music.bitchord"` / namespace `com.music.bitchord.wear` | `applicationId = "com.callmerev.chordly"` / namespace `com.chordly.wear` |

Directory pihak ketiga di dalam source tree tidak di-rename:

- `app/src/main/java/androidx/`
- `app/src/main/java/org/schabi/`
- `shared/src/jvmSharedMain/kotlin/com/my/kizzy/`

### Backup rules exception

Exclusion `bitchord_tester.xml` dipertahankan karena merupakan nama legacy yang sudah ada di Chordly. Exclusion baru dari upstream di-rename ke prefix `chordly_*`; file rules tidak boleh ditimpa mentah-mentah.

## Inventaris path

Angka berikut adalah jumlah file di bawah prefix package pada tree upstream `v1.10.1` dibanding Chordly `1f012b99`. Angka ini menunjukkan divergensi, bukan target jumlah file setelah port.

| Source set | Upstream | Chordly |
|---|---:|---:|
| `app/src/main/java` | 388 | 313 |
| `app/src/test/java` | 191 | 125 |
| `app/src/debug/java` | 5 | 1 |
| `app/src/androidTest/java` | 6 | 2 |
| `shared/src/commonMain/kotlin` | 27 | 20 |
| `shared/src/commonTest/kotlin` | 14 | 9 |
| `shared/src/jvmSharedMain/kotlin` | 92 | 79 |
| `shared/src/jvmTest/kotlin` | 24 | 16 |
| `sharedUi/src/androidMain/kotlin` | 13 | 7 |
| `sharedUi/src/jvmMain/kotlin` | 14 | 8 |
| `sharedUi/src/jvmSharedMain/kotlin` | 87 | 72 |
| `sharedUi/src/jvmTest/kotlin` | 19 | 11 |
| `tv/src/main/java` | 53 | 38 |
| `tv/src/test/java` | 4 | 2 |
| `wearos/src/main/java` | 18 | 14 |

## Hotspots dan mitigasi

| Hotspot | Risiko | Aturan port |
|---|---|---|
| `app/src/main/java/com/chordly/data/AppUpdateChecker.kt` | Upstream menambah verifikasi SHA-256/ukuran asset; Chordly punya repo release dan nama file sendiri. | Port logika verifikasi saja. Pertahankan `LATEST_RELEASE_URL` ke `Callmerev95/Chordly-release` dan nama `chordly-$version.apk`. Jangan bawa URL repo atau nama produk upstream. |
| `app/src/main/res/xml/backup_rules.xml` | Upstream memakai exclusion `bitchord_*`; Chordly memakai `chordly_*` dan legacy `bitchord_tester.xml`. | Merge exclusion baru dengan rename ke `chordly_*`. Pertahankan `bitchord_tester.xml`. Jangan replace file. |
| `app/src/main/res/xml/data_extraction_rules.xml` | Sama dengan backup rules; berlaku Android 12+. | Perlakukan sama seperti `backup_rules.xml`. |
| `app/src/main/cpp/CMakeLists.txt` dan `app/src/main/cpp/**` | Target native dan JNI symbol diturunkan dari package. Upstream memakai `bitchord_*`; Chordly memakai `chordly_*`. | Pertahankan project/target `chordly_*`, `System.loadLibrary("chordly_*")`, dan `Java_com_chordly_*`. Pastikan signature `external fun` Kotlin cocok dengan symbol C++. |
| `app/src/main/AndroidManifest.xml` | Application class, permission, provider, service, dan deep link bisa berubah. | Merge selektif. Pertahankan `.ChordlyApplication`, applicationId, FileProvider authority, dan deep link Chordly. |
| `tv/src/main/AndroidManifest.xml`, `wearos/src/main/AndroidManifest.xml` | Application class dan komponen khusus form factor. | Sama seperti manifest app; jangan bawa applicationId upstream. |
| `app/src/main/java/com/chordly/ChordlyApplication.kt` | Upstream mengganti isi Application class. | Rename referensi ke `ChordlyApplication`; port perubahan perilaku secara selektif. |
| `app/build.gradle.kts`, `tv/build.gradle.kts`, `wearos/build.gradle.kts` | Namespace, applicationId, versi, dan dependency baru. | Pertahankan namespace/applicationId/version Chordly. Port dependency yang memang dibutuhkan fitur. |
| Party client | Client baru mengirim token rejoin; server lama mengabaikan header dan tetap merotasi token. | Client wajib menyimpan token yang dikembalikan server. Jika backend kelak enforce, deploy server setelah mayoritas client update. Tidak ada perubahan backend di sync ini. |
| `tv` source set | `tv` mengompilasi source `app/src/main/java` lewat `srcDir`. | Setiap perubahan package/import di app harus diverifikasi dengan `:tv:compileDevDebugKotlin`. |
| Test upstream | Import dan assertion memakai package upstream. | Adaptasi ke `com.chordly`; jangan port assertion yang mengunci nama package lama. |

## Konsekuensi

- Setiap cherry-pick yang menyentuh `com.music.bitchord` harus diubah manual ke `com.chordly`. Kerja ekstra per ticket, tetapi terkontrol.
- Riwayat git tetap bersih: tidak ada commit rename package besar.
- `tv` dan `wearos` harus ikut diverifikasi setiap kali source `app` atau `shared` berubah.
- Baseline saat ini lulus; belum ada perubahan perilaku pada T27 karena hanya dokumentasi yang di-commit.

## Verification

Baseline T27 dijalankan pada `1f012b99` dengan JDK 21.0.13:

| Command | Hasil |
|---|---|
| `./gradlew :shared:jvmTest` | Lulus; 151 test, 0 failure, 0 error |
| `./gradlew :app:testDevDebugUnitTest` | Lulus; 1.335 test, 0 failure, 0 error, 1 skipped |
| `./gradlew :app:assembleDevDebug` | `BUILD SUCCESSFUL`; APK dev/debug terbentuk |
| `./gradlew :tv:compileDevDebugKotlin` | `BUILD SUCCESSFUL` |

Detail command, durasi, dan log ada di `docs/sync/upstream-v1.10.1-baseline.md`.

Verifikasi per ticket:

- Jalankan test/build yang relevan dengan area yang diubah.
- Untuk perubahan `app`/`shared`, jalankan minimal `:shared:jvmTest`, `:app:testDevDebugUnitTest`, dan `:app:assembleDevDebug`.
- Untuk perubahan yang menyentuh source `app`, jalankan juga `:tv:compileDevDebugKotlin`.
- Sebelum T41, `grep -r "com.music.bitchord" app/ shared/ sharedUi/ tv/ wearos/` tidak boleh menemukan package aplikasi (kecuali komentar sejarah).
- Verifikasi penuh dan smoke device ada di T41 / #85.

## References

- ADR-0001: rebrand Chordly.
- ADR-0002: sync upstream v1.10 cherry-pick.
- Parent #70: sinkronisasi upstream v1.10.1 ke Chordly v1.9.6.
- Ticket #71: fondasi sync v1.10.1.
- PR upstream #2040: rentang perubahan `v1.10..v1.10.1`.
