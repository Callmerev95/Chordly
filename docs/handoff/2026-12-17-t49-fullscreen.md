# Handoff — T49 / #94: Full-screen — Simple/Glassy theme, 4:3 cover, keep screen on, hide handle

Tanggal: 2026-12-17
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `ad67410c2c79eac103a067ccbf9a4a337480fda3`
Tiket berikut: T50 / #95

## Status

- [x] Theme Simple/Glassy bisa dipilih dan disimpan lewat `PlayerTheme` existing.
- [x] Cover 4:3 opsional untuk still cover dan portrait animated cover.
- [x] Keep screen on bekerja selama Now Playing terbuka.
- [x] Hide player handle bekerja di portrait dan landscape.
- [x] Integrasi `AppSettings`, `PlayerSettingsSource`, `AndroidPlayerHost`, dan `SettingsSheet`.
- [x] Kustomisasi player/full-screen Chordly dipertahankan.
- [x] Test `com.chordly` ditambahkan/diadaptasi.
- [x] Test, build, dan lint hijau.
- [x] Commit kode dibuat.
- [ ] Handoff di-commit terpisah.
- [ ] #94 dikomentari dan ditutup.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL` in 1m 21s; shared 28 suite / 168 test, sharedUi 14 suite / 88 test, app 187 suite / 1.618 test; 0 failure, 0 error, 1 skipped |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` in 1m 17s; keempat APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 2m 8s |

Test T49 yang ter-run:

- `PortraitCoverLayoutTest`: 4 test, 0 failure.
- `PlayerFullScreenSettingsTest`: 2 test, 0 failure.
- `LocaleStringsTest`: 19 locale, 0 failure.
- Test T48 dan baseline lain tetap lulus.

## Hotspot dan file yang diubah

`app`:

- `app/src/main/java/com/chordly/data/settings/AppSettings.kt`
- `app/src/main/java/com/chordly/ui/player/AndroidPlayerHost.kt`
- `app/src/main/java/com/chordly/ui/screens/SettingsSheet.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-{de,es,fr,he,hi,id,it,ja,ko,pl,pt,ru,th,tr,vi,zh,zh-rHK,zh-rTW,b+zh+Hant}/strings.xml`
- `app/src/test/java/com/chordly/PlayerFullScreenSettingsTest.kt` (baru)

`sharedUi`:

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerHost.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/LandscapePlayer.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/NowPlayingScreen.kt`
- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/player/PortraitCoverLayoutTest.kt` (baru)

## Catatan adaptasi `com.chordly`

- Tidak menambah setting tema duplikat. `PlayerTheme` existing (`DEFAULT`, `LEGACY`, `SIMPLE`) dipertahankan; label UI `DEFAULT` menjadi Simple dan `SIMPLE` menjadi Glassy, sementara `LEGACY` tetap. Nilai enum/preferensi lama tetap valid.
- 4:3 memakai `PORTRAIT_COVER_HEIGHT_RATIO = 4f / 3f` dan helper `shouldUsePortraitCover` / `portraitCoverBottomPxFor`; `stillBottomPx()` sekarang fallback ke frame 4:3 sehingga fade dan `sleeveRect()` ikut tinggi baru.
- Keep screen on memakai satu penulis `KeepScreenOn(enabled = lyricsOpen || keepScreenOn)` di `NowPlayingScreen` lewat `PlayerSettingsSource`, bukan `DisposableEffect` kedua di `MainActivity`.
- `hidePlayerHandle` disembunyikan di handle portrait dan landscape; strip drag tetap aktif.
- 5 string baru ditambahkan ke 19 locale existing; `fa`/`sv` tetap cakupan T62.
- Tidak menyentuh area di luar scope, `main`, dependency, atau bump versi. Namespace, applicationId, Application class, dan branding Chordly tidak berubah.

## Langkah pertama T50 / #95

1. Baca isu #95, `docs/adr/0004-sync-upstream-v1.11.md`, mapping, dan handoff ini.
2. Bandingkan area lyrics dan lyrics share pada rentang upstream `v1.10.1..v1.11` dengan implementasi Chordly yang sudah dikustomisasi.
3. Port secara selektif: RTL alignment, decode escaped punctuation LRC, filter tag duet `v1:/v2:`, marquee synced/line-synced, dan share polish.
4. Adaptasi test ke `com.chordly`, jalankan test/build/lint, lalu commit kode dan handoff terpisah.
