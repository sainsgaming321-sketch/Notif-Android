# Catatan perubahan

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
