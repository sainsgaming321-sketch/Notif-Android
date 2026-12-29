package com.rannskyy.pesanan;

import android.app.Notification;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Membaca notifikasi WhatsApp Business, menampilkan notifikasi pop-up,
 * lalu membacakan pesanan yang cocok dengan kata kunci memakai suara
 * (TextToSpeech) lewat jalur alarm supaya lebih keras. Suara diulang
 * terus sampai pesanan ditandai diterima.
 */
public class PesananService extends NotificationListenerService {

    private static final String PAKET_WHATSAPP_BUSINESS = "com.whatsapp.w4b";

    /** Layanan yang sedang jalan, dipakai layar utama untuk tombol tes/terima. */
    static PesananService aktif;
    /** Benar hanya saat layanan benar-benar tersambung ke Android. */
    static boolean terhubung;
    /** Penghentian tertunda per kunci notifikasi WhatsApp. */
    private final java.util.Map<String, Runnable> hentiTertunda =
            new java.util.HashMap<>();

    /**
     * Minta Android menyambungkan ulang layanan pembaca. Dipakai saat
     * izinnya nyala tapi layanannya belum tersambung (sering terjadi
     * setelah update aplikasi atau di HP Xiaomi/Poco).
     */
    static void sambungkanUlang(android.content.Context c) {
        try {
            android.content.ComponentName komponen =
                    new android.content.ComponentName(c, PesananService.class);
            // Matikan-nyalakan komponen layanan dari dalam aplikasi:
            // ini memaksa Android menyambungkan ulang pembaca
            // notifikasi, sama seperti mematikan-nyalakan saklarnya
            // manual di pengaturan (yang repot kalau harus tiap update).
            android.content.pm.PackageManager pm = c.getPackageManager();
            pm.setComponentEnabledSetting(komponen,
                    android.content.pm.PackageManager
                            .COMPONENT_ENABLED_STATE_DISABLED,
                    android.content.pm.PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(komponen,
                    android.content.pm.PackageManager
                            .COMPONENT_ENABLED_STATE_ENABLED,
                    android.content.pm.PackageManager.DONT_KILL_APP);
            requestRebind(komponen);
        } catch (Exception ignored) {
        }
    }
    /** Dipanggil saat daftar pesanan berubah, supaya layar ikut segar. */
    static Runnable segarkan;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextToSpeech suara;
    private boolean siap;
    private PowerManager.WakeLock kunci;
    private MediaPlayer pembuka;
    private String namaSuaraTerpasang;

    private final Runnable ulang = new Runnable() {
        @Override
        public void run() {
            // Suara pembuka pertama masih bunyi (jeda 5 detik + durasi
            // sekitar 6 detik melewati jadwal ulang 10 detik): tunggu
            // sebentar, jangan bunyikan pembuka kedua.
            if (pembuka != null) {
                try {
                    if (pembuka.isPlaying()) {
                        handler.postDelayed(this, 3000L);
                        return;
                    }
                } catch (Exception ignored) {
                }
            }
            if (siap && suara != null && !suara.isSpeaking() && adaMenunggu()) {
                bunyikanPembuka(bacakan);
            }
            jadwalkan();
        }
    };

    private final Runnable bacakan = this::bacakanMenunggu;

    private void bacakanMenunggu() {
        if (!siap || suara == null || suara.isSpeaking()) return;
        JSONArray a = Data.daftar(this);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !o.optBoolean("diterima")) {
                ucapkan(o.optString("dari"), o.optString("teks"));
            }
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        aktif = this;
        kunci = ((PowerManager) getSystemService(POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pesanan:suara");
        kunci.setReferenceCounted(false);
        suara = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || suara == null) return;
            int hasil = suara.setLanguage(new Locale("id", "ID"));
            if (hasil == TextToSpeech.LANG_MISSING_DATA
                    || hasil == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Suara Bahasa Indonesia tidak ada di HP ini, pakai bawaan HP.
                suara.setLanguage(Locale.getDefault());
            }
            siap = true;
            // Kalau masih ada pesanan menunggu dari sebelum aplikasi
            // ditutup, langsung bacakan lagi.
            handler.removeCallbacks(ulang);
            handler.post(ulang);
        });
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        aktif = this;
        terhubung = true;
        handler.removeCallbacks(pindai);
        handler.postDelayed(pindai, 2000L);
        if (segarkan != null) segarkan.run();
        // Tampilkan lagi pop-up pesanan yang masih menunggu, misalnya
        // setelah HP atau layanan notifikasi baru menyala lagi.
        JSONArray a = Data.daftar(this);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !o.optBoolean("diterima")) {
                NotifikasiPesanan.tampilkan(this, o.optString("id"),
                        o.optString("dari"), o.optString("teks"));
            }
        }
    }

    @Override
    public void onListenerDisconnected() {
        if (aktif == this) aktif = null;
        terhubung = false;
        handler.removeCallbacks(pindai);
        super.onListenerDisconnected();
        // Minta disambungkan lagi supaya tidak mati diam-diam.
        sambungkanUlang(this);
    }

    @Override
    public void onDestroy() {
        if (aktif == this) aktif = null;
        terhubung = false;
        handler.removeCallbacks(ulang);
        handler.removeCallbacks(bacakan);
        if (kunci != null && kunci.isHeld()) kunci.release();
        hentikanPembuka();
        if (suara != null) suara.shutdown();
        super.onDestroy();
    }

    /**
     * Putar suara pembuka bawaan ciri khas aplikasi, lalu jalankan
     * bacaan setelahnya. Audionya tersimpan di assets sebagai teks
     * base64 dan diuraikan sekali ke penyimpanan aplikasi.
     */
    private void bunyikanPembuka(Runnable sesudah) {
        if (!Data.prefs(this).getBoolean("bel", true)) {
            sesudah.run();
            return;
        }
        hentikanPembuka();
        try {
            java.io.File berkas = new java.io.File(getFilesDir(),
                    "suara-pembuka.mp3");
            if (!berkas.exists() || berkas.length() == 0) {
                StringBuilder teks = new StringBuilder();
                try (java.io.BufferedReader baca = new java.io.BufferedReader(
                        new java.io.InputStreamReader(
                                getAssets().open("suara_pembuka.b64")))) {
                    String baris;
                    while ((baris = baca.readLine()) != null) {
                        teks.append(baris.trim());
                    }
                }
                byte[] audio = android.util.Base64.decode(
                        teks.toString(), android.util.Base64.DEFAULT);
                try (java.io.FileOutputStream keluar =
                             new java.io.FileOutputStream(berkas)) {
                    keluar.write(audio);
                }
            }
            pembuka = new MediaPlayer();
            pembuka.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            pembuka.setDataSource(berkas.getAbsolutePath());
            pembuka.setVolume(1.0f, 1.0f);
            pembuka.setOnCompletionListener(mp -> {
                hentikanPembuka();
                sesudah.run();
            });
            pembuka.setOnErrorListener((mp, what, extra) -> {
                hentikanPembuka();
                sesudah.run();
                return true;
            });
            pembuka.prepare();
            pembuka.start();
        } catch (Exception e) {
            hentikanPembuka();
            sesudah.run();
        }
    }

    private void hentikanPembuka() {
        if (pembuka != null) {
            try {
                pembuka.stop();
            } catch (Exception ignored) {
            }
            pembuka.release();
            pembuka = null;
        }
    }

    /**
     * Terapkan pilihan suara, nada, kecepatan, dan jalur suara dari
     * pengaturan. Jalur alarm membuat bacaan tetap keras walaupun
     * volume media HP kecil.
     */
    private void terapkanPengaturanSuara() {
        if (suara == null) return;
        SharedPreferences p = Data.prefs(this);
        boolean keras = p.getBoolean("suara_keras", true);
        suara.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(keras ? AudioAttributes.USAGE_ALARM
                        : AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        int nada = p.getInt("nada", 100);
        // Nada bawaan diturunkan sedikit supaya tidak terdengar cempreng.
        suara.setPitch((nada == 100 ? 88 : nada) / 100f);
        suara.setSpeechRate(p.getInt("kecepatan", 100) / 100f);

        String nama = p.getString("suara_nama", "");
        if ((nama == null || nama.isEmpty())
                && !"terbaik".equals(namaSuaraTerpasang)) {
            // Bawaan HP sering memakai suara kualitas rendah. Pilih
            // suara Bahasa Indonesia kualitas tertinggi yang terpasang.
            try {
                Voice terbaik = null;
                if (suara.getVoices() != null) {
                    for (Voice v : suara.getVoices()) {
                        if (v.getLocale() == null
                                || !"id".equals(v.getLocale().getLanguage())) {
                            continue;
                        }
                        // Utamakan suara laki-laki bila mesin suara
                        // menandainya, baru kualitas tertinggi.
                        boolean pria = v.getFeatures() != null
                                && v.getFeatures().contains("male")
                                && !v.getFeatures().contains("female");
                        boolean priaTerbaik = terbaik != null
                                && terbaik.getFeatures() != null
                                && terbaik.getFeatures().contains("male")
                                && !terbaik.getFeatures().contains("female");
                        if (terbaik == null
                                || (pria && !priaTerbaik)
                                || (pria == priaTerbaik
                                && v.getQuality() > terbaik.getQuality())) {
                            terbaik = v;
                        }
                    }
                }
                if (terbaik != null
                        && suara.setVoice(terbaik) == TextToSpeech.SUCCESS) {
                    namaSuaraTerpasang = "terbaik";
                }
            } catch (Exception ignored) {
            }
        }
        if (nama != null && !nama.isEmpty() && !nama.equals(namaSuaraTerpasang)) {
            try {
                if (suara.getVoices() != null) {
                    for (Voice v : suara.getVoices()) {
                        if (nama.equals(v.getName())) {
                            if (suara.setVoice(v) == TextToSpeech.SUCCESS) {
                                namaSuaraTerpasang = nama;
                            }
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
                // Suara pilihan tidak tersedia lagi, pakai yang sekarang.
            }
        }
    }

    private void ucapkan(String dari, String teks) {
        if (suara == null) return;
        terapkanPengaturanSuara();
        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
        suara.speak("Pesanan baru dari " + dari + ". " + rapikan(teks),
                TextToSpeech.QUEUE_ADD, params,
                "pesanan-" + System.nanoTime());
    }

    /** Rapikan singkatan chat supaya dibaca lebih alami. */
    private String rapikan(String teks) {
        if (teks == null) return "";
        return teks.replaceAll("(?i)\\bbun\\b", "Bunda")
                .replaceAll("(?i)\\bkak\\b", "Kakak")
                .replaceAll("(?i)\\bga\\b", "tidak")
                .replaceAll("(?i)\\bgak\\b", "tidak")
                .replaceAll("(?i)\\bnggak\\b", "tidak")
                .replaceAll("(?i)\\bbrp\\b", "berapa")
                .replaceAll("(?i)\\bpcs\\b", "buah");
    }

    private boolean adaMenunggu() {
        JSONArray a = Data.daftar(this);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !o.optBoolean("diterima")) return true;
        }
        return false;
    }

    /** Atur pengulangan berikutnya, atau lepas wake lock kalau sudah beres. */
    private void jadwalkan() {
        handler.removeCallbacks(ulang);
        if (adaMenunggu()) {
            if (kunci != null) kunci.acquire(60 * 60 * 1000L);
            long jedaMs = Data.prefs(this).getInt("jeda", 10) * 1000L;
            handler.postDelayed(ulang, jedaMs);
        } else if (kunci != null && kunci.isHeld()) {
            kunci.release();
        }
    }

    /**
     * Pesanan baru masuk: catat, tampilkan notifikasi pop-up, bunyikan suara pembuka,
     * bacakan sekarang juga, lalu ulangi berkala sampai diterima.
     */
    void masuk(String id, String dari, String teks, long waktu) {
        masuk(id, dari, teks, waktu, null);
    }

    void masuk(String id, String dari, String teks, long waktu,
               String kunciNotif) {
        if (!Data.tambah(this, id, dari, teks, waktu, kunciNotif)) return;
        NotifikasiPesanan.tampilkan(this, id, dari, teks);
        if (siap && suara != null && !suara.isSpeaking()) {
            // Tunggu suara notifikasi bawaan WhatsApp selesai dulu
            // supaya tidak bentrok/tumpang tindih dengan suara kita.
            handler.postDelayed(
                    () -> bunyikanPembuka(() -> ucapkan(dari, teks)), 5000L);
        }
        jadwalkan();
        if (segarkan != null) segarkan.run();
    }

    void diterima(String id) {
        Data.terima(this, id);
        NotifikasiPesanan.batalkan(this, id);
        hentikanPembuka();
        if (suara != null) suara.stop();
        handler.removeCallbacks(ulang);
        handler.removeCallbacks(bacakan);
        if (adaMenunggu()) {
            // Masih ada pesanan lain: bacakan lagi sebentar lagi,
            // jangan menunggu jeda penuh.
            handler.postDelayed(ulang, 1000L);
        } else {
            jadwalkan();
        }
        if (segarkan != null) segarkan.run();
    }

    /** Pindai notifikasi yang sedang aktif, untuk pesan yang masuk
     *  saat WhatsApp Business terbuka di daftar chat sehingga
     *  pemberitahuan barunya tidak sempat terkirim ke pendengar. */
    private final Runnable pindai = new Runnable() {
        @Override
        public void run() {
            try {
                StatusBarNotification[] aktifNotif = getActiveNotifications();
                if (aktifNotif != null) {
                    for (StatusBarNotification sbn : aktifNotif) proses(sbn);
                }
            } catch (Exception ignored) {
            }
            handler.postDelayed(this, 3000L);
        }
    };

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        proses(sbn);
    }

    private void proses(StatusBarNotification sbn) {
        if (!PAKET_WHATSAPP_BUSINESS.equals(sbn.getPackageName())) return;
        // Notifikasi yang sama muncul lagi (misalnya setelah pesan
        // otomatis WhatsApp Business): batalkan penghentian tertunda.
        Runnable tertunda = hentiTertunda.remove(sbn.getKey());
        if (tertunda != null) handler.removeCallbacks(tertunda);
        Notification n = sbn.getNotification();
        if (n == null) return;
        // Ringkasan grup ("3 pesan baru") dan panggilan bukan pesanan.
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        if (Notification.CATEGORY_CALL.equals(n.category)) return;
        // Notifikasi status yang terus tampil ("Memeriksa pesan baru",
        // cadangan, dan sejenisnya) bukan pesanan.
        if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;
        if (Notification.CATEGORY_STATUS.equals(n.category)
                || Notification.CATEGORY_SERVICE.equals(n.category)
                || Notification.CATEGORY_PROGRESS.equals(n.category)) return;

        Bundle x = n.extras;
        // Chat grup tidak diteruskan, hanya chat pribadi pelanggan.
        if (x.getBoolean("android.isGroupConversation", false)) return;
        if (x.getCharSequence("android.conversationTitle") != null) return;
        CharSequence dari = x.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence teks = x.getCharSequence(Notification.EXTRA_TEXT);
        // Pesan panjang sering terpotong di EXTRA_TEXT, teks utuhnya di sini.
        CharSequence teksPanjang = x.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (teksPanjang != null
                && (teks == null || teksPanjang.length() > teks.length())) {
            teks = teksPanjang;
        }
        long waktu = n.when != 0 ? n.when : sbn.getPostTime();

        Parcelable[] pesan = x.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (pesan != null && pesan.length > 0
                && pesan[pesan.length - 1] instanceof Bundle) {
            Bundle m = (Bundle) pesan[pesan.length - 1];
            // Tanpa pengirim berarti balasan kita sendiri, bukan pesanan.
            if (m.get("sender") == null && m.get("sender_person") == null) return;
            CharSequence isi = m.getCharSequence("text");
            if (isi != null) teks = isi;
            waktu = m.getLong("time", waktu);
            String pengirim = namaPengirim(m);
            if (pengirim != null && dari != null
                    && !pengirim.equalsIgnoreCase(dari.toString())) {
                // Nama pengirim beda dari judul berarti chat grup
                // (judulnya nama grup): tidak diteruskan.
                return;
            }
        }

        if (dari == null || teks == null) return;
        String isiTeks = teks.toString().trim();
        if (isiTeks.isEmpty() || notifikasiSistem(dari.toString(), isiTeks)) return;
        if (!cocok(isiTeks)) return;
        masuk(dari + "|" + waktu + "|" + isiTeks, dari.toString(), isiTeks,
                waktu, sbn.getKey());
    }

    /**
     * Notifikasi WhatsApp Business hilang, misalnya chatnya dibuka atau
     * notifikasinya digeser: pesanan dari notifikasi itu dianggap sudah
     * dilihat, jadi pengulangan suara berhenti dan tidak diulang lagi.
     * Penghentiannya ditunda 15 detik dan dibatalkan kalau notifikasi
     * yang sama muncul lagi, supaya pesan otomatis WhatsApp Business
     * yang membuat notifikasi hilang-muncul tidak mematikan suara
     * pesanan yang belum dilihat.
     */
    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (!PAKET_WHATSAPP_BUSINESS.equals(sbn.getPackageName())) return;
        String kunci = sbn.getKey();
        Runnable lama = hentiTertunda.remove(kunci);
        if (lama != null) handler.removeCallbacks(lama);
        Runnable henti = () -> {
            hentiTertunda.remove(kunci);
            java.util.List<String> ids = Data.terimaKunci(this, kunci);
            if (ids.isEmpty()) return;
            for (String id : ids) NotifikasiPesanan.batalkan(this, id);
            hentikanPembuka();
            if (suara != null) suara.stop();
            handler.removeCallbacks(ulang);
            handler.removeCallbacks(bacakan);
            if (adaMenunggu()) {
                handler.postDelayed(ulang, 1000L);
            } else {
                jadwalkan();
            }
            if (segarkan != null) segarkan.run();
        };
        hentiTertunda.put(kunci, henti);
        handler.postDelayed(henti, 15000L);
    }

    /** Nama pengirim dari notifikasi gaya percakapan, kalau ada. */
    private String namaPengirim(Bundle m) {
        CharSequence sender = m.getCharSequence("sender");
        if (sender != null && sender.length() > 0) return sender.toString();
        Object person = m.get("sender_person");
        if (person != null) {
            try {
                // android.app.Person baru ada di Android 9+, jadi dibaca
                // lewat reflection supaya aman di Android 8 (minSdk 26).
                Object nama = person.getClass().getMethod("getName").invoke(person);
                if (nama != null && nama.toString().length() > 0) {
                    return nama.toString();
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * Notifikasi bawaan WhatsApp Business sendiri, bukan chat pelanggan.
     * Contohnya "Memeriksa pesan baru" — mengandung kata "pesan", jadi
     * tanpa saringan ini ikut terbaca sebagai pesanan.
     */
    private boolean notifikasiSistem(String dari, String teks) {
        String isi = teks.toLowerCase(Locale.ROOT);
        if (isi.contains("memeriksa pesan baru")
                || isi.contains("checking for new messages")
                || isi.contains("mencadangkan pesan")
                || isi.contains("backing up messages")
                || isi.contains("menunggu wi-fi")
                || isi.contains("waiting for wi-fi")
                || isi.contains("memulihkan media")
                || isi.contains("restoring media")) {
            return true;
        }
        // Judul "WhatsApp Business" dipakai notifikasi sistem, bukan nama
        // pelanggan yang mengirim chat.
        return dari.equalsIgnoreCase("WhatsApp Business")
                || dari.equalsIgnoreCase("WhatsApp");
    }

    private boolean cocok(String teks) {
        String kata = Data.kataKunci(this);
        if (kata == null || kata.trim().isEmpty()) return true;
        String isi = teks.toLowerCase(Locale.ROOT);
        for (String k : kata.toLowerCase(Locale.ROOT).split(",")) {
            String kunciKata = k.trim();
            if (!kunciKata.isEmpty() && isi.contains(kunciKata)) return true;
        }
        return false;
    }
}
