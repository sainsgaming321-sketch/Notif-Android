package com.rannskyy.pesanan;

import android.app.Notification;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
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
    /** Dipanggil saat daftar pesanan berubah, supaya layar ikut segar. */
    static Runnable segarkan;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextToSpeech suara;
    private boolean siap;
    private PowerManager.WakeLock kunci;
    private ToneGenerator bel;
    private MediaPlayer pembuka;
    private String namaSuaraTerpasang;

    private final Runnable ulang = new Runnable() {
        @Override
        public void run() {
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
        try {
            bel = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
        } catch (RuntimeException ignored) {
            bel = null;
        }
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
        super.onListenerDisconnected();
    }

    @Override
    public void onDestroy() {
        if (aktif == this) aktif = null;
        handler.removeCallbacks(ulang);
        handler.removeCallbacks(bacakan);
        if (kunci != null && kunci.isHeld()) kunci.release();
        hentikanPembuka();
        if (bel != null) bel.release();
        if (suara != null) suara.shutdown();
        super.onDestroy();
    }

    /**
     * Putar suara pembuka pilihan pengguna (kalau ada), lalu jalankan
     * bacaan setelahnya. Tanpa suara pembuka, bunyikan bel seperti biasa.
     */
    private void bunyikanPembuka(Runnable sesudah) {
        java.io.File berkas = Data.berkasPembuka(this);
        if (!berkas.exists() || berkas.length() == 0) {
            bunyikanCiriKhas();
            handler.postDelayed(sesudah, 1050L);
            return;
        }
        hentikanPembuka();
        try {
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
            bunyikanCiriKhas();
            handler.postDelayed(sesudah, 1050L);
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
     * Suara pembuka bawaan ciri khas aplikasi: empat nada ceria naik
     * (mi-sol-la-mi tinggi) dibuat langsung dari kode, diputar lewat
     * jalur alarm sebelum isi chat dibacakan.
     */
    private void bunyikanCiriKhas() {
        if (!Data.prefs(this).getBoolean("bel", true)) return;
        final double[] nada = {659.25, 783.99, 880.00, 1318.51};
        final int laju = 44100;
        final int perNada = laju / 5; // 200 ms per nada
        new Thread(() -> {
            AudioTrack trek = null;
            try {
                short[] sampel = new short[perNada * nada.length];
                for (int i = 0; i < sampel.length; i++) {
                    double f = nada[i / perNada];
                    double t = (i % perNada) / (double) laju;
                    double redup = 1.0 - 0.6 * (i % perNada) / (double) perNada;
                    double nilai = Math.sin(2 * Math.PI * f * t)
                            + 0.35 * Math.sin(4 * Math.PI * f * t);
                    sampel[i] = (short) (nilai / 1.35 * redup * 30000);
                }
                trek = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(
                                        AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setSampleRate(laju)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(sampel.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                trek.write(sampel, 0, sampel.length);
                trek.play();
                Thread.sleep(900);
            } catch (Exception ignored) {
                if (bel != null) {
                    try {
                        bel.startTone(ToneGenerator.TONE_PROP_BEEP, 400);
                    } catch (RuntimeException ignored2) {
                    }
                }
            } finally {
                if (trek != null) {
                    try {
                        trek.stop();
                    } catch (Exception ignored) {
                    }
                    trek.release();
                }
            }
        }).start();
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
        suara.setPitch(p.getInt("nada", 100) / 100f);
        suara.setSpeechRate(p.getInt("kecepatan", 100) / 100f);

        String nama = p.getString("suara_nama", "");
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
        suara.speak("Pesanan baru dari " + dari + ". " + teks,
                TextToSpeech.QUEUE_ADD, params,
                "pesanan-" + System.nanoTime());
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
     * Pesanan baru masuk: catat, tampilkan notifikasi pop-up, bunyikan bel,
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
            bunyikanPembuka(() -> ucapkan(dari, teks));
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

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!PAKET_WHATSAPP_BUSINESS.equals(sbn.getPackageName())) return;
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
     * Pesanan lain yang notifikasinya masih ada tetap diulang.
     */
    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (!PAKET_WHATSAPP_BUSINESS.equals(sbn.getPackageName())) return;
        java.util.List<String> ids = Data.terimaKunci(this, sbn.getKey());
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
