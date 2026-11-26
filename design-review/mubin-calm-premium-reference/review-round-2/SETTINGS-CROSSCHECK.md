# Cross-check fidelity — Pengaturan & pemilih Azan / Calm Premium Utility

Dokumen ini merekam pemeriksaan source-level setelah migrasi `SettingsScreen.kt` dan `AzanPickerScreen.kt`. Acuan visual utama adalah:

- `../code (9).html`
- `screen (19).png`

Keduanya adalah referensi desain, bukan sumber state produksi. Nama profil, lokasi, izin Android, pilihan Azan, angka khatam, dan versi contoh di referensi tidak disalin sebagai fakta aplikasi.

## Struktur dan hierarki yang dipetakan

| Landmark referensi | Implementasi Android | Pemeriksaan |
|---|---|---|
| Header Deep Forest + judul/subjudul | `SettingsHeroAndIdentity` memakai `MubinColors.DeepForest`, judul `PENGATURAN`, subtitle, dan pola ornament 4%. | Pola hanya berada pada hero hijau. |
| Kartu profil overlap | `SettingsIdentityCard` membaca `user_name` yang sudah ada dari `MainActivity`; fallback generik dipakai hanya jika nilai kosong. Subtitle diturunkan dari lokasi `UiState`. | Tidak ada profil contoh, tombol edit palsu, atau status rekaan. |
| Tiga switch Alarm & Notifikasi | `AlarmAndNotificationCard` tetap meneruskan `onToggleAlarm`, `onTogglePrepAlarm`, dan `onToggleDnd`. | Key SharedPreferences, scheduling, dan pemulihan DND tetap berada pada `PrayerViewModel` yang ada. |
| Status perizinan Android | `settingsPermissionState` memeriksa notifikasi aplikasi/POST_NOTIFICATIONS, exact alarm, dan akses DND secara lokal. | Chip tidak mengklaim status statis; DND yang aktif tanpa izin tetap menampilkan CTA sistem yang sebenarnya. |
| Row Suara Azan | `AzanSettingCard` mengambil pilihan dari `AzanPlayer.getSelectedAzanOption()` dan membuka overlay yang sudah dipakai `MainActivity`. | Teks contoh `Misyari Rasyid — Makkah` tidak di-hardcode. |
| Lokasi & metode | Kartu lokasi menampilkan alamat, koordinat, akurasi, waktu pembaruan, dan callback refresh yang sudah ada; override WIB/WITA/WIT tetap memanggil `onTimeZoneChange`. | Tidak ada GPS atau geocoder baru. Metode KEMENAG RI, Fajr 20°, Isya 18°, dan Asar Syafi'i dipertahankan sebagai informasi perhitungan yang berlaku. |
| Target khatam/progres | `KhatamTargetCard` memetakan progress `TilawahData`: rencana aktif, deadline aktif, ayat dibaca/tersisa, serta target pending. | Target baru dinyatakan berlaku pada hari lokal berikutnya; UI tidak mereset atau memindahkan deadline aktif. |
| Data + tentang aplikasi | Reset Dzikir mempertahankan dialog dan callback `DzikirProgressStore.resetActive`; kartu informasi memakai versi build dan pernyataan penyimpanan lokal yang terukur. | Tidak ditambahkan riwayat versi, pusat notifikasi, reset rencana, atau aksi lain yang belum memiliki kontrak produksi. |

## Pemilih Azan lokal

1. Picker memetakan tepat tiga opsi dari `AzanPlayer.ALL_AZAN_OPTIONS`: `makkah`, `madinah`, dan `mishary`. Ketiganya tetap mengarah ke raw resource lokal yang sudah ada (`azan_makkah.mp3`, `azan_madinah.mp3`, `azan_mishary.mp3`).
2. Pilihan tidak disimpan ketika kartu ditekan. Hanya tombol **Simpan pilihan azan** memanggil `setSelectedAzan`; aksi Lewati tetap memakai `markAzanPickerCompleted`, sebagaimana alur onboarding sebelumnya.
3. Preview tetap dibatasi 20 detik. Mengubah pilihan, menekan Stop, menyimpan, melewati, atau menutup screen menghentikan `AzanPlayer`.
4. UI picker memakai canvas off-white, hero forest berpola 4%, kartu putih 16dp, tile lembut, radio-state, dan CTA forest; tidak ada backend, cloud, akun, telemetry, atau audio remote.

## Token dan density yang diperiksa

- Canvas: `MubinColors.WarmOffWhite` (`#F4F1EA`); kartu: `MubinColors.SurfaceCard` (`#FFFFFF`).
- Hero: `MubinColors.DeepForest` (`#0F291E`); accent utama: `MubinColors.SoftGold` (`#D4AF37`).
- Teks utama/sekunder memakai token `#111815` / `#5C6661`; tipografi aplikasi tetap Plus Jakarta Sans melalui `SholatAppTheme`.
- Kartu grouped menggunakan radius 16dp, tile ikon 36dp / radius 10dp, jarak grup 16dp, dan batas/divider halus seperti hierarki referensi.
- Tidak ada ornament di canvas off-white atau kartu putih; kedua screen membatasi `mubin_ornament_pattern` pada hero hijau dengan alpha `0.04f`.
- Bottom navigation dan struktur lima tujuan di `MainActivity` tidak diubah. Satu bridge minimal hanya meneruskan nama pengguna yang sudah tersimpan ke Settings.

## Kontrak lokal yang dipertahankan

- Toggle alarm, prep alarm, dan DND tetap memakai callback ViewModel yang menyimpan nilai lokal dan menjadwalkan/membatalkan alarm seperti sebelumnya.
- Lokasi, akurasi, timestamp, refresh, timezone override, dan label timezone tetap bersumber dari `UiState` / `PrayerTimeZoneResolver` yang ada.
- `TilawahData.setTargetDays` tetap menjadi satu-satunya penulis target; UI menjelaskan bahwa perubahan berada dalam pending plan untuk besok.
- Reset Dzikir tetap memerlukan konfirmasi dan hanya menjalankan callback reset aktif yang sudah disediakan activity.
- `azan_prefs`, tiga raw audio lokal, batas preview 20 detik, dan completion onboarding tetap dipertahankan.
- Tidak ada API eksternal, backend, cloud, akun, telemetry, iklan, paywall, atau monetisasi baru.

## Preview, test, dan batas fidelity

- `src/debug/java/com/sholatapp/ui/screens/SettingsScreenPreviews.kt` berisi preview contextual untuk Settings dan picker. Keduanya hanya memberi fixture in-memory ke content stateless; tidak memulai ViewModel, preferences, GPS, sensor, alarm, audio, notification API, atau service produksi.
- `SettingsScreenLogicTest` memeriksa fallback nama netral, penyajian koordinat, serta subtitle yang tidak menciptakan lokasi ketika state lokasi tidak tersedia.
- `scripts/validate_quran_assets.py` dan `git diff --check` dijalankan setelah perubahan source.
- Workspace tidak memiliki JDK/Android SDK/perangkat untuk compile atau inspeksi runtime lokal. Kesamaan yang dicatat di sini adalah pemeriksaan struktur, token, spacing, dan kontrak terhadap referensi; klaim render pixel-perfect menunggu build CI dan inspeksi perangkat/emulator.
