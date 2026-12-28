package com.rannskyy.pesanan;

import android.app.Notification;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Membaca notifikasi WhatsApp Business, lalu membacakan pesanan yang
 * cocok dengan kata kunci memakai suara (TextToSpeech). Suara diulang
 * terus sampai pesanan ditandai diterima di aplikasi.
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

    private final Runnable ulang = new Runnable() {
        @Override
        public void run() {
            if (siap && suara != null && !suara.isSpeaking()) {
                JSONArray a = Data.daftar(PesananService.this);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.optJSONObject(i);
                    if (o != null && !o.optBoolean("diterima")) {
                        ucapkan(o.optString("dari"), o.optString("teks"));
                    }
                }
            }
            jadwalkan();
        }
    };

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
        if (kunci != null && kunci.isHeld()) kunci.release();
        if (suara != null) suara.shutdown();
        super.onDestroy();
    }

    private void ucapkan(String dari, String teks) {
        if (suara == null) return;
        suara.speak("Pesanan baru dari " + dari + ". " + teks,
                TextToSpeech.QUEUE_ADD, null,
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

    /** Pesanan baru masuk: catat, bacakan sekarang juga, lalu ulangi berkala. */
    void masuk(String id, String dari, String teks, long waktu) {
        if (!Data.tambah(this, id, dari, teks, waktu)) return;
        if (siap) ucapkan(dari, teks);
        jadwalkan();
        if (segarkan != null) segarkan.run();
    }

    void diterima(String id) {
        Data.terima(this, id);
        if (suara != null) suara.stop();
        handler.removeCallbacks(ulang);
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

        Bundle x = n.extras;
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
                // Chat grup: judulnya nama grup, tambahkan nama pengirimnya.
                dari = dari + " • " + pengirim;
            }
        }

        if (dari == null || teks == null) return;
        String isiTeks = teks.toString().trim();
        if (isiTeks.isEmpty() || !cocok(isiTeks)) return;
        masuk(dari + "|" + waktu + "|" + isiTeks, dari.toString(), isiTeks, waktu);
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

    private boolean cocok(String teks) {
        String kata = Data.prefs(this).getString("kata", "pesan,order");
        if (kata == null || kata.trim().isEmpty()) return true;
        String isi = teks.toLowerCase(Locale.ROOT);
        for (String k : kata.toLowerCase(Locale.ROOT).split(",")) {
            String kunciKata = k.trim();
            if (!kunciKata.isEmpty() && isi.contains(kunciKata)) return true;
        }
        return false;
    }
}
