# Catatan perubahan

## 1.3.5 — 29 Desember 2026

- Suara bacaan dikembalikan ke suara bawaan HP seperti sebelumnya
  (suara laki-laki), tidak lagi diganti otomatis.

## 1.3.4 — 29 Desember 2026

- Suara bacaan lebih bagus: otomatis memakai suara Bahasa Indonesia
  kualitas tertinggi yang terpasang di HP, dan singkatan chat
  dirapikan sebelum dibacakan.

## 1.3.3 — 29 Desember 2026

- Suara pembuka tidak bunyi dua kali lagi: pengulangan menunggu suara
  pembuka pertama selesai sebelum menjadwalkan berikutnya.

## 1.3.2 — 29 Desember 2026

- Pemindaian notifikasi aktif tiap 3 detik: pesanan tetap terbaca
  walaupun WhatsApp Business sedang terbuka di daftar chat dan belum
  masuk ke chat pelanggan. Pesanan yang sama tidak dicatat dua kali.

## 1.3.1 — 29 Desember 2026

- Jeda suara pembuka diperpanjang jadi 5 detik karena suara notifikasi
  bawaan HP pemilik lama, supaya tidak menumpuk.
- Layanan latar depan penjaga: aplikasi tetap hidup walaupun ditutup
  dari layar, dengan notifikasi kecil "Notif Pesanan aktif", dan
  menyala lagi sendiri setelah HP restart atau aplikasi diperbarui.
  Ini melawan kebiasaan HP Xiaomi/Poco mematikan aplikasi latar.

## 1.3.0 — 29 Desember 2026

- Sambung ulang layanan pembaca kini otomatis tanpa saklar manual:
  aplikasi mematikan-nyalakan komponen layanannya sendiri dari dalam
  dan mengulang percobaan tiap 5 detik selama statusnya belum
  tersambung, jadi setelah update tidak perlu lagi membuka pengaturan
  izin notifikasi.

## 1.2.9 — 29 Desember 2026

- Bekerja sama dengan WhatsApp Business: suara pembuka menunggu suara
  notifikasi bawaan selesai (1,5 detik) supaya tidak bentrok, dan
  penghentian suara saat notifikasi WhatsApp hilang ditunda 15 detik
  serta dibatalkan kalau notifikasi yang sama muncul lagi, supaya
  pesan otomatis WhatsApp Business tidak mematikan suara pesanan.
- Perbaikan layanan pembaca tidak tersambung walau izin notifikasi
  nyala (status terlihat aktif tapi pesanan tidak terbaca dan tombol
  Coba pesanan menolak): aplikasi kini meminta Android menyambungkan
  ulang layanan saat dibuka dan saat layanan terputus, dan status di
  atas hanya bilang aktif kalau layanan benar-benar tersambung.

## 1.2.8 — 29 Desember 2026

- Suara pembuka ciri khas aplikasi kini bawaan langsung dari aplikasi,
  diputar dulu baru isi chat dibacakan. Fitur pilih berkas suara
  sendiri dihapus.

## 1.2.7 — 28 Desember 2026

- Suara pembuka bawaan ciri khas aplikasi: empat nada ceria naik
  diputar sebelum isi chat dibacakan, menggantikan bunyi bel polos.
  Berkas suara pilihan sendiri tetap bisa dipakai dan menggantikannya.

## 1.2.6 — 28 Desember 2026

- Suara pembuka pilihan sendiri: pilih berkas audio dari HP (misalnya
  nada TikTok yang sudah diunduh), suara itu diputar dulu baru isi chat
  dibacakan, termasuk pada pengulangan. Bisa dihapus untuk kembali ke
  bunyi bel.

## 1.2.5 — 28 Desember 2026

- Kunci tanda tangan tetap sekarang disimpan di repo
  (`app/debug.keystore.b64`), menggantikan cara cache GitHub Actions yang
  ternyata bisa berubah antar-build dan membuat update bentrok.
  Sekali ini aplikasi lama (1.2.4 ke bawah) harus dihapus dulu sebelum
  memasang 1.2.5; sesudah itu update bisa ditimpa langsung.

## 1.2.4 — 28 Desember 2026

- Pengulangan suara sekarang berhenti sendiri kalau chat WhatsApp
  Business-nya dibuka dan notifikasinya hilang, tanpa harus menekan
  Terima. Pesanan itu ditandai diterima dan pop-up-nya ikut hilang.
  Pesanan lain yang notifikasinya masih ada tetap diulang.

