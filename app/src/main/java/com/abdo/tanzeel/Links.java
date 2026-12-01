package com.abdo.tanzeel;

import java.net.URLDecoder;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns app deep links into the normal web page they stand for.
 *
 * Sites like TikTok, Instagram and Facebook put snssdk1233://, instagram:// or fb:// links in their
 * pages to push you into their installed app. A WebView cannot open those schemes, so tapping one
 * ends on a blank "net::ERR_UNKNOWN_URL_SCHEME" page. Here we either pull the real https address out
 * of the link or drop it, and the WebView never sees a scheme it cannot handle.
 */
final class Links {

    private Links() {}

    /** Query parameters that commonly carry the page a deep link stands for. */
    private static final String[] HTTP_PARAMS = {
            "params_url", "fallback_url", "browser_fallback_url", "redirect_url", "redirect_uri",
            "share_url", "url", "href", "link", "target"
    };

    /** @return an http(s) address to load instead, or null when the link should simply be ignored. */
    static String resolve(String raw) {
        if (raw == null) return null;
        String url = raw.trim();
        if (url.isEmpty()) return null;
        String low = url.toLowerCase(Locale.ROOT);
        if (low.startsWith("http://") || low.startsWith("https://")) return url;

        // intent://host/path#Intent;scheme=...;S.browser_fallback_url=https%3A%2F%2F...;end
        if (low.startsWith("intent:")) {
            String fb = http(param(url, "S.browser_fallback_url"));
            if (fb == null) fb = http(param(url, "browser_fallback_url"));
            if (fb != null) return fb;
            String inner = url.substring(url.indexOf(':') + 1).replaceFirst("^//", "");
            int hash = inner.indexOf('#');
            if (hash > 0) inner = inner.substring(0, hash);
            if (inner.isEmpty()) return null;
            return inner.startsWith("http") ? inner : "https://" + inner;
        }

        // Any deep link that carries the web address inside it.
        for (String k : HTTP_PARAMS) {
            String v = http(param(url, k));
            if (v != null) return v;
        }

        if (low.contains("aweme") || low.startsWith("snssdk")) return tiktok(url);
        if (low.startsWith("instagram:")) return instagram(url);
        if (low.startsWith("fb:") || low.startsWith("facebook:")) return facebook(url);
        if (low.startsWith("vnd.youtube:") || low.startsWith("youtube:")) return youtube(url);
        return null;
    }

    /** snssdk1233://aweme/detail/<id> -> the video's web page. */
    private static String tiktok(String url) {
        Matcher m = Pattern.compile("(?:/detail/|aweme_id=|item_id=|/video/)(\\d{8,})").matcher(url);
        if (m.find()) return "https://m.tiktok.com/v/" + m.group(1) + ".html";
        return null;
    }

    /** instagram://user?username=NAME -> the profile; instagram://media?shortcode=CODE -> the post. */
    private static String instagram(String url) {
        String user = param(url, "username");
        if (user == null) user = param(url, "user");
        if (user != null && user.matches("[A-Za-z0-9._]{1,40}")) return "https://www.instagram.com/" + user + "/";
        String code = param(url, "shortcode");
        if (code == null) code = param(url, "code");
        if (code != null && code.matches("[A-Za-z0-9_-]{5,20}")) return "https://www.instagram.com/p/" + code + "/";
        return null;
    }

    /** fb://profile/<id>, fb://page/<id>, fb://group/<id>, fb://event/<id> -> the mobile web page. */
    private static String facebook(String url) {
        Matcher m = Pattern.compile("(?:fb|facebook)://(profile|page|group|event)/([A-Za-z0-9._-]{1,64})")
                .matcher(url.toLowerCase(Locale.ROOT));
        if (!m.find()) return null;
        String kind = m.group(1), id = m.group(2);
        if ("group".equals(kind)) return "https://m.facebook.com/groups/" + id;
        if ("event".equals(kind)) return "https://m.facebook.com/events/" + id;
        if ("page".equals(kind)) return "https://m.facebook.com/" + id;
        return "https://m.facebook.com/profile.php?id=" + id;
    }

    /** vnd.youtube:<id> -> the watch page. */
    private static String youtube(String url) {
        Matcher m = Pattern.compile("[?&]v=([A-Za-z0-9_-]{6,})").matcher(url);
        if (m.find()) return "https://www.youtube.com/watch?v=" + m.group(1);
        String tail = url.substring(url.indexOf(':') + 1).replaceFirst("^//", "").trim();
        if (tail.matches("[A-Za-z0-9_-]{6,}")) return "https://www.youtube.com/watch?v=" + tail;
        return null;
    }

    /** Value of a query parameter or an intent extra (the part after #), URL-decoded, or null. */
    static String param(String url, String name) {
        int q = url.indexOf('?');
        int h = url.indexOf('#');
        String query = null, extras = null;
        if (q >= 0) query = url.substring(q + 1, (h > q) ? h : url.length());
        if (h >= 0) extras = url.substring(h + 1);
        for (String seg : new String[]{query, extras}) {
            if (seg == null) continue;
            for (String pair : seg.split("[&;]")) {
                int eq = pair.indexOf('=');
                if (eq <= 0) continue;
                if (pair.substring(0, eq).trim().equalsIgnoreCase(name)) return dec(pair.substring(eq + 1));
            }
        }
        return null;
    }

    /** Keeps the value only when it really is an http(s) address (one extra decode for double-encoded links). */
    private static String http(String v) {
        if (v == null) return null;
        String t = v.trim();
        if (isHttp(t)) return t;
        String again = dec(t);
        if (!again.equals(t) && isHttp(again)) return again;
        return null;
    }

    private static boolean isHttp(String v) {
        String low = v.toLowerCase(Locale.ROOT);
        return low.startsWith("http://") || low.startsWith("https://");
    }

    private static String dec(String v) {
        try {
            return URLDecoder.decode(v, "UTF-8");
        } catch (Exception e) {
            return v;
        }
    }
}
