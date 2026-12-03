package com.abdo.tanzeel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.IBinder;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kotlin.Unit;

public class DownloadService extends Service {
    static final String CH = "dl", CH_DONE = "done";
    /** "at 1.20MiB/s" in the extractor's progress line, shown while the download runs. */
    private static final java.util.regex.Pattern SPEED =
            java.util.regex.Pattern.compile("at\\s+([0-9.]+\\s*[KMG]i?B/s)", java.util.regex.Pattern.CASE_INSENSITIVE);
    private ExecutorService pool;
    private final Object lock = new Object();
    private int running = 0;
    private long lastNotif = 0;

    static void start(Context c, String id) {
        c.startForegroundService(new Intent(c, DownloadService.class).putExtra("id", id));
    }

    static void cancel(Context c, String id) {
        Item it = Store.find(id);
        if (it == null) return;
        if (it.status == Item.QUEUED || it.status == Item.RUNNING) {
            it.status = Item.CANCELED;
            it.error = null;
            Store.save();
            Store.changed(true);
            try { YoutubeDL.getInstance().destroyProcessById(id); } catch (Throwable ignored) {}
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        S.init(this);
        pool = Executors.newFixedThreadPool(3);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH, S.tr("التنزيلات", "Downloads"), NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(CH_DONE, S.tr("اكتمال التنزيل", "Download complete"), NotificationManager.IMPORTANCE_DEFAULT));
    }

    private PendingIntent mainPi() {
        return PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification notif(String text, int pct) {
        Notification.Builder b = new Notification.Builder(this, CH).setSmallIcon(R.drawable.ic_stat).setContentTitle(getString(R.string.app_name))
                .setContentText(text).setContentIntent(mainPi()).setOngoing(true).setOnlyAlertOnce(true);
        if (pct >= 0 && S.notifProgress()) b.setProgress(100, pct, false);
        return b.build();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, notif(S.tr("جاري التنزيل...", "Downloading..."), -1), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        Store.init(this);
        String id = intent == null ? null : intent.getStringExtra("id");
        Item it = id == null ? null : Store.find(id);
        if (it == null) { finishIfIdle(); return START_NOT_STICKY; }
        pool.execute(() -> { run(it); finishIfIdle(); });
        return START_NOT_STICKY;
    }

    private synchronized void finishIfIdle() {
        if (!Store.hasActive()) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }
        else getSystemService(NotificationManager.class).notify(1, notif(S.tr("عدد التنزيلات الجارية: ", "Active downloads: ") + Store.activeCount(), -1));
    }

    /** Waits for a free slot and an allowed network. Returns false if canceled. */
    private boolean acquireSlot(Item it) throws InterruptedException {
        while (true) {
            if (it.status == Item.CANCELED) return false;
            boolean wifi = S.unmetered();
            if (!wifi && !S.mobileData()) {
                it.waitNote = S.tr("بانتظار Wi-Fi", "Waiting for Wi-Fi");
                Store.changed(false);
            } else {
                int limit = Math.max(1, wifi ? S.maxWifi() : S.maxMobile());
                synchronized (lock) {
                    if (running < limit) { running++; it.waitNote = null; return true; }
                }
                it.waitNote = S.tr("في الانتظار", "Waiting in queue");
                Store.changed(false);
            }
            Thread.sleep(1500);
        }
    }

