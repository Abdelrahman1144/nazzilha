package com.abdo.tanzeel;

import android.annotation.SuppressLint;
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
public class LoginActivity extends AppCompatActivity {
    private WebView web;
    private TextView address;
    private ProgressBar progress;
    private float d;

    private int dp(int v) { return (int) (v * d); }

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
        d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(getColor(R.color.bg));

        // top bar: back, address pill, refresh
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(8), dp(8), dp(8), dp(4));
        top.addView(iconBtn(R.drawable.ic_back, () -> { if (web.canGoBack()) web.goBack(); else finish(); }));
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
        ws.setUserAgentString(ws.getUserAgentString().replace("; wv", ""));
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView v, String url, Bitmap f) { setAddr(url); progress.setVisibility(View.VISIBLE); }
            @Override public void onPageFinished(WebView v, String url) { setAddr(url); progress.setVisibility(View.INVISIBLE); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) { progress.setProgress(p); }
        });

        FrameLayout fl = new FrameLayout(this);
        fl.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ExtendedFloatingActionButton fab = new ExtendedFloatingActionButton(this);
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
            setResult(RESULT_OK, new android.content.Intent().putExtra("url", u));
            finish();
        });
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(64), Gravity.BOTTOM | Gravity.END);
        fp.setMargins(dp(20), dp(20), dp(20), dp(20));
        fl.addView(fab, fp);
        root.addView(fl, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // bottom bar
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        bar.setBackgroundColor(getColor(R.color.surface));
        MaterialButton done = new MaterialButton(this);
        done.setText(S.tr("تم، احفظ الدخول", "Done, save login"));
        done.setCornerRadius(dp(26));
        done.setOnClickListener(v -> {
            int n = Cookies.export(this);
            Toast.makeText(this, n > 0 ? S.tr("تم حفظ الدخول على هذا الجهاز فقط", "Login saved on this phone only") : S.tr("لم يتم تسجيل دخول بعد", "No login found yet"), Toast.LENGTH_LONG).show();
            finish();
        });
        MaterialButton clear = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        clear.setText(S.tr("تسجيل الخروج ومسح", "Log out and clear"));
        clear.setCornerRadius(dp(26));
        clear.setOnClickListener(v -> {
            Cookies.clear(this);
            web.clearHistory(); web.clearCache(true);
            Toast.makeText(this, S.tr("تم مسح كل بيانات الدخول", "All login data cleared"), Toast.LENGTH_LONG).show();
            web.loadUrl("about:blank");
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        bar.addView(done, lp); bar.addView(clear, lp);
        root.addView(bar);
        setContentView(root);
        String u = getIntent().getStringExtra("url");
        web.loadUrl(u == null ? "https://m.facebook.com/login" : u);
    }

    private void setAddr(String url) {
        if (url == null) return;
        String h = url.replaceFirst("^https?://", "");
        boolean sec = url.startsWith("https");
        address.setText((sec ? "🔒 " : "") + h);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }
}
