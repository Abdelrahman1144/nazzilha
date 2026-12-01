package com.abdo.tanzeel;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/** App settings + tiny translation helper (Arabic default, English optional). */
public class S {
    static Context app;
    static SharedPreferences p;

    static synchronized void init(Context c) {
        if (app != null) return;
        app = c.getApplicationContext();
        p = app.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static String lang() { return p.getString("lang", "ar"); }
    static boolean en() { return "en".equals(lang()); }
    static String tr(String ar, String en) { return en() ? en : ar; }
    static int theme() { return p.getInt("theme", 0); }           // 0 system, 1 light, 2 dark
    static boolean notifProgress() { return p.getBoolean("n_prog", true); }
    static boolean notifDone() { return p.getBoolean("n_done", true); }
    static boolean mobileData() { return p.getBoolean("mobile", true); }
    static int maxWifi() { return p.getInt("max_wifi", 2); }
    static int maxMobile() { return p.getInt("max_mobile", 1); }
    static int speedKb() { return p.getInt("speed", 0); }         // 0 = unlimited
    static int folder() { return p.getInt("folder", 0); }         // 0 Download/Nazzilha, 1 by type
    static void put(String k, int v) { p.edit().putInt(k, v).apply(); }
    static void put(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }
    static void put(String k, String v) { p.edit().putString(k, v).apply(); }

    static void applyLocale() { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang())); }
    static void applyTheme() {
        int m = theme() == 1 ? AppCompatDelegate.MODE_NIGHT_NO : theme() == 2 ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        AppCompatDelegate.setDefaultNightMode(m);
    }

    /** true when connected through an unmetered network (normally Wi-Fi). */
    static boolean unmetered() {
        try {
            ConnectivityManager cm = (ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
        } catch (Throwable t) { return false; }
    }
}
