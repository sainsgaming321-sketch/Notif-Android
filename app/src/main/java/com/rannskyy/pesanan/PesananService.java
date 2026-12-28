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

public class PesananService extends NotificationListenerService {
    static PesananService aktif;
    static Runnable segarkan;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextToSpeech suara;
    private boolean siap;
    private PowerManager.WakeLock kunci;

    private final Runnable ulang = new Runnable() {
        @Override public void run() {
            if (siap && !suara.isSpeaking()) {
                JSONArray a = Data.daftar(PesananService.this);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.optJSONObject(i);
                    if (!o.optBoolean("diterima")) ucapkan(o.optString("dari"), o.optString("teks"));
                }
            }
            jadwalkan();
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        aktif = this;
        kunci = ((PowerManager) getSystemService(POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pesanan:suara");
        kunci.setReferenceCounted(false);
        suara = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                suara.setLanguage(new Locale("id", "ID"));
                siap = true;
                handler.removeCallbacks(ulang);
                handler.post(ulang);
            }
        });
    }

    @Override public void onDestroy() {
        aktif = null;
        handler.removeCallbacks(ulang);
        if (kunci.isHeld()) kunci.release();
        suara.shutdown();
        super.onDestroy();
    }

    private void ucapkan(String dari, String teks) {
        suara.speak("Pesanan baru dari " + dari + ". " + teks, TextToSpeech.QUEUE_ADD, null, dari + teks);
    }

    private boolean adaMenunggu() {
        JSONArray a = Data.daftar(this);
        for (int i = 0; i < a.length(); i++)
            if (!a.optJSONObject(i).optBoolean("diterima")) return true;
        return false;
    }

    private void jadwalkan() {
        handler.removeCallbacks(ulang);
        if (adaMenunggu()) {
            kunci.acquire(60 * 60 * 1000L);
            handler.postDelayed(ulang, Data.prefs(this).getInt("jeda", 10) * 1000L);
        } else if (kunci.isHeld()) {
            kunci.release();
        }
    }

    void masuk(String id, String dari, String teks) {
        if (!Data.tambah(this, id, dari, teks)) return;
        if (siap) ucapkan(dari, teks);
        jadwalkan();
        if (segarkan != null) segarkan.run();
    }

    void diterima(String id) {
        Data.terima(this, id);
        suara.stop();
        jadwalkan();
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (!sbn.getPackageName().equals("com.whatsapp.w4b")) return;
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        Bundle x = n.extras;
        CharSequence dari = x.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence teks = x.getCharSequence(Notification.EXTRA_TEXT);
        long waktu = n.when;
        Parcelable[] pesan = x.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (pesan != null && pesan.length > 0) {
            Bundle m = (Bundle) pesan[pesan.length - 1];
            // tanpa pengirim berarti balasan kita sendiri
            if (m.get("sender") == null && m.get("sender_person") == null) return;
            teks = m.getCharSequence("text");
            waktu = m.getLong("time", waktu);
        }
        if (dari == null || teks == null || !cocok(teks.toString())) return;
        masuk(dari + "|" + waktu + "|" + teks, dari.toString(), teks.toString());
    }

    private boolean cocok(String teks) {
        String kata = Data.prefs(this).getString("kata", "pesan,order");
        if (kata.trim().isEmpty()) return true;
        for (String k : kata.toLowerCase().split(",")) {
            if (!k.trim().isEmpty() && teks.toLowerCase().contains(k.trim())) return true;
        }
        return false;
    }
}
