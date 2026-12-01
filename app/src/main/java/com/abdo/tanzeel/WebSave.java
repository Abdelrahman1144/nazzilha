package com.abdo.tanzeel;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.ArrayList;
import java.util.List;

/**
 * The last-resort safety net. When every on-device way of reading a link fails, an invisible web view
 * loads a public download-helper page, types the link into the page's own box, presses its button and
 * reads the ready file links the page lists. It all happens off screen, the person only sees the app's
 * own sheet, and the view is destroyed the moment an answer (or a failure) arrives.
 *
 * This is best effort by nature: the helper page belongs to someone else and can change, slow down,
 * show a captcha or refuse automated use, and then this simply answers nothing and the caller keeps
 * its original error. It is a safety net, never the first choice.
 */
final class WebSave {

    static final class Link {
        final String url;
        final int height;
        final boolean audio;
        Link(String u, int h, boolean a) { url = u; height = h; audio = a; }
    }

    static final class Result {
        String title;
        final List<Link> links = new ArrayList<>();
    }

    interface Cb { void on(Result r); }

    private static final String PAGE = "https://en1.savefrom.net/1-youtube-video-downloader-22wW/";
    private static final long TIMEOUT_MS = 45000;

    /** Must be called on the main thread. The callback fires exactly once, on the main thread. */
    static void fetch(Context app, String url, Cb cb) {
        final WebView w;
        try {
            w = new WebView(app);
        } catch (Throwable t) {
            cb.on(null);
            return;
        }
        final Handler h = new Handler(Looper.getMainLooper());
        final boolean[] done = {false};

        final class Finisher {
            void finish(Result r) {
                if (done[0]) return;
                done[0] = true;
                h.removeCallbacksAndMessages(null);
                try { w.stopLoading(); w.destroy(); } catch (Throwable ignored) {}
                cb.on(r);
            }
        }
        final Finisher fin = new Finisher();

        final String fill =
                "(function(){"
                        + "var i=document.getElementById('sf_url')||document.querySelector('input[name=\"sf_url\"]');"
                        + "if(!i) return 'noinput';"
                        + "i.value=" + org.json.JSONObject.quote(url) + ";"
                        + "i.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "var b=document.getElementById('sf_submit')||document.querySelector('form button[type=\"submit\"],form button');"
                        + "if(b) b.click();"
                        + "return 'ok';})()";

        final String poll =
                "(function(){"
                        + "var r=document.getElementById('sf_result');"
                        + "if(!r) return '';"
                        + "var t=r.querySelector('.row.title');"
                        + "var out=[];var seen={};"
                        + "var as=r.querySelectorAll('a[data-quality]');"
                        + "for(var i=0;i<as.length;i++){"
                        + "  var a=as[i];var h=a.href||'';"
                        + "  if(!/^https?:/i.test(h)) continue;"
                        + "  var q=a.getAttribute('data-quality');"
                        + "  var ty=(a.getAttribute('data-type')||'').toLowerCase();"
                        + "  var k=q+'|'+ty;"
                        + "  if(seen[k]) continue; seen[k]=1;"
                        + "  out.push({q:q,t:ty,h:h});"
                        + "}"
                        + "if(!out.length) return '';"
                        + "return JSON.stringify({title:t?t.textContent.trim():'',links:out});"
                        + "})()";

        final Runnable poller = new Runnable() {
            int polls = 0;
            @Override public void run() {
                if (done[0]) return;
                polls++;
                w.evaluateJavascript(poll, raw -> {
                    if (done[0]) return;
                    String inner = unquote(raw);
                    if (inner != null && inner.startsWith("{")) {
                        Result r = parse(inner);
                        if (r != null && !r.links.isEmpty()) { fin.finish(r); return; }
                    }
                    if (polls * 1500 >= TIMEOUT_MS) fin.finish(null);
                    else h.postDelayed(thisPoller(), 1500);
                });
            }
            private Runnable thisPoller() { return this; }
        };

        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setBlockNetworkImage(true);
        w.getSettings().setUserAgentString(
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36");
        w.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String u) {
                view.evaluateJavascript(fill, v -> h.postDelayed(poller, 2000));
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) fin.finish(null);
            }
        });
        h.postDelayed(() -> fin.finish(null), TIMEOUT_MS + 5000);
        w.loadUrl(PAGE);
    }

    private static String unquote(String raw) {
        if (raw == null || raw.equals("null")) return null;
        try {
            Object v = new org.json.JSONTokener(raw).nextValue();
            return v instanceof String ? (String) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Result parse(String json) {
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            Result r = new Result();
            r.title = o.optString("title", null);
            org.json.JSONArray links = o.optJSONArray("links");
            if (links == null) return r;
            for (int i = 0; i < links.length(); i++) {
                org.json.JSONObject l = links.getJSONObject(i);
                String h = l.optString("h", "");
                if (h.isEmpty()) continue;
                String q = l.optString("q", "");
                String t = l.optString("t", "").toLowerCase(java.util.Locale.ROOT);
                boolean audio = t.equals("mp3") || t.equals("audio") || q.toLowerCase(java.util.Locale.ROOT).contains("kbps");
                int height = 0;
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+").matcher(q);
                if (m.find()) height = Integer.parseInt(m.group());
                r.links.add(new Link(h, height, audio));
            }
            return r;
        } catch (Throwable t) {
            return null;
        }
    }
}
