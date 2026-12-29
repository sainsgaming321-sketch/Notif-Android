package com.rannskyy.pesanan;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

/**
 * Layanan latar depan yang menjaga aplikasi tetap hidup di HP
 * Xiaomi/Poco walaupun aplikasinya ditutup dari layar, supaya
 * pembaca notifikasi WhatsApp Business tetap jalan.
 */
public class JagaService extends Service {

    static void mulai(Context c) {
        try {
            Intent i = new Intent(c, JagaService.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel kanal = new NotificationChannel(
                    "jaga_aktif", "Penjaga pesanan",
                    NotificationManager.IMPORTANCE_MIN);
            kanal.setShowBadge(false);
            nm.createNotificationChannel(kanal);
        }
        Intent buka = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, buka,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, "jaga_aktif")
                : new Notification.Builder(this);
        Notification n = b
                .setContentTitle("Notif Pesanan aktif")
                .setContentText("Menunggu pesanan WhatsApp Business")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(9001, n,
                        android.content.pm.ServiceInfo
                                .FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(9001, n);
            }
        } catch (Exception ignored) {
        }
        PesananService.sambungkanUlang(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
