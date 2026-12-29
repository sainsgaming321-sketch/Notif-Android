package com.rannskyy.pesanan;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Layar utama: status izin, pengaturan kata kunci dan jeda pengulangan,
 * tombol coba, dan daftar pesanan yang masuk.
 * Tampilannya dibuat langsung dari kode, tanpa library tambahan.
 */
public class MainActivity extends Activity {

    private static final int HIJAU_GELAP = Color.parseColor("#063F36");
    private static final int HIJAU = Color.parseColor("#0B7A5C");
    private static final int HIJAU_TERANG = Color.parseColor("#0E9F6E");
    private static final int LATAR = Color.parseColor("#F2F7F4");
    private static final int TEKS = Color.parseColor("#14201B");
    private static final int TEKS_REDUP = Color.parseColor("#5B6B63");
    private static final int ORANYE = Color.parseColor("#F59E0B");
    private static final int ORANYE_GELAP = Color.parseColor("#B45309");
    private static final int PUTIH = Color.WHITE;

    private LinearLayout daftar;
    private TextView status;
    private TextView hitungMenunggu;
    private Button tombolHapusRiwayat;
    private Spinner pilihanSuara;
    private final List<String> namaSuaraPilihan = new ArrayList<>();
    private SeekBar nadaBar;
    private SeekBar kecepatanBar;
    private Switch kerasSwitch;
    private Switch belSwitch;
    private TextToSpeech suaraTes;
    private boolean suaraTesSiap;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout isi = new LinearLayout(this);
        isi.setOrientation(LinearLayout.VERTICAL);
        isi.setPadding(dp(16), dp(16), dp(16), dp(24));
        isi.setBackgroundColor(LATAR);

        buatHeader(isi);
        buatKartuIzin(isi);
        buatKartuPengaturan(isi);

        // Judul daftar pesanan + jumlah yang masih menunggu.
        LinearLayout barisJudul = new LinearLayout(this);
        barisJudul.setOrientation(LinearLayout.HORIZONTAL);
        barisJudul.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lpJudul = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpJudul.topMargin = dp(22);
        barisJudul.setLayoutParams(lpJudul);
        TextView judulDaftar = teks(barisJudul, "Pesanan masuk", 19, TEKS, true);
        judulDaftar.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hitungMenunggu = teks(barisJudul, "", 13, TEKS_REDUP, true);
        isi.addView(barisJudul);

        daftar = new LinearLayout(this);
        daftar.setOrientation(LinearLayout.VERTICAL);
        isi.addView(daftar);

        tombolHapusRiwayat = tombol(isi, "Hapus riwayat yang sudah diterima",
                Color.parseColor("#FDECEC"), Color.parseColor("#B3261E"), () -> {
                    Data.hapusDiterima(this);
                    tampilkan();
                    pesanSingkat("Riwayat yang sudah diterima dihapus");
                });
        beriMarginAtas(tombolHapusRiwayat, 14);

        TextView kaki = teks(isi, "Developer: Rannskyy  •  Versi 1.3.1", 13, TEKS_REDUP, false);
        kaki.setGravity(Gravity.CENTER);
        beriMarginAtas(kaki, 22);

        ScrollView gulir = new ScrollView(this);
        gulir.setBackgroundColor(LATAR);
        gulir.setFillViewport(true);
        gulir.addView(isi);
        setContentView(gulir);

        NotifikasiPesanan.siapkan(this);

