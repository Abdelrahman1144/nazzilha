package com.abdo.tanzeel;

import android.content.Context;
import android.webkit.CookieManager;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import java.io.File;
import java.io.FileWriter;
import java.util.LinkedHashSet;
import java.util.Set;

/** Exports the WebView login cookies to a Netscape cookies.txt for yt-dlp. Stored only inside the app's private folder. */
public class Cookies {
    static final String[][] SITES = {
            {".facebook.com", "https://www.facebook.com/", "https://m.facebook.com/", "https://facebook.com/"},
            {".instagram.com", "https://www.instagram.com/"},
            {".tiktok.com", "https://www.tiktok.com/"},
            {".snapchat.com", "https://www.snapchat.com/", "https://accounts.snapchat.com/"},
            {".x.com", "https://x.com/"},
            {".twitter.com", "https://twitter.com/"},
            {".youtube.com", "https://www.youtube.com/"},
            {".google.com", "https://www.google.com/", "https://accounts.google.com/"},
    };

    static File file(Context c) { return new File(c.getFilesDir(), "cookies.txt"); }
    static boolean exists(Context c) { return file(c).length() > 0; }

    static int export(Context c) {
        CookieManager cm = CookieManager.getInstance();
        cm.flush();
        long exp = System.currentTimeMillis() / 1000 + 365L * 24 * 3600;
        Set<String> seen = new LinkedHashSet<>();
        StringBuilder sb = new StringBuilder("# Netscape HTTP Cookie File\n");
        int n = 0;
        for (String[] s : SITES) {
            for (int i = 1; i < s.length; i++) {
                String ck = cm.getCookie(s[i]);
                if (ck == null) continue;
                for (String part : ck.split(";\\s*")) {
                    int eq = part.indexOf('=');
                    if (eq <= 0) continue;
                    String name = part.substring(0, eq), val = part.substring(eq + 1);
                    if (!seen.add(s[0] + "|" + name)) continue;
                    sb.append(s[0]).append("\tTRUE\t/\tTRUE\t").append(exp).append('\t').append(name).append('\t').append(val).append('\n');
                    n++;
                }
            }
        }
        try (FileWriter w = new FileWriter(file(c))) { w.write(n > 0 ? sb.toString() : ""); } catch (Exception ignored) {}
        return n;
    }

    static void clear(Context c) {
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        file(c).delete();
    }

    /** Adds --cookies with a private per-run copy (yt-dlp may rewrite the file). */
    static void apply(Context c, YoutubeDLRequest r, File workDir) {
        try {
            if (!exists(c)) return;
            workDir.mkdirs();
            File copy = new File(workDir, "cookies.txt");
            java.nio.file.Files.copy(file(c).toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            r.addOption("--cookies", copy.getAbsolutePath());
        } catch (Exception ignored) {}
    }
}
