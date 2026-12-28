package com.rannskyy.pesanan;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Menangani tombol Terima di notifikasi pop-up, supaya pesanan bisa
 * diterima dan suara pengulangan berhenti tanpa membuka aplikasi.
 */
public class TerimaReceiver extends BroadcastReceiver {

    static final String AKSI_TERIMA = "com.rannskyy.pesanan.TERIMA";
    static final String EXTRA_ID = "id_pesanan";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !AKSI_TERIMA.equals(intent.getAction())) return;
        String id = intent.getStringExtra(EXTRA_ID);
        if (id == null) return;
        if (PesananService.aktif != null) {
            // Sekalian menghentikan suara dan membatalkan notifikasinya.
            PesananService.aktif.diterima(id);
        } else {
            Data.terima(context, id);
            NotifikasiPesanan.batalkan(context, id);
        }
    }
}
