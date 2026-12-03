package com.abdo.tanzeel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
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
import java.util.concurrent.FutureTask;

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

    /** One caption track the video offers: language code, display name, and whether it is auto-generated. */
    static final class Cap {
        final String code, name;
        final boolean auto;
        Cap(String c, String n, boolean a) { code = c; name = n; auto = a; }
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
        List<Cap> caps;
        /** Safety-net results from the web helper: direct file links by height, and one for audio. */
        Map<Integer, String> direct;
        String directAudio;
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
        c.caps = parseCaps(o);
        return c;
    }

    /**
     * The video's caption tracks: manual subtitles first, then the original auto-generated track
     * (the translated variants YouTube lists are left out; the original is the one marked "-orig").
     */
    private static List<Cap> parseCaps(org.json.JSONObject o) {
        List<Cap> out = new ArrayList<>();
        java.util.Set<String> manual = new java.util.HashSet<>();
        org.json.JSONObject subs = o.optJSONObject("subtitles");
        if (subs != null) {
            List<String> keys = new ArrayList<>();
            for (java.util.Iterator<String> it = subs.keys(); it.hasNext(); ) keys.add(it.next());
            java.util.Collections.sort(keys);
            for (String k : keys) {
                manual.add(k);
                out.add(new Cap(k, trackName(subs.optJSONArray(k), k), false));
            }
        }
        org.json.JSONObject auto = o.optJSONObject("automatic_captions");
        if (auto != null) {
            List<String> keys = new ArrayList<>();
            for (java.util.Iterator<String> it = auto.keys(); it.hasNext(); ) {
                String k = it.next();
                if (k.endsWith("-orig")) keys.add(k);
            }
            java.util.Collections.sort(keys);
            for (String k : keys) {
                String base = k.substring(0, k.length() - 5);
                if (manual.contains(base)) continue;
                String name = trackName(auto.optJSONArray(k), base);
                if (name.endsWith(" (Original)")) name = name.substring(0, name.length() - 11);
                out.add(new Cap(base, name + S.tr(" (تلقائية)", " (auto-generated)"), true));
            }
        }
        return out.isEmpty() ? null : out;
    }

    private static String trackName(org.json.JSONArray tracks, String fallback) {
        try {
            if (tracks != null && tracks.length() > 0) {
                String n = tracks.getJSONObject(0).optString("name", null);
                if (n != null && !n.isEmpty()) return n;
            }
        } catch (Throwable ignored) {}
        return fallback;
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
        int subFmt, subCap;
        long started;
        boolean slow;
        String error;
        TextView loading;
        MaterialButton retry;
        Handler ticker;
        float d;
        int dp(int v) { return (int) (v * d); }
        int color(int id) { return act.getColor(id); }
    }

    /**
     * One canonical YouTube form for every path, so a link acts the same however it arrives:
     * youtu.be short links, bare youtube.com without www, shorts, and watch links all become the same
     * watch URL. Tracking extras like ?si= are dropped. Anything not YouTube passes through unchanged.
     */
    static String normalize(String url) {
        if (url == null) return null;
        try {
            java.net.URI u = new java.net.URI(url);
            String h = u.getHost();
            if (h == null) return url;
            h = h.toLowerCase(Locale.ROOT);
            String id = null;
            if (h.equals("youtu.be")) {
                String p = u.getPath();
                if (p != null && p.length() > 1) id = p.substring(1);
            } else if (h.equals("youtube.com") || h.endsWith(".youtube.com")) {
                String p = u.getPath() == null ? "" : u.getPath();
                if (p.startsWith("/shorts/") && p.length() > 8) {
                    id = p.substring(8);
                } else if (p.equals("/watch")) {
                    String q = u.getRawQuery();
                    if (q != null) for (String kv : q.split("&")) {
                        if (kv.startsWith("v=")) { id = kv.substring(2); break; }
                    }
                }
            }
            if (id != null && id.matches("[A-Za-z0-9_\\-]{6,20}")) return "https://www.youtube.com/watch?v=" + id;
        } catch (Throwable ignored) {}
        return url;
    }

    /** Opens the sheet over whatever the person is looking at. */
    static void show(final Activity act, String rawUrl) {
        final String url = normalize(rawUrl);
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
        s.dialog.setOnDismissListener(dg -> stopTicker(s));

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
            row.setPadding(s.dp(4), s.dp(26), s.dp(4), s.dp(26));
            ProgressBar pb = new ProgressBar(s.act);
            pb.setIndeterminate(true);
            row.addView(pb, new LinearLayout.LayoutParams(s.dp(26), s.dp(26)));
            s.loading = new TextView(s.act);
            s.loading.setText(loadingText(s));
            s.loading.setTextColor(s.color(s.error == null ? R.color.text2 : R.color.primary));
            s.loading.setTextSize(15);
            s.loading.setPadding(s.dp(14), 0, 0, 0);
            row.addView(s.loading, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            s.content.addView(row);

            // after twenty seconds the wait is worth an escape hatch
            s.retry = new MaterialButton(s.act, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            s.retry.setText(S.tr("إعادة المحاولة", "Retry"));
            s.retry.setCornerRadius(s.dp(22));
            s.retry.setTextColor(s.color(R.color.primary));
            s.retry.setVisibility(s.error != null || s.slow ? View.VISIBLE : View.GONE);
            s.retry.setOnClickListener(v -> {
                s.error = null; s.slow = false; s.started = System.currentTimeMillis();
                render(s);
                extract(s);
            });
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, s.dp(44));
            rp.gravity = Gravity.END;
            s.content.addView(s.retry, rp);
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
        if (s.data.caps != null && !s.data.caps.isEmpty()) addSubs(s);
        s.content.addView(moreRow(s));
        s.download.setEnabled(true);
    }

    // ------------------------------------------------------------ subtitles

    private static final String[] SUB_FMTS = {"txt", "srt", "vtt"};

    /** The captions block: a format choice (SRT / VTT / TXT), a language choice, and its own download button. */
    private static void addSubs(final Sheet s) {
        View line = new View(s.act);
        GradientDrawable lg = new GradientDrawable();
        lg.setColor(s.color(R.color.text2));
        line.setBackground(lg);
        line.setAlpha(0.2f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, s.dp(1)));
        lp.topMargin = s.dp(10);
        s.content.addView(line, lp);

        s.content.addView(header(s, S.tr("الترجمة", "Subtitles")));

        LinearLayout pick = new LinearLayout(s.act);
        pick.setOrientation(LinearLayout.HORIZONTAL);
        pick.setPadding(0, s.dp(4), 0, 0);

        final MaterialButton bf = outline(s, SUB_FMTS[s.subFmt].toUpperCase(Locale.US));
        bf.setOnClickListener(v -> {
            android.widget.PopupMenu pm = new android.widget.PopupMenu(s.act, bf);
            for (int i = 0; i < SUB_FMTS.length; i++) pm.getMenu().add(0, i, i, SUB_FMTS[i].toUpperCase(Locale.US));
            pm.setOnMenuItemClickListener(mi -> { s.subFmt = mi.getItemId(); bf.setText(SUB_FMTS[s.subFmt].toUpperCase(Locale.US)); return true; });
            pm.show();
        });
        pick.addView(bf, new LinearLayout.LayoutParams(0, s.dp(44), 1f));

        final MaterialButton bl = outline(s, s.data.caps.get(s.subCap).name);
        bl.setOnClickListener(v -> {
            android.widget.PopupMenu pm = new android.widget.PopupMenu(s.act, bl);
            for (int i = 0; i < s.data.caps.size(); i++) pm.getMenu().add(0, i, i, s.data.caps.get(i).name);
            pm.setOnMenuItemClickListener(mi -> { s.subCap = mi.getItemId(); bl.setText(s.data.caps.get(s.subCap).name); return true; });
            pm.show();
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, s.dp(44), 2f);
        blp.setMarginStart(s.dp(8));
        pick.addView(bl, blp);
        s.content.addView(pick);

        MaterialButton bs = new MaterialButton(s.act, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        bs.setText(S.tr("تنزيل الترجمة", "Download subtitles"));
        bs.setTextSize(15);
        bs.setCornerRadius(s.dp(22));
        bs.setTextColor(s.color(R.color.primary));
        bs.setOnClickListener(v -> enqueueSubs(s));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, s.dp(46));
        sp.topMargin = s.dp(8);
        s.content.addView(bs, sp);
    }

    private static MaterialButton outline(Sheet s, String text) {
        MaterialButton b = new MaterialButton(s.act, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(text);
        b.setTextSize(14);
        b.setSingleLine(true);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setCornerRadius(s.dp(22));
        b.setTextColor(s.color(R.color.text));
        b.setIconResource(R.drawable.ic_drop);
        b.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_END);
        b.setIconSize(s.dp(18));
        b.setIconTintResource(R.color.text2);
        return b;
    }

    /** Queues the chosen caption track as a file in the save folder. */
    private static void enqueueSubs(Sheet s) {
        Cached c = s.data;
        if (c == null || c.caps == null || c.caps.isEmpty()) return;
        Cap cap = c.caps.get(Math.min(s.subCap, c.caps.size() - 1));
        String fmt = SUB_FMTS[s.subFmt];
        Item it = new Item();
        it.duration = c.duration;
        it.id = UUID.randomUUID().toString().substring(0, 12);
        it.url = c.url; it.title = c.title == null ? c.url : c.title;
        it.thumb = c.thumb;
        it.label = cap.name + " · " + fmt.toUpperCase(Locale.US);
        it.subs = cap.code; it.subsAuto = cap.auto; it.subsFmt = fmt;
        it.infoJson = c.infoJson;
        it.status = Item.QUEUED; it.created = System.currentTimeMillis();
        Cookies.export(s.act);
        Store.add(it);
        DownloadService.start(s.act, it.id);
        Toast.makeText(s.act, S.tr("بدأ التنزيل", "Download started"), Toast.LENGTH_SHORT).show();
        if (s.dialog != null) s.dialog.dismiss();
        if (s.act instanceof LoginActivity) ((LoginActivity) s.act).downloaded();
    }

    private static List<Row> rows(Cached c, boolean expanded) {
        List<Row> out = new ArrayList<>();
        String music = S.tr("صوت", "Music"), video = S.tr("فيديو", "Video");
        if (c.direct != null) {
            // the web helper's safety net: plain ready-made files, nothing to merge
            for (int h : c.heights) out.add(new Row(video, "v:" + h, h + "p", null, false, false, h));
            if (c.directAudio != null) out.add(new Row(music, "a_m4a", S.tr("صوت فقط", "Audio only"), null, true, true, -1));
            return out;
        }
        Row fa = new Row(music, "a_m4a", S.tr("سريع", "Fast"), size(c.audioSize), true, true, -1);
        fa.note = S.tr("بدون تحويل، أسرع بكثير", "no conversion, much faster");
        out.add(fa);
        Row mp = new Row(music, "a_mp3", S.tr("MP3 كلاسيك", "Classic MP3"), size(c.mp3Size), true, false, -1);
        mp.note = S.tr("تحويل إلى MP3، يأخذ وقتًا أطول", "converts to MP3, takes longer");
        out.add(mp);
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
        return "a_m4a";
    }

    /** Fills the open sheet from one shared extraction; the result is cached for the next open. */
    private static void extract(final Sheet s) {
        final Context ctx = s.act.getApplicationContext();
        if (s.started <= 0) s.started = System.currentTimeMillis();
        startTicker(s);
        new Thread(() -> {
            try {
                final Cached c = resolve(ctx, s.url);
                s.act.runOnUiThread(() -> {
                    stopTicker(s);
                    if (s.dialog == null || !s.dialog.isShowing()) return;
                    s.error = null; s.slow = false;
                    s.data = c;
                    s.selKey = defaultKey(c);
                    render(s);
                });
            } catch (final Throwable t) {
                final String msg = Engine.friendly(t);
                s.act.runOnUiThread(() -> {
                    stopTicker(s);
                    if (s.dialog == null || !s.dialog.isShowing()) return;
                    s.error = msg; s.slow = false; s.started = System.currentTimeMillis();
                    render(s);
                });
            }
        }).start();
    }

    private static String loadingText(Sheet s) {
        if (s.error != null) return s.error;
        long sec = s.started > 0 ? (System.currentTimeMillis() - s.started) / 1000 : 0;
        return S.tr("جاري التحليل... ", "Analyzing... ") + sec + S.tr(" ث", "s");
    }

    /** Keeps the seconds moving so a wait that is real is also visible, and offers a way out after 20 s. */
    private static void startTicker(final Sheet s) {
        stopTicker(s);
        final Handler h = new Handler(Looper.getMainLooper());
        s.ticker = h;
        h.post(new Runnable() {
            @Override public void run() {
                if (s.dialog == null || !s.dialog.isShowing() || s.data != null) return;
                long sec = s.started > 0 ? (System.currentTimeMillis() - s.started) / 1000 : 0;
                if (s.loading != null) s.loading.setText(loadingText(s));
                if (sec >= 20 && !s.slow) { s.slow = true; render(s); }
                h.postDelayed(this, 1000);
            }
        });
    }

    private static void stopTicker(Sheet s) {
        if (s.ticker != null) { s.ticker.removeCallbacksAndMessages(null); s.ticker = null; }
    }

    // ------------------------------------------------- one extraction per link, shared

    private static final Map<String, FutureTask<Cached>> INFLIGHT = new HashMap<>();

    /**
     * Resolves a video page in the background as soon as the browser lands on it, so the sheet usually
     * opens already filled instead of starting a wait.
     */
    static void prefetch(final Context c, String rawUrl) {
        final String url = normalize(rawUrl);
        if (c == null || url == null || !videoPage(url)) return;
        synchronized (CACHE) { if (CACHE.containsKey(url)) return; }
        if (Store.hasActive()) return;              // never compete with a download that is already running
        final Context app = c.getApplicationContext();
        new Thread(() -> { try { resolve(app, url); } catch (Throwable ignored) {} }, "nazz-prefetch").start();
    }

    /** The formats of a link: from the cache, or from one extraction shared by everyone asking for it. */
    private static Cached resolve(Context c, String url) throws Exception {
        synchronized (CACHE) {
            Cached hit = CACHE.get(url);
            if (hit != null) return hit;
        }
        FutureTask<Cached> t;
        synchronized (INFLIGHT) {
            t = INFLIGHT.get(url);
            if (t == null) {
                t = new FutureTask<>(() -> extractBlocking(c, url));
                INFLIGHT.put(url, t);
                new Thread(t, "nazz-extract").start();
            }
        }
        try {
            return t.get();
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            throw cause instanceof Exception ? (Exception) cause : e;
        } finally {
            synchronized (INFLIGHT) { if (INFLIGHT.get(url) == t) INFLIGHT.remove(url); }
        }
    }

    /** One lean extractor call: a single video, no format checks, and the site's player code kept on disk. */
    private static Cached extractBlocking(Context c, String url) throws Exception {
        Engine.beginWork();
        try {
            Engine.ensure(c);
            Net.await(url, 6000);          // let the radio and Android's DNS settle on a cold start
            // One hard ceiling for the whole analysis: every step below checks what is left of it
            // before spending more, so a stuck client walk or a slow engine refresh cannot stall
            // the sheet the way a chain of uncapped tries once could.
            final long deadline = System.currentTimeMillis() + 60000;
            File dir = new File(c.getCacheDir(), "info");
            dir.mkdirs();
            String out = null;
            Throwable last = null;
            boolean yt = youtube(url);
            if (yt) {
                try { out = raceYoutube(c, url, dir, deadline); } catch (Throwable t) { last = t; }
            }
            int tries = yt ? 0 : 2;
            for (int attempt = 0; attempt < tries; attempt++) {
                try {
                    // the first try is the short request; the second is the plain one, which also covers a
                    // site that refuses the short request
                    out = runInfo(c, url, dir, attempt);
                    break;
                } catch (Throwable t) {
                    last = t;
                    String m = String.valueOf(t.getMessage()).toLowerCase(java.util.Locale.ROOT);
                    boolean bot = m.contains("not a bot") || m.contains("sign in to confirm");
                    if (bot) continue;                  // YouTube refused this client: the next try uses another one
                    if (!Net.transientError(t)) break;
                    Net.await(url, 5000);
                    Thread.sleep(1200);
                }
            }
            if (out == null && yt && deadline - System.currentTimeMillis() > 30000) {
                // every way refused: the extractor itself may simply be old (YouTube changes weekly),
                // so refresh it once and ask again before falling back to the web helper. Skipped when
                // the budget is nearly gone: the refresh download would outlast the sheet.
                try {
                    if ((Engine.dueForUpdate(c) || Engine.oldBase(c)) && Engine.idleExceptSelf()) {
                        Engine.update(c);
                        if (deadline - System.currentTimeMillis() > 12000)
                            out = raceYoutube(c, url, dir, deadline);
                    }
                } catch (Throwable ignored) {}
            }
            if (out == null && yt && deadline - System.currentTimeMillis() > 10000) {
                // every on-device way failed: the web helper is the last safety net
                Cached net = webSave(c, url, deadline - System.currentTimeMillis());
                if (net != null) {
                    synchronized (CACHE) { CACHE.put(url, net); }
                    return net;
                }
            }
            if (out == null) throw last instanceof Exception ? (Exception) last : new Exception(last);
            String json = completeYoutube(c, url, dir, out, deadline);
            if (json == null) throw new Exception(S.tr("لم يرجع المحرك بيانات عن هذا الرابط.", "The engine returned no data for this link."));
            Cached r = cachedFromJson(url, json);
            try {
                File jf = new File(dir, "i" + Integer.toHexString(url.hashCode()) + ".json");
                java.io.FileWriter w = new java.io.FileWriter(jf);
                w.write(json);
                w.close();
                r.infoJson = jf.getAbsolutePath();
            } catch (Throwable ignored) { }
            synchronized (CACHE) { CACHE.put(url, r); }
            return r;
        } finally {
            Engine.endWork();
        }
    }

    /** Each attempt asks the site a different way. For YouTube a refusal ("confirm you are not a bot") moves on to the next client set. */
    private static boolean botRefusal(Throwable t) {
        String m = String.valueOf(t.getMessage()).toLowerCase(java.util.Locale.ROOT);
        return m.contains("not a bot") || m.contains("sign in to confirm");
    }

    /**
     * YouTube: two different ways are asked at the same moment and the first answer wins, instead of waiting for
     * one refusal before trying the next. The way that worked last time goes first, and is remembered.
     * If both are refused, the remaining ways are tried one after another.
     */
    private static String raceYoutube(final Context c, final String url, final File dir, final long deadline) throws Exception {
        final android.content.SharedPreferences pr = c.getSharedPreferences("engine", Context.MODE_PRIVATE);
        int pref = pr.getInt("ytmode", 0);
        // The two proof-token-free client sets race first. Each ask is killed at 25 s so one stuck
        // client walk cannot hold the sheet.
        final int first = pref == 3 ? 3 : 2, second = pref == 3 ? 2 : 3;
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            Attempt a = racePair(c, url, dir, ex, first, second, 25000);
            // A usable answer (anything beyond 360p) beats waiting on the older ways, which are almost
            // always refused behind a proof token now. Only a thin (360p-only) answer or none at all
            // earns one more, shorter try with two of the older modes, asked at the same moment.
            if (a.score >= 1 && a.out != null) return finishRace(a, pr);
            long left = deadline - System.currentTimeMillis();
            if (left < (a.out != null ? 20000 : 25000)) return finishRace(a, pr);
            Attempt b = racePair(c, url, dir, ex, 0, 4, a.out != null ? 15000 : 20000);
            return finishRace(b.score > a.score ? b : a, pr);
        } finally {
            ex.shutdown();
        }
    }

    /** The winner of a pair of asks, or the thinner answer, or why both failed. */
    private static final class Attempt {
        String out; int score = -1; int mode = -1; Throwable error;
    }

    private static String finishRace(Attempt best, android.content.SharedPreferences pr) throws Exception {
        if (best.out != null) {
            pr.edit().putInt("ytmode", best.mode).apply();
            return best.out;
        }
        throw best.error instanceof Exception ? (Exception) best.error
                : new Exception(best.error == null ? "no answer" : String.valueOf(best.error));
    }

    /**
     * Asks two ways at the same moment; the first complete answer wins and the loser is stopped.
     * A thin answer (only 360p, as YouTube sends when it wants a proof token) does not win outright:
     * the other way that is already running gets its chance first.
     */
    private static Attempt racePair(final Context c, final String url, final File dir,
                                    java.util.concurrent.ExecutorService ex, final int m1, final int m2, final long killMs) {
        final Attempt r = new Attempt();
        java.util.concurrent.ExecutorCompletionService<Integer> cs = new java.util.concurrent.ExecutorCompletionService<>(ex);
        final java.util.concurrent.ConcurrentHashMap<Integer, String> outs = new java.util.concurrent.ConcurrentHashMap<>();
        for (final int mode : new int[]{m1, m2}) {
            cs.submit(() -> {
                File d = new File(dir, "m" + mode);
                d.mkdirs();
                String o = runInfoTimed(c, url, d, mode, killMs);
                outs.put(mode, o);
                return mode;
            });
        }
        String thinOut = null;
        int thinScore = -1, thinMode = -1;
        for (int i = 0; i < 2; i++) {
            try {
                int mode = cs.take().get();
                String o = outs.get(mode);
                int sc = richness(o);
                if (sc >= 2) {
                    r.out = o; r.score = sc; r.mode = mode;
                    // the loser is still running: stop its process instead of paying for both
                    int other = mode == m1 ? m2 : m1;
                    try { YoutubeDL.getInstance().destroyProcessById("info_" + Integer.toHexString(url.hashCode()) + "_" + other); } catch (Throwable ignored) {}
                    return r;
                }
                if (sc > thinScore) { thinOut = o; thinScore = sc; thinMode = mode; }
            } catch (Throwable t) {
                Throwable cause = t instanceof java.util.concurrent.ExecutionException ? t.getCause() : t;
                r.error = cause == null ? t : cause;
            }
        }
        r.out = thinOut; r.score = thinScore; r.mode = thinMode;
        return r;
    }

    /**
     * One extractor ask with a hard ceiling: past killMs the underlying process is destroyed, so a
     * hung request or a long client walk ends instead of stalling the sheet.
     */
    private static String runInfoTimed(Context c, String url, File dir, int mode, long killMs) throws Exception {
        final String id = "info_" + Integer.toHexString(url.hashCode()) + "_" + mode;
        Thread kill = new Thread(() -> {
            try { Thread.sleep(killMs); } catch (InterruptedException e) { return; }
            try { YoutubeDL.getInstance().destroyProcessById(id); } catch (Throwable ignored) {}
        }, "nazz-kill");
        kill.setDaemon(true);
        kill.start();
        try {
            return runInfo(c, url, dir, mode);
        } finally {
            kill.interrupt();
        }
    }

    /**
     * How complete an answer looks: 2 = several heights beyond 360p, 1 = at least one height beyond 360p,
     * 0 = nothing or only 360p (what YouTube sends when it withholds formats behind a proof token).
     */
    private static int richness(String out) {
        try {
            String json = firstJson(out);
            if (json == null) return 0;
            Cached c = cachedFromJson("", json);
            int max = 0;
            for (int h : c.heights) max = Math.max(max, h);
            if (c.heights.size() >= 2 && max > 360) return 2;
            return max > 360 ? 1 : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static String runInfo(Context c, String url, File dir, int mode) throws Exception {
        YoutubeDLRequest r = new YoutubeDLRequest(url);
        r.addOption("--no-playlist");
        r.addOption("--no-warnings");
        r.addOption("--socket-timeout", "10");
        // keeps the player code between runs; the library otherwise re-downloads it on every single call
        r.addOption("--cache-dir", Engine.cacheDir(c).getAbsolutePath());
        boolean cookies = true;
        if (mode == 0) {
            r.addOption("--no-check-formats");   // do not fetch every format's manifest just to list formats
            if (youtube(url)) r.addOption("--extractor-args", "youtube:player_skip=webpage,configs");
        } else if (youtube(url)) {
            // YouTube asks most clients for a proof token now, and without it returns only 360p or links that
            // refuse to download. These client sets answer without that token. The rich android clients go
            // first: the tv answer is often video-only (no audio streams, no captions, sometimes SABR links
            // that send no bytes), which used to cost a whole second analysis and broke audio downloads.
            if (mode == 2) r.addOption("--extractor-args", "youtube:player_client=android_vr,android_sdkless,web_embedded,tv_downgraded,tv,tv_embedded,android_music");
            else if (mode == 3) r.addOption("--extractor-args", "youtube:player_client=android_vr,android_sdkless,web_embedded,android_music");
            else if (mode == 4) cookies = false;  // saved cookies can be what gets flagged: try with none
        }
        r.addOption("-J");                       // one extraction, printed as json
        r.addOption("--skip-download");
        if (cookies) Cookies.apply(c, r, dir);
        return YoutubeDL.getInstance().execute(r, "info_" + Integer.toHexString(url.hashCode()) + "_" + mode).getOut();
    }

    /**
     * Some YouTube answers list video heights but no audio-only stream and no captions (the tv client
     * withholds them for some videos): audio rows then show no size, audio downloads pull the video file,
     * and the subtitles block stays hidden. When the answer looks like that, one more ask is made with the
     * clients that send audio streams, and the missing audio formats and captions are merged into the
     * saved answer.
     */
    private static String completeYoutube(Context c, String url, File dir, String out, long deadline) {
        String json = firstJson(out);
        if (json == null || !youtube(url)) return json;
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            org.json.JSONArray fs = o.optJSONArray("formats");
            boolean hasAudio = false;
            if (fs != null) for (int i = 0; i < fs.length(); i++) {
                if (isAudioOnly(fs.getJSONObject(i))) { hasAudio = true; break; }
            }
            boolean hasCaps = false;
            org.json.JSONObject subs = o.optJSONObject("subtitles");
            if (subs != null && subs.length() > 0) hasCaps = true;
            org.json.JSONObject auto = o.optJSONObject("automatic_captions");
            if (auto != null) for (java.util.Iterator<String> k = auto.keys(); k.hasNext(); ) {
                if (k.next().endsWith("-orig")) { hasCaps = true; break; }
            }
            if (hasAudio && hasCaps) return json;
            if (deadline - System.currentTimeMillis() <= 15000) return json;  // out of budget: the sheet opens with what the first answer has rather than stalling
            File d = new File(dir, "ma");
            d.mkdirs();
            String top = firstJson(runInfoTimed(c, url, d, 3, 20000));
            if (top == null) return json;
            org.json.JSONObject a = new org.json.JSONObject(top);
            if (!hasAudio && fs != null) {
                java.util.HashSet<String> ids = new java.util.HashSet<>();
                for (int i = 0; i < fs.length(); i++) ids.add(fs.getJSONObject(i).optString("format_id"));
                org.json.JSONArray af = a.optJSONArray("formats");
                if (af != null) for (int i = 0; i < af.length(); i++) {
                    org.json.JSONObject f = af.getJSONObject(i);
                    if (isAudioOnly(f) && ids.add(f.optString("format_id"))) fs.put(f);
                }
            }
            if (!hasCaps) {
                org.json.JSONObject s2 = a.optJSONObject("subtitles");
                if (s2 != null && s2.length() > 0) o.put("subtitles", s2);
                org.json.JSONObject a2 = a.optJSONObject("automatic_captions");
                if (a2 != null && a2.length() > 0) o.put("automatic_captions", a2);
            }
            return o.toString();
        } catch (Throwable t) {
            return json;
        }
    }

    private static boolean isAudioOnly(org.json.JSONObject f) {
        String vc = f.optString("vcodec", "none");
        String ac = f.optString("acodec", "none");
        return (vc == null || vc.isEmpty() || "none".equals(vc)) && ac != null && !ac.isEmpty() && !"none".equals(ac);
    }

    /** The json object the extractor printed, skipping any other lines it may have written. */
    private static String firstJson(String out) {
        if (out == null) return null;
        String s = out.trim();
        if (s.startsWith("{")) return s;
        int i = s.indexOf("\n{");
        while (i >= 0) {
            String cand = s.substring(i + 1).trim();
            if (cand.startsWith("{")) return cand;
            i = s.indexOf("\n{", i + 1);
        }
        return null;
    }

    /**
     * The last safety net when no on-device way works: a hidden web view runs a public download-helper
     * page with the link, and its ready file links are offered instead. Best effort: the helper page can
     * change, slow down or refuse, and then this simply returns null and the original error is shown.
     */
    private static Cached webSave(Context c, String url, long budgetMs) {
        try {
            final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
            final WebSave.Result[] holder = new WebSave.Result[1];
            new Handler(Looper.getMainLooper()).post(() ->
                    WebSave.fetch(c.getApplicationContext(), url, r -> { holder[0] = r; latch.countDown(); }));
            if (!latch.await(Math.min(50000, Math.max(5000, budgetMs - 3000)), java.util.concurrent.TimeUnit.MILLISECONDS)) return null;
            WebSave.Result r = holder[0];
            if (r == null || r.links.isEmpty()) return null;
            Cached cached = new Cached();
            cached.url = url;
            cached.title = r.title == null || r.title.isEmpty() ? url : r.title;
            cached.direct = new HashMap<>();
            TreeSet<Integer> hs = new TreeSet<>();
            for (WebSave.Link l : r.links) {
                if (l.audio) {
                    if (cached.directAudio == null) cached.directAudio = l.url;
                } else if (l.height >= 144) {
                    hs.add(l.height);
                    cached.direct.put(l.height, l.url);
                }
            }
            cached.heights = new ArrayList<>(hs.descendingSet());
            cached.muxed.addAll(hs);   // the helper's files already contain sound
            if (cached.heights.isEmpty() && cached.directAudio == null) return null;
            return cached;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * A fresh analysis for a download that was refused: the proof-token-free ways are tried again and the
     * new result replaces the one that failed. Returns the path of the saved json, or null.
     */
    static String reextract(Context c, String url) {
        if (!youtube(url)) return null;
        String out = reextractOnce(c, url);
        if (out != null) return out;
        // Nothing worked: the extractor itself may be old, so refresh it once and try again.
        try {
            if ((Engine.dueForUpdate(c) || Engine.oldBase(c)) && Engine.idleExceptSelf()) {
                Engine.update(c);
                return reextractOnce(c, url);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static String reextractOnce(Context c, String url) {
        try {
            Engine.ensure(c);
            File dir = new File(c.getCacheDir(), "info");
            dir.mkdirs();
            for (int m : new int[]{2, 3, 0}) {
                try {
                    File d = new File(dir, "r" + m);
                    d.mkdirs();
                    String json = completeYoutube(c, url, dir, runInfoTimed(c, url, d, m, 30000), System.currentTimeMillis() + 45000);
                    if (json == null) continue;
                    File jf = new File(dir, "i" + Integer.toHexString(url.hashCode()) + ".json");
                    java.io.FileWriter w = new java.io.FileWriter(jf);
                    w.write(json);
                    w.close();
                    synchronized (CACHE) { CACHE.remove(url); }   // the next sheet open analyzes fresh too
                    return jf.getAbsolutePath();
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static boolean youtube(String url) {
        String u = url.toLowerCase(Locale.ROOT);
        return u.contains("youtube.com") || u.contains("youtu.be");
    }

    /** Pages whose formats are worth resolving before the person taps download. */
    static boolean videoPage(String url) {
        String u = url.toLowerCase(Locale.ROOT);
        if (!u.startsWith("http")) return false;
        if (u.contains("youtube.com/watch") || u.contains("youtube.com/shorts") || u.contains("youtu.be/")) return true;
        if (u.contains("tiktok.com/") && (u.contains("/video/") || u.contains("/v/"))) return true;
        if (u.contains("instagram.com/") && (u.contains("/reel/") || u.contains("/p/"))) return true;
        if (u.contains("facebook.com/") && (u.contains("/videos/") || u.contains("/watch"))) return true;
        if (u.contains("snapchat.com/") && (u.contains("/spotlight") || u.contains("/story"))) return true;
        if (u.contains("x.com/") || u.contains("twitter.com/")) return u.contains("/status/");
        return false;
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
        it.fmt = chosen.audio ? "bestaudio" : MainActivity.fmtFor(chosen.h);
        it.infoJson = c.infoJson;
        if (c.direct != null) {
            // the safety net's answer is a ready file link, not an extractor result
            it.directUrl = chosen.audio ? c.directAudio : c.direct.get(chosen.h);
            if (it.directUrl == null) return;
        }
        it.status = Item.QUEUED; it.created = System.currentTimeMillis();
        Cookies.export(s.act);
        Store.add(it);
        DownloadService.start(s.act, it.id);
        S.put("last_h", chosen.audio ? (chosen.m4a ? -2 : -1) : chosen.h);
        Toast.makeText(s.act, S.tr("بدأ التنزيل", "Download started"), Toast.LENGTH_SHORT).show();
        if ("a_mp3".equals(chosen.key))
            Toast.makeText(s.act, S.tr("تحويل MP3 يأخذ وقتًا مع المقاطع الطويلة؛ «سريع» لا يحوّل شيئًا", "MP3 conversion takes a while on long tracks; Fast converts nothing"), Toast.LENGTH_LONG).show();
        if (s.dialog != null) s.dialog.dismiss();
        // He stays on the page: a short violet bar says the download started and offers the way to it.
        if (s.act instanceof LoginActivity) ((LoginActivity) s.act).downloaded();
    }
}
