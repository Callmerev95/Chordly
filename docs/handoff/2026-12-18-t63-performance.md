# Handoff — T63 / #108: Performance/stability — AutoMix memory, miniplayer cap, playback stall/preload

Tanggal: 2026-12-18
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `ef6b22c899e132c76002333a90f4d886285d5c53`
Tiket berikut: T64 / #109

## Status

- [x] AutoMix memory dibatasi: cache hasil analisis LRU 120 entri; bookkeeping per-track dipangkas.
- [x] Miniplayer video dibatasi 144p; buffer video dipangkas; decoder dan cache media dilepas saat tidak ada surface/memory pressure.
- [x] `ChordlyApplication.onTrimMemory` membersihkan cache gambar dan media video.
- [x] Audition upgrade playback diperbaiki: manifest typed reopen, skip warm header manifest, release aman saat cancel, diagnostic timeout.
- [x] Test baru untuk LRU analisis dan cap/reload video.
- [x] Test/build/lint/androidTest hijau.
- [x] Audit package aplikasi upstream 0 hasil; tidak ada perubahan di luar scope.
- [x] Commit kode dibuat.
- [x] Handoff di-commit terpisah.
- [x] #108 dikomentari dan ditutup setelah commit handoff.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest :tv:testDevDebugUnitTest --rerun-tasks` | 0 | `BUILD SUCCESSFUL` in 3m 11s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` in 26s |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 1m 20s |
| `./gradlew :app:compileDevDebugAndroidTestKotlin` | 0 | `BUILD SUCCESSFUL` in 24s |

Jumlah test (rerun paksa):

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 36 | 237 | 0 | 0 | 0 |
| `:sharedUi:jvmTest` | 16 | 92 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 215 | 1.839 | 0 | 0 | 1 |
| `:tv:testDevDebugUnitTest` | 4 | 23 | 0 | 0 | 0 |

Baseline T62: shared 36/237, sharedUi 16/92, app 213/1.834, tv 4/23.
Tambahan T63: app +2 suite/+5 test — `BoundedLruCacheTest` (2 test) dan `MusicVideoCapTest` (3 test). Shared, sharedUi, dan TV tetap.

Test relevan:
- `BoundedLruCacheTest`: eviksi LRU, recency access, `putIfAbsent` tanpa eviksi.
- `MusicVideoCapTest`: mini player selalu 144p, cap full/metered/held/stepDown, reload saat video atau tier mini↔full berubah.
- Tidak ada harness benchmark; verifikasi memori berupa batas cache/unit test dan build/lint.

## Hotspot dan file yang diubah

- `app/src/main/java/com/chordly/playback/smart/BoundedLruCache.kt` (baru)
- `app/src/main/java/com/chordly/playback/smart/TrackAnalyzer.kt`
- `app/src/main/java/com/chordly/ui/player/MusicVideoPlayer.kt`
- `app/src/main/java/com/chordly/ChordlyApplication.kt`
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
- `app/src/test/java/com/chordly/playback/smart/BoundedLruCacheTest.kt` (baru)
- `app/src/test/java/com/chordly/ui/player/MusicVideoCapTest.kt` (baru)

## Ringkasan perubahan

- `TrackAnalyzer`: `results` memakai `BoundedLruCache` dengan `MAX_ANALYSIS_RESULTS = 120`; eviksi menghapus `restoreAttempted` agar hasil disk bisa dipulihkan. Map/set bookkeeping per-track dipangkas ke `MAX_ANALYSIS_BOOKKEEPING = 512`; `release()` membersihkan `results`.
- `MusicVideoEngine`: mode mini terdeteksi dari surface priority `0`; cap `MINI_VIDEO_HEIGHT = 144`, sedangkan full mempertahankan auto/metered/held/stepDown. Reload terjadi saat video atau tier berubah. ExoPlayer video-only memakai `DefaultLoadControl` dengan buffer 2–12 detik dan back buffer 0; decoder dilepas saat unload tanpa surface; cache stream dibatasi 4 dan verdict 64. `trimMemory()` tersedia untuk sistem.
- `ChordlyApplication`: `onTrimMemory` di level pressure rendah ke atas membersihkan Coil memory cache dan memanggil `MusicVideoEngine.trimMemory()`.
- `PlaybackService`: `auditionUpgrade` mengikuti hardening v1.11 — manifest tidak di-warm sebagai progressive header, item audition diberi `setMimeType(manifestMime)`, `Audition.Waiting(reason)` untuk log timeout, release audition dan `QualityUpgrade.endAudition` selalu dijalankan, `CancellationException` diteruskan.

## Catatan audit upstream

- `6da84677` hanya untuk area non-Android; adaptasi Android dilakukan di `MusicVideoEngine` (cap 144p, trim buffer/cache, lepas decoder).
- `877bbb7a` hanya untuk area non-Android; prinsip batas cache analisis diadaptasi ke `TrackAnalyzer`.
- `dc5b0e8c` tidak relevan karena Chordly tidak memiliki feed prefetch visual AutoMix.
- `5279c8d0` tidak di-port mentah; Android sudah memiliki active/spare deck dan crossfade sendiri. Perilaku crossfade/headroom tidak diubah.
- `00da331e` diambil selektif hanya hardening `auditionUpgrade`; fitur lain di luar scope tidak disentuh.

## Catatan adaptasi `com.chordly`

- Namespace tetap `com.chordly`; `applicationId`, `ChordlyApplication`, provider/authority, media scheme `chordly://`, dan branding tidak diubah.
- Audit package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/`: 0 hasil.
- Tidak ada perubahan manifest, dependency, versi (`1.9.6` / code `46`), target `chordly_*`, `web/`, `backend/`, `native/`, string/locale fa/sv, atau kustomisasi T47–T62 di luar hotspot T63.
- Tidak men-stage file untracked lama.

## Langkah pertama T64 / #109

1. Baca issue #109, parent #90, dan handoff ini.
2. Verifikasi penuh app/TV/wearos untuk seluruh hasil T47–T63, termasuk playback, miniplayer video, AutoMix, dan locale.
3. Jalankan smoke device/emulator; cek tidak ada regresi playback dan pemakaian memori AutoMix/miniplayer lebih terkendali.
4. Jangan push, jangan bump versi, dan jangan mulai T65 / #110 sebelum T64 selesai.
