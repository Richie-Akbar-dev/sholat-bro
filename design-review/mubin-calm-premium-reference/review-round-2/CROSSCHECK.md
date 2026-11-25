# Cross-check fidelity — Zikir & Doa, putaran 2

Pemeriksaan ini membandingkan implementasi Android dengan referensi berikut:

- Dzikir daftar: `screen (16).png` dan `../code (6).html`
- Dzikir fokus/tasbih: `screen (6).png` dan `../code (16).html`
- Kumpulan Doa: `screen (10).png` dan `../code.html`

Gambar lain dalam folder putaran ini telah diarsipkan sebagai konteks Mubin, tetapi tidak mengubah scope produksi putaran ini: hanya `DzikirScreen.kt` dan `DoaScreen.kt` yang direvisi.

## Temuan sebelum koreksi

| Area | Perbedaan sebelumnya | Koreksi yang diterapkan |
|---|---|---|
| Dzikir header | Ada dua tombol akses besar dan urutan hierarki tidak sama dengan referensi. | Brand pill MUBIN, judul ZIKIR HARIAN, subtitle, chip sesi, dan ikon utilitas kecil sekarang mengikuti hierarki referensi. Akses Al-Qur'an/Doa dipertahankan dalam menu utilitas agar callback tidak hilang. |
| Dzikir daftar | Setiap kartu memakai counter bulat; referensi memakai kartu list yang membuka mode fokus. | Kartu sekarang mengikuti layout list: title/target, badge progres, Arab, latin, arti, dan garis progres. Ketuk kartu membuka mode tasbih. |
| Dzikir fokus | Tidak ada mode layar counter besar sebagaimana `code (16).html`. | Ditambahkan state fokus lokal: info card, progress ring gold, hitungan, reset, next item, haptic test, dan penyimpanan counter yang sama. Back sistem kembali ke daftar. |
| Doa hero/search | Pencarian berada di dalam hero, bukan field putih yang overlap header. | Hero Green berjudul gold, ornament 4% hanya di hero, tombol kembali, search putih overlap, dan chip filter ditempatkan ulang sesuai referensi. |
| Doa kartu | Kartu ringkas tidak punya CTA mint/expanded hierarchy seperti referensi. | Kartu beradius 24dp; collapsed memakai snippet dan CTA Buka mint. Kartu pertama tampil expanded, dengan panel kaligrafi warm off-white/gold, transliterasi, arti, dan CTA Tutup. |
| Token/spacing | Hierarki sebelumnya lebih generik dan tidak mengikuti density referensi. | Token Deep Forest, Soft Gold, Warm Off-White, white surface, padding 16–20dp, dan radius 16–32dp digunakan konsisten pada dua layar. |

## Batas literal “1:1” yang disengaja

Tidak aman maupun benar untuk menyalin teks demo referensi secara literal ketika sumber data lokal berbeda. Karena itu:

1. Referensi Doa menampilkan **Doa Ketika Mendengar Petir** dan beberapa nomor hadis, sedangkan `DoaData` produksi tidak memuat item atau metadata sanad/nomor hadis tersebut. Implementasi mempertahankan doa yang memang tersedia; tidak menambah atau mengarang referensi agama.
2. Referensi Dzikir memakai nama item contoh seperti “Doa Memasuki Waktu Pagi”, sementara `DzikirItem` produksi hanya menyimpan Arab, latin, arti, target, dan kategori. Kartu memakai data yang tersedia dan tidak membuat judul agama baru.
3. Ikon microphone/audio pada HTML tidak diaktifkan karena aplikasi harus local-first dan tidak boleh menambah speech/audio service baru. Tidak ada tombol palsu yang mengklaim fungsi tersebut tersedia.
4. Bottom navigation di HTML berbeda dari keputusan navigasi produksi (misalnya Mutaba'ah versus Puasa). Bottom nav global tidak diubah dalam scope ini.

Dengan batas ini, target yang dicapai adalah **fidelity visual/struktur 1:1 sejauh data dan fungsi produksi yang benar-benar tersedia**, tanpa memalsukan konten agama atau menambah integrasi yang dilarang.
