# Handoff — T78 / #124: Localization — string lock screen/Library/Christmas, 21 locale

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T79 / #125

## Status

- [x] String lock screen app tersedia di 21 locale.
- [x] String Library search/list sharedUi tersedia di semua locale sharedUi yang ada.
- [x] String Christmas playlist app dan `santa_cap_play` sharedUi tersedia di locale.
- [x] Key `automix_same_album*`, `smart_track_buffering*`, `karaoke_*`, dan key T70–T77 lain sudah dilokalkan.
- [x] `translatable="false"` sementara T70–T77 dihapus; key non-T78 yang memang disengaja tetap `translatable="false"`.
- [x] Tidak ada key yatim; parity default vs locale lolos test.
- [x] Test/build/lint hijau dengan output nyata.
- [x] Commit kode/string dan handoff dibuat.

## Commit

- String/locale T78: `781c96dc93d9c830ae53310ddec2e78386c18b67`
- Parent: `1b1fe032ce8433209fc970889d0c405fb4b99510`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan kode fitur, `web/`, `backend/`, `main`, versi, updater, model, Connect, desktop, atau logika T70–T77.
- Untracked lama tidak dihapus atau di-stage.

## Implementasi

### App locale (`app/src/main/res/values-*`)

- 34 key baru T70–T77 ditambahkan ke 21 direktori locale:
  - 22 key lock screen T70;
  - `christmas_playlist` T76;
  - `automix_same_album` + `_subtitle` T72;
  - `smart_track_buffering` + `_subtitle` T71;
  - 7 key Karaoke T73.
- Sumber terjemahan upstream yang dipakai selektif:
  - `5a04703df20b44700f6ebf2b4f25dadab8df3f1f` — lock screen + `christmas_playlist`;
  - `edca27c4` — `automix_same_album*`;
  - `cbe7555da71d0a0e6fc53ebb5ba1a3d6855ab843` — 7 key Karaoke.
- Branding upstream di `lock_screen_open_app` dan `lock_screen_quick_actions` diganti ke `Chordly` di semua locale.
- `smart_track_buffering*`: `fa` memakai terjemahan upstream; 20 locale lain diterjemahkan manual.
- `app/src/main/res/values/strings.xml`: flag `translatable="false"` dan komentar `ponytail` sementara T70–T77 dihapus.

### SharedUi locale (`sharedUi/src/commonMain/composeResources/values-*`)

- 12 key baru ditambahkan ke 20 direktori locale sharedUi yang ada:
  - 11 key `library_*` termasuk plural `library_item_count`, dari upstream `df3ffec93df34c4347fcc8d5e82969567ded4c79`;
  - `santa_cap_play`, diterjemahkan manual ke 20 locale karena upstream belum menyediakan terjemahannya.
- `sharedUi/src/commonMain/composeResources/values/strings.xml`: flag `translatable="false"` dan komentar T74/T76 dihapus.
- Catatan baseline: app punya 21 direktori locale terjemahan; sharedUi punya 20 (`values-b+zh+Hant` tidak ada sejak T62, sama seperti upstream v1.12). Tidak menambah direktori locale baru.
- `best_part` / `best_part_description` tetap `translatable="false"` sesuai komentar issue #59; key non-T78 lain juga dipertahankan.

### Test locale

- Tidak perlu mengubah test: `app/src/test/java/com/chordly/LocaleStringsTest.kt` sudah menjalankan 21 parameter locale, cek missing key + key yatim; `sharedUi/src/jvmTest/kotlin/com/chordly/SharedLocaleStringsTest.kt` mengecek semua direktori locale sharedUi.
- Hasil XML: `LocaleStringsTest` 21 test / 0 failure / 0 error; `SharedLocaleStringsTest` 1 test / 0 failure / 0 error; `LocalizationTest` 4 test / 0 failure / 0 error.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :sharedUi:jvmTest` | 0 | `BUILD SUCCESSFUL in 37s` |
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 45s`; `:shared:jvmTest` up-to-date, app test dieksekusi |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL in 22s`; APK dev/debug dan TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 1m 9s`; warning/error metadata Kotlin dependency lama tetap muncul |

Catatan:
- `git diff --check` bersih.
- Tidak ada `BitChord`/branding upstream di file locale yang diubah.
- Hanya 43 file resource string yang berubah.
- Verifikasi parity via script: app 21 locale dan sharedUi 20 locale tidak melaporkan missing/orphan key.

## Hotspot untuk T79 / #125 — Verifikasi penuh + smoke

- Verifikasi penuh lintas modul setelah seluruh T70–T78: test, assemble, TV/Wear compile, lint.
- Smoke device untuk lock screen, smart buffering, Automix planner, Karaoke fallback, Library/Home, player tablet/landscape, holidays/lyrics, Discord/Addons, dan locale.
- Cek tidak ada package aplikasi upstream atau nama produk lama di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/`.
- Jaga model on-demand dan hash tidak berubah; jangan sentuh `web/`, `backend/`, `main`, updater, atau Connect/desktop.
- Jangan bump versi; bump `1.9.8` / code `48` hanya di T80 / #126.

## Langkah pertama T79 / #125

1. Baca issue #125, ADR-0005, mapping, dan handoff ini.
2. Jalankan verifikasi penuh + cek package upstream/nama produk.
3. Lakukan smoke device sesuai ruang lingkup T79.
4. Jika hijau, tulis handoff T80 / #126 tanpa mengubah versi.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
