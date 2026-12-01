package com.abdo.tanzeel;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoFormat;
import com.yausername.youtubedl_android.mapper.VideoInfo;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

/**
 * The "Download video as" sheet: a bottom sheet that rises over the page the person is on, so nothing
 * navigates away and the page keeps its scroll position. It opens at once with a spinner and a disabled
 * Download button, fills the moment the extractor answers, and remembers the formats of a link so the
 * second open is instant.
 */
final class Quality {

    /** A chip/row option: label, video height, audio flag, m4a (keep the original audio, no MP3 conversion). */
    static final class Opt {
        final String label; final int h; final boolean audio, m4a;
        Opt(String l, int h, boolean a) { this(l, h, a, false); }
        Opt(String l, int hh, boolean a, boolean m) { label = l; h = hh; audio = a; m4a = m; }
    }

    /** What the sheet needs about a link, kept so reopening it is instant. */
    static final class Cached {
        String url, title, thumb;
        int duration;
        List<Integer> heights = new ArrayList<>();
        java.util.Set<Integer> muxed = new java.util.HashSet<>();
        Map<Integer, Long> videoSize = new HashMap<>();
        long audioSize, mp3Size;
        String infoJson;
    }

    private static final LinkedHashMap<String, Cached> CACHE =
            new LinkedHashMap<String, Cached>(8, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, Cached> e) { return size() > 8; }
            };

    private Quality() {}

    /** Chips for the home screen: up to six video heights, then the MP3 track. */
    static List<Opt> buildOpts(VideoInfo vi) {
        Cached c = cached("", vi);
        List<Opt> out = new ArrayList<>();
        for (int h : c.heights) out.add(new Opt(S.tr("فيديو ", "Video ") + h + "p", h, false));
        if (out.isEmpty()) out.add(new Opt(S.tr("أفضل جودة", "Best quality"), 0, false));
        out.add(new Opt(S.tr("صوت فقط (MP3)", "Audio only (MP3)"), -1, true));
        return out;
    }

    static int selFor(List<Opt> opts) {
        int lastH = S.p.getInt("last_h", -9);
        if (lastH <= -1) {
            for (int i = 0; i < opts.size(); i++) if (opts.get(i).audio) return i;
        } else {
            int best = -1, bd = Integer.MAX_VALUE;
            for (int i = 0; i < opts.size(); i++) {
                Opt o = opts.get(i);
                if (!o.audio && o.h > 0 && Math.abs(o.h - lastH) < bd) { bd = Math.abs(o.h - lastH); best = i; }
            }
            if (best >= 0) return best;
        }
        for (int i = 0; i < opts.size(); i++) {
            Opt o = opts.get(i);
            if (!o.audio && o.h > 0 && o.h <= 720) return i;
        }
        return 0;
    }

    static Cached cached(String url, VideoInfo vi) {
        Cached c = new Cached();
        c.url = url; c.title = vi.getTitle(); c.thumb = vi.getThumbnail(); c.duration = vi.getDuration();
        TreeSet<Integer> hs = new TreeSet<>();
        long audio = 0;
        if (vi.getFormats() != null) for (VideoFormat f : vi.getFormats()) {
            long sz = f.getFileSize() > 0 ? f.getFileSize() : f.getFileSizeApproximate();
            String vc = f.getVcodec(), ac = f.getAcodec();
            boolean hasVideo = vc != null && !vc.equals("none");
            boolean hasAudio = ac != null && !ac.equals("none");
            if (hasVideo && f.getHeight() >= 144) {
                hs.add(f.getHeight());
                if (hasAudio) c.muxed.add(f.getHeight());
                Long old = c.videoSize.get(f.getHeight());
                if (old == null || sz > old) c.videoSize.put(f.getHeight(), sz);
            } else if (!hasVideo && hasAudio) {
                if (sz > audio) audio = sz;
            }
        }
        List<Integer> desc = new ArrayList<>(hs.descendingSet());
        if (desc.size() > 6) desc = desc.subList(0, 6);
        c.heights = desc;
        c.audioSize = audio;
        // MP3 is re-encoded, so its size is an estimate: about 160 kbit/s of the video's length.
        c.mp3Size = vi.getDuration() > 0 ? (long) vi.getDuration() * 160000L / 8 : 0;
        return c;
    }

    /** Same thing as {@link #cached} but read from the json the extractor printed, so the json can be kept too. */
    static Cached cachedFromJson(String url, String json) throws Exception {
        org.json.JSONObject o = new org.json.JSONObject(json);
        Cached c = new Cached();
        c.url = url;
        c.title = o.optString("title", null);
        c.thumb = o.optString("thumbnail", null);
        c.duration = o.optInt("duration", 0);
        TreeSet<Integer> hs = new TreeSet<>();
        long audio = 0;
        org.json.JSONArray fs = o.optJSONArray("formats");
        if (fs != null) for (int i = 0; i < fs.length(); i++) {
            org.json.JSONObject f = fs.getJSONObject(i);
            long sz = f.optLong("filesize", 0);
            if (sz <= 0) sz = f.optLong("filesize_approx", 0);
            String vc = f.optString("vcodec", null), ac = f.optString("acodec", null);
            int hh = f.optInt("height", 0);
            boolean hasVideo = vc != null && !"none".equals(vc);
            boolean hasAudio = ac != null && !"none".equals(ac);
            if (hasVideo && hh >= 144) {
                hs.add(hh);
                if (hasAudio) c.muxed.add(hh);
                Long old = c.videoSize.get(hh);
                if (old == null || sz > old) c.videoSize.put(hh, sz);
            } else if (!hasVideo && hasAudio) {
                if (sz > audio) audio = sz;
            }
        }
        List<Integer> desc = new ArrayList<>(hs.descendingSet());
        if (desc.size() > 6) desc = desc.subList(0, 6);
        c.heights = desc;
        c.audioSize = audio;
        c.mp3Size = c.duration > 0 ? (long) c.duration * 160000L / 8 : 0;
        return c;
    }

    static void remember(String url, VideoInfo vi) {
        if (url == null || vi == null) return;
        synchronized (CACHE) { CACHE.put(url, cached(url, vi)); }
    }

    // ---------------------------------------------------------------- sheet

    private static final class Row {
        String section, key, label, size, note;
        boolean audio, m4a;
        int h;
        Row(String s, String k, String l, String sz, boolean a, boolean m, int hh) {
            section = s; key = k; label = l; size = sz; audio = a; m4a = m; h = hh;
        }
    }

    private static final class Sheet {
        Activity act;
        String url;
        BottomSheetDialog dialog;
        LinearLayout content;
        MaterialButton download;
        Cached data;
        String selKey;
        boolean expanded;
        float d;
        int dp(int v) { return (int) (v * d); }
        int color(int id) { return act.getColor(id); }
    }

    /** Opens the sheet over whatever the person is looking at. */
    static void show(final Activity act, final String url) {
        if (act == null || url == null || act.isFinishing()) return;
        final Sheet s = new Sheet();
        s.act = act; s.url = url;
        s.d = act.getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(s.color(R.color.surface));
        root.setPadding(s.dp(20), 0, s.dp(20), s.dp(16));

        // drag handle
        View handle = new View(act);
        GradientDrawable hg = new GradientDrawable();
        hg.setColor(s.color(R.color.text2));
        hg.setCornerRadius(s.dp(2));
        handle.setBackground(hg);
        handle.setAlpha(0.45f);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(s.dp(36), s.dp(4));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        hp.topMargin = s.dp(10);
        hp.bottomMargin = s.dp(14);
        root.addView(handle, hp);

        TextView title = new TextView(act);
        title.setText(S.tr("تنزيل الفيديو بصيغة", "Download video as"));
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(s.color(R.color.text));
        title.setPadding(0, 0, 0, s.dp(4));
        root.addView(title);

        ScrollView sc = new ScrollView(act);
        sc.setVerticalScrollBarEnabled(false);
        s.content = new LinearLayout(act);
        s.content.setOrientation(LinearLayout.VERTICAL);
        sc.addView(s.content);
        root.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        s.download = new MaterialButton(act);
        s.download.setText(S.tr("تنزيل", "Download"));
        s.download.setTextSize(16);
        s.download.setEnabled(false);
        s.download.setCornerRadius(s.dp(26));
        s.download.setBackgroundTintList(android.content.res.ColorStateList.valueOf(s.color(R.color.primary)));
        s.download.setTextColor(s.color(R.color.on_primary));
        s.download.setOnClickListener(v -> enqueue(s));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dp(52));
        bp.topMargin = s.dp(10);
        root.addView(s.download, bp);

        s.dialog = new BottomSheetDialog(act);
        s.dialog.setContentView(root);
        s.dialog.show();

        Cached c;
        synchronized (CACHE) { c = CACHE.get(url); }
        if (c != null) {
            s.data = c;
            s.selKey = defaultKey(c);
            render(s);
        } else {
            render(s);
            extract(s);
        }
    }

    /** Loading state, or the grouped list. Download stays disabled until there is a row to pick. */
    private static void render(Sheet s) {
        s.content.removeAllViews();
        if (s.data == null) {
            LinearLayout row = new LinearLayout(s.act);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(s.dp(4), s.dp(30), s.dp(4), s.dp(30));
            ProgressBar pb = new ProgressBar(s.act);
            pb.setIndeterminate(true);
            row.addView(pb, new LinearLayout.LayoutParams(s.dp(26), s.dp(26)));
            TextView t = new TextView(s.act);
            t.setText(S.tr("جاري التحليل...", "Analyzing..."));
            t.setTextColor(s.color(R.color.text2));
            t.setTextSize(15);
            t.setPadding(s.dp(14), 0, 0, 0);
            row.addView(t);
            s.content.addView(row);
            s.download.setEnabled(false);
            return;
        }
        List<Row> rows = rows(s.data, s.expanded);
        if (s.selKey == null) s.selKey = defaultKey(s.data);
        String section = null;
        for (Row r : rows) {
            if (!r.section.equals(section)) {
                s.content.addView(header(s, r.section));
                section = r.section;
            }
            s.content.addView(rowView(s, r, r.key.equals(s.selKey)));
        }
        s.content.addView(moreRow(s));
        s.download.setEnabled(true);
    }

    private static List<Row> rows(Cached c, boolean expanded) {
        List<Row> out = new ArrayList<>();
        String music = S.tr("صوت", "Music"), video = S.tr("فيديو", "Video");
        out.add(new Row(music, "a_m4a", S.tr("سريع", "Fast"), size(c.audioSize), true, true, -1));
        out.add(new Row(music, "a_mp3", S.tr("MP3 كلاسيك", "Classic MP3"), size(c.mp3Size), true, false, -1));
        if (!c.heights.isEmpty()) {
            if (expanded) {
                for (int h : c.heights) {
                    Row r = new Row(video, "v:" + h, h + "p", size(videoSize(c, h)), false, false, h);
                    if (!c.muxed.contains(h)) r.note = S.tr("يدمج الصوت والفيديو", "merges video and audio");
                    out.add(r);
                }
            } else {
                int low = c.heights.get(c.heights.size() - 1);
                for (int h : c.heights) if (c.muxed.contains(h)) { low = h; break; }
                Row fast = new Row(video, "v:" + low, S.tr("سريع (", "Fast (") + low + "p)", size(videoSize(c, low)), false, false, low);
                if (!c.muxed.contains(low)) fast.note = S.tr("يدمج الصوت والفيديو", "merges video and audio");
                out.add(fast);
                int hq = c.heights.contains(720) ? 720 : c.heights.get(0);
                if (hq != low) {
                    Row high = new Row(video, "v:" + hq, S.tr("جودة عالية (", "High quality (") + hq + "p)", size(videoSize(c, hq)), false, false, hq);
                    if (!c.muxed.contains(hq)) high.note = S.tr("يدمج الصوت والفيديو", "merges video and audio");
                    out.add(high);
                }
            }
        }
        return out;
    }

    private static long videoSize(Cached c, int h) {
        Long v = c.videoSize.get(h);
        if (v == null || v <= 0) return 0;
        return v + Math.max(0, c.audioSize);
    }

    private static View header(Sheet s, String text) {
        TextView t = new TextView(s.act);
        t.setText(text);
        t.setTextSize(12);
        t.setTextColor(s.color(R.color.text2));
        t.setPadding(s.dp(2), s.dp(16), s.dp(2), s.dp(4));
        return t;
    }

    private static View rowView(final Sheet s, final Row r, boolean selected) {
        LinearLayout row = new LinearLayout(s.act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(s.dp(2), s.dp(12), s.dp(2), s.dp(12));
        row.setBackground(ripple(s));

        ImageView icon = new ImageView(s.act);
        icon.setImageResource(r.audio ? R.drawable.ic_t_music : R.drawable.ic_nav_play);
        icon.setColorFilter(s.color(R.color.text2));
        row.addView(icon, new LinearLayout.LayoutParams(s.dp(22), s.dp(22)));

        LinearLayout text = new LinearLayout(s.act);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(s.dp(14), 0, s.dp(8), 0);
        TextView label = new TextView(s.act);
        label.setText(r.label);
        label.setTextSize(16);
        label.setTextColor(s.color(R.color.text));
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        text.addView(label);
        if (r.note != null) {
            TextView note = new TextView(s.act);
            note.setText(r.note);
            note.setTextSize(11);
            note.setTextColor(s.color(R.color.text2));
            note.setSingleLine(true);
            text.addView(note);
        }
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (r.size != null) {
            TextView sz = new TextView(s.act);
            sz.setText(r.size);
            sz.setTextSize(13);
            sz.setTextColor(s.color(R.color.text2));
            sz.setPadding(0, 0, s.dp(12), 0);
            row.addView(sz);
        }
        row.addView(check(s, selected), new LinearLayout.LayoutParams(s.dp(24), s.dp(24)));

        row.setOnClickListener(v -> { s.selKey = r.key; render(s); });
        return row;
    }

    /** Filled violet circle with a tick when selected, a thin empty ring when not. */
    private static View check(Sheet s, boolean on) {
        TextView v = new TextView(s.act);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        if (on) {
            g.setColor(s.color(R.color.primary));
            v.setText("✓");
            v.setTextColor(s.color(R.color.on_primary));
        } else {
            g.setColor(0x00000000);
            g.setStroke(s.dp(2), s.color(R.color.text2));
        }
        v.setBackground(g);
        v.setGravity(Gravity.CENTER);
        v.setTextSize(13);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private static View moreRow(final Sheet s) {
        LinearLayout row = new LinearLayout(s.act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(s.dp(2), s.dp(14), s.dp(2), s.dp(14));
        row.setBackground(ripple(s));

        View line = new View(s.act);
        GradientDrawable lg = new GradientDrawable();
        lg.setColor(s.color(R.color.text2));
        line.setBackground(lg);
        line.setAlpha(0.2f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, s.dp(1)));
        lp.topMargin = s.dp(2);
        // the divider sits above the row
        s.content.addView(line, lp);

        TextView label = new TextView(s.act);
        label.setText(S.tr("مزيد من الصيغ", "More formats"));
        label.setTextSize(15);
        label.setTextColor(s.color(R.color.text));
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView all = new TextView(s.act);
        all.setText(s.expanded ? S.tr("أقل ›", "Less ›") : S.tr("الكل ›", "All ›"));
        all.setTextSize(14);
        all.setTextColor(s.color(R.color.primary));
        row.addView(all);

        row.setOnClickListener(v -> { s.expanded = !s.expanded; render(s); });
        return row;
    }

    private static GradientDrawable ripple(Sheet s) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x00000000);
        return g;
    }

    private static String size(long bytes) {
        if (bytes <= 0) return null;
        double mb = bytes / 1048576.0;
        if (mb >= 1) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
    }

    /** The last choice if it still exists, else 720p when there is one, else the best video. */
    private static String defaultKey(Cached c) {
        int lastH = S.p.getInt("last_h", -9);
        if (lastH == -2) return "a_m4a";
        if (lastH == -1) return "a_mp3";
        if (lastH >= 0 && !c.heights.isEmpty()) {
            int best = -1, bd = Integer.MAX_VALUE;
            for (int h : c.heights) if (Math.abs(h - lastH) < bd) { bd = Math.abs(h - lastH); best = h; }
            if (best > 0) return "v:" + best;
        }
        if (c.heights.contains(720)) return "v:720";
        if (!c.heights.isEmpty()) {
            for (int h : c.heights) if (h <= 720) return "v:" + h;
            return "v:" + c.heights.get(0);
        }
        return "a_mp3";
    }

    /** Extracts in the background and fills the open sheet; the result is cached for the next open. */
    private static void extract(final Sheet s) {
        new Thread(() -> {
            try {
                Engine.ensure(s.act);
                YoutubeDLRequest r = new YoutubeDLRequest(s.url);
                r.addOption("--no-playlist");
                r.addOption("--no-warnings");
                r.addOption("-J");                  // one extraction, printed as json
                r.addOption("--skip-download");
                File dir = new File(s.act.getCacheDir(), "info");
                Cookies.export(s.act);
                Cookies.apply(s.act, r, dir);
                String json = null;
                try {
                    com.yausername.youtubedl_android.YoutubeDLResponse resp =
                            YoutubeDL.getInstance().execute(r, "info_" + Integer.toHexString(s.url.hashCode()));
                    json = resp.getOut();
                } catch (Throwable ignored) { }
                Cached c = null;
                if (json != null && json.trim().startsWith("{")) {
                    try { c = cachedFromJson(s.url, json.trim()); } catch (Throwable ignored) { }
                }
                if (c == null) {
                    YoutubeDLRequest r2 = new YoutubeDLRequest(s.url);
                    r2.addOption("--no-playlist");
                    r2.addOption("--no-warnings");
                    Cookies.apply(s.act, r2, dir);
                    c = cached(s.url, YoutubeDL.getInstance().getInfo(r2));
                } else {
                    try {
                        dir.mkdirs();
                        File jf = new File(dir, "i" + Integer.toHexString(s.url.hashCode()) + ".json");
                        java.io.FileWriter w = new java.io.FileWriter(jf);
                        w.write(json.trim());
                        w.close();
                        c.infoJson = jf.getAbsolutePath();
                    } catch (Throwable ignored) { }
                }
                synchronized (CACHE) { CACHE.put(s.url, c); }
                final Cached done = c;
                s.act.runOnUiThread(() -> {
                    if (s.dialog == null || !s.dialog.isShowing()) return;
                    s.data = done;
                    s.selKey = defaultKey(done);
                    render(s);
                });
            } catch (final Throwable t) {
                s.act.runOnUiThread(() -> {
                    if (s.dialog != null && s.dialog.isShowing()) s.dialog.dismiss();
                    Toast.makeText(s.act, Engine.friendly(t), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    /** Queues the chosen row. Nothing else on screen changes. */
    private static void enqueue(Sheet s) {
        Cached c = s.data;
        if (c == null) return;
        Row chosen = null;
        for (Row r : rows(c, s.expanded)) if (r.key.equals(s.selKey)) { chosen = r; break; }
        if (chosen == null) return;
        Item it = new Item();
        it.duration = c.duration;
        it.id = UUID.randomUUID().toString().substring(0, 12);
        it.url = c.url; it.title = c.title == null ? c.url : c.title;
        it.thumb = c.thumb; it.label = chosen.label;
        it.audio = chosen.audio; it.m4a = chosen.m4a;
        it.fmt = chosen.audio ? "bestaudio/best" : MainActivity.fmtFor(chosen.h);
        it.infoJson = c.infoJson;
        it.status = Item.QUEUED; it.created = System.currentTimeMillis();
        Cookies.export(s.act);
        Store.add(it);
        DownloadService.start(s.act, it.id);
        S.put("last_h", chosen.audio ? (chosen.m4a ? -2 : -1) : chosen.h);
        Toast.makeText(s.act, S.tr("بدأ التنزيل", "Download started"), Toast.LENGTH_SHORT).show();
        if (s.dialog != null) s.dialog.dismiss();
    }
}
