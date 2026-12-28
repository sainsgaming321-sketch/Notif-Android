package com.rannskyy.pesanan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;

/**
 * Notifikasi pop-up pesanan masuk.
 *
 * Kanalnya berprioritas tinggi, jadi notifikasi meluncur dari atas layar
 * (heads-up) dan tampil di layar kunci seperti notifikasi aplikasi pada
 * umumnya, walaupun aplikasi sedang tertutup. Ada tombol Terima langsung
 * di notifikasinya.
 *
 * Suara notifikasi kanal sengaja dimatikan: bunyi bel dan suara bacaan
 * diatur sendiri oleh PesananService lewat jalur alarm supaya lebih keras
 * dan tidak dobel.
 */
class NotifikasiPesanan {

    private static final String KANAL = "pesanan_masuk_v1";

    static int idNotifikasi(String idPesanan) {
        int id = idPesanan.hashCode() & 0x7fffffff;
        return id == 0 ? 1 : id;
    }

    private static NotificationManager manajer(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    /** Buat kanalnya sejak awal supaya muncul di pengaturan HP. */
    static void siapkan(Context c) {
        buatKanal(c);
    }

    private static void buatKanal(Context c) {
        NotificationManager nm = manajer(c);
        if (nm == null || nm.getNotificationChannel(KANAL) != null) return;
        NotificationChannel kanal = new NotificationChannel(
                KANAL, "Pesanan masuk", NotificationManager.IMPORTANCE_HIGH);
        kanal.setDescription("Pop-up saat pesanan WhatsApp Business masuk");
        kanal.setSound(null, null);
        kanal.enableVibration(true);
        kanal.setVibrationPattern(new long[]{0, 250, 120, 250});
        kanal.enableLights(true);
        kanal.setLightColor(Color.parseColor("#0E9F6E"));
        kanal.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        kanal.setShowBadge(true);
        nm.createNotificationChannel(kanal);
    }

    static void tampilkan(Context c, String id, String dari, String teks) {
        NotificationManager nm = manajer(c);
        if (nm == null) return;
        buatKanal(c);

        Intent buka = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent ketuk = PendingIntent.getActivity(c, idNotifikasi(id), buka,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent terima = new Intent(c, TerimaReceiver.class)
                .setAction(TerimaReceiver.AKSI_TERIMA)
                .putExtra(TerimaReceiver.EXTRA_ID, id);
        PendingIntent tombolTerima = PendingIntent.getBroadcast(c, idNotifikasi(id), terima,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notif = new Notification.Builder(c, KANAL)
                .setSmallIcon(R.drawable.ic_stat_pesanan)
                .setContentTitle("Pesanan baru • " + dari)
                .setContentText(teks)
                .setStyle(new Notification.BigTextStyle().bigText(teks))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVibrate(new long[]{0, 250, 120, 250})
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(ketuk)
                .addAction(new Notification.Action.Builder(
                        null, "Terima", tombolTerima).build())
                // Tetap tampil sampai diterima, tidak bisa digeser hilang.
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(false)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .build();
        nm.notify(idNotifikasi(id), notif);
    }

    static void batalkan(Context c, String id) {
        NotificationManager nm = manajer(c);
        if (nm != null) nm.cancel(idNotifikasi(id));
    }
}
