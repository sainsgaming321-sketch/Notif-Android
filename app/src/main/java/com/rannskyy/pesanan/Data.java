package com.rannskyy.pesanan;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Penyimpanan sederhana di HP (SharedPreferences).
 * Isinya: pengaturan (kata kunci, jeda pengulangan) dan daftar pesanan.
 * Tidak ada data yang dikirim ke server mana pun.
 */
class Data {

    /** Batas riwayat yang disimpan supaya daftar tidak membengkak. */
    private static final int MAKS_RIWAYAT = 100;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("data", Context.MODE_PRIVATE);
    }

    /** Berkas suara pembuka pilihan pengguna, diputar sebelum bacaan. */
    static File berkasPembuka(Context c) {
        return new File(c.getFilesDir(), "suara-pembuka");
    }

    /**
     * Kata kunci bawaan untuk jualan makanan: pelanggan jarang menulis
     * "pesan", biasanya "mau", "ada", atau langsung nama menunya.
     */
    static final String KATA_BAWAAN =
            "mau,pesan,order,beli,ada,bun,kak,mbak,mas,ayam,penyet,tahu,"
            + "tempe,ikan,lele,nasi,uduk,berapa,harga,antar,kirim,ambil,sambal";

    private static final String KATA_BAWAAN_122 =
            "mau,pesan,order,beli,ada,bun,ayam,penyet,tahu,tempe,ikan,"
            + "nasi,uduk,berapa,harga,antar,kirim,ambil,sambal";

    /** Kata kunci tersimpan; bawaan versi lama diganti yang baru. */
    static String kataKunci(Context c) {
        String kata = prefs(c).getString("kata", KATA_BAWAAN);
        if ("pesan,order".equals(kata) || KATA_BAWAAN_122.equals(kata)) {
            prefs(c).edit().putString("kata", KATA_BAWAAN).apply();
            return KATA_BAWAAN;
        }
        return kata == null ? "" : kata;
    }

    static JSONArray daftar(Context c) {
        try {
            return new JSONArray(prefs(c).getString("daftar", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private static void simpan(Context c, JSONArray a) {
        prefs(c).edit().putString("daftar", a.toString()).apply();
    }

    /**
     * Tambah pesanan baru. Mengembalikan false kalau pesanan yang sama
     * sudah pernah dicatat (notifikasi yang sama bisa muncul berkali-kali).
     */
    static boolean tambah(Context c, String id, String dari, String teks,
                          long waktu, String kunciNotif) {
        JSONArray a = daftar(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) return false;
        }
        try {
            a.put(new JSONObject()
                    .put("id", id)
                    .put("dari", dari)
                    .put("teks", teks)
                    .put("waktu", waktu)
                    .put("kunci", kunciNotif == null ? "" : kunciNotif)
                    .put("diterima", false));
        } catch (JSONException e) {
            return false;
        }
        pangkas(a);
        simpan(c, a);
        return true;
    }

    /**
     * Jaga riwayat tetap di bawah batas. Yang dibuang duluan adalah
     * pesanan yang sudah diterima, supaya pesanan yang masih menunggu
     * tidak hilang diam-diam dan suaranya berhenti sendiri.
     */
    private static void pangkas(JSONArray a) {
        while (a.length() > MAKS_RIWAYAT) {
            int buang = 0;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null && o.optBoolean("diterima")) {
                    buang = i;
                    break;
                }
            }
            a.remove(buang);
        }
    }

    static void terima(Context c, String id) {
        JSONArray a = daftar(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                try {
                    o.put("diterima", true);
                } catch (JSONException ignored) {
                }
            }
        }
        simpan(c, a);
    }

    /**
     * Tandai diterima semua pesanan menunggu dari notifikasi WhatsApp
     * dengan kunci ini (notifikasinya sudah hilang, misalnya chatnya
     * dibuka). Mengembalikan id pesanan yang ditandai.
     */
    static List<String> terimaKunci(Context c, String kunciNotif) {
        List<String> ids = new ArrayList<>();
        if (kunciNotif == null || kunciNotif.isEmpty()) return ids;
        JSONArray a = daftar(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !o.optBoolean("diterima")
                    && kunciNotif.equals(o.optString("kunci"))) {
                try {
                    o.put("diterima", true);
                } catch (JSONException ignored) {
                }
                ids.add(o.optString("id"));
            }
        }
        if (!ids.isEmpty()) simpan(c, a);
        return ids;
    }

    /** Hapus semua pesanan yang sudah diterima. Pesanan menunggu tetap ada. */
    static void hapusDiterima(Context c) {
        JSONArray lama = daftar(c);
        JSONArray baru = new JSONArray();
        for (int i = 0; i < lama.length(); i++) {
            JSONObject o = lama.optJSONObject(i);
            if (o != null && !o.optBoolean("diterima")) baru.put(o);
        }
        simpan(c, baru);
    }
}
