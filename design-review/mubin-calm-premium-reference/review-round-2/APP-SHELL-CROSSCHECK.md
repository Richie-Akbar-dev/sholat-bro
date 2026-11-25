# Cross-check — Shell navigasi Mubin

**Cakupan:** `MainActivity.kt`, khususnya `AppTab` dan `BottomNavBar`.

## Keputusan ruang lingkup

Batch ini menyempurnakan shell navigasi bawah yang dipakai semua lima tujuan primer. Acuan visualnya adalah navigation bar pada `code (17).html` dan `code (19).html`: surface hangat berkeyline halus, lima target seimbang, serta active indicator berbentuk pill yang ringkas.

Tidak ada tujuan baru, perubahan routing, atau state navigasi baru. `Mutaba’ah`, Mushaf, Al-Qur’an, Doa, Kiblat, riwayat notifikasi, dan pemilih Azan tetap overlay/sub-halaman seperti kontrak produksi sebelumnya.

## Pemetaan Calm Premium Utility

| Prinsip | Implementasi |
| --- | --- |
| Surface tenang | `BottomNavBar` memakai `WarmOffWhite` semi-opaque, keyline `Divider`, dan elevasi ringan di atas konten. |
| Lima tujuan simetris | `AppTab.entries` tetap Beranda, Salat, Zikir & Doa, Puasa, lalu Pengaturan; tiap sel mendapat target sentuh minimum 52dp. |
| State aktif ringkas | Hanya target aktif yang menerima pill Deep Forest lembut dengan border tipis dan label tebal. Target lain tetap netral agar tidak bersaing dengan isi halaman. |
| Lebar sempit | `navigationLabel` memendekkan tampilan `Zikir & Doa` menjadi `Zikir`, tetapi `label` dan accessibility description tetap menyatakan tujuan penuh. |
| Aksesibilitas | Sel memakai role tab dan status selected dari `Modifier.selectable`; icon dekoratif tidak dibaca dua kali. |

## Kontrak yang dipertahankan

- `selectedTab`, callback `onTabSelected`, deep link Widget ke Salat, dan `onNewIntent` tidak diubah.
- Bottom navigation tetap tersembunyi ketika overlay produksi terbuka.
- Daftar lima tab, urutan, ikon, dan routing setiap tab tidak berubah.
- Tidak ada network call, storage, permission, sensor, alarm, atau lifecycle baru.

## Preview dan test

- `AppNavigationPreviews.kt` menyediakan preview Android Studio pada lebar 360dp untuk state Zikir dan Salat aktif; preview tidak membuat Activity, ViewModel, GPS, alarm, atau state produksi.
- `AppNavigationContractTest` mengunci lima tujuan primer beserta urutan dan menjaga label pendek tidak mengubah semantik tujuan Zikir & Doa.

Uji perangkat nyata tetap diperlukan untuk gesture navigation/system bars dan ukuran teks pada perangkat dengan font scale besar.
