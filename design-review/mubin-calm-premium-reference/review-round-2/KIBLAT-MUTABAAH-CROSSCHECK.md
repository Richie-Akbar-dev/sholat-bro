# Cross-check fidelity — Kiblat & Mutaba’ah / Calm Premium Utility

Dokumen ini merekam pemeriksaan source-level setelah migrasi `KiblatScreen.kt`, `IbadahScreen.kt`, dan `StatsScreen.kt`. Acuan visual utama adalah:

- `../code (8).html` — Kiblat
- `../code (18).html` — Mutaba’ah/checklist
- `../code (5).html` — Statistik ibadah

Referensi tersebut adalah desain, bukan sumber state produksi. Nama kota, tanggal Ramadan, persentase, jumlah streak, jarak, waktu, dan contoh aktivitas di sana **tidak** disalin sebagai fakta aplikasi.

## Struktur dan hierarki yang dipetakan

| Landmark referensi | Implementasi Android | Pemeriksaan |
|---|---|---|
| Hero Kiblat forest + tombol kembali + chip lokasi | `KiblatHero` memakai Deep Forest, tombol kembali, ornament 4,5%, serta label lokasi/jarak yang dibentuk dari input lokasi aktual dan Haversine lokal. | Lokasi kosong tidak diganti kota contoh; saat lokasi belum tersedia chip menjelaskan status itu. |
| Kompas putih dengan ring, ticks, arah mata angin, jarum emas, dan label bearing | `KiblatCompassCard` / `KiblatCompassCanvas` memakai kartu putih 24dp, ring lembut, Soft Gold untuk jarum dan label `KIBLAT`. | Bearing tetap dari `PrayerCalculator.calculateQiblaDirection`; tampilan hanya memetakan bearing dan azimuth perangkat yang ada. |
| Banner kalibrasi dan dua kartu informasi Kiblat | `KiblatCalibrationCard` menyajikan status sensor nyata, pesan kalibrasi saat akurasi rendah, serta kartu arah/jarak yang dihitung lokal. | Tidak ada status sensor statis di produksi; status dan sumber akurasi berasal dari pembacaan sensor yang ada. |
| Fallback lokasi + refresh | `KiblatLocationUnavailable` tetap memakai callback `onRefreshLocation`. | Tidak membuat geocoder, GPS, atau jalur izin baru. |
| Hero Mutaba’ah forest, tab grouped, progress card, dan grouped checklist | `IbadahHero`, `IbadahTabs`, `MutabaahProgressCard`, dan `MutabaahGroupedCard` memakai hero forest, tab dua pilihan, kartu putih, progress tenang, dan baris checklist ber-divider. | Angka progress/streak dan isi item hanya dipetakan dari `MutabaahViewModel`; tidak ada contoh Ramadan atau checklist baru. |
| Item otomatis versus catatan manual | `MutabaahItemRow` memberi label `Tersinkron otomatis` dan menonaktifkan tap untuk ID tersinkron; item lain tetap meneruskan tap ke `viewModel.toggleItem`. | Kepemilikan Salat/Dzikir/Mushaf dan proteksi write tetap berada di `WorshipActivityStore`/`MutabaahViewModel`. |
| Statistik: metrics, heatmap, legend, dan informasi lokal | `StatsScreenContent` memakai metrik yang dihitung dari heatmap lokal, kalender kartu putih, legend lembut, dan ringkasan sumber data. | Tidak ada rata-rata, breakdown, quote, tanggal, atau angka contoh referensi yang di-hardcode. |

## Token dan density yang diperiksa

- Canvas memakai `MubinColors.WarmOffWhite` (`#F4F1EA`), kartu memakai `MubinColors.SurfaceCard` (`#FFFFFF`), dan teks memakai token `#111815` / `#5C6661`.
- Hero memakai `MubinColors.DeepForest` (`#0F291E`) dan aksen utama memakai `MubinColors.SoftGold` (`#D4AF37`).
- Kartu memakai radius 16–24dp, border/divider netral halus, dan tile ikon hijau lembut; hierarchy mengikuti grouped-card reference alih-alih surface dark lama.
- Ornament Canvas alpha `0.045f` hanya dirender dalam hero Kiblat dan Mutaba’ah; tidak ada ornament pada kanvas off-white atau kartu putih.
- Tipografi aplikasi tetap Plus Jakarta Sans melalui `SholatAppTheme` dan token `Typography` yang sudah ada.
- `MainActivity`, bottom navigation lima tujuan, serta posisi Mutaba’ah sebagai shortcut Beranda tidak diubah.

## Kontrak lokal yang dipertahankan

### Kiblat

1. Bearing tetap dihitung dengan `PrayerCalculator.calculateQiblaDirection`; jarak Ka’bah tetap formula Haversine dengan konstanta Ka’bah yang sama.
2. Blok `rememberCompassHeading`, `lowPass`, `CircularHeadingSmoother`, `getDisplayRotation`, dan `remapAxesForDisplay` dipertahankan sebagai pipeline operasional: rotation vector diprioritaskan, accelerometer/magnetometer menjadi fallback, ada remap orientasi layar, koreksi deklinasi `GeomagneticField`, smoothing sirkular, throttling, status akurasi, dan register/unregister sensor pada lifecycle `ON_RESUME`/`ON_PAUSE`.
3. Ketika lokasi tidak tersedia, kompas tidak mengarang bearing; UI mempertahankan fallback dan callback refresh yang sudah dipakai activity.

### Mutaba’ah dan statistik

1. `MutabaahContent` tetap membuat `MutabaahViewModel`, melakukan `refresh`, dan meneruskan perubahan manual ke `viewModel.toggleItem`.
2. `MutabaahUiState` tetap menjadi sumber daftar item, completed IDs, synchronized IDs, persentase, dan streak. `MutabaahData`, `WorshipActivityStore`, SharedPreferences, serta logika sinkronisasi tidak diubah.
3. `StatsScreen` tetap mengumpulkan completed IDs dari `WorshipActivityStore.completedIds` dan ID yang dikenal dari `MutabaahData`; timezone tetap memakai `PrayerLocationStore` bila tersedia dan fallback timezone perangkat.
4. Heatmap masih membaca window lokal yang sama (`0 until 91`, grid 90-hari yang sudah dipakai screen lama), tanpa Room/cloud/API baru.
5. Tidak ada backend, cloud, akun, telemetry, iklan, paywall, notifikasi palsu, ekspor, atau aksi baru.

## Preview, test, dan batas fidelity

- `src/debug/java/com/sholatapp/ui/screens/KiblatMutabaahPreviews.kt` menyediakan fixture in-memory untuk Kiblat, checklist, dan statistik. Preview tidak membuat ViewModel, SharedPreferences, GPS, sensor, alarm, audio player, notification API, atau service produksi.
- `KiblatAndMutabaahScreenLogicTest` menguji jarak Haversine Kiblat, label arah, clamping progress, pesan progress netral, serta ukuran grid heatmap.
- Pemeriksaan source tambahan membandingkan blok pipeline sensor Kiblat dengan versi sebelum migrasi dan memverifikasi jalur `PrayerCalculator`, `WorshipActivityStore`, `MutabaahData`, serta `PrayerLocationStore` masih dipakai.
- `scripts/validate_quran_assets.py` dan `git diff --check` dijalankan setelah perubahan source.
- Workspace tidak memiliki JDK/Android SDK/perangkat untuk compile atau inspeksi runtime lokal. Kesamaan yang dicatat di sini adalah pemeriksaan struktur, token, spacing, dan kontrak terhadap referensi; render pixel-perfect tetap menunggu build CI dan inspeksi perangkat/emulator.
