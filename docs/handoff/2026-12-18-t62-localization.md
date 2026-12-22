# Handoff — T62 / #107: Localization — Persian/Swedish, Vazirmatn, 21 locale

Tanggal: 2026-12-18
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `ee279dfeca64895379335e4e8551a7782615defc`
Tiket berikut: T63 / #108

## Status

- [x] `values-fa` dan `values-sv` app ditambahkan; string sharedUi fa/sv ditambahkan.
- [x] Font Vazirmatn 5 weight dan license ditambahkan.
- [x] `locales_config.xml`, `SUPPORTED_LANGUAGES`, dan display name fa/sv ditambahkan.
- [x] Typography Persian memakai Vazirmatn dan letter spacing 0.
- [x] Parity 21 locale app dan parity seluruh katalog sharedUi; key yatim dibersihkan.
- [x] Test locale diperbarui dan ditambah; `SharedLocaleStringsTest` ditambahkan.
- [x] Test/build/lint/androidTest hijau.
- [x] Audit package aplikasi upstream 0 hasil; branding upstream 0 hasil di fa/sv.
- [x] Commit kode dibuat.
- [ ] Handoff di-commit terpisah.
- [ ] #107 dikomentari dan ditutup setelah commit handoff.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest :tv:testDevDebugUnitTest --rerun-tasks` | 0 | `BUILD SUCCESSFUL` in 7m 41s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` in 28s |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 1m 19s |
| `./gradlew :app:compileDevDebugAndroidTestKotlin` | 0 | `BUILD SUCCESSFUL` in 49s |

Jumlah test (rerun paksa):

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 36 | 237 | 0 | 0 | 0 |
| `:sharedUi:jvmTest` | 16 | 92 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 213 | 1.834 | 0 | 0 | 1 |
| `:tv:testDevDebugUnitTest` | 4 | 23 | 0 | 0 | 0 |

Baseline T61: shared 36/237, sharedUi 15/91, app 213/1.830, tv 4/23.
Tambahan T62: sharedUi +1 suite/+1 test (`SharedLocaleStringsTest`); app +4 test (`LocaleStringsTest` fa/sv +2, `LocalizationTest` +2); shared dan TV tetap.

Test relevan:
- `LocaleStringsTest`: 21 locale parameter, cek missing key dan orphan key.
- `LocalizationTest`: cek fa/sv di `SUPPORTED_LANGUAGES`, display name, `locales_config.xml`, 5 font Vazirmatn, dan license.
- `SharedLocaleStringsTest`: parity seluruh katalog sharedUi terhadap base, termasuk key yatim.

## Hotspot dan file yang diubah

- `app/src/main/java/com/chordly/ui/components/AppLanguageDialog.kt`
- `app/src/main/java/com/chordly/ui/theme/Theme.kt`
- `app/src/main/res/values/strings.xml` dan seluruh `values-*/strings.xml` existing
- `app/src/main/res/values-fa/strings.xml` (baru)
- `app/src/main/res/values-sv/strings.xml` (baru)
- `app/src/main/res/font/vazirmatn_{regular,medium,semibold,bold,extrabold}.ttf` (baru)
- `app/src/main/res/xml/locales_config.xml`
- `licenses/Vazirmatn-OFL.txt` (baru)
- `app/src/test/java/com/chordly/LocaleStringsTest.kt`
- `app/src/test/java/com/chordly/LocalizationTest.kt`
- `sharedUi/src/commonMain/composeResources/values*/strings.xml`
- `sharedUi/src/commonMain/composeResources/values-fa/strings.xml` (baru)
- `sharedUi/src/commonMain/composeResources/values-sv/strings.xml` (baru)
- `sharedUi/src/jvmTest/kotlin/com/chordly/SharedLocaleStringsTest.kt` (baru)

## Catatan adaptasi `com.chordly`

- Namespace tetap `com.chordly`; `applicationId`, `ChordlyApplication`, provider/authority, media scheme `chordly://`, dan branding tidak diubah.
- Port localization selektif dari tag `v1.11` (commit `00da331e`, `a7c3213d`, `c9bf5cd8`); tidak ada merge/rebase.
- String fa/sv yang mengandung branding upstream diganti ke `Chordly`; key widget/folder/replay memakai `_chordly`.
- Key `connect_*` fitur Connect tidak dibawa; key upstream yang tidak ada di base Chordly dibuang, termasuk 20 `app_icon_*` extra di sv yang memicu lint `ExtraTranslation`.
- Key legacy `auto_quick_picks`, `auto_recents`, `auto_empty_quick_picks_*` dihapus dari base dan semua locale setelah audit tidak direferensikan.
- `episodes` tidak ditambahkan karena tidak direferensikan di kode Chordly.
- `PlayerLyrics.kt` tidak diubah; Vazirmatn regular sharedUi existing tetap dipakai untuk baris Persian/Arabic-script.
- Fa/sv memakai terjemahan upstream lengkap. Untuk locale existing, 82 key sharedUi yang belum punya terjemahan upstream diisi fallback default Inggris agar parity; dapat diterjemahkan lebih lanjut tanpa mengubah struktur.
- Tidak menyentuh `web/`, `backend/`, `native/`, manifest, versi (`1.9.6` / code `46`), dependency, target `chordly_*`, atau area T47–T61 di luar localization.
- Pencarian package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/`: 0 hasil.
- Pencarian branding upstream di empat katalog fa/sv: 0 hasil.
- Tidak men-stage file untracked lama.

## Langkah pertama T63 / #108

1. Baca issue #108, parent #90, `docs/adr/0004-sync-upstream-v1.11.md`, `docs/sync/upstream-v1.11-mapping.md`, dan handoff ini.
2. Review hotspot performance/stability: AutoMix memory, miniplayer cap, playback stall/preload.
3. Jaga kustomisasi T47–T62; jangan menyentuh area di luar #108.
4. Jalankan verifikasi wajib, commit kode, tulis handoff T63, lalu komentari dan tutup #108 tanpa push.
