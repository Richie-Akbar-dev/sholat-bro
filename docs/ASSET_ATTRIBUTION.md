# Atribusi Aset Visual

Dokumen ini menyimpan asal dan ketentuan penggunaan aset visual yang dibundel secara lokal agar aplikasi tetap dapat digunakan tanpa memuat gambar dari jaringan.

## Dashboard — foto latar masjid

| Metadata | Nilai |
|---|---|
| Berkas lokal | `app/src/main/res/drawable/mubin_dashboard_mosque.jpg` |
| Judul sumber | *White Dome Building Reflected on Water* |
| Pembuat | Anata Nsg |
| Lokasi foto | Putrajaya, Malaysia |
| Sumber | <https://www.pexels.com/photo/white-dome-building-reflected-on-water-122253/> |
| Lisensi | [Pexels License](https://www.pexels.com/license/) |
| Diambil | 6 Oktober 2026 |
| Versi lokal | JPEG 1129 × 750 px, SHA-256 `d37f4bd108b8a475b8b6ec1002382bc4c33569e498ef6549ab5922459bed0912` |

### Penggunaan di Mubin

Foto dipakai hanya sebagai latar dekoratif pada kartu “Sholat Berikutnya” di Beranda. Aplikasi membundel salinan lokal agar tetap tersedia secara offline, menampilkannya dengan `20%` opacity, dan dapat memangkasnya untuk ukuran kartu. Foto tidak dipakai sebagai logo, merek dagang, atau untuk menyiratkan dukungan pembuat foto terhadap Mubin.

Menurut Pexels License yang diperiksa pada tanggal di atas, foto dapat digunakan dan dimodifikasi secara gratis untuk aplikasi; atribusi tidak diwajibkan. Kredit ini tetap dicatat sebagai praktik atribusi yang baik. Ketentuan lengkap Pexels tetap menjadi rujukan bila aset ini digunakan kembali atau distribusinya diubah.

## Ornamen identitas Mubin — aset yang diberikan pemilik proyek

| Berkas lokal | Bentuk | Asal | Status pemakaian | SHA-256 |
|---|---|---|---|---|
| `app/src/main/res/drawable/mubin_ornament_pattern.png` | PNG transparan 1181 × 1181 px; pola ornamen penuh | Diunggah oleh pemilik proyek melalui percakapan Arena pada 6 Oktober 2026 | Dipakai hanya di hero Beranda dan Salat dengan opacity 4% | `db1239e7d4ac260c970117a7b0cd348f98ac351ab1f29ff6912b633aa079d9e4` |
| `app/src/main/res/drawable/mubin_ornament_leaf.png` | PNG transparan 1181 × 1181 px; motif ornamen tunggal | Diunggah oleh pemilik proyek melalui percakapan Arena pada 6 Oktober 2026 | Dipakai sebagai logo Splash Mubin dengan tint emas | `79e2670452ef8d73c068b6fd5daec4f1cd2d1323f31372f2d9ced7a5e30b2e4b` |

Pemilik proyek menyatakan kedua berkas ini sebagai aset Mubin. Karena bukan hasil pencarian internet, keduanya dicatat terpisah dari arsip riset aset. Berkas asli tidak diubah; tint dan skala dilakukan saat dirender agar file sumber tetap utuh.

## Font antarmuka — Plus Jakarta Sans

| Metadata | Nilai |
|---|---|
| Berkas lokal | `app/src/main/res/font/plus_jakarta_sans.ttf` |
| Sumber | <https://github.com/google/fonts/tree/main/ofl/plusjakartasans> |
| Lisensi | SIL Open Font License 1.1; salinan lisensi berada di `app/src/main/assets/licenses/Plus-Jakarta-Sans-OFL.txt` |
| Diambil | 6 Oktober 2026 |
| SHA-256 | `89b3fb38aa0d275d7a731d0d817a4f1622b316b4d7fbdedcf02ee9099ff68bc8` |

Plus Jakarta Sans menjadi keluarga font utama antarmuka Mubin. Font ini dibundel lokal agar tampilan tidak bergantung pada layanan font daring.