## 1.2.3 — 28 Desember 2026

- Kata kunci bawaan ditambah sapaan dan menu: kak, mbak, mas, lele.
  Bawaan versi 1.2.2 otomatis diganti; kata kunci yang sudah diubah
  sendiri tidak disentuh.
- Update ini juga membuktikan pemasangan menimpa: sejak 1.2.2 semua
  APK ditandatangani kunci tetap yang sama, jadi update bisa langsung
  ditimpa tanpa hapus aplikasi dan tanpa bentrok paket.

## 1.2.2 — 28 Desember 2026

- Kata kunci bawaan diperluas untuk jualan makanan: pelanggan tidak
  harus menulis "pesan". Chat seperti "bun saya mau nasi uduk ada"
  sekarang terbaca, karena kata kunci bawaannya mencakup mau, beli,
  ada, bun, ayam, penyet, tahu, tempe, ikan, nasi, uduk, berapa,
  harga, antar, kirim, ambil, dan sambal. Pengaturan lama yang masih
  "pesan,order" otomatis diganti; kata kunci yang sudah diubah sendiri
  tidak disentuh. Kosongkan kata kunci untuk membaca semua chat pribadi.

## 1.2.1 — 28 Desember 2026

- Perbaikan: notifikasi sistem WhatsApp Business seperti "Memeriksa
  pesan baru" tidak lagi dianggap pesanan, jadi tidak muncul pop-up dan
  tidak dibacakan. Notifikasi status/cadangan/proses juga diabaikan.
- Kanal notifikasi "Pesanan masuk" dibuat sejak aplikasi dibuka, jadi
  langsung muncul di pengaturan notifikasi HP.
- Chat grup tidak diteruskan: hanya chat pribadi pelanggan yang
  dianggap pesanan.

## 1.2 — 28 Desember 2026

- Notifikasi pop-up pesanan masuk: prioritas tinggi, meluncur dari atas
  layar dan tampil di layar kunci walaupun aplikasi tertutup, lengkap
  dengan isi pesanan, getar, dan tombol **Terima** langsung di
  notifikasinya. Notifikasi tetap tampil sampai pesanan diterima.
- Suara bacaan lebih keras: keluar lewat jalur alarm dengan volume
  maksimal, didahului bunyi bel pendek (bisa dimatikan).
- Pengaturan suara baru: pilihan suara Bahasa Indonesia yang tersedia
  di HP, nada suara, kecepatan bicara, saklar suara keras jalur alarm,
  saklar bunyi bel, dan tombol **Coba suara**.
- Tombol **Izin notifikasi pop-up** di kartu izin, dan aplikasi meminta
  izin menampilkan notifikasi saat pertama dibuka (Android 13+).

## 1.1 — 28 Desember 2026

- Ikon aplikasi baru: gelembung chat hijau dengan lencana oranye,
  termasuk ikon adaptif Android.
- Tampilan baru: header hijau dengan status izin yang jelas, kartu
  pengaturan, kartu pesanan dengan jam masuk dan label
  MENUNGGU/DITERIMA, tombol Terima yang besar, dan tampilan kosong
  saat belum ada pesanan.
- Tombol **Baterai** untuk membuka pengaturan baterai langsung dari
  aplikasi.
- Tombol hapus riwayat pesanan yang sudah diterima.
- Pesanan sekarang menyimpan jam masuknya.
- Perbaikan:
  - Riwayat yang penuh tidak lagi membuang pesanan yang masih menunggu.
  - Pesan panjang memakai teks lengkap dari notifikasi.
  - Nama pengirim di chat grup ikut terbaca.
  - Kalau masih ada pesanan lain setelah satu diterima, suara pesanan
    berikutnya langsung diulang tanpa menunggu jeda penuh.
  - Panggilan WhatsApp tidak dianggap pesanan.
  - Kalau suara Bahasa Indonesia tidak ada di HP, memakai suara bawaan HP.
- README ditulis lengkap: cara unduh APK, pemasangan, pengaturan awal,
  batasan, privasi, dan pemecahan masalah.
- Repo dirapikan: `.gitignore`, folder `res/` untuk ikon/warna/tema/teks,
  dan catatan perubahan ini.

## 1.0 — Desember 2026

- Versi pertama. Membaca notifikasi WhatsApp Business, membacakan
  pesanan yang mengandung kata kunci `pesan`/`order`, mencatatnya,
  dan mengulang suara tiap 10 detik sampai diterima.
- Build APK otomatis lewat GitHub Actions.
