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
sampai pesanan ditandai **Terima** di aplikasi, atau sampai chat WhatsApp
Business-nya dibuka dan notifikasinya hilang — setelah itu pengulangan
berhenti dan tidak diulang lagi. Jadi pesanan tidak gampang terlewat saat
HP tidak dipegang.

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
3. Aplikasi menampilkan notifikasi pop-up prioritas tinggi yang meluncur
   dari atas layar dan tampil di layar kunci, walaupun aplikasi sedang
   tertutup. Di notifikasinya ada tombol **Terima**.
4. Ada bunyi bel pendek, lalu pesanan dibacakan lewat jalur alarm supaya
   lebih keras: *"Pesanan baru dari [nama]. [isi chat]"*.
5. Suara diulang tiap 10 detik (bisa diubah) sampai tombol **Terima**
   ditekan, baik di notifikasi pop-up maupun di aplikasi.
6. Pesanan yang sudah diterima tetap tersimpan sebagai riwayat dan bisa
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
6. Update bisa langsung ditimpa di atas versi lama, karena kunci tanda
   tangan tetap disimpan di repo (`app/debug.keystore.b64`) dan dipakai di
   setiap build. Jangan hapus atau ganti file kunci itu, nanti update
   bentrok lagi. Kalau versi yang terpasang lebih lama dari 1.2.5,
   hapus dulu aplikasi yang lama sekali, baru pasang 1.2.5; sesudah itu
   update berikutnya bisa ditimpa langsung. Catatan pesanan lama ikut
   terhapus saat aplikasi dihapus.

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
3. Izinkan aplikasi menampilkan notifikasi saat diminta, atau tekan
   **Izin notifikasi pop-up** lalu aktifkan notifikasi Notif Pesanan.
   Tanpa izin ini pop-up pesanan tidak akan muncul.
4. Tekan **Baterai**, cari Notif Pesanan, lalu atur ke **Tanpa batasan**
   (nama menunya bisa berbeda tiap merek HP). Ini penting supaya HP tidak
   mematikan suara pengulangan saat layar mati.
5. Naikkan **volume alarm**, karena suara pesanan keluar lewat jalur alarm
   supaya tetap keras walaupun volume media kecil.
6. Tekan **Coba pesanan**. Notifikasi pop-up harus muncul, terdengar bel
   lalu suara *"Pesanan baru dari Uji coba. Dua nasi goreng, satu es teh"*
   dan berulang. Tekan **Terima** di notifikasi atau di aplikasi untuk
   menghentikannya.
7. Tes sungguhan: dari HP lain, kirim chat ke nomor toko yang mengandung
   kata `pesan` atau `order`, misalnya *"Kak, mau pesan 2 ayam geprek"*.

## Pengaturan di aplikasi

| Pengaturan | Bawaan | Keterangan |
| --- | --- | --- |
| Kata kunci pesanan | `mau,pesan,order,beli,ada,bun,kak,mbak,mas,ayam,penyet,tahu,tempe,ikan,lele,nasi,uduk,berapa,harga,antar,kirim,ambil,sambal` | Pisahkan dengan koma. Chat yang mengandung salah satu kata ini dianggap pesanan, jadi pelanggan tidak harus menulis "pesan" — misalnya "bun saya mau nasi uduk ada" tetap terbaca. Kosongkan untuk membaca semua chat pribadi yang masuk. |
| Ulangi suara tiap (detik) | `10` | Jeda pengulangan suara selama pesanan belum diterima. Minimal 5 detik, maksimal 300 detik. |
| Suara bacaan | Bawaan HP | Pilihan suara Bahasa Indonesia yang tersedia di HP. Isi pesanan tetap dibacakan mesin suara HP, bukan suara manusia asli. |
| Nada suara | `100%` | Rendah 50% sampai tinggi 150%. |
| Kecepatan bicara | `100%` | Lambat 70% sampai cepat 150%. |
| Suara keras lewat jalur alarm | Nyala | Bacaan keluar lewat volume alarm dengan volume maksimal. Matikan untuk memakai volume media biasa. |
| Suara pembuka bawaan | Nyala | Empat nada ceria ciri khas aplikasi sebelum pesanan dibacakan, termasuk pada pengulangan. |
| Suara pembuka | Belum ada | Berkas audio pilihan sendiri (misalnya nada TikTok yang sudah diunduh) diputar dulu, baru isi chat dibacakan. Menggantikan suara bawaan selama berkasnya ada; bisa dihapus untuk kembali ke suara bawaan. |

Setelah mengubah, tekan **Simpan pengaturan**.

Catatan: kata kunci dicocokkan sebagai bagian kata, jadi `pesan` juga cocok
dengan kata `pesanan`. Kalau toko sering menerima chat biasa yang mengandung
kata itu, ganti kata kuncinya jadi yang lebih khusus, misalnya `order,checkout`.

## Batasan

- HP harus menyala, online, dan WhatsApp Business harus bisa menerima chat.
- Chat yang sedang dibuka atau dibisukan (*mute*) bisa tidak memunculkan
  notifikasi, jadi tidak terbaca.
- Chat grup tidak diteruskan; hanya chat pribadi yang dianggap pesanan.
- Notifikasi sistem WhatsApp Business (misalnya "Memeriksa pesan baru")
  diabaikan dan tidak dibacakan.
- Isi chat yang sangat panjang bisa terpotong mengikuti isi notifikasi
  WhatsApp.
- Kalau pratinjau pesan di notifikasi WhatsApp dimatikan, isi chat tidak
  ikut terbaca. Nyalakan pratinjau notifikasi di pengaturan WhatsApp Business.
- Mode Jangan Ganggu bisa menahan pop-up dan suara, tergantung pengaturan
  HP. Volume alarm yang kecil juga membuat bacaan pelan.
- Pop-up tidak muncul kalau izin menampilkan notifikasi aplikasi dimatikan,
  atau aplikasi di-*force stop* dari pengaturan HP.
- Riwayat yang disimpan maksimal 100 pesanan. Yang paling lama dan sudah
  diterima dibuang duluan; pesanan yang masih menunggu dipertahankan.

## Kalau tidak bunyi

Cek satu per satu:

1. Status di aplikasi sudah *"Aktif — siap membaca pesanan"*?
2. Tombol **Coba pesanan** memunculkan pop-up dan bunyi? Kalau pop-up
   tidak muncul, cek izin notifikasi pop-up. Kalau tidak bunyi, cek
   volume alarm dan mode Jangan Ganggu.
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
│       │   ├── MainActivity.java       # Layar utama dan pengaturan
│       │   ├── PesananService.java     # Baca notifikasi, suara, pengulangan
│       │   ├── NotifikasiPesanan.java  # Notifikasi pop-up pesanan
│       │   ├── TerimaReceiver.java     # Tombol Terima di notifikasi
│       │   └── Data.java               # Penyimpanan lokal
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
