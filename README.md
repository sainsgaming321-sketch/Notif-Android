<p align="center">
  <img src="docs/icon.svg" width="120" alt="Ikon Notif Pesanan">
</p>

<h1 align="center">Notif Pesanan</h1>

<p align="center">
  Pesanan yang masuk ke <b>WhatsApp Business</b> langsung dibacakan jadi suara,
  dicatat, dan diulang terus sampai diterima.
</p>

<p align="center">
  <img src="https://github.com/sainsgaming321-sketch/Notif-Android/actions/workflows/build.yml/badge.svg" alt="Status build APK">
</p>

## Tentang aplikasi

Notif Pesanan adalah aplikasi Android buatan sendiri yang membaca notifikasi
WhatsApp Business di HP yang sama, lalu membacakan pesanan yang masuk memakai
suara (TextToSpeech Bahasa Indonesia). Suaranya diulang tiap beberapa detik
sampai pesanan ditandai **Terima** di aplikasi, jadi pesanan tidak gampang
terlewat saat HP tidak dipegang.

- **Gratis, tanpa server.** Tidak memakai Meta API, Cloudflare, atau layanan
  berbayar apa pun. Nomor toko tetap nomor yang sama.
- **Tanpa internet.** Aplikasi tidak meminta izin internet dan tidak mengirim
  data ke mana pun. Semua catatan pesanan tersimpan di HP itu sendiri.
- **Hanya WhatsApp Business.** Notifikasi dari aplikasi lain tidak dibaca.
- **Ringan.** Java murni tanpa library tambahan, ukuran APK sangat kecil.

## Cara kerja

1. Chat masuk ke WhatsApp Business dan notifikasinya muncul.
2. Kalau isi chat mengandung kata kunci (bawaan: `pesan` atau `order`),
   aplikasi mencatatnya sebagai pesanan baru.
3. Pesanan langsung dibacakan: *"Pesanan baru dari [nama]. [isi chat]"*.
4. Suara diulang tiap 10 detik (bisa diubah) sampai tombol **Terima**
   ditekan di aplikasi.
5. Pesanan yang sudah diterima tetap tersimpan sebagai riwayat dan bisa
   dihapus kapan saja.

## Unduh dan pasang APK

APK dibuat otomatis oleh GitHub Actions setiap ada perubahan kode.

1. Buka tab **Actions** di repo ini.
2. Pilih build paling atas yang bertanda centang hijau.
3. Di bagian **Artifacts**, unduh `notif-pesanan-apk`.
4. Ekstrak file zip-nya, lalu pasang `app-debug.apk` di HP yang ada
   WhatsApp Business-nya.
5. Kemungkinan besar muncul blokir Google Play Protect: *"Aplikasi
   diblokir untuk melindungi perangkat Anda"*. Ini bukan karena aplikasinya
   berbahaya, tapi karena Google otomatis memblokir aplikasi yang dipasang
   dari browser/file manager dan meminta akses notifikasi — akses yang
   memang jadi inti aplikasi ini. Tidak ada tombol "tetap pasang" di
   dialog itu, dan blokir ini tidak bisa dihilangkan dari kode aplikasi
   tanpa menghilangkan fungsi membaca pesanannya.

   Karena APK ini kamu buat dan build sendiri dari repo ini, cara
   memasangnya:

   1. Tekan **Oke** untuk menutup dialog blokir.
   2. Buka **Play Store** → foto profil → **Play Protect** → ikon gerigi.
   3. Matikan **Pindai aplikasi dengan Play Protect** untuk sementara.
   4. Pasang lagi `app-debug.apk` sampai selesai.
   5. **Segera nyalakan lagi** pemindaian Play Protect di tempat yang sama.

   Hanya lakukan ini untuk APK hasil build repo ini sendiri. Jangan
   mematikan Play Protect untuk APK dari orang atau tautan yang tidak
   dikenal. Alternatif tanpa mematikan Play Protect: pasang lewat ADB
   dari komputer (`adb install app-debug.apk`), karena ADB bukan sumber
   pemasangan yang diblokir Google.
6. Kalau versi lama sudah terpasang dan pemasangan ditolak, hapus dulu
   aplikasi yang lama, baru pasang yang baru. Catatan pesanan lama ikut
   terhapus, karena APK hasil build otomatis ditandatangani kunci debug
   yang berbeda setiap build.

## Pengaturan awal di HP

1. Buka aplikasi **Notif Pesanan**.
2. Tekan **Izin notifikasi**, lalu aktifkan akses notifikasi untuk
   Notif Pesanan. Status di bagian atas aplikasi berubah jadi
   *"Aktif — siap membaca pesanan"*.

   Kalau tombol aksesnya abu-abu dan muncul tulisan **Pengaturan
   terbatas** (*Restricted setting*), itu pengaman Android untuk
   aplikasi yang dipasang manual. Buka **Pengaturan HP → Aplikasi →
   Notif Pesanan**, ketuk menu **⋮** di kanan atas, pilih **Izinkan
   pengaturan terbatas** (*Allow restricted settings*), konfirmasi
   dengan kunci layar, lalu kembali aktifkan akses notifikasinya.
