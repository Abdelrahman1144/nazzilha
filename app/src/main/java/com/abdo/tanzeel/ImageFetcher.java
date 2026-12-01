package com.abdo.tanzeel;

import android.content.Context;
import android.webkit.CookieManager;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds the pictures of a page (direct image link, or og:image / twitter:image of a post) and downloads them. */
public class ImageFetcher {
    static final String UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36";

    static class Result { String title; int index = 0; List<String> images = new ArrayList<>(); }

    static HttpURLConnection open(String url, boolean useCookies) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept-Language", "en-US,en;q=0.8,ar;q=0.6");
        if (useCookies) {
            try { String ck = CookieManager.getInstance().getCookie(url); if (ck != null) c.setRequestProperty("Cookie", ck); } catch (Throwable ignored) {}
        }
        return c;
    }

    static long shortcodeToId(String sc) {
        String a = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
        java.math.BigInteger id = java.math.BigInteger.ZERO;
        for (char ch : sc.toCharArray()) id = id.multiply(java.math.BigInteger.valueOf(64)).add(java.math.BigInteger.valueOf(Math.max(0, a.indexOf(ch))));
        return id.longValue();
    }

    /** Instagram post (photo or carousel) through the web API. Needs a saved login. Returns null if not possible. */
    static Result instagram(String url) {
        try {
            Matcher m = Pattern.compile("instagram\\.com/(?:[^/]+/)?(?:p|reel|reels|tv)/([A-Za-z0-9_-]+)").matcher(url);
            if (!m.find()) return null;
            String ck = CookieManager.getInstance().getCookie("https://www.instagram.com/");
            if (ck == null || !ck.contains("sessionid")) return null;
            long id = shortcodeToId(m.group(1));
            HttpURLConnection c = open("https://www.instagram.com/api/v1/media/" + id + "/info/", true);
            c.setRequestProperty("X-IG-App-ID", "936619743392459");
            c.setRequestProperty("X-Requested-With", "XMLHttpRequest");
            c.setRequestProperty("Referer", "https://www.instagram.com/");
            c.setRequestProperty("Accept", "application/json");
            if (c.getResponseCode() != 200) return null;
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) { byte[] b = new byte[16384]; int n; while ((n = in.read(b)) > 0) bo.write(b, 0, n); }
            org.json.JSONObject it = new org.json.JSONObject(bo.toString("UTF-8")).getJSONArray("items").getJSONObject(0);
            Result r = new Result();
            org.json.JSONArray car = it.optJSONArray("carousel_media");
            if (car != null) {
                for (int i = 0; i < car.length(); i++) {
                    org.json.JSONObject o = car.getJSONObject(i);
                    if (o.optInt("media_type", 1) != 1) continue; // photos only
                    r.images.add(o.getJSONObject("image_versions2").getJSONArray("candidates").getJSONObject(0).getString("url"));
                }
            } else if (it.optInt("media_type", 1) == 1) {
                r.images.add(it.getJSONObject("image_versions2").getJSONArray("candidates").getJSONObject(0).getString("url"));
            }
            if (r.images.isEmpty()) return null;
            org.json.JSONObject cap = it.optJSONObject("caption");
            String user = it.optJSONObject("user") != null ? it.getJSONObject("user").optString("username") : "";
            String t = cap != null ? cap.optString("text") : "";
            r.title = (user.isEmpty() ? "" : "@" + user + ": ") + (t.length() > 80 ? t.substring(0, 80) : t);
            if (r.title.isEmpty()) r.title = "Instagram";
            Matcher im = Pattern.compile("img_index=(\\d+)").matcher(url);
            if (im.find()) r.index = Math.min(Math.max(Integer.parseInt(im.group(1)) - 1, 0), r.images.size() - 1);
            return r;
        } catch (Throwable t) { return null; }
    }

    static Result resolve(String url) throws Exception {
        Result ig = instagram(url);
        if (ig != null) return ig;
        Result r = new Result();
        HttpURLConnection c = open(url, true);
        String ct = c.getContentType() == null ? "" : c.getContentType().toLowerCase();
        if (ct.startsWith("image/")) {
            r.images.add(url);
            String last = url.substring(url.lastIndexOf('/') + 1);
            r.title = last.contains("?") ? last.substring(0, last.indexOf('?')) : last;
            c.disconnect();
            return r;
        }
        if (!ct.contains("html")) { c.disconnect(); return r; }
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (InputStream in = c.getInputStream()) {
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0 && bo.size() < 1_500_000) bo.write(b, 0, n);
        } finally { c.disconnect(); }
        String html = bo.toString("UTF-8");
        Set<String> imgs = new LinkedHashSet<>();
        Matcher m = Pattern.compile("<meta[^>]+(?:property|name)=[\"'](?:og:image(?::secure_url)?|twitter:image(?::src)?)[\"'][^>]*>", Pattern.CASE_INSENSITIVE).matcher(html);
        while (m.find()) {
            Matcher cm = Pattern.compile("content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE).matcher(m.group());
            if (cm.find()) imgs.add(unescape(cm.group(1)));
        }
        // content-first meta order
        Matcher m2 = Pattern.compile("<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property|name)=[\"'](?:og:image(?::secure_url)?|twitter:image)[\"']", Pattern.CASE_INSENSITIVE).matcher(html);
        while (m2.find()) imgs.add(unescape(m2.group(1)));
        for (String i : imgs) if (i.startsWith("http")) r.images.add(i);
        Matcher t = Pattern.compile("<meta[^>]+property=[\"']og:title[\"'][^>]+content=[\"']([^\"']*)[\"']", Pattern.CASE_INSENSITIVE).matcher(html);
        if (t.find()) r.title = unescape(t.group(1));
        else {
            Matcher t2 = Pattern.compile("<title[^>]*>([^<]*)</title>", Pattern.CASE_INSENSITIVE).matcher(html);
            if (t2.find()) r.title = unescape(t2.group(1)).trim();
        }
        if (r.title == null || r.title.isEmpty()) r.title = url;
        return r;
    }

    static String unescape(String s) {
        return s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&#x27;", "'").replace("&lt;", "<").replace("&gt;", ">");
    }

    static String extFor(String ct, String url) {
        String u = url.toLowerCase();
        if (ct != null) {
            if (ct.contains("png")) return "png";
            if (ct.contains("webp")) return "webp";
            if (ct.contains("gif")) return "gif";
            if (ct.contains("jpeg") || ct.contains("jpg")) return "jpg";
        }
        if (u.contains(".png")) return "png";
        if (u.contains(".webp")) return "webp";
        return "jpg";
    }

    /** Downloads one image into dir. Returns the file. */
    static java.io.File download(Context c, String url, java.io.File dir, String baseName, Item it) throws Exception {
        dir.mkdirs();
        HttpURLConnection h = open(url, true);
        String ct = h.getContentType();
        if (h.getResponseCode() >= 400) throw new Exception("HTTP error " + h.getResponseCode());
        String ext = extFor(ct, url);
        java.io.File f = new java.io.File(dir, baseName + "." + ext);
        long total = h.getContentLengthLong(), got = 0;
        try (InputStream in = h.getInputStream(); java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
            byte[] b = new byte[65536]; int n;
            while ((n = in.read(b)) > 0) {
                if (it.status == Item.CANCELED) throw new Exception("canceled");
                out.write(b, 0, n); got += n;
            }
        } finally { h.disconnect(); }
        return f;
    }
}
