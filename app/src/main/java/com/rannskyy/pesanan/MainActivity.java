package com.rannskyy.pesanan;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private LinearLayout daftar;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout isi = new LinearLayout(this);
        isi.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * getResources().getDisplayMetrics().density);
        isi.setPadding(p, p, p, p);

        status = teks(isi, "", 16);
        tombol(isi, "Izin akses notifikasi", () ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        teks(isi, "Kata kunci, pisahkan dengan koma. Kosongkan untuk semua chat.", 14);
        EditText kata = kolom(isi, Data.prefs(this).getString("kata", "pesan,order"), InputType.TYPE_CLASS_TEXT);
        teks(isi, "Ulangi suara tiap (detik)", 14);
        EditText jeda = kolom(isi, String.valueOf(Data.prefs(this).getInt("jeda", 10)), InputType.TYPE_CLASS_NUMBER);
        tombol(isi, "Simpan pengaturan", () -> {
            int detik = 10;
            try { detik = Math.max(5, Integer.parseInt(jeda.getText().toString())); }
            catch (NumberFormatException ignored) { }
            Data.prefs(this).edit().putString("kata", kata.getText().toString()).putInt("jeda", detik).apply();
            jeda.setText(String.valueOf(detik));
            pesanSingkat("Tersimpan");
        });
        tombol(isi, "Coba pesanan", () -> {
            if (PesananService.aktif == null) pesanSingkat("Aktifkan izin notifikasi dulu");
            else PesananService.aktif.masuk("coba" + System.currentTimeMillis(), "Uji coba",
                    "Dua nasi goreng, satu es teh");
        });
        daftar = new LinearLayout(this);
        daftar.setOrientation(LinearLayout.VERTICAL);
        isi.addView(daftar);
        teks(isi, "Developer: Rannskyy", 14);

        ScrollView gulir = new ScrollView(this);
        gulir.addView(isi);
        setContentView(gulir);
    }

    @Override protected void onResume() {
        super.onResume();
        PesananService.segarkan = this::tampilkan;
        tampilkan();
    }

    @Override protected void onPause() {
        PesananService.segarkan = null;
        super.onPause();
    }

    private void tampilkan() {
        String izin = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        status.setText(izin != null && izin.contains(getPackageName())
                ? "Izin notifikasi aktif" : "Izin notifikasi belum aktif");
        daftar.removeAllViews();
        JSONArray a = Data.daftar(this);
        for (int i = a.length() - 1; i >= 0; i--) {
            JSONObject o = a.optJSONObject(i);
            teks(daftar, o.optString("dari") + "\n" + o.optString("teks"), 18);
            boolean sudah = o.optBoolean("diterima");
            Button t = tombol(daftar, sudah ? "Sudah diterima" : "Terima", () -> {
                if (PesananService.aktif != null) PesananService.aktif.diterima(o.optString("id"));
                else Data.terima(this, o.optString("id"));
                tampilkan();
            });
            t.setEnabled(!sudah);
        }
    }

    private void pesanSingkat(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private TextView teks(LinearLayout induk, String s, int ukuran) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(ukuran);
        t.setPadding(0, 24, 0, 8);
        induk.addView(t);
        return t;
    }

    private EditText kolom(LinearLayout induk, String s, int jenis) {
        EditText e = new EditText(this);
        e.setInputType(jenis);
        e.setText(s);
        induk.addView(e);
        return e;
    }

    private Button tombol(LinearLayout induk, String s, Runnable aksi) {
        Button t = new Button(this);
        t.setText(s);
        t.setOnClickListener(v -> aksi.run());
        induk.addView(t);
        return t;
    }
}
