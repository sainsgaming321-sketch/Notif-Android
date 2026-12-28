package com.rannskyy.pesanan;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

class Data {
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("data", Context.MODE_PRIVATE);
    }

    static JSONArray daftar(Context c) {
        try {
            return new JSONArray(prefs(c).getString("daftar", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    static boolean tambah(Context c, String id, String dari, String teks) {
        JSONArray a = daftar(c);
        for (int i = 0; i < a.length(); i++)
            if (a.optJSONObject(i).optString("id").equals(id)) return false;
        try {
            a.put(new JSONObject().put("id", id).put("dari", dari).put("teks", teks).put("diterima", false));
        } catch (JSONException e) {
            return false;
        }
        while (a.length() > 100) a.remove(0);
        prefs(c).edit().putString("daftar", a.toString()).apply();
        return true;
    }

    static void terima(Context c, String id) {
        JSONArray a = daftar(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optString("id").equals(id)) {
                try { o.put("diterima", true); } catch (JSONException ignored) { }
            }
        }
        prefs(c).edit().putString("daftar", a.toString()).apply();
    }
}
