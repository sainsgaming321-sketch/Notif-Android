package com.rannskyy.pesanan;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Nyalakan penjaga lagi setelah HP restart atau aplikasi diperbarui. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        JagaService.mulai(context);
    }
}
