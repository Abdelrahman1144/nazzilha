package com.abdo.tanzeel;

import android.Manifest;
import androidx.appcompat.app.AppCompatActivity;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoFormat;
import com.yausername.youtubedl_android.mapper.VideoInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends BaseActivity {
    static int tab = 0;
    private View tabDownload, tabPlay, tabSettings;
    private PlayAdapter playAdapter;
    private TextView tvPlayEmpty;
    private SettingsUi settingsUi;
    private List<String> imageUrls;
    private int imageIndex;
    private TextInputEditText etLink;
    private MaterialButton btnAnalyze, btnDownload;
    private ProgressBar progAnalyze;
    private TextView tvError, tvTitle, tvMeta, tvEmpty;
    private MaterialButton btnRetry;
    private ImageView ivThumb;
    private View resultBox;
    private ChipGroup chips;
    private Adapter adapter;
    private VideoInfo info;
    private String infoUrl;
    /** The Play tab's way back to the browser page a download came from; null until it is built. */
    private View btnBackPage;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        S.init(this);
        Store.init(this);
        etLink = findViewById(R.id.etLink); btnAnalyze = findViewById(R.id.btnAnalyze);
        btnDownload = findViewById(R.id.btnDownload);
        progAnalyze = findViewById(R.id.progAnalyze); tvError = findViewById(R.id.tvError);
        btnRetry = findViewById(R.id.btnRetry);
        btnRetry.setOnClickListener(v -> analyze());
        tvTitle = findViewById(R.id.tvTitle); tvMeta = findViewById(R.id.tvMeta); tvEmpty = findViewById(R.id.tvActive);
        ivThumb = findViewById(R.id.ivThumb); resultBox = findViewById(R.id.resultBox); chips = findViewById(R.id.chips);
        RecyclerView list = findViewById(R.id.list);
        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        list.setItemAnimator(null);

        findViewById(R.id.btnPaste).setOnClickListener(v -> { paste(); if (extractUrl(etLink.getText().toString()) != null) analyze(); });

        // clear X: empties the bar and whatever it was showing, and only shows while there is something to clear
        final View btnClear = findViewById(R.id.btnClearText);
        btnClear.setOnClickListener(v -> { etLink.setText(""); clearBar(); });
        etLink.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                btnClear.setVisibility(e != null && e.length() > 0 ? View.VISIBLE : View.GONE);
            }
        });
        
        btnDownload.setOnClickListener(v -> startDownload());
        findViewById(R.id.btnClear).setOnClickListener(v -> Store.clearFinished());
        tabDownload = findViewById(R.id.tabDownload); tabPlay = findViewById(R.id.tabPlay); tabSettings = findViewById(R.id.tabSettings);
        tvPlayEmpty = findViewById(R.id.tvPlayEmpty);
        buildPlayHeader();
        RecyclerView pl = findViewById(R.id.playList);
        playAdapter = new PlayAdapter();
        pl.setLayoutManager(new LinearLayoutManager(this));
        pl.setAdapter(playAdapter);
        pl.setItemAnimator(null);
        settingsUi = new SettingsUi(this, findViewById(R.id.settingsBox));
        settingsUi.build();
        com.google.android.material.bottomnavigation.BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(it -> {
            tab = it.getItemId() == R.id.nav_play ? 1 : it.getItemId() == R.id.nav_settings ? 2 : 0;
            showTab();
            return true;
        });
        nav.setSelectedItemId(tab == 1 ? R.id.nav_play : tab == 2 ? R.id.nav_settings : R.id.nav_download);
        buildTopTabs();
        Store.setListener(this::refresh);
        refresh();

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        handleIntent(getIntent());
        new Thread(() -> {
            try { Engine.ensure(this); } catch (Throwable ignored) {}
            updateEngine(false);
        }).start();
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handleIntent(i); }

    private void handleIntent(Intent i) {
        if (i != null && i.hasExtra("tab")) {
            // the picker sent him here to watch the download run
            tab = i.getIntExtra("tab", 0);
            i.removeExtra("tab");
            com.google.android.material.bottomnavigation.BottomNavigationView nav = findViewById(R.id.bottomNav);
            nav.setSelectedItemId(tab == 1 ? R.id.nav_play : tab == 2 ? R.id.nav_settings : R.id.nav_download);
        }
        if (i != null && (Intent.ACTION_SEND.equals(i.getAction()) || Intent.ACTION_VIEW.equals(i.getAction()))) {
            // every way a link can arrive: shared text from any app, an opened YouTube link, or a patched
            // YouTube client's external-downloader intent
            String t = i.getStringExtra(Intent.EXTRA_TEXT);
            if (t == null && i.getData() != null) t = i.getData().toString();
            final String u = Quality.normalize(extractUrl(t));
            if (u == null) return;
            String type = i.getStringExtra("TYPE");
            if (i.getBooleanExtra("BACKGROUND", false) && type != null) {
                // a downloader that supports quick download is asked to queue with no window
                quickDownload(u, "audio".equals(type), i.getIntExtra("VIDEO_QUALITY", 1080));
                return;
            }
            // a link shared from another app goes straight to the download sheet
            etLink.post(() -> { etLink.setText(u); Quality.show(this, u); });
        }
    }

    /** Queues a shared link without opening the sheet (the external-downloader quick action). */
    private void quickDownload(String url, boolean audio, int maxH) {
        Item it = new Item();
        it.id = java.util.UUID.randomUUID().toString().substring(0, 12);
        it.url = url; it.title = url;
        it.audio = audio; it.m4a = false;
        it.fmt = audio ? "bestaudio" : fmtFor(maxH);
        it.label = audio ? S.tr("صوت (MP3)", "Audio (MP3)") : S.tr("فيديو", "Video");
        it.status = Item.QUEUED; it.created = System.currentTimeMillis();
        Cookies.export(this);
        Store.add(it);
        DownloadService.start(this, it.id);
        android.widget.Toast.makeText(this, S.tr("بدأ التنزيل", "Download started"), android.widget.Toast.LENGTH_SHORT).show();
        showTabDownloads();
    }

    private void showTabDownloads() {
        tab = 1;
        showTab();
        com.google.android.material.bottomnavigation.BottomNavigationView nav = findViewById(R.id.bottomNav);
        if (nav != null) nav.setSelectedItemId(R.id.nav_play);
    }

    static String extractUrl(String t) {
        if (t == null) return null;
        Matcher m = Pattern.compile("https?://\\S+").matcher(t);
        String first = null;
        while (m.find()) {
            String u = m.group();
            if (first == null) first = u;
            if (Quality.youtube(u)) return u;   // shared text can hold several links: the video's link wins
        }
        return first;
    }

    private void openSite(String url) {
        startActivityForResult(new Intent(this, LoginActivity.class).putExtra("url", url), 77);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void buildTopTabs() {
        android.widget.LinearLayout row = findViewById(R.id.topTabs);
        float d = getResources().getDisplayMetrics().density;
        String[][] t = {
                {S.tr("يوتيوب", "YouTube"), "https://m.youtube.com/"},
                {S.tr("موسيقى", "Music"), "https://music.youtube.com/"},
                {S.tr("فيسبوك", "Facebook"), "https://m.facebook.com/"},
                {S.tr("إنستغرام", "Instagram"), "https://www.instagram.com/"},
                {S.tr("المزيد", "More"), "more"}};
        int[] icons = {R.drawable.ic_t_youtube, R.drawable.ic_t_music, R.drawable.ic_t_facebook, R.drawable.ic_t_instagram, R.drawable.ic_t_more};
        // Readable size first: 14sp labels, 32dp icons. Each tab is as wide as its full name needs;
        // if all of them fit on screen they share the width equally, otherwise the row scrolls. Names are never cut.
        android.text.TextPaint tp = new android.text.TextPaint();
        tp.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        final float labelSp = 15f;
        tp.setTextSize(labelSp * getResources().getDisplayMetrics().scaledDensity);
        int rowPad = (int) (8 * d);
        int need = 0;
        int[] widths = new int[t.length];
        for (int i = 0; i < t.length; i++) {
            widths[i] = Math.max((int) (64 * d), (int) Math.ceil(tp.measureText(t[i][0])) + (int) (28 * d));
            need += widths[i];
        }
        final boolean evenWidth = need <= getResources().getDisplayMetrics().widthPixels - rowPad * 2;
        if (evenWidth) {
            // everything fits: hand out the spare width evenly, in real pixels (a weight does not work inside a scroll view)
            int spare = (getResources().getDisplayMetrics().widthPixels - rowPad * 2 - need) / t.length;
            for (int i = 0; i < t.length; i++) widths[i] += spare;
        }
        for (int i = 0; i < t.length; i++) {
            final String[] x = t[i];
            final int idx = i;
            android.widget.LinearLayout col = new android.widget.LinearLayout(this);
            col.setOrientation(android.widget.LinearLayout.VERTICAL); col.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            int icon = (int) (36 * d);
            col.setPadding((int) (2 * d), 0, (int) (2 * d), 0);
            col.setClipChildren(false);
            col.setClipToPadding(false);
            col.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                    widths[idx], android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
            ImageView ic = new ImageView(this);
            ic.setImageResource(icons[i]); ic.setColorFilter(getColor(R.color.primary));
            ic.setPadding(0, (int) (10 * d), 0, 0);
            col.addView(ic, new android.widget.LinearLayout.LayoutParams(icon, icon + (int) (10 * d)));
            TextView tv = new TextView(this);
            tv.setText(x[0]); tv.setTextSize(labelSp); tv.setGravity(android.view.Gravity.CENTER);
            tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            tv.setSingleLine(true);
            tv.setEllipsize(null);
            tv.setIncludeFontPadding(false);
            tv.setTextColor(i == 0 ? getColor(R.color.text) : getColor(R.color.text2));
            tv.setPadding(0, (int) (9 * d), 0, (int) (9 * d));
            col.addView(tv, new android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
            View ul = new View(this);
            ul.setBackgroundColor(i == 0 ? getColor(R.color.primary) : 0);
            android.widget.LinearLayout.LayoutParams ulp = new android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (3 * d));
            ulp.setMargins((int) (12 * d), 0, (int) (12 * d), 0);
            col.addView(ul, ulp);
            col.setOnClickListener(v -> {
                if (x[1].isEmpty()) { etLink.requestFocus(); ((android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(etLink, 0); }
                else if (x[1].equals("more")) {
                    showMore();
                } else openSite(x[1]);
            });
            row.addView(col);
        }
        Runnable go = () -> {
            String q = etLink.getText() == null ? "" : etLink.getText().toString().trim();
            if (q.isEmpty()) return;
            String u = extractUrl(q);
            if (u != null) { etLink.setText(u); analyze(); return; }
            try { openSite("https://m.youtube.com/results?search_query=" + java.net.URLEncoder.encode(q, "UTF-8")); } catch (Exception ignored) {}
        };
        findViewById(R.id.btnSearch).setOnClickListener(v -> go.run());
        etLink.setOnEditorActionListener((v, a, e) -> { go.run(); return true; });
    }

    /** The More list: a plain dialog of rows, so no menu-icon machinery can fail when it opens. */
    private void showMore() {
        try {
            final String[][] mm = {{S.tr("كيف أنزّل", "How to download"), "howto"}, {S.tr("سناب شات", "Snapchat"), "https://www.snapchat.com/"}, {"X", "https://x.com/"}, {"Reddit", "https://www.reddit.com/"}, {"Pinterest", "https://www.pinterest.com/"}, {"Vimeo", "https://vimeo.com/"}, {"Dailymotion", "https://www.dailymotion.com/"}};
            final int[] marks = {R.drawable.ic_nav_download, R.drawable.ic_t_snapchat, R.drawable.ic_t_x, R.drawable.ic_t_reddit,
                    R.drawable.ic_t_pinterest, R.drawable.ic_t_vimeo, R.drawable.ic_t_dailymotion};
            final android.app.Dialog dlg = new android.app.Dialog(this);
            android.widget.LinearLayout box = new android.widget.LinearLayout(this);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setPadding(dp(8), dp(12), dp(8), dp(12));
            box.setBackgroundColor(getColor(R.color.surface));
            for (int k = 0; k < mm.length; k++) {
                final String[] it = mm[k];
                android.widget.LinearLayout row = new android.widget.LinearLayout(this);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(12), dp(24), dp(12));
                ImageView ic = new ImageView(this);
                ic.setImageResource(marks[k]);
                ic.setColorFilter(getColor(R.color.primary));
                row.addView(ic, new android.widget.LinearLayout.LayoutParams(dp(28), dp(28)));
                TextView tv = new TextView(this);
                tv.setText(it[0]); tv.setTextSize(17); tv.setTextColor(getColor(R.color.text));
                tv.setPadding(dp(16), 0, 0, 0);
                row.addView(tv);
                row.setOnClickListener(v -> {
                    dlg.dismiss();
                    try {
                        if (it[1].equals("howto")) startActivity(new Intent(this, SitesActivity.class));
                        else openSite(it[1]);
                    } catch (Throwable e) {
                        android.widget.Toast.makeText(this, S.tr("تعذّر فتح هذه الصفحة", "Could not open this page"), android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
                box.addView(row);
            }
            TextView credit = new TextView(this);
            String by = "Developer by ᎪᏰᎠᎬᏞᏒᎪᎻᎷᎪᏁ \u2665";
            android.text.SpannableString cs = new android.text.SpannableString(by);
            cs.setSpan(new android.text.style.ForegroundColorSpan(0xFFE53935), by.length() - 1, by.length(), 0);
            credit.setText(cs);
            try { credit.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this, R.font.noto_cherokee)); } catch (Throwable ignored) {}
            credit.setTextColor(getColor(R.color.text2)); credit.setTextSize(13);
            credit.setGravity(android.view.Gravity.CENTER);
            credit.setPadding(dp(16), dp(10), dp(16), dp(4));
            box.addView(credit);
            dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            dlg.setContentView(box);
            dlg.show();
        } catch (Throwable e) {
            android.widget.Toast.makeText(this, S.tr("تعذّر فتح القائمة", "Could not open the list"), android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void paste() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData d = cm.getPrimaryClip();
        if (d != null && d.getItemCount() > 0 && d.getItemAt(0).getText() != null) {
            String t = d.getItemAt(0).getText().toString();
            String u = extractUrl(t);
            etLink.setText(u != null ? u : t.trim());
        }
    }

    /** Puts the home bar back to its empty state. */
    private void clearBar() {
        showError(null);
        info = null; infoUrl = null; imageUrls = null;
        chips.removeAllViews();
        resultBox.setVisibility(View.GONE);
        progAnalyze.setVisibility(View.GONE);
        btnAnalyze.setEnabled(true);
    }

    private void showError(String m) {
        tvError.setText(m); tvError.setVisibility(m == null ? View.GONE : View.VISIBLE);
        if (btnRetry != null) btnRetry.setVisibility(m == null ? View.GONE : View.VISIBLE);
    }

    private void analyze() {
        String raw = etLink.getText() == null ? "" : etLink.getText().toString();
        String url = Quality.normalize(extractUrl(raw));
        if (url == null) { showError(S.tr("الصق رابطاً صحيحاً يبدأ بـ http", "Paste a valid link starting with http")); return; }
        showError(null);
        resultBox.setVisibility(View.GONE);
        progAnalyze.setVisibility(View.VISIBLE);
        btnAnalyze.setEnabled(false);
        new Thread(() -> {
            try {
                String lu = url.toLowerCase();
                boolean direct = lu.matches(".*\\.(jpg|jpeg|png|webp|gif)(\\?.*)?$");
                if (direct) {
                    ImageFetcher.Result ir = ImageFetcher.resolve(url);
                    if (!ir.images.isEmpty()) { runOnUiThread(() -> showImages(url, ir)); return; }
                }
                Engine.ensure(this);
                YoutubeDLRequest r = new YoutubeDLRequest(url);
                r.addOption("--no-playlist");
                r.addOption("--socket-timeout", "10");
                r.addOption("--cache-dir", Engine.cacheDir(this).getAbsolutePath());
                Cookies.apply(this, r, new java.io.File(getCacheDir(), "info"));
                VideoInfo vi;
                try {
                    vi = YoutubeDL.getInstance().getInfo(r);
                } catch (Throwable t0) {
                    try {
                        ImageFetcher.Result ir = ImageFetcher.resolve(url);
                        if (!ir.images.isEmpty()) { runOnUiThread(() -> showImages(url, ir)); return; }
                    } catch (Throwable ignored) {}
                    throw t0;
                }
                Quality.remember(url, vi);
                runOnUiThread(() -> showInfo(url, vi));
            } catch (Throwable t) {
                runOnUiThread(() -> { progAnalyze.setVisibility(View.GONE); btnAnalyze.setEnabled(true); showError(Engine.friendly(t)); });
            }
        }).start();
    }

    private void showImages(String url, ImageFetcher.Result ir) {
        progAnalyze.setVisibility(View.GONE); btnAnalyze.setEnabled(true);
        info = null; infoUrl = url; imageUrls = ir.images; imageIndex = ir.index;
        tvTitle.setText(ir.title);
        tvMeta.setText(S.tr("صورة من الصفحة", "Photo from the page") + (ir.images.size() > 1 ? " (" + ir.images.size() + ")" : ""));
        Images.load(ir.images.get(ir.index), ivThumb);
        chips.removeAllViews();
        Chip c = chip(ir.images.size() > 1 ? S.tr("صور (", "Photos (") + ir.images.size() + ")" : S.tr("صورة", "Photo"), -2, false);
        chips.addView(c); chips.check(c.getId());
        resultBox.setVisibility(View.VISIBLE);
    }

    private void showInfo(String url, VideoInfo vi) {
        progAnalyze.setVisibility(View.GONE); btnAnalyze.setEnabled(true);
        info = vi; infoUrl = url; imageUrls = null;
        tvTitle.setText(vi.getTitle());
        int d = vi.getDuration();
        String meta = d > 0 ? String.format("%d:%02d", d / 60, d % 60) : "";
        if (vi.getUploader() != null) meta = (vi.getUploader() + (meta.isEmpty() ? "" : "  •  " + meta));
        tvMeta.setText(meta);
        Images.load(vi.getThumbnail(), ivThumb);
        List<Quality.Opt> opts = Quality.buildOpts(vi);
        chips.removeAllViews();
        for (Quality.Opt o : opts) chips.addView(chip(o.label, o.h, o.audio));
        int sel = Quality.selFor(opts);
        if (sel < chips.getChildCount()) chips.check(chips.getChildAt(sel).getId());
        resultBox.setVisibility(View.VISIBLE);
    }

    private Chip chip(String text, int height, boolean audio) {
        Chip c = new Chip(this);
        c.setText(text); c.setCheckable(true); c.setId(View.generateViewId());
        c.setTag(new int[]{height, audio ? 1 : 0});
        return c;
    }

    static String fmtFor(int h) {
        if (h <= 0) return "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b";
        return "bv*[height<=" + h + "][ext=mp4]+ba[ext=m4a]/b[height<=" + h + "][ext=mp4]/bv*[height<=" + h + "]+ba/b[height<=" + h + "]/b";
    }

    private void startDownload() {
        if (info == null && imageUrls == null) return;
        Chip c = chips.findViewById(chips.getCheckedChipId());
        if (c == null) return;
        int[] t = (int[]) c.getTag();
        if (info != null) S.put("last_h", t[1] == 1 ? -1 : t[0]);
        if (info == null) {
            if (imageUrls.size() > 1) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this).setTitle(S.tr("خيارات التنزيل", "Download options"))
                        .setItems(new String[]{S.tr("تنزيل هذا الملف", "Download this media file"), S.tr("تنزيل الكل (", "Download all media files (") + imageUrls.size() + ")"},
                                (d, w) -> queueImages(w == 0 ? imageUrls.subList(imageIndex, imageIndex + 1) : imageUrls, c.getText().toString())).show();
            } else queueImages(imageUrls, c.getText().toString());
            return;
        }
        Item it = new Item();
        it.duration = info.getDuration();
        it.id = UUID.randomUUID().toString().substring(0, 12);
        it.url = infoUrl; it.title = info.getTitle() == null ? infoUrl : info.getTitle();
        it.thumb = info.getThumbnail(); it.label = c.getText().toString();
        it.audio = t[1] == 1; it.fmt = fmtFor(t[0]); it.status = Item.QUEUED; it.created = System.currentTimeMillis();
        Store.add(it);
        DownloadService.start(this, it.id);
        Toast.makeText(this, S.tr("بدأ التنزيل", "Download started"), Toast.LENGTH_SHORT).show();
    }

    private void queueImages(List<String> urls, String label) {
        Item im = new Item();
        im.id = UUID.randomUUID().toString().substring(0, 12);
        im.url = infoUrl; im.title = tvTitle.getText().toString(); im.thumb = urls.get(0);
        im.label = urls.size() > 1 ? S.tr("صور (", "Photos (") + urls.size() + ")" : S.tr("صورة", "Photo");
        im.image = true; im.fmt = android.text.TextUtils.join("\n", urls);
        im.status = Item.QUEUED; im.created = System.currentTimeMillis();
        Store.add(im);
        DownloadService.start(this, im.id);
        Toast.makeText(this, S.tr("بدأ التنزيل", "Download started"), Toast.LENGTH_SHORT).show();
    }

    static void retry(Context c, Item it) {
        it.status = Item.QUEUED; it.error = null; it.progress = 0;
        Store.save(); Store.changed(true);
        DownloadService.start(c, it.id);
    }

    /**
     * Silent engine update. It waits for the app to go quiet first: the download is several megabytes and it
     * used to start the moment the app opened, competing with whatever the person did next.
     */
    private void updateEngine(boolean unused) {
        new Thread(() -> {
            try {
                boolean oldBase = Engine.oldBase(this);   // a bundled engine this old updates early, not after 45s
                Thread.sleep(oldBase ? 8000 : 45000);
                for (int i = 0; i < 6 && Engine.busy(); i++) Thread.sleep(30000);
                if (Engine.busy()) return;                       // still busy: next app open
                if (!oldBase && !Engine.dueForUpdate(this)) return;
                Engine.update(this);
            } catch (Throwable ignored) { }
        }).start();
    }

    private void showTab() {
        tabDownload.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        tabPlay.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        tabSettings.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        if (btnBackPage != null) btnBackPage.setVisibility(tab == 1 && LoginActivity.alive ? View.VISIBLE : View.GONE);
        if (tab == 2) settingsUi.build();
        refresh();
    }

    /**
     * Puts a back arrow beside the Play tab's title, shown only while the browser page that started the
     * download is still open: it takes him back to that page exactly where he left it.
     */
    private void buildPlayHeader() {
        if (!(tabPlay instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup play = (android.view.ViewGroup) tabPlay;
        if (play.getChildCount() == 0) return;
        View title = play.getChildAt(0);
        play.removeViewAt(0);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(8), dp(10), 0);
        head.addView(title, new LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(getColor(R.color.primary));
        back.setBackgroundResource(android.R.color.transparent);
        back.setContentDescription(S.tr("رجوع إلى الصفحة", "Back to the page"));
        back.setVisibility(View.GONE);
        back.setOnClickListener(v -> finish());
        head.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        btnBackPage = back;

        play.addView(head, 0);
    }

    /** Back on the Play tab returns to the page the download came from, when that page is still open. */    @Override public void onBackPressed() {
        if (tab == 1 && LoginActivity.alive && btnBackPage != null && btnBackPage.getVisibility() == View.VISIBLE) {
            finish();
            return;
        }
        super.onBackPressed();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 77) {
            if (res == RESULT_OK && data != null && data.getStringExtra("url") != null) {
                tab = 0;
                ((com.google.android.material.bottomnavigation.BottomNavigationView) findViewById(R.id.bottomNav)).setSelectedItemId(R.id.nav_download);
                showError(null);
            } else if (tab == 2) settingsUi.build();
        }
    }

    /** A download just started here: say so, and offer the way to it without leaving the screen. */
    void downloaded() {
        try {
            com.google.android.material.bottomnavigation.BottomNavigationView nav = findViewById(R.id.bottomNav);
            com.google.android.material.snackbar.Snackbar sb = com.google.android.material.snackbar.Snackbar.make(nav, S.tr("جاري التنزيل", "Downloading"), com.google.android.material.snackbar.Snackbar.LENGTH_LONG);
            sb.setAction(S.tr("فتح", "Open"), v -> nav.setSelectedItemId(R.id.nav_play));
            sb.setAnchorView(nav);
            sb.setBackgroundTint(getColor(R.color.primary));
            sb.setTextColor(getColor(R.color.on_primary));
            sb.setActionTextColor(getColor(R.color.on_primary));
            sb.show();
        } catch (Throwable ignored) { }
    }

    private void refresh() {
        List<Item> done = new ArrayList<>();
        for (Item i : Store.snapshot()) {
            if (i.status != Item.DONE || i.uri == null) continue;
            if (PlayAdapter.sizeOf(this, i) < 0) { Store.remove(i); continue; }
            done.add(i);
        }
        if (tab == 1 || playAdapter.getItemCount() != done.size()) playAdapter.set(done);
        tvPlayEmpty.setVisibility(done.isEmpty() ? View.VISIBLE : View.GONE);
        Store.badge(findViewById(R.id.bottomNav), R.id.nav_play);
        refreshDl();
    }

    private void refreshDl() {
        List<Item> act = new ArrayList<>();
        for (Item i : Store.snapshot()) if (i.status != Item.DONE) act.add(i);
        adapter.set(act);
        findViewById(R.id.activeBox).setVisibility(act.isEmpty() ? View.GONE : View.VISIBLE);
        int run = 0;
        for (Item i : act) if (i.status == Item.QUEUED || i.status == Item.RUNNING) run++;
        tvEmpty.setVisibility(run == 0 ? View.GONE : View.VISIBLE);
        tvEmpty.setText(S.tr("⬇ قيد التنزيل (" + run + ") · افتح تبويب تشغيل", "⬇ Downloading (" + run + ") · open the Play tab"));
        tvEmpty.setOnClickListener(v -> ((com.google.android.material.bottomnavigation.BottomNavigationView) findViewById(R.id.bottomNav)).setSelectedItemId(R.id.nav_play));
        Storage.maybeAsk(this);
    }

    @Override protected void onResume() { super.onResume(); Storage.onResume(this); refresh(); }
}