3. Tekan **Baterai**, cari Notif Pesanan, lalu atur ke **Tanpa batasan**
   (nama menunya bisa berbeda tiap merek HP). Ini penting supaya HP tidak
   mematikan suara pengulangan saat layar mati.
4. Naikkan **volume media**, karena suara pesanan keluar lewat volume media.
5. Tekan **Coba pesanan**. Harus terdengar suara *"Pesanan baru dari Uji
   coba. Dua nasi goreng, satu es teh"* dan berulang. Tekan **Terima**
   untuk menghentikannya.
6. Tes sungguhan: dari HP lain, kirim chat ke nomor toko yang mengandung
   kata `pesan` atau `order`, misalnya *"Kak, mau pesan 2 ayam geprek"*.

## Pengaturan di aplikasi

| Pengaturan | Bawaan | Keterangan |
| --- | --- | --- |
| Kata kunci pesanan | `pesan,order` | Pisahkan dengan koma. Chat yang mengandung salah satu kata ini dianggap pesanan. Kosongkan untuk membaca semua chat yang masuk. |
| Ulangi suara tiap (detik) | `10` | Jeda pengulangan suara selama pesanan belum diterima. Minimal 5 detik, maksimal 300 detik. |

Setelah mengubah, tekan **Simpan pengaturan**.

Catatan: kata kunci dicocokkan sebagai bagian kata, jadi `pesan` juga cocok
dengan kata `pesanan`. Kalau toko sering menerima chat biasa yang mengandung
kata itu, ganti kata kuncinya jadi yang lebih khusus, misalnya `order,checkout`.

## Batasan

- HP harus menyala, online, dan WhatsApp Business harus bisa menerima chat.
- Chat yang sedang dibuka atau dibisukan (*mute*) bisa tidak memunculkan
  notifikasi, jadi tidak terbaca.
- Isi chat yang sangat panjang bisa terpotong mengikuti isi notifikasi
  WhatsApp.
- Kalau pratinjau pesan di notifikasi WhatsApp dimatikan, isi chat tidak
  ikut terbaca. Nyalakan pratinjau notifikasi di pengaturan WhatsApp Business.
- Mode senyap / Jangan Ganggu dan volume media yang kecil bisa membuat
  suara tidak terdengar.
- Riwayat yang disimpan maksimal 100 pesanan. Yang paling lama dan sudah
  diterima dibuang duluan; pesanan yang masih menunggu dipertahankan.

## Kalau tidak bunyi

Cek satu per satu:

1. Status di aplikasi sudah *"Aktif — siap membaca pesanan"*?
2. Tombol **Coba pesanan** bunyi? Kalau tidak, cek volume media dan mode
   senyap / Jangan Ganggu.
3. Notifikasi WhatsApp Business muncul di layar HP saat chat masuk?
   Kalau tidak muncul, aplikasi juga tidak bisa membacanya.
4. Isi chat mengandung kata kunci yang diatur?
5. Baterai aplikasi sudah diatur ke tanpa batasan?
6. Suara Bahasa Indonesia tersedia? Cek di Pengaturan HP → Bahasa / masukan
   → Text-to-speech. Kalau tidak ada, aplikasi memakai suara bawaan HP.

## Privasi

- Aplikasi hanya membaca notifikasi dari paket `com.whatsapp.w4b`
  (WhatsApp Business).
- Tidak ada izin internet, tidak ada akun, tidak ada server.
- Kata kunci, jeda pengulangan, dan catatan pesanan disimpan lokal di HP
  dan tidak ikut cadangan (*backup*) Android.

## Build sendiri

Butuh JDK 17 dan Gradle 8.9 (sama seperti yang dipakai GitHub Actions),
serta Android SDK dengan platform 35.

```bash
gradle assembleDebug
```

Hasilnya ada di `app/build/outputs/apk/debug/app-debug.apk`.

## Struktur repo

```text
.
├── .github/workflows/build.yml   # Build APK otomatis di GitHub Actions
├── app/
│   ├── build.gradle              # Versi aplikasi dan pengaturan build
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/rannskyy/pesanan/
│       │   ├── MainActivity.java   # Layar utama dan pengaturan
│       │   ├── PesananService.java # Baca notifikasi, suara, pengulangan
│       │   └── Data.java           # Penyimpanan lokal
│       └── res/                    # Ikon, warna, tema, teks
├── docs/icon.svg                 # Gambar ikon untuk README
├── CHANGELOG.md
└── README.md
```

## Versi

- Paket: `com.rannskyy.pesanan`
- Android minimal: 8.0 (API 26)
- Riwayat perubahan: lihat [CHANGELOG.md](CHANGELOG.md)

## Developer

**Rannskyy**
