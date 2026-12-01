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
import android.widget.ImageView;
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
    private ImageView ivThumb;
    private View resultBox;
    private ChipGroup chips;
    private Adapter adapter;
    private VideoInfo info;
    private String infoUrl;
    private boolean autoPick;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        S.init(this);
        Store.init(this);
        etLink = findViewById(R.id.etLink); btnAnalyze = findViewById(R.id.btnAnalyze);
        btnDownload = findViewById(R.id.btnDownload);
        progAnalyze = findViewById(R.id.progAnalyze); tvError = findViewById(R.id.tvError);
        tvTitle = findViewById(R.id.tvTitle); tvMeta = findViewById(R.id.tvMeta); tvEmpty = findViewById(R.id.tvActive);
        ivThumb = findViewById(R.id.ivThumb); resultBox = findViewById(R.id.resultBox); chips = findViewById(R.id.chips);
        RecyclerView list = findViewById(R.id.list);
        adapter = new Adapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        list.setItemAnimator(null);

        findViewById(R.id.btnPaste).setOnClickListener(v -> { paste(); if (extractUrl(etLink.getText().toString()) != null) analyze(); });
        
        btnDownload.setOnClickListener(v -> startDownload());
        findViewById(R.id.btnClear).setOnClickListener(v -> Store.clearFinished());
        tabDownload = findViewById(R.id.tabDownload); tabPlay = findViewById(R.id.tabPlay); tabSettings = findViewById(R.id.tabSettings);
        tvPlayEmpty = findViewById(R.id.tvPlayEmpty);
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
        if (i != null && Intent.ACTION_SEND.equals(i.getAction())) {
            String t = i.getStringExtra(Intent.EXTRA_TEXT);
            String u = extractUrl(t);
            if (u != null) { etLink.setText(u); analyze(); }
        }
    }

    static String extractUrl(String t) {
        if (t == null) return null;
        Matcher m = Pattern.compile("https?://\\S+").matcher(t);
        return m.find() ? m.group() : null;
    }

    private void openSite(String url) {
        startActivityForResult(new Intent(this, LoginActivity.class).putExtra("url", url), 77);
    }

    private void buildTopTabs() {
        android.widget.LinearLayout row = findViewById(R.id.topTabs);
        float d = getResources().getDisplayMetrics().density;
        String[][] t = {
                {S.tr("بحث", "Search"), ""},
                {S.tr("يوتيوب", "YouTube"), "https://m.youtube.com/"},
                {S.tr("موسيقى", "Music"), "https://music.youtube.com/"},
                {S.tr("تيك توك", "TikTok"), "https://www.tiktok.com/"},
                {S.tr("فيسبوك", "Facebook"), "https://m.facebook.com/"},
                {S.tr("إنستغرام", "Instagram"), "https://www.instagram.com/"},
                {S.tr("المزيد", "More"), "more"}};
        int[] icons = {R.drawable.ic_t_search, R.drawable.ic_t_youtube, R.drawable.ic_t_music, R.drawable.ic_t_tiktok, R.drawable.ic_t_facebook, R.drawable.ic_t_instagram, R.drawable.ic_t_more};
        for (int i = 0; i < t.length; i++) {
            final String[] x = t[i];
            android.widget.LinearLayout col = new android.widget.LinearLayout(this);
            col.setOrientation(android.widget.LinearLayout.VERTICAL); col.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            col.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
            ImageView ic = new ImageView(this);
            ic.setImageResource(icons[i]); ic.setColorFilter(getColor(R.color.primary));
            ic.setPadding(0, (int) (6 * d), 0, 0);
            col.addView(ic, new android.widget.LinearLayout.LayoutParams((int) (30 * d), (int) (30 * d)));
            TextView tv = new TextView(this);
            tv.setText(x[0]); tv.setTextSize(14); tv.setGravity(android.view.Gravity.CENTER);
            tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            tv.setTextColor(i == 0 ? getColor(R.color.text) : getColor(R.color.text2));
            tv.setPadding(0, (int) (2 * d), 0, (int) (8 * d));
            View ul = new View(this);
            ul.setBackgroundColor(i == 0 ? getColor(R.color.primary) : 0);
            col.addView(tv); col.addView(ul, new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (3 * d)));
            col.setOnClickListener(v -> {
                if (x[1].isEmpty()) { etLink.requestFocus(); ((android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(etLink, 0); }
                else if (x[1].equals("more")) {
                    androidx.appcompat.widget.PopupMenu pm = new androidx.appcompat.widget.PopupMenu(this, v);
                    String[][] mm = {{S.tr("سناب شات", "Snapchat"), "https://www.snapchat.com/"}, {"X", "https://x.com/"}, {"Reddit", "https://www.reddit.com/"}, {"Pinterest", "https://www.pinterest.com/"}, {"Vimeo", "https://vimeo.com/"}, {"Dailymotion", "https://www.dailymotion.com/"}};
                    pm.setForceShowIcon(true);
                    for (int k = 0; k < mm.length; k++) { android.view.MenuItem mi0 = pm.getMenu().add(0, k, k, mm[k][0]); mi0.setIcon(R.drawable.ic_t_globe); mi0.setIconTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.primary))); }
                    pm.setOnMenuItemClickListener(mi -> { openSite(mm[mi.getItemId()][1]); return true; });
                    pm.show();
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

    private void paste() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData d = cm.getPrimaryClip();
        if (d != null && d.getItemCount() > 0 && d.getItemAt(0).getText() != null) {
            String t = d.getItemAt(0).getText().toString();
            String u = extractUrl(t);
            etLink.setText(u != null ? u : t.trim());
        }
    }

    private void showError(String m) {
        tvError.setText(m); tvError.setVisibility(m == null ? View.GONE : View.VISIBLE);
    }

    private void analyze() {
        String raw = etLink.getText() == null ? "" : etLink.getText().toString();
        String url = extractUrl(raw);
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
        TreeSet<Integer> hs = new TreeSet<>();
        if (vi.getFormats() != null) for (VideoFormat f : vi.getFormats()) {
            String vc = f.getVcodec();
            if (f.getHeight() >= 144 && vc != null && !vc.equals("none")) hs.add(f.getHeight());
        }
        chips.removeAllViews();
        List<Integer> desc = new ArrayList<>(hs.descendingSet());
        if (desc.size() > 6) desc = desc.subList(0, 6);
        int checked = -1;
        for (int h : desc) {
            Chip c = chip(S.tr("فيديو ", "Video ") + h + "p", h, false);
            chips.addView(c);
            if (checked < 0 && h <= 720) checked = c.getId();
        }
        if (desc.isEmpty()) {
            Chip c = chip(getString(R.string.best), 0, false);
            chips.addView(c); checked = c.getId();
        }
        Chip a = chip(getString(R.string.audio_mp3), -1, true);
        chips.addView(a);
        if (checked < 0) checked = chips.getChildAt(0).getId();
        int lastH = S.p.getInt("last_h", -9);
        if (lastH != -9) {
            int best = -1, bd = Integer.MAX_VALUE;
            for (int i = 0; i < chips.getChildCount(); i++) {
                int[] tg = (int[]) chips.getChildAt(i).getTag();
                if (lastH == -1 ? tg[1] == 1 : (tg[1] == 0 && tg[0] > 0 && Math.abs(tg[0] - lastH) < bd)) { best = chips.getChildAt(i).getId(); bd = lastH == -1 ? 0 : Math.abs(tg[0] - lastH); }
            }
            if (best >= 0) checked = best;
        }
        chips.check(checked);
        resultBox.setVisibility(View.VISIBLE);
        if (autoPick) { autoPick = false; showPicker(); }
    }

    /** Picker shown right after the arrow is tapped in the browser: video qualities, MP3 audio, last choice preselected. */
    private void showPicker() {
        int n = chips.getChildCount();
        String[] names = new String[n]; int cur = 0;
        for (int i = 0; i < n; i++) {
            Chip c = (Chip) chips.getChildAt(i);
            names[i] = c.getText().toString();
            if (c.getId() == chips.getCheckedChipId()) cur = i;
        }
        final int[] sel = {cur};
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(S.tr("اختر الصيغة والجودة", "Choose format and quality"))
                .setSingleChoiceItems(names, cur, (dlg, w) -> sel[0] = w)
                .setPositiveButton(S.tr("تنزيل", "Download"), (dlg, w) -> { chips.check(chips.getChildAt(sel[0]).getId()); startDownload(); })
                .setNegativeButton(S.tr("إلغاء", "Cancel"), null).show();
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

    /** Silent background engine update on every app open. Failures are ignored (offline etc). */
    private void updateEngine(boolean unused) {
        new Thread(() -> { try { Engine.update(this); } catch (Throwable ignored) {} }).start();
    }

    private void showTab() {
        tabDownload.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        tabPlay.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        tabSettings.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        if (tab == 2) settingsUi.build();
        refresh();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 77) {
            if (res == RESULT_OK && data != null && data.getStringExtra("url") != null) {
                tab = 0;
                ((com.google.android.material.bottomnavigation.BottomNavigationView) findViewById(R.id.bottomNav)).setSelectedItemId(R.id.nav_download);
                etLink.setText(data.getStringExtra("url"));
                autoPick = true;
                analyze();
            } else if (tab == 2) settingsUi.build();
        }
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
    }

    @Override protected void onResume() { super.onResume(); refresh(); }
}