    private void run(Item it) {
        File dir = new File(getCacheDir(), "dl/" + it.id);
        boolean slot = false;
        Engine.beginWork();
        try {
            slot = acquireSlot(it);
            if (!slot) return;
            if (it.status == Item.CANCELED) return;
            it.status = Item.RUNNING; it.progress = 0; it.error = null;
            it.phase = S.tr("جاري التجهيز", "Preparing");
            it.started = System.currentTimeMillis();
            it.speed = null;
            Store.changed(true);
            dir.mkdirs();
            if (it.image) { runImages(it, dir); return; }
            if (it.subs != null) { runSubs(it, dir); return; }
            if (it.directUrl != null) { runDirect(it, dir); return; }
            Engine.ensure(this);
            if (it.status == Item.CANCELED) return;
            final int[] seg = {0};
            try {
                exec(buildRequest(it, dir), it, seg);
                checkAudioOutcome(it, dir);
            } catch (Throwable t) {
                if (it.status == Item.CANCELED || !retriable(t)) throw t;
                // The saved analysis can hand the site a link it no longer honors: analyze fresh with the
                // proof-token-free ways and try the download once more before giving up.
                it.phase = S.tr("جاري إعادة المحاولة بطريقة أخرى", "Retrying another way");
                it.progress = 0;
                Store.changed(true);
                deleteContents(dir);
                String fresh = Quality.reextract(getApplicationContext(), it.url);
                if (fresh == null) throw t;
                it.infoJson = fresh;
                seg[0] = 0;
                try {
                    exec(buildRequest(it, dir), it, seg);
                    checkAudioOutcome(it, dir);
                } catch (Throwable t2) {
                    // Truly no audio-only stream for this link: as a last resort, take the smallest file
                    // that still carries sound and extract the audio, saying so on the card instead of
                    // silently pulling gigabytes. Works for MP3 and for Fast (m4a).
                    if (it.status == Item.CANCELED || !retriable(t2) || !it.audio) throw t2;
                    it.phase = S.tr("لا يوجد صوت منفصل: تنزيل الفيديو ثم استخراج الصوت", "No separate audio: downloading the video, then extracting the sound");
                    Store.changed(true);
                    deleteContents(dir);
                    YoutubeDLRequest rb = buildRequest(it, dir);
                    rb.addOption("-f", "w[vcodec!=none][acodec!=none][height>=360]/w[vcodec!=none][acodec!=none]/w[acodec!=none]/w");   // later -f wins
                    if (it.m4a) {
                        rb.addOption("-x");
                        rb.addOption("--audio-format", "m4a");
                    }
                    exec(rb, it, seg);
                    checkAudioOutcome(it, dir);
                }
            }
            if (it.status == Item.CANCELED) return;
            File best = biggest(dir);
            if (best == null) throw new Exception(S.tr("لم يتم العثور على الملف الناتج", "Output file not found"));
            it.uri = saveMedia(best, it.audio);
            it.progress = 100; it.status = Item.DONE;
            notifyDone(it);
        } catch (Throwable t) {
            if (it.status != Item.CANCELED) { it.status = Item.FAILED; it.error = Engine.friendly(t); }
        } finally {
            if (slot) synchronized (lock) { running--; }
            Engine.endWork();
            deleteRec(dir);
            Store.save();
            Store.changed(true);
        }
    }

    /** Errors worth one more attempt after a fresh analysis: a refused, expired or missing stream link. */
    private static boolean retriable(Throwable t) {
        String l = String.valueOf(t.getMessage()).toLowerCase(java.util.Locale.ROOT);
        return l.contains("http error 403") || l.contains("http error 429") || l.contains("403: forbidden")
                || l.contains("refused") || l.contains("requested format") || l.contains("format is not available")
                || l.contains("data blocks")   // the picked stream answered with no bytes: a fresh analysis picks another
                || l.contains("audio stream missing");   // an audio pick produced a video file: heal, then convert
    }

