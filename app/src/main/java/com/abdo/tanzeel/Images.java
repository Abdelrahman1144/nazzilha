package com.abdo.tanzeel;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Images {
    private static final LruCache<String, Bitmap> cache = new LruCache<>(24);
    private static final ExecutorService pool = Executors.newFixedThreadPool(2);
    private static final Handler main = new Handler(Looper.getMainLooper());

    public static void load(String url, ImageView v) {
        v.setTag(url);
        v.setImageDrawable(null);
        if (url == null || url.isEmpty()) return;
        Bitmap b = cache.get(url);
        if (b != null) { v.setImageBitmap(b); return; }
        pool.execute(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                try (InputStream in = c.getInputStream()) {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 2;
                    Bitmap bm = BitmapFactory.decodeStream(in, null, o);
                    if (bm != null) {
                        cache.put(url, bm);
                        main.post(() -> { if (url.equals(v.getTag())) v.setImageBitmap(bm); });
                    }
                }
            } catch (Exception ignored) {}
        });
    }
}
