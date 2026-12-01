package com.abdo.tanzeel;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

/** In-app browser: sign in to a site, then tap the floating arrow to download the current page. Cookies stay on the phone. */
public class LoginActivity extends BaseActivity {
    /** True while this browser page is open, so the main screen can offer a way back to it. */
    static boolean alive;
    /** Adds a small purple download arrow on every video/photo item found in the page (feeds, search results, profiles). */
    static final String INJECT = "(function(){" + "\n"
        + "if(window.__nz)return;window.__nz=1;" + "\n"
        + "var SEL='a[href*=\"/watch?v=\"],a[href*=\"/shorts/\"],a[href*=\"/video/\"],a[href*=\"/reel/\"],a[href*=\"/reels/\"],a[href*=\"/p/\"],a[href*=\"/videos/\"],a[href*=\"/watch/\"],a[href*=\"/photo\"],a[href*=\"/status/\"]';" + "\n"
        + "var ICON='<svg viewBox=\"0 0 24 24\" width=\"22\" height=\"22\"><path fill=\"#fff\" d=\"M5 20h14v-2H5v2zM19 9h-4V3H9v6H5l7 7 7-7z\"/></svg>';" + "\n"
        + "var seen={};" + "\n"
        + "function idOf(h){" + "\n"
        + " var m=h.match(/[?&]v=([A-Za-z0-9_-]{6,})/)||h.match(/\\/shorts\\/([A-Za-z0-9_-]{6,})/)||h.match(/\\/video\\/(\\d{6,})/)||h.match(/\\/reels?\\/([A-Za-z0-9_-]{5,})/)||h.match(/\\/p\\/([A-Za-z0-9_-]{5,})/)||h.match(/\\/status\\/(\\d{5,})/)||h.match(/\\/videos?\\/([A-Za-z0-9_-]{5,})/);" + "\n"
        + " return m?m[1]:h.split('#')[0];" + "\n"
        + "}" + "\n"
        + "function cardOf(a){" + "\n"
        + " var e=a;" + "\n"
        + " for(var i=0;i<8&&e;i++){var r=e.getBoundingClientRect();if(r.width>=160&&r.height>=110)return e;e=e.parentElement;}" + "\n"
        + " return a.parentElement;" + "\n"
        + "}" + "\n"
        + "function hideBanners(){" + "\n"
        + " var sel='[data-e2e*=\"download\"],[class*=\"download-app\"],[class*=\"app-download\"],[id*=\"download-app\"],[class*=\"open-in-app\"],[class*=\"OpenInApp\"]';" + "\n"
        + " var els=document.querySelectorAll(sel);" + "\n"
        + " for(var i=0;i<els.length;i++){var r=els[i].getBoundingClientRect();if(r.height<220)els[i].style.display='none';}" + "\n"
        + " var all=document.querySelectorAll('div,a');" + "\n"
        + " for(var j=0;j<all.length;j++){" + "\n"
        + "  var x=all[j];" + "\n"
        + "  if(getComputedStyle(x).position!=='fixed')continue;" + "\n"
        + "  var rr=x.getBoundingClientRect();" + "\n"
        + "  if(rr.height<24||rr.height>170)continue;" + "\n"
        + "  if(rr.width<window.innerWidth*0.55)continue;" + "\n"
        + "  if(rr.bottom<window.innerHeight-12)continue;" + "\n"
        + "  var t=(x.innerText||'').toLowerCase();" + "\n"
        + "  if(t.length<90&&(t.indexOf('open app')>=0||t.indexOf('get the app')>=0||t.indexOf('فتح التطبيق')>=0||t.indexOf('open in app')>=0))x.style.display='none';" + "\n"
        + " }" + "\n"
        + "}" + "\n"
        + "function add(){" + "\n"
        + " var as=document.querySelectorAll(SEL);" + "\n"
        + " for(var i=0;i<as.length;i++){" + "\n"
        + "  var a=as[i];" + "\n"
        + "  if(a.__nz)continue;" + "\n"
        + "  if(a.querySelector('a'))continue;" + "\n"
        + "  var r=a.getBoundingClientRect();" + "\n"
        + "  if(r.width<80||r.height<60)continue;" + "\n"
        + "  var href=a.href||'';" + "\n"
        + "  if(!/^https?:/i.test(href))continue;" + "\n"
        + "  var id=idOf(href);" + "\n"
        + "  if(seen[id]){a.__nz=1;continue;}" + "\n"
        + "  var c=cardOf(a);" + "\n"
        + "  if(!c||c.__nzb){a.__nz=1;continue;}" + "\n"
        + "  seen[id]=1;c.__nzb=1;a.__nz=1;" + "\n"
        + "  if(getComputedStyle(c).position==='static')c.style.position='relative';" + "\n"
        + "  var cr=c.getBoundingClientRect();" + "\n"
        + "  var big=cr.height>window.innerHeight*0.5;" + "\n"
        + "  var b=document.createElement('button');" + "\n"
        + "  b.innerHTML=ICON;" + "\n"
        + "  b.setAttribute('aria-label','download');" + "\n"
        + "  b.style.cssText='position:absolute;width:42px;height:42px;border-radius:21px;border:0;background:#7C3AED;box-shadow:0 2px 6px rgba(0,0,0,.35);z-index:2147483000;display:flex;align-items:center;justify-content:center;padding:0;'" + "\n"
        + "   +(big?'left:12px;bottom:110px':'right:8px;bottom:8px');" + "\n"
        + "  (function(h){b.addEventListener('click',function(e){e.preventDefault();e.stopPropagation();Nazz.dl(h);},true);})(href);" + "\n"
        + "  c.appendChild(b);" + "\n"
        + " }" + "\n"
        + " var total=document.querySelectorAll('button[aria-label=\"download\"]').length;" + "\n"
        + " try{Nazz.arrows(total);}catch(e){}" + "\n"
        + "}" + "\n"
        + "var TT=/(^|\\.)tiktok\\.com$/.test(location.hostname);" + "\n"
        + "if(TT){hideBanners();setInterval(hideBanners,4000);return;}" + "\n"
        + "add();hideBanners();setInterval(function(){add();hideBanners();},1500);" + "\n"
        + "})();";