    /** The biggest finished file in the download dir, ignoring partial downloads. */
    private static File biggest(File dir) {
        File best = null;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) {
            String n = f.getName();
            if (n.endsWith(".part") || n.endsWith(".ytdl")) continue;
            if (best == null || f.length() > best.length()) best = f;
        }
        return best;
    }

    /**
     * An audio pick must end in an audio file: a video container here means the site offered no audio-only
     * stream, so the download is treated as refused and the fresh-analysis retry / convert path runs.
     */
    private static void checkAudioOutcome(Item it, File dir) throws Exception {
        if (!it.audio) return;
        File best = biggest(dir);
        if (best == null) return;
        String n = best.getName().toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith(".mp4") || n.endsWith(".mkv") || n.endsWith(".mov") || n.endsWith(".3gp")
                || n.endsWith(".flv") || n.endsWith(".avi") || n.endsWith(".ts"))
            throw new Exception("audio stream missing: the site offered only video files for this link");
    }

    private YoutubeDLRequest buildRequest(Item it, File dir) throws Exception {
        Net.await(it.url, 6000);   // a cold start can begin before Android has a usable network
        YoutubeDLRequest r = new YoutubeDLRequest(it.url);
        r.addOption("--no-playlist");
        r.addOption("--no-mtime");
        r.addOption("--no-part");
        r.addOption("--socket-timeout", "15");
        r.addOption("--retries", "10");
        // Keep the site's player code between runs: without a cache dir the library re-downloads it every time.
        r.addOption("--cache-dir", Engine.cacheDir(this).getAbsolutePath());
        Cookies.apply(this, r, dir);
        // The picker already resolved this link: reuse that result instead of extracting it a second time.
        boolean known = it.infoJson != null && new File(it.infoJson).exists();
        if (known) {
            r.addOption("--load-info-json", it.infoJson);
        } else if (Quality.youtube(it.url)) {
            // Fresh analysis at download time: ask the clients that do not need a proof token.
            r.addOption("--extractor-args", "youtube:player_client=android_vr,android_sdkless,web_embedded,tv_downgraded,tv,tv_embedded,android_music");
        }
        // Fetch split streams in parallel, and open several connections for a single stream: on a phone
        // the round-trip time, not the bandwidth, is what makes a download feel slow.
        r.addOption("--concurrent-fragments", "8");
        r.addOption("--http-chunk-size", it.audio ? "4M" : "10M");   // smaller audio chunks: every range request gets a fresh throttle budget
        if (S.speedKb() > 0) r.addOption("-r", S.speedKb() + "K");
        r.addOption("-o", dir.getAbsolutePath() + "/%(title).80s.%(ext)s");
        if (it.audio) {
            // Audio-only streams only: the old /best fallback quietly pulled the whole video file
            // (hundreds of MB) whenever an analysis listed no audio format, which read as "audio is very slow".
            // Prefer plain http(s) streams: manifest-based audio (dash/hls) is the flakiest on YouTube links.
            r.addOption("-f", it.m4a ? "ba[ext=m4a][protocol^=http]/ba[ext=m4a]/ba"
                                     : "bestaudio[protocol^=http]/bestaudio");
            if (!it.m4a) {
                r.addOption("-x");
                r.addOption("--audio-format", "mp3");
                // LAME is the whole conversion cost; V4 is still high-quality VBR and encodes clearly faster than V0.
                r.addOption("--audio-quality", "4");
            }
        } else {
            r.addOption("-f", it.fmt);
            r.addOption("--merge-output-format", "mp4");
        }
        return r;
    }

    private void exec(YoutubeDLRequest r, final Item it, final int[] seg) throws Exception {
            YoutubeDL.getInstance().execute(r, it.id, (p, eta, line) -> {
                if (p != null && p >= 0) {
                    // two streams (video then audio) each report 0-100; show one honest overall number
                    it.progress = seg[0] >= 2 ? Math.min(99f, 50f + p / 2f) : p;
                }
                it.eta = eta == null ? -1 : eta;
                if (line != null) {
                    String l = line.toLowerCase(java.util.Locale.ROOT);
                    java.util.regex.Matcher sp = SPEED.matcher(line);
                    if (sp.find()) it.speed = sp.group(1).trim();
                    String ph = it.phase;
                    if (l.contains("[merger]") || l.contains("merging formats")) ph = S.tr("جاري الدمج", "Merging");
                    else if (l.contains("[extractaudio]") || l.contains("[videoconvert]") || l.contains("[fixup")) ph = S.tr("جاري تحويل الصوت", "Converting audio");
                    else if (l.contains("[download] destination:")) {
                        seg[0]++;
                        ph = it.audio ? S.tr("جاري التنزيل", "Downloading")
                                : seg[0] >= 2 ? S.tr("جاري التنزيل 2/2", "Downloading 2/2") : S.tr("جاري التنزيل 1/2", "Downloading 1/2");
                    } else if (l.startsWith("[download]") && (p != null || l.contains("%"))) {
                        // bytes are moving: the wait is over even if the destination line was missed
                        if (seg[0] == 0) seg[0] = 1;
                        ph = it.audio ? S.tr("جاري التنزيل", "Downloading")
                                : seg[0] >= 2 ? S.tr("جاري التنزيل 2/2", "Downloading 2/2") : S.tr("جاري التنزيل 1/2", "Downloading 1/2");
                    } else if (ph == null) ph = S.tr("جاري التجهيز", "Preparing");
                    if (!ph.equals(it.phase)) { it.phase = ph; Store.changed(false); }
                }
                Store.changed(false);
                long now = System.currentTimeMillis();
                if (S.notifProgress() && now - lastNotif > 2000) {
                    lastNotif = now;
                    getSystemService(NotificationManager.class).notify(1, notif(it.title + "  " + (int) it.progress + "%", (int) it.progress));
                }
                return Unit.INSTANCE;
            });
    }

    /** A subtitle track as a file in the save folder: SRT or VTT as the site serves it, TXT cleaned to plain text. */
    private void runSubs(Item it, File dir) throws Exception {
        it.phase = S.tr("جاري تنزيل الترجمة", "Downloading subtitles");
        Store.changed(false);
        Engine.ensure(this);
        if (it.status == Item.CANCELED) return;
        Net.await(it.url, 6000);
        YoutubeDLRequest r = new YoutubeDLRequest(it.url);
        r.addOption("--no-playlist");
        r.addOption("--skip-download");
        r.addOption("--socket-timeout", "15");
        r.addOption("--retries", "10");
        r.addOption("--cache-dir", Engine.cacheDir(this).getAbsolutePath());
        Cookies.apply(this, r, dir);
        boolean known = it.infoJson != null && new File(it.infoJson).exists();
        if (known) r.addOption("--load-info-json", it.infoJson);
        else if (Quality.youtube(it.url)) r.addOption("--extractor-args", "youtube:player_client=android_vr,android_sdkless,web_embedded,tv_downgraded,tv,tv_embedded,android_music");
        r.addOption(it.subsAuto ? "--write-auto-subs" : "--write-subs");
        r.addOption("--sub-langs", it.subs);
        r.addOption("--sub-format", "vtt/srv3/srv2/srv1/best");
        if (!"txt".equals(it.subsFmt)) r.addOption("--convert-subs", it.subsFmt);
        r.addOption("-o", dir.getAbsolutePath() + "/%(title).80s.%(ext)s");
        YoutubeDL.getInstance().execute(r, it.id, (p, eta, line) -> {
            if (p != null && p >= 0) it.progress = p;
            Store.changed(false);
            return Unit.INSTANCE;
        });
        if (it.status == Item.CANCELED) return;
        File best = null;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) {
            String n = f.getName();
            if (n.endsWith(".part") || n.endsWith(".ytdl")) continue;
            if (best == null || f.length() > best.length()) best = f;
        }
        if (best == null) throw new Exception(S.tr("لم يتم العثور على ملف الترجمة", "Subtitle file not found"));
        if ("txt".equals(it.subsFmt)) best = subsToTxt(best);
        it.uri = saveMediaTo(best, "Subtitles");
        it.progress = 100; it.status = Item.DONE;
        notifyDone(it);
    }

    /** Turns a subtitle file into plain readable text: no timings, no tags, no repeated rolling lines. */
    private static File subsToTxt(File f) throws Exception {
        java.util.List<String> lines = java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        String prev = null;
        java.util.regex.Pattern ts = java.util.regex.Pattern.compile(".*-->.*");
        java.util.regex.Pattern tag = java.util.regex.Pattern.compile("<[^>]+>");
        for (String raw : lines) {
            String l = raw.trim();
            if (l.isEmpty() || l.equalsIgnoreCase("WEBVTT") || ts.matcher(l).matches()) continue;
            if (l.matches("^\\d+$")) continue;                        // srt cue numbers
            l = tag.matcher(l).replaceAll("").trim();
            if (l.isEmpty() || l.equals(prev)) continue;              // auto-captions repeat the rolling line
            sb.append(l).append('\n');
            prev = l;
        }
        String name = f.getName();
        int dot = name.lastIndexOf('.');
        File out = new File(f.getParentFile(), (dot > 0 ? name.substring(0, dot) : name) + ".txt");
        java.nio.file.Files.write(out.toPath(), sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return out;
    }

    /** The safety net's download: a plain file fetch from a ready link, with the same progress and save flow. */
    private void runDirect(Item it, File dir) throws Exception {
        it.phase = S.tr("جاري التنزيل", "Downloading");
        Store.changed(false);
        String ext = it.audio ? "mp3" : "mp4";
        String base = it.title == null ? "video" : it.title.replaceAll("[^\\p{L}\\p{N} _\\-]", "").trim();
        if (base.length() > 80) base = base.substring(0, 80).trim();
        if (base.isEmpty()) base = "video";
        File out = new File(dir, base + "." + ext);
        long done = 0, t0 = System.currentTimeMillis(), lastUp = 0;
        java.net.HttpURLConnection cn = null;
        try {
            cn = openDirect(it.directUrl);
            int code = cn.getResponseCode();
            for (int hops = 0; code >= 300 && code < 400 && hops < 3; hops++) {
                String loc = cn.getHeaderField("Location");
                cn.disconnect();
                if (loc == null) throw new Exception("HTTP " + code);
                cn = openDirect(loc);
                code = cn.getResponseCode();
            }
            if (code != 200 && code != 206) throw new Exception("HTTP " + code);
            long total = cn.getContentLengthLong();
            try (InputStream in = cn.getInputStream(); OutputStream os = new java.io.FileOutputStream(out)) {
                byte[] buf = new byte[256 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (it.status == Item.CANCELED) return;
                    os.write(buf, 0, n);
                    done += n;
                    long now = System.currentTimeMillis();
                    if (total > 0) it.progress = Math.min(99f, 100f * done / total);
                    if (now - lastUp > 700) {
                        lastUp = now;
                        long dt = now - t0;
                        if (dt > 0) it.speed = speedText(done * 1000 / dt);
                        Store.changed(false);
                        if (S.notifProgress() && now - lastNotif > 2000) {
                            lastNotif = now;
                            getSystemService(NotificationManager.class).notify(1, notif(it.title + "  " + (int) it.progress + "%", (int) it.progress));
                        }
                    }
                }
            }
        } finally {
            if (cn != null) cn.disconnect();
        }
        if (it.status == Item.CANCELED) return;
        if (done <= 0) throw new Exception(S.tr("تعذّر التنزيل", "Could not download"));
        it.uri = saveMedia(out, it.audio);
        it.progress = 100; it.status = Item.DONE;
        notifyDone(it);
    }

    private static java.net.HttpURLConnection openDirect(String url) throws Exception {
        java.net.HttpURLConnection cn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        cn.setConnectTimeout(15000);
        cn.setReadTimeout(30000);
        cn.setInstanceFollowRedirects(false);
        cn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36");
        return cn;
    }

    private static String speedText(long bps) {
        if (bps >= 1048576) return String.format(java.util.Locale.US, "%.1f MB/s", bps / 1048576.0);
        return String.format(java.util.Locale.US, "%.0f KB/s", bps / 1024.0);
    }

    private void notifyDone(Item it) {
        if (!S.notifDone()) return;
        Notification n = new Notification.Builder(this, CH_DONE).setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(S.tr("اكتمل التنزيل", "Download complete")).setContentText(it.title)
                .setContentIntent(mainPi()).setAutoCancel(true).build();
        getSystemService(NotificationManager.class).notify(1000 + (it.id.hashCode() & 0xffff), n);
    }

    private static void deleteContents(File dir) {
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) deleteRec(f);
    }

    private void runImages(Item it, File dir) throws Exception {
        String[] urls = it.fmt.split("\n");
        String first = null;
        for (int i = 0; i < urls.length; i++) {
            if (it.status == Item.CANCELED) return;
            File f = ImageFetcher.download(this, urls[i], dir, "image_" + (i + 1), it);
            String u = saveMedia(f, false, true);
            if (first == null) first = u;
            it.progress = 100f * (i + 1) / urls.length;
            Store.changed(false);
        }
        it.uri = first;
        it.progress = 100; it.status = Item.DONE;
        notifyDone(it);
    }

    private String saveMedia(File f, boolean audio) throws Exception { return saveMedia(f, audio, false); }

    private String saveMedia(File f, boolean audio, boolean image) throws Exception {
        return saveMediaTo(f, image ? "Images" : audio ? "Audio" : "Video");
    }

    private String saveMediaTo(File f, String folder) throws Exception {
        if (Storage.rootMode()) {
            String u = Storage.saveToRoot(this, f, folder);
            if (u != null) return u;   // if the direct write failed, fall back to the media store below
        }
        String name = f.getName();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "";
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime == null) mime = "application/octet-stream";
        ContentResolver cr = getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        Uri coll;
        coll = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Nazzilha/" + folder);
        v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri uri = cr.insert(coll, v);
        if (uri == null) throw new Exception(S.tr("تعذّر الحفظ", "Could not save the file"));
        try (InputStream in = new java.io.FileInputStream(f); OutputStream out = cr.openOutputStream(uri)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
        ContentValues d = new ContentValues();
        d.put(MediaStore.MediaColumns.IS_PENDING, 0);
        cr.update(uri, d, null, null);
        return uri.toString();
    }

    private static void deleteRec(File f) {
        File[] c = f.listFiles();
        if (c != null) for (File x : c) deleteRec(x);
        f.delete();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { pool.shutdownNow(); super.onDestroy(); }
}
