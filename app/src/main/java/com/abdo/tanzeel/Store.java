package com.abdo.tanzeel;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

public class Store {
    public interface Listener { void onChanged(); }
    private static final List<Item> items = new ArrayList<>();
    private static Listener listener;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static boolean loaded;
    private static SharedPreferences prefs;
    private static long lastNotify;
    private static boolean pending;

    static synchronized void init(Context c) {
        if (loaded) return;
        S.init(c);
        prefs = c.getApplicationContext().getSharedPreferences("store", Context.MODE_PRIVATE);
        try {
            JSONArray a = new JSONArray(prefs.getString("items", "[]"));
            for (int i = 0; i < a.length(); i++) items.add(Item.fromJson(a.getJSONObject(i)));
        } catch (Exception ignored) {}
        loaded = true;
    }

    static synchronized List<Item> snapshot() { return new ArrayList<>(items); }
    static synchronized void add(Item i) { items.add(0, i); save(); changed(true); }
    static synchronized void remove(Item i) { items.remove(i); save(); changed(true); }
    static synchronized Item find(String id) { for (Item i : items) if (i.id.equals(id)) return i; return null; }
    static synchronized void clearFinished() {
        List<Item> keep = new ArrayList<>();
        for (Item i : items) if (i.status != Item.FAILED && i.status != Item.CANCELED) keep.add(i);
        items.clear(); items.addAll(keep); save(); changed(true);
    }
    static synchronized boolean hasActive() {
        for (Item i : items) if (i.status == Item.QUEUED || i.status == Item.RUNNING) return true;
        return false;
    }
    static synchronized int activeCount() {
        int n = 0; for (Item i : items) if (i.status == Item.QUEUED || i.status == Item.RUNNING) n++; return n;
    }

    /** The number on the Play tab: how many downloads are queued or running right now. */
    static void badge(com.google.android.material.bottomnavigation.BottomNavigationView nav, int itemId) {
        if (nav == null) return;
        int n = activeCount();
        if (n <= 0) { nav.removeBadge(itemId); return; }
        com.google.android.material.badge.BadgeDrawable b = nav.getOrCreateBadge(itemId);
        b.setNumber(n);
        b.setBackgroundColor(nav.getContext().getColor(R.color.primary));
        b.setBadgeTextColor(nav.getContext().getColor(R.color.on_primary));
    }
    static synchronized void save() {
        JSONArray a = new JSONArray();
        for (Item i : items) a.put(i.toJson());
        prefs.edit().putString("items", a.toString()).apply();
    }
    static void setListener(Listener l) { listener = l; }

    // progress updates are throttled to save battery
    static void changed(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastNotify < 700) return;
        lastNotify = now;
        main.post(() -> { if (listener != null) listener.onChanged(); });
    }
}