    private WebView web;
    private TextView address;
    private ProgressBar progress;
    private float d;
    private String phoneUa;
    private ExtendedFloatingActionButton fab;
    private ImageButton moreBtn;
    private com.google.android.material.bottomnavigation.BottomNavigationView nav;

    /** Always the phone's own user agent: every site, TikTok included, gets its mobile page. */
    private void applyUa(String url) {
        if (web == null || phoneUa == null) return;
        WebSettings s = web.getSettings();
        if (!phoneUa.equals(s.getUserAgentString())) s.setUserAgentString(phoneUa);
    }

    static String hostOf(String url) {
        if (url == null) return "";
        try {
            String h = java.net.URI.create(url).getHost();
            return h == null ? "" : h.toLowerCase(java.util.Locale.ROOT);
        } catch (Exception e) {
            return "";
        }
    }

    private int dp(int v) { return (int) (v * d); }

    /** The login actions sit in a small menu on the top bar, so the bottom bar can stay the app's tabs. */
    private void accountMenu() {
        android.widget.PopupMenu pm = new android.widget.PopupMenu(this, moreBtn);
        pm.getMenu().add(0, 1, 0, S.tr("تم، احفظ الدخول", "Done, save login"));
        pm.getMenu().add(0, 2, 1, S.tr("تسجيل الخروج ومسح", "Log out and clear"));
        pm.setOnMenuItemClickListener(mi -> {
            if (mi.getItemId() == 1) { saveLogin(); return true; }
            if (mi.getItemId() == 2) { logout(); return true; }
            return false;
        });
        pm.show();
    }

    private void saveLogin() {
        int n = Cookies.export(this);
        Toast.makeText(this, n > 0 ? S.tr("تم حفظ الدخول على هذا الجهاز فقط", "Login saved on this phone only") : S.tr("لم يتم تسجيل دخول بعد", "No login found yet"), Toast.LENGTH_LONG).show();
        finish();
    }

    private void logout() {
        Cookies.clear(this);
        web.clearHistory(); web.clearCache(true);
        Toast.makeText(this, S.tr("تم مسح كل بيانات الدخول", "All login data cleared"), Toast.LENGTH_LONG).show();
        web.loadUrl("about:blank");
    }

