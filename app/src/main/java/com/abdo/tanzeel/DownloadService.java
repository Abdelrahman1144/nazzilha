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
            Engine.ensure(this);
            if (it.status == Item.CANCELED) return;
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
            if (known) r.addOption("--load-info-json", it.infoJson);
            // Fetch split streams in parallel, and open several connections for a single stream: on a phone
            // the round-trip time, not the bandwidth, is what makes a download feel slow.
            r.addOption("--concurrent-fragments", "8");
            r.addOption("--http-chunk-size", "10M");
            if (S.speedKb() > 0) r.addOption("-r", S.speedKb() + "K");
            r.addOption("-o", dir.getAbsolutePath() + "/%(title).80s.%(ext)s");
            if (it.audio) {
                r.addOption("-f", it.m4a ? "ba[ext=m4a]/ba/b" : "bestaudio/best");
                if (!it.m4a) {
                    r.addOption("-x");
                    r.addOption("--audio-format", "mp3");
                    r.addOption("--audio-quality", "0");
                }
            } else {
                r.addOption("-f", it.fmt);
                r.addOption("--merge-output-format", "mp4");
            }
            final int[] seg = {0};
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
                        ph = seg[0] >= 2 ? S.tr("جاري التنزيل 2/2", "Downloading 2/2") : S.tr("جاري التنزيل 1/2", "Downloading 1/2");
                    } else if (l.startsWith("[download]") && (p != null || l.contains("%"))) {
                        // bytes are moving: the wait is over even if the destination line was missed
                        if (seg[0] == 0) seg[0] = 1;
                        ph = seg[0] >= 2 ? S.tr("جاري التنزيل 2/2", "Downloading 2/2") : S.tr("جاري التنزيل 1/2", "Downloading 1/2");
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
            if (it.status == Item.CANCELED) return;
            File best = null;
            File[] fs = dir.listFiles();
            if (fs != null) for (File f : fs) {
                String n = f.getName();
                if (n.endsWith(".part") || n.endsWith(".ytdl")) continue;
                if (best == null || f.length() > best.length()) best = f;
            }
            if (best == null) throw new Exception(S.tr("لم يتم العثور على الملف الناتج", "Output file not found"));
            it.uri = saveMedia(best, it.audio);
            it.progress = 100; it.status = Item.DONE;
            if (S.notifDone()) {
                Notification n = new Notification.Builder(this, CH_DONE).setSmallIcon(R.drawable.ic_stat)
                        .setContentTitle(S.tr("اكتمل التنزيل", "Download complete")).setContentText(it.title)
                        .setContentIntent(mainPi()).setAutoCancel(true).build();
                getSystemService(NotificationManager.class).notify(1000 + (it.id.hashCode() & 0xffff), n);
            }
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
        if (S.notifDone()) {
            Notification n = new Notification.Builder(this, CH_DONE).setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(S.tr("اكتمل التنزيل", "Download complete")).setContentText(it.title)
                    .setContentIntent(mainPi()).setAutoCancel(true).build();
            getSystemService(NotificationManager.class).notify(1000 + (it.id.hashCode() & 0xffff), n);
        }
    }

    private String saveMedia(File f, boolean audio) throws Exception { return saveMedia(f, audio, false); }

    private String saveMedia(File f, boolean audio, boolean image) throws Exception {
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
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Nazzilha/" + (image ? "Images" : audio ? "Audio" : "Video"));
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
