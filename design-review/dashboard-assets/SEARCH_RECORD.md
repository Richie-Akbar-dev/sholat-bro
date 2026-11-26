# Arsip Pencarian Aset Dashboard

Folder `design-review/dashboard-assets/` adalah arsip **pencarian, kandidat, dan keputusan visual**. Folder ini berada di luar source set Android sehingga tidak dibundel ke APK.

## Pemisahan yang digunakan

| Jenis | Lokasi | Masuk APK? |
|---|---|---:|
| Catatan pencarian, URL kandidat, alasan pilihan/penolakan | `design-review/dashboard-assets/` | Tidak |
| Aset yang sudah dipilih untuk aplikasi | `app/src/main/res/drawable/` | Ya |
| Atribusi dan ketentuan lisensi aset terpilih | `docs/ASSET_ATTRIBUTION.md` | Tidak |

Kandidat yang ber-watermark, berlisensi stok yang tidak jelas, atau belum disetujui tidak disalin sebagai file gambar ke source aplikasi. Arsipnya cukup berupa metadata dan tautan sumber agar tidak tercampur dengan aset produksi.

---

## Pencarian: latar Beranda Mubin

- **Tanggal:** 6 Oktober 2026
- **Area UI:** kartu “Sholat Berikutnya”, tepat di atas tabel “Jadwal Sholat Hari Ini”
- **Kebutuhan awal:** `minimalist mosque silhouette line art`
- **Arah akhir yang disetujui:** foto masjid asli, dipakai sebagai latar dekoratif dengan opacity `20%`.

### Kandidat yang ditinjau

| Status | Kandidat | Sumber/lisensi yang diperiksa | Catatan keputusan |
|---|---|---|---|
| Dipilih | Putra Mosque saat fajar dan refleksi air | [Pexels: White Dome Building Reflected on Water](https://www.pexels.com/photo/white-dome-building-reflected-on-water-122253/) — Pexels License | Komposisi lanskap yang tenang dan ruang langit cukup lapang; siluet masjid tetap terbaca setelah opacity diturunkan menjadi 20%. |
| Tidak dipilih | Masjid Raya Al Jabbar, Bandung | [Pexels: Al Jabbar Grand Mosque](https://www.pexels.com/photo/al-jabbar-grand-mosque-in-bandung-in-indonesia-19389607/) — Pexels License | Foto vertikal, sehingga crop banner berisiko menghilangkan bentuk utama masjid. |
| Tidak dipilih | Masjid Raya Baiturrahmah, Indonesia | [Pexels: Masjid Raya Baiturrahmah](https://www.pexels.com/photo/masjid-raya-baiturrahmah-in-daylight-29147827/) — Pexels License | Komposisi persegi dan detail fasad lebih ramai untuk kartu kecil. |
| Tidak dipilih | Ikon/line-art masjid | OpenClipart, SVG Repo, dan Wikimedia Commons (CC0/Public Domain ditinjau) | Arah visual berubah ke foto masjid asli. Tidak ada file line-art yang masuk ke aplikasi. |
| Ditolak | Hasil stok ber-watermark | iStock, Dreamstime, dan hasil stok serupa | Tidak digunakan dan tidak disalin karena lisensi/aset final tidak sesuai syarat proyek. |

### Hasil produksi

- **Aset final:** `app/src/main/res/drawable/mubin_dashboard_mosque.jpg`
- **Penerapan:** `NextPrayerHeroCard` memakai `ContentScale.Crop` dengan `alpha = 0.20f`.
- **Atribusi lengkap dan checksum:** [`docs/ASSET_ATTRIBUTION.md`](../../docs/ASSET_ATTRIBUTION.md)

## Aturan untuk pencarian berikutnya

1. Simpan query, kandidat, tautan, lisensi, dan keputusan di folder `design-review/` yang sesuai fitur.
2. Jangan memindahkan gambar ke `app/src/main/res/` sebelum pengguna memilihnya dan lisensi diverifikasi.
3. Setelah dipilih, simpan hanya aset final yang diperlukan aplikasi secara lokal dan tambahkan catatan atribusi di `docs/ASSET_ATTRIBUTION.md`.
4. Jangan menyimpan screenshot, thumbnail ber-watermark, atau unduhan stok yang tidak disetujui sebagai aset proyek.