    /** Switches to one of the app's tabs and leaves this page open underneath, exactly where it was. */
    private void openTab(int t) {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("tab", t);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(i);
        } catch (Throwable ignored) { }
    }

    /** A download just started from this page: say so, and offer the way to it without leaving the page. */
    void downloaded() {
        try {
            com.google.android.material.snackbar.Snackbar sb = com.google.android.material.snackbar.Snackbar.make(web, S.tr("جاري التنزيل", "Downloading"), com.google.android.material.snackbar.Snackbar.LENGTH_LONG);
            sb.setAction(S.tr("فتح", "Open"), v -> openTab(1));
            if (nav != null) sb.setAnchorView(nav);   // sits above the bottom bar, never over it
            sb.setBackgroundTint(getColor(R.color.primary));
            sb.setTextColor(getColor(R.color.on_primary));
            sb.setActionTextColor(getColor(R.color.on_primary));
            sb.show();
        } catch (Throwable ignored) { }
    }

    private GradientDrawable pill(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private ImageButton iconBtn(int res, Runnable r) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(res);
        b.setColorFilter(getColor(R.color.text));
        b.setBackgroundResource(android.R.color.transparent);
        b.setOnClickListener(v -> r.run());
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        return b;
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        alive = true;
        Store.init(this);
        d = getResources().getDisplayMetrics().density;
        // start the extractor now, so the first download does not wait for it to wake up
        Engine.warm(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(getColor(R.color.bg));

        // top bar: back, address pill, refresh
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(8), dp(8), dp(8), dp(4));
        // the top-bar arrow always leaves the browser and goes home, however many pages were opened
        top.addView(iconBtn(R.drawable.ic_back, this::finish));
        address = new TextView(this);
        address.setTextColor(getColor(R.color.text2));
        address.setTextSize(14);
        address.setSingleLine(true);
        address.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        address.setGravity(Gravity.CENTER_VERTICAL);
        address.setPadding(dp(16), 0, dp(16), 0);
        address.setBackground(pill(getColor(R.color.surface), 22));
        address.setTextDirection(View.TEXT_DIRECTION_LTR);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(44), 1f);
        ap.setMargins(dp(4), 0, dp(4), 0);
        top.addView(address, ap);
        top.addView(iconBtn(R.drawable.ic_refresh, () -> web.reload()));
        moreBtn = iconBtn(R.drawable.ic_more, this::accountMenu);
        top.addView(moreBtn);
        root.addView(top);

        // site chips with colored letter badges
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout sites = new LinearLayout(this);
        sites.setPadding(dp(12), dp(4), dp(12), dp(8));
        String[][] list = {
                {"Facebook", "f", "#1877F2", "https://m.facebook.com/login"},
                {"Instagram", "i", "#E1306C", "https://www.instagram.com/accounts/login/"},
                {"TikTok", "t", "#111111", "https://www.tiktok.com/login"},
                {"Snapchat", "s", "#F5C400", "https://accounts.snapchat.com/v2/login"},
                {"X", "x", "#000000", "https://x.com/i/flow/login"},
                {"YouTube", "y", "#FF0000", "https://m.youtube.com/"}};
        for (String[] s : list) {
            LinearLayout chip = new LinearLayout(this);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(dp(6), dp(6), dp(14), dp(6));
            chip.setBackground(pill(getColor(R.color.surface), 20));
            TextView dot = new TextView(this);
            dot.setText(s[1].toUpperCase());
            dot.setGravity(Gravity.CENTER);
            dot.setTextColor(s[0].equals("Snapchat") ? Color.BLACK : Color.WHITE);
            dot.setTypeface(Typeface.DEFAULT_BOLD);
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(Color.parseColor(s[2]));
            dot.setBackground(g);
            chip.addView(dot, new LinearLayout.LayoutParams(dp(28), dp(28)));
            TextView name = new TextView(this);
            name.setText(s[0]); name.setTextColor(getColor(R.color.text)); name.setTextSize(14);
            name.setPadding(dp(8), 0, 0, 0);
            chip.addView(name);
            chip.setOnClickListener(v -> web.loadUrl(s[3]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), 0, dp(4), 0);
            sites.addView(chip, lp);
        }
        hs.addView(sites);
        root.addView(hs);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.primary)));
        root.addView(progress, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);   // feeds such as TikTok's start their video without a tap
        try {
            // the WebView normally tells every site which app it lives in (X-Requested-With); TikTok and Google treat that as an embedded browser
            if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST))
                androidx.webkit.WebSettingsCompat.setRequestedWithHeaderOriginAllowList(ws, java.util.Collections.<String>emptySet());
        } catch (Throwable ignored) { }
        phoneUa = ws.getUserAgentString().replace("; wv", "");
        ws.setUserAgentString(phoneUa);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Object() {
            /** Called by the page script: the floating button steps aside once a video has its own arrow. */
            @android.webkit.JavascriptInterface public void arrows(final int n) {
                runOnUiThread(() -> { if (fab != null) fab.setVisibility(n > 0 ? View.GONE : View.VISIBLE); });
            }
            @android.webkit.JavascriptInterface public void dl(final String u) {
                if (u == null || !u.startsWith("http")) return;
                // the sheet opens over this page; the page itself stays exactly where it is
                runOnUiThread(() -> { Cookies.export(LoginActivity.this); Quality.show(LoginActivity.this, u); });
            }
        }, "Nazz");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url == null) return true;
                String low = url.toLowerCase(java.util.Locale.ROOT);
                if (low.startsWith("http://") || low.startsWith("https://")
                        || low.startsWith("about:") || low.startsWith("blob:") || low.startsWith("data:")) {
                    applyUa(url);
                    return false;
                }
                // an app scheme (snssdk1233://, instagram://, fb://, intent://, market:// ...) is never handed to the WebView:
                // open the web page it stands for, or ignore it, so the page never ends on ERR_UNKNOWN_URL_SCHEME
                String target = Links.resolve(url);
                if (target != null) { applyUa(target); v.loadUrl(target); }
                return true;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap f) { applyUa(url); setAddr(url); progress.setVisibility(View.VISIBLE); v.evaluateJavascript(INJECT, null); }
            @Override public void onPageFinished(WebView v, String url) { setAddr(url); progress.setVisibility(View.INVISIBLE); v.evaluateJavascript(INJECT, null); Quality.prefetch(getApplicationContext(), url); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) { progress.setProgress(p); }
        });

        FrameLayout fl = new FrameLayout(this);
        fl.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fab = new ExtendedFloatingActionButton(this);
        fab.setText(S.tr("تنزيل", "Download"));
        fab.setIconResource(R.drawable.ic_nav_download);
        fab.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.primary)));
        fab.setTextColor(getColor(R.color.on_primary));
        fab.setIconTint(android.content.res.ColorStateList.valueOf(getColor(R.color.on_primary)));
        fab.setContentDescription(S.tr("تنزيل هذه الصفحة", "Download this page"));
        fab.setOnClickListener(v -> {
            String u = web.getUrl();
            if (u == null || !u.startsWith("http")) { Toast.makeText(this, S.tr("افتح صفحة فيها فيديو أو صورة أولاً", "Open a page with a video or photo first"), Toast.LENGTH_SHORT).show(); return; }
            Cookies.export(this);
            if (hostOf(u).endsWith("tiktok.com") && !u.contains("/video/")) {
                // the feed keeps one address: ask the page which video is on screen
                web.evaluateJavascript("(function(){var best=null,bd=1e9,cy=innerHeight/2,as=document.querySelectorAll('a[href*=\"/video/\"]');"
                        + "for(var i=0;i<as.length;i++){var r=as[i].getBoundingClientRect();var dd=Math.abs((r.top+r.bottom)/2-cy);if(dd<bd){bd=dd;best=as[i].href;}}"
                        + "return best||'';})()", val -> {
                    String f = val == null ? "" : val.replace("\"", "");
                    Quality.show(this, f.startsWith("http") ? f : u);
                });
                return;
            }
            Quality.show(this, u);
        });
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(64), Gravity.BOTTOM | Gravity.END);
        fp.setMargins(dp(20), dp(20), dp(20), dp(20));
        fl.addView(fab, fp);
        root.addView(fl, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // the app's own bottom bar stays here too, so moving between tabs never loses this page
        nav = new com.google.android.material.bottomnavigation.BottomNavigationView(this);
        nav.inflateMenu(R.menu.nav);
        nav.setSelectedItemId(R.id.nav_download);
        nav.setOnItemSelectedListener(it -> {
            if (it.getItemId() == R.id.nav_play) { openTab(1); return false; }
            if (it.getItemId() == R.id.nav_settings) { openTab(2); return false; }
            finish();                                   // the Download tab is the screen underneath
            return false;
        });
        Store.badge(nav, R.id.nav_play);
        root.addView(nav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(root);
        String u = getIntent().getStringExtra("url");
        if (u == null) u = "https://m.facebook.com/login";
        applyUa(u);
        web.loadUrl(u);
    }

    private void setAddr(String url) {
        if (url == null) return;
        String h = url.replaceFirst("^https?://", "");
        boolean sec = url.startsWith("https");
        address.setText((sec ? "🔒 " : "") + h);
    }

    /** The system back button steps through the pages opened here, then leaves the browser. */
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }

    @Override protected void onResume() { super.onResume(); Store.badge(nav, R.id.nav_play); }

    @Override protected void onDestroy() { alive = false; super.onDestroy(); }
}