        // Izin menampilkan notifikasi pop-up (Android 13+).
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        siapkanSuaraTes();
    }

    @Override
    protected void onDestroy() {
        if (suaraTes != null) suaraTes.shutdown();
        super.onDestroy();
    }

    private void buatHeader(LinearLayout induk) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(20), dp(20), dp(20));
        header.setBackground(latarGradien(HIJAU_GELAP, HIJAU_TERANG, 24));
        header.setElevation(dp(4));
        induk.addView(header);

        teks(header, "Notif Pesanan", 27, PUTIH, true);
        TextView sub = teks(header,
                "Pesanan WhatsApp Business dibacakan jadi suara, "
                        + "diulang sampai kamu menekan Terima.",
                14, Color.parseColor("#D8F3E6"), false);
        beriMarginAtas(sub, 4);

        status = teks(header, "", 14, PUTIH, true);
        status.setPadding(dp(12), dp(7), dp(12), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        status.setLayoutParams(lp);
    }

    private void buatKartuIzin(LinearLayout induk) {
        LinearLayout kartu = kartu(induk);
        teks(kartu, "Izin yang dibutuhkan", 17, TEKS, true);
        TextView ket = teks(kartu,
                "Aktifkan akses notifikasi supaya aplikasi bisa membaca "
                        + "pesanan yang masuk, izinkan aplikasi menampilkan "
                        + "notifikasi pop-up, lalu atur baterai ke tanpa batasan "
                        + "supaya suaranya tidak dimatikan HP.",
                14, TEKS_REDUP, false);
        beriMarginAtas(ket, 4);

        LinearLayout baris = new LinearLayout(this);
        baris.setOrientation(LinearLayout.HORIZONTAL);
        beriMarginAtas(baris, 14);
        kartu.addView(baris);

        Button izin = tombol(baris, "Izin notifikasi", HIJAU, PUTIH, () -> {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (Exception e) {
                pesanSingkat("Tidak bisa membuka pengaturan notifikasi");
            }
        });
        izin.setLayoutParams(new LinearLayout.LayoutParams(0, dp(52), 1f));

        View jarak = new View(this);
        jarak.setLayoutParams(new LinearLayout.LayoutParams(dp(10), 1));
        baris.addView(jarak);

        Button baterai = tombol(baris, "Baterai", Color.parseColor("#E3F2EA"), HIJAU, () -> {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e) {
                Intent detail = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()));
                startActivity(detail);
            }
        });
        baterai.setLayoutParams(new LinearLayout.LayoutParams(0, dp(52), 1f));

        Button popUp = tombol(kartu, "Izin notifikasi pop-up",
                Color.parseColor("#E3F2EA"), HIJAU, () -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                        startActivity(i);
                    } catch (Exception e) {
                        pesanSingkat("Tidak bisa membuka pengaturan notifikasi");
                    }
                });
        beriMarginAtas(popUp, 10);

        Button mulaiOtomatis = tombol(kartu,
                "Mulai otomatis (Xiaomi/Poco)",
                Color.parseColor("#FFF3E0"), ORANYE_GELAP, () -> {
                    // Layar Mulai otomatis khas Xiaomi/Poco: tanpa ini
                    // HP melarang aplikasi menyala sendiri setelah
                    // ditutup, restart, atau diperbarui.
                    try {
                        Intent i = new Intent();
                        i.setComponent(new android.content.ComponentName(
                                "com.miui.securitycenter",
                                "com.miui.permcenter.autostart"
                                        + ".AutoStartManagementActivity"));
                        startActivity(i);
                        pesanSingkat("Nyalakan saklar Notif Pesanan "
                                + "di daftar ini");
                    } catch (Exception e) {
                        try {
                            startActivity(new Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (Exception ignored) {
                        }
                    }
                });
        beriMarginAtas(mulaiOtomatis, 10);
    }

    private void buatKartuPengaturan(LinearLayout induk) {
        LinearLayout kartu = kartu(induk);
        teks(kartu, "Pengaturan", 17, TEKS, true);

        TextView labelKata = teks(kartu, "Kata kunci pesanan", 14, TEKS, true);
        beriMarginAtas(labelKata, 14);
        TextView ketKata = teks(kartu,
                "Pisahkan dengan koma. Kosongkan untuk membaca semua chat.",
                13, TEKS_REDUP, false);
        beriMarginAtas(ketKata, 2);
        EditText kata = kolom(kartu, "Contoh: mau,ayam,nasi",
                Data.kataKunci(this),
                InputType.TYPE_CLASS_TEXT);
        beriMarginAtas(kata, 8);

        TextView labelJeda = teks(kartu, "Ulangi suara tiap (detik)", 14, TEKS, true);
        beriMarginAtas(labelJeda, 16);
        EditText jeda = kolom(kartu, "10",
                String.valueOf(Data.prefs(this).getInt("jeda", 10)),
                InputType.TYPE_CLASS_NUMBER);
        beriMarginAtas(jeda, 8);

        TextView labelSuara = teks(kartu, "Suara bacaan", 14, TEKS, true);
        beriMarginAtas(labelSuara, 16);
        TextView ketSuara = teks(kartu,
                "Pilihan suara Bahasa Indonesia yang tersedia di HP ini.",
                13, TEKS_REDUP, false);
        beriMarginAtas(ketSuara, 2);
        pilihanSuara = new Spinner(this);
        namaSuaraPilihan.clear();
        namaSuaraPilihan.add("");
        pilihanSuara.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                new ArrayList<>(Collections.singletonList("Bawaan HP"))));
        pilihanSuara.setBackground(latarBulat(Color.parseColor("#EEF5F1"), 12));
        pilihanSuara.setPadding(dp(10), dp(8), dp(10), dp(8));
        beriMarginAtas(pilihanSuara, 8);
        kartu.addView(pilihanSuara);

        TextView labelNada = teks(kartu, "", 14, TEKS, true);
        beriMarginAtas(labelNada, 16);
        nadaBar = geser(kartu, 50, 150, Data.prefs(this).getInt("nada", 100),
                nilai -> labelNada.setText("Nada suara: " + nilai + "%"));
        labelNada.setText("Nada suara: " + nadaBar.getProgress() + "%");

        TextView labelKecepatan = teks(kartu, "", 14, TEKS, true);
        beriMarginAtas(labelKecepatan, 12);
        kecepatanBar = geser(kartu, 70, 150,
                Data.prefs(this).getInt("kecepatan", 100),
                nilai -> labelKecepatan.setText("Kecepatan bicara: " + nilai + "%"));
        labelKecepatan.setText("Kecepatan bicara: " + kecepatanBar.getProgress() + "%");

        kerasSwitch = saklar(kartu, "Suara keras lewat jalur alarm",
                Data.prefs(this).getBoolean("suara_keras", true));
        beriMarginAtas(kerasSwitch, 14);
        belSwitch = saklar(kartu, "Suara pembuka bawaan sebelum dibacakan",
                Data.prefs(this).getBoolean("bel", true));
        beriMarginAtas(belSwitch, 6);

        Button simpan = tombol(kartu, "Simpan pengaturan", HIJAU, PUTIH, () -> {
            int detik = 10;
            try {
                detik = Integer.parseInt(jeda.getText().toString().trim());
            } catch (NumberFormatException ignored) {
            }
            detik = Math.max(5, Math.min(300, detik));
            int posisiSuara = pilihanSuara.getSelectedItemPosition();
            String namaSuara = posisiSuara >= 0
                    && posisiSuara < namaSuaraPilihan.size()
                    ? namaSuaraPilihan.get(posisiSuara) : "";
            Data.prefs(this).edit()
                    .putString("kata", kata.getText().toString().trim())
                    .putInt("jeda", detik)
                    .putString("suara_nama", namaSuara)
                    .putInt("nada", nadaBar.getProgress())
                    .putInt("kecepatan", kecepatanBar.getProgress())
                    .putBoolean("suara_keras", kerasSwitch.isChecked())
                    .putBoolean("bel", belSwitch.isChecked())
                    .apply();
            jeda.setText(String.valueOf(detik));
            pesanSingkat("Pengaturan tersimpan");
        });
        beriMarginAtas(simpan, 16);

        Button cobaSuara = tombol(kartu, "Coba suara",
                Color.parseColor("#E3F2EA"), HIJAU, this::cobaSuara);
        beriMarginAtas(cobaSuara, 10);

        Button coba = tombol(kartu, "Coba pesanan", Color.parseColor("#FFF3E0"),
                ORANYE_GELAP, () -> {
                    if (PesananService.aktif == null) {
                        if (izinNotifikasiAktif()) {
                            PesananService.sambungkanUlang(this);
                            pesanSingkat("Layanan belum tersambung, "
                                    + "menyambungkan ulang — coba lagi "
                                    + "beberapa detik");
                        } else {
                            pesanSingkat("Aktifkan izin notifikasi dulu");
                        }
                    } else {
                        long sekarang = System.currentTimeMillis();
                        PesananService.aktif.masuk("coba" + sekarang, "Uji coba",
                                "Dua nasi goreng, satu es teh", sekarang);
                    }
                });
        beriMarginAtas(coba, 10);
    }

    private final android.os.Handler handlerSambung =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable cobaSambung = new Runnable() {
        @Override
        public void run() {
            if (izinNotifikasiAktif() && !PesananService.terhubung) {
                PesananService.sambungkanUlang(MainActivity.this);
                tampilkan();
                handlerSambung.postDelayed(this, 5000L);
            }
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        PesananService.segarkan = this::tampilkan;
        tampilkan();
        JagaService.mulai(this);
        handlerSambung.removeCallbacks(cobaSambung);
        handlerSambung.postDelayed(cobaSambung, 3000L);
    }

    @Override
    protected void onPause() {
        handlerSambung.removeCallbacks(cobaSambung);
        PesananService.segarkan = null;
        super.onPause();
    }

    private void tampilkan() {
        boolean izinAktif = izinNotifikasiAktif();
        boolean siap = izinAktif && PesananService.terhubung;
        if (izinAktif && !PesananService.terhubung) {
            // Izin nyala tapi layanan belum tersambung: sambungkan ulang.
            PesananService.sambungkanUlang(this);
        }
        status.setText(siap
                ? "●  Aktif — siap membaca pesanan"
                : izinAktif
                        ? "●  Izin nyala, layanan menyambungkan ulang…"
                        : "●  Izin notifikasi belum aktif");
        status.setBackground(latarBulat(siap ? PUTIH : ORANYE, 999));
        status.setTextColor(siap ? HIJAU_GELAP : Color.parseColor("#3A2A00"));

        daftar.removeAllViews();
        JSONArray a = Data.daftar(this);
        int menunggu = 0;
        int diterima = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            if (o.optBoolean("diterima")) diterima++;
            else menunggu++;
        }
        hitungMenunggu.setText(menunggu > 0
                ? menunggu + " menunggu"
                : "Tidak ada yang menunggu");
        hitungMenunggu.setTextColor(menunggu > 0 ? ORANYE_GELAP : TEKS_REDUP);

        if (a.length() == 0) {
            LinearLayout kosong = kartu(daftar);
            TextView judul = teks(kosong, "Belum ada pesanan", 17, TEKS, true);
            judul.setGravity(Gravity.CENTER);
            TextView ket = teks(kosong,
                    "Pesanan dari WhatsApp Business yang cocok dengan kata kunci "
                            + "akan muncul di sini dan dibacakan jadi suara.",
                    14, TEKS_REDUP, false);
            ket.setGravity(Gravity.CENTER);
            beriMarginAtas(ket, 6);
        } else {
            for (int i = a.length() - 1; i >= 0; i--) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) buatKartuPesanan(o);
            }
        }

        tombolHapusRiwayat.setVisibility(diterima > 0 ? View.VISIBLE : View.GONE);
        tombolHapusRiwayat.setText(
                "Hapus riwayat yang sudah diterima (" + diterima + ")");
    }

    private void buatKartuPesanan(JSONObject o) {
        boolean sudah = o.optBoolean("diterima");
        String id = o.optString("id");

        LinearLayout kartu = kartu(daftar);

        LinearLayout barisAtas = new LinearLayout(this);
        barisAtas.setOrientation(LinearLayout.HORIZONTAL);
        barisAtas.setGravity(Gravity.CENTER_VERTICAL);
        kartu.addView(barisAtas);

        TextView dari = teks(barisAtas, o.optString("dari"), 16, TEKS, true);
        dari.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chip = teks(barisAtas, sudah ? "DITERIMA" : "MENUNGGU", 11,
                sudah ? HIJAU : ORANYE_GELAP, true);
        chip.setPadding(dp(9), dp(4), dp(9), dp(4));
        chip.setBackground(latarBulat(
                sudah ? Color.parseColor("#E3F2EA") : Color.parseColor("#FFF3E0"), 999));

        long waktu = o.optLong("waktu", 0);
        if (waktu > 0) {
            String jam = new SimpleDateFormat("d MMM yyyy • HH.mm",
                    new Locale("id", "ID")).format(new Date(waktu));
            TextView teksWaktu = teks(kartu, jam, 13, TEKS_REDUP, false);
            beriMarginAtas(teksWaktu, 3);
        }

        TextView isi = teks(kartu, o.optString("teks"), 17, TEKS, false);
        isi.setLineSpacing(0, 1.15f);
        beriMarginAtas(isi, 8);

        Button terima = tombol(kartu, sudah ? "Sudah diterima ✓" : "Terima",
                sudah ? Color.parseColor("#E8ECEA") : HIJAU_TERANG,
                sudah ? TEKS_REDUP : PUTIH, () -> {
                    if (PesananService.aktif != null) {
                        PesananService.aktif.diterima(id);
                    } else {
                        Data.terima(this, id);
                    }
                    tampilkan();
                });
        terima.setEnabled(!sudah);
        beriMarginAtas(terima, 14);
    }

    private boolean izinNotifikasiAktif() {
        String daftarIzin = Settings.Secure.getString(
                getContentResolver(), "enabled_notification_listeners");
        if (daftarIzin == null) return false;
        for (String bagian : daftarIzin.split(":")) {
            ComponentName nama = ComponentName.unflattenFromString(bagian);
            if (nama != null && getPackageName().equals(nama.getPackageName())) {
                return true;
            }
        }
        return false;
    }

    // ---------- Suara ----------

    private interface SaatGeser {
        void berubah(int nilai);
    }

    private SeekBar geser(LinearLayout induk, int min, int maks, int awal,
                          SaatGeser saatGeser) {
        SeekBar s = new SeekBar(this);
        s.setMin(min);
        s.setMax(maks);
        s.setProgress(Math.max(min, Math.min(maks, awal)));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean dariUser) {
                saatGeser.berubah(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        induk.addView(s);
        return s;
    }

    private Switch saklar(LinearLayout induk, String label, boolean awal) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(15);
        s.setTextColor(TEKS);
        s.setChecked(awal);
        induk.addView(s);
        return s;
    }

    /** Isi pilihan suara dari suara Bahasa Indonesia yang ada di HP. */
    private void siapkanSuaraTes() {
        suaraTes = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || suaraTes == null) return;
            suaraTes.setLanguage(new Locale("id", "ID"));
            suaraTesSiap = true;
            try {
                if (suaraTes.getVoices() == null) return;
                List<Voice> daftarSuara = new ArrayList<>();
                for (Voice v : suaraTes.getVoices()) {
                    if (v.getLocale() != null
                            && "id".equals(v.getLocale().getLanguage())) {
                        daftarSuara.add(v);
                    }
                }
                Collections.sort(daftarSuara,
                        (a, b) -> a.getName().compareTo(b.getName()));
                if (daftarSuara.isEmpty()) return;
                List<String> label = new ArrayList<>();
                label.add("Bawaan HP");
                namaSuaraPilihan.clear();
                namaSuaraPilihan.add("");
                for (int i = 0; i < daftarSuara.size(); i++) {
                    label.add("Bahasa Indonesia " + (i + 1));
                    namaSuaraPilihan.add(daftarSuara.get(i).getName());
                }
                pilihanSuara.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_dropdown_item, label));
                String tersimpan = Data.prefs(this).getString("suara_nama", "");
                int posisi = namaSuaraPilihan.indexOf(tersimpan);
                if (posisi > 0) pilihanSuara.setSelection(posisi);
            } catch (Exception ignored) {
                // Pilihan suara tetap "Bawaan HP".
            }
        });
    }

    private void cobaSuara() {
        if (!suaraTesSiap || suaraTes == null) {
            pesanSingkat("Suara belum siap, coba lagi sebentar");
            return;
        }
        int posisi = pilihanSuara.getSelectedItemPosition();
        if (posisi > 0 && posisi < namaSuaraPilihan.size()) {
            try {
                for (Voice v : suaraTes.getVoices()) {
                    if (namaSuaraPilihan.get(posisi).equals(v.getName())) {
                        suaraTes.setVoice(v);
                        break;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        suaraTes.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(kerasSwitch.isChecked()
                        ? AudioAttributes.USAGE_ALARM
                        : AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        suaraTes.setPitch(nadaBar.getProgress() / 100f);
        suaraTes.setSpeechRate(kecepatanBar.getProgress() / 100f);
        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
        suaraTes.speak("Pesanan baru dari Uji coba. Dua nasi goreng, satu es teh",
                TextToSpeech.QUEUE_FLUSH, params, "coba-suara");
    }

    // ---------- Pembantu tampilan ----------

    private int dp(int nilai) {
        return Math.round(nilai * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable latarBulat(int warna, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(warna);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable latarGradien(int awal, int akhir, int radiusDp) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{awal, akhir});
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private LinearLayout kartu(LinearLayout induk) {
        LinearLayout kartu = new LinearLayout(this);
        kartu.setOrientation(LinearLayout.VERTICAL);
        kartu.setPadding(dp(18), dp(18), dp(18), dp(18));
        kartu.setBackground(latarBulat(PUTIH, 20));
        kartu.setElevation(dp(2));
        beriMarginAtas(kartu, 14);
        induk.addView(kartu);
        return kartu;
    }

    private TextView teks(LinearLayout induk, String s, int ukuranSp,
                          int warna, boolean tebal) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(ukuranSp);
        t.setTextColor(warna);
        if (tebal) t.setTypeface(Typeface.DEFAULT_BOLD);
        induk.addView(t);
        return t;
    }

    private EditText kolom(LinearLayout induk, String petunjuk, String isiAwal, int jenis) {
        EditText e = new EditText(this);
        e.setInputType(jenis);
        e.setHint(petunjuk);
        e.setText(isiAwal);
        e.setTextSize(16);
        e.setTextColor(TEKS);
        e.setHintTextColor(TEKS_REDUP);
        e.setSingleLine(true);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable latar = latarBulat(Color.parseColor("#EEF5F1"), 12);
        latar.setStroke(dp(1), Color.parseColor("#CFE3D8"));
        e.setBackground(latar);
        e.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        induk.addView(e);
        return e;
    }

    private Button tombol(LinearLayout induk, String label, int warnaLatar,
                          int warnaTeks, Runnable aksi) {
        Button t = new Button(this);
        t.setText(label);
        t.setAllCaps(false);
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(warnaTeks);
        t.setBackground(latarBulat(warnaLatar, 14));
        t.setElevation(dp(1));
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
        t.setOnClickListener(v -> aksi.run());
        induk.addView(t);
        return t;
    }

    private void beriMarginAtas(View v, int marginDp) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        LinearLayout.LayoutParams params;
        if (lp instanceof LinearLayout.LayoutParams) {
            params = (LinearLayout.LayoutParams) lp;
        } else {
            params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        params.topMargin = dp(marginDp);
        v.setLayoutParams(params);
    }

    private void pesanSingkat(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
