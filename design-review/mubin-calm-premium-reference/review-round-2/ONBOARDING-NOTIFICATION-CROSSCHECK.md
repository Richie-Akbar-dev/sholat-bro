# Cross-check fidelity — Onboarding & Riwayat Notifikasi / Calm Premium Utility

Dokumen ini mencatat pemeriksaan source-level setelah migrasi `WelcomeScreen.kt` dan `NotificationHistoryScreen.kt`. Acuan visual utama adalah:

- `../code (3).html` — hierarki pusat/riwayat notifikasi.
- `../../../docs/MUBIN_DESIGN_SYSTEM.md` — token, hero, kartu, dan batas ornamen.
- `MubinLaunchScreen.kt` — identitas visual onboarding yang sudah ada.

Referensi notifikasi memuat filter, jumlah belum dibaca, tindakan tandai semua, dan contoh pengingat. Semua itu adalah data/interaksi desain, bukan fakta yang otomatis dimiliki aplikasi; migrasi tidak menambah state atau aksi yang tidak didukung oleh sumber lokal produksi.

## Struktur dan hierarki yang dipetakan

| Landmark referensi | Implementasi Android | Pemeriksaan |
|---|---|---|
| Hero notifikasi forest + tombol kembali | `NotificationHistoryHero` memakai Deep Forest, tombol kembali, judul/subtitle, count lokal, serta ornament 4%. | Tombol kembali tetap meneruskan `onBack`; ornament hanya dirender dalam hero. |
| Feed kartu putih dengan icon/type/time | `NotificationHistoryItemCard` memakai tile jenis, judul, pesan, label `Waktu salat`/`Persiapan`, dan timestamp dari store lokal. | Tidak ada item contoh, status belum dibaca, atau tanggal referensi yang di-hardcode pada produksi. |
| Empty state | `NotificationHistoryEmpty` memakai kartu putih dan pesan netral ketika archive lokal kosong. | Tidak mengklaim bahwa notifikasi Android pasti terkirim; layar hanya menjelaskan catatan yang dibuat aplikasi. |
| Hapus archive | Tombol hapus di hero hanya muncul bila daftar tidak kosong dan meneruskan aksi `NotificationHistoryStore.clear(context)` yang telah ada. | Tidak ditambahkan mark-all, filter, read/unread, atau hapus per item karena store tidak memiliki kontraknya. |
| Onboarding yang tenang dan personal | `WelcomeHero` dan kartu input memakai hero forest, icon tile, field nama, CTA forest, dan canvas off-white. | Pesan salam dan tujuan nama dipertahankan; perubahan hanya pada hierarchy, token, spacing, dan keterbacaan. |
| Input nama yang siap keyboard | `WelcomeScreen` tetap memegang `FocusRequester`, `BringIntoViewRequester`, `imePadding`, scroll, delay animasi, serta callback submit. | Nama tetap dipangkas dan hanya diteruskan ketika tidak blank; penulisan SharedPreferences tetap di `MainActivity`. |

## Token dan density yang diperiksa

- Canvas memakai `MubinColors.WarmOffWhite` (`#F4F1EA`) dan kartu memakai `MubinColors.SurfaceCard` (`#FFFFFF`).
- Hero memakai `MubinColors.DeepForest` (`#0F291E`) dengan accent `MubinColors.SoftGold` (`#D4AF37`) yang hemat.
- Kartu memakai radius 18–20dp, border netral halus, shadow 1–2dp, padding 15–20dp, dan jarak vertikal 12–18dp.
- `mubin_ornament_pattern` dipakai render-only dengan alpha `0.04f` hanya dalam hero; asset asli tidak diubah dan tidak digunakan di canvas atau kartu.
- Font UI tetap Plus Jakarta Sans melalui `SholatAppTheme`. Tidak ada konten agama, audio, atau font baru yang ditambahkan.

## Kontrak produksi yang dipertahankan

### Onboarding

1. `WelcomeScreen` tidak memperoleh akses SharedPreferences baru. `MainActivity` tetap satu-satunya pihak yang menyimpan `user_name`, memberi nilai `is_first_run = false`, lalu memanggil `recreate()`.
2. Validasi tetap menolak string blank, dan callback tetap mengirim `name.trim()`; input, CTA, submit IME, auto-focus, keyboard inset, dan bring-into-view tetap berfungsi pada jalur produksi yang sama.
3. Urutan launch tetap `MubinLaunchScreen` → onboarding saat first run → pemilih Azan → aplikasi utama. Tidak ada navigasi primer atau izin baru.

### Riwayat notifikasi

1. `NotificationHistoryStore` tetap menjadi sumber tunggal archive offline (`notification_history`). Format JSON, batas 100 item, ID, urutan, key SharedPreferences, dan timezone timestamp tidak diubah.
2. `NotificationHistoryScreen` tetap memanggil `load`, `formatTimestamp`, dan `clear` yang sama; `refreshKey` tetap hanya memperbarui tampilan setelah clear.
3. `NotificationHelper`, saluran notifikasi Android, alarm, permission, dan kode perekaman event tidak diubah. Layar tidak membuat atau menjadwalkan notifikasi baru.
4. Tidak ada backend, cloud, akun, telemetry, iklan, paywall, atau filter/read state palsu.

## Preview, test, dan batas fidelity

- `src/debug/java/com/sholatapp/ui/screens/OnboardingNotificationPreviews.kt` menyediakan fixture in-memory untuk onboarding, history berisi, dan history kosong. Preview tidak menyentuh preferences, notifikasi, alarm, GPS, sensor, ViewModel, maupun service produksi.
- `OnboardingNotificationScreenLogicTest` memeriksa validasi nama dan label count/type riwayat yang netral.
- `git diff --check`, parser Kotlin Tree-sitter, serta assertion source untuk callback onboarding dan jalur `NotificationHistoryStore` dijalankan setelah perubahan.
- Workspace tidak memiliki JDK/Android SDK/perangkat untuk compile atau inspeksi runtime lokal. Kesamaan yang dicatat di sini adalah pemeriksaan source, token, spacing, dan kontrak; build debug serta test Android akan divalidasi lewat Android CI sebelum migrasi dianggap selesai.
