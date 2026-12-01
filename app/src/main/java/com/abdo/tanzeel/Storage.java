package com.abdo.tanzeel;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Where finished files live. Default: Download/Nazzilha through the media store, no permissions.
 * On Android 11+ the user can grant "All files access" once; everything then goes to a Nazzilha
 * folder at the root of storage (the snaptube-style layout he asked for). If the grant is missing
 * or a direct write fails, saving silently keeps using Download/Nazzilha.
 */
public class Storage {

    static boolean granted() {
        if (Build.VERSION.SDK_INT < 30) return false;
        if (Environment.isExternalStorageManager()) return true;
        // Some phones report the grant late or not at all; a real write at the root is the honest test.
        try {
            File dir = new File(Environment.getExternalStorageDirectory(), "Nazzilha");
            if (!dir.isDirectory() && !dir.mkdirs()) return false;
            File probe = new File(dir, ".probe");
            if (probe.exists()) return true;
            if (probe.createNewFile()) { probe.delete(); return true; }
            return false;
        } catch (Throwable t) { return false; }
    }
    static boolean rootMode() { return S.p.getBoolean("root_folder", false) && granted(); }
    private static boolean asked() { return S.p.getBoolean("root_asked", false); }

    static String summary() {
        return rootMode()
                ? S.tr("Nazzilha في جذر الذاكرة (Video · Audio · Images · Subtitles)", "Nazzilha at storage root (Video · Audio · Images · Subtitles)")
                : S.tr("داخل Download/Nazzilha (Video · Audio · Images · Subtitles)", "Inside Download/Nazzilha (Video · Audio · Images · Subtitles)");
    }

    /** First launch, once per install: no dialog, just the system page with a short hint.
     *  Android cannot grant this silently; the single toggle on that page is the minimum. */
    static void maybeAsk(Activity a) {
        if (Build.VERSION.SDK_INT < 30 || granted() || asked()) return;
        S.put("root_asked", true);
        openSystemPage(a);
    }

    private static void openSystemPage(Activity a) {
        Toast.makeText(a, S.tr(
                "خطوة واحدة: فعّل «السماح بالوصول إلى كل الملفات» ثم ارجع، ليُحفظ كل شيء في مجلد نزّلها في جذر الذاكرة",
                "One step: turn on the all-files access toggle, then come back, and everything saves to a Nazzilha folder at the storage root"),
                Toast.LENGTH_LONG).show();
        try {
            a.startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + a.getPackageName())));
        } catch (Throwable t) {
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); } catch (Throwable ignored) {}
        }
    }

    /** After the system page closes: close the leftover dialog, and if he granted, switch to the
     *  root folder, create it right away, and move old files. Runs on every resume, so the state
     *  is always rebuilt from the real grant, never from a remembered flag. */
    static void onResume(Activity a) {
        if (granted() && !rootMode() && asked()) {
            S.put("root_folder", true);
            ensureDirs();
            migrate(a.getApplicationContext());
            Toast.makeText(a, S.tr("سيتم الحفظ في مجلد نزّلها في جذر الذاكرة", "Files will save to the Nazzilha folder at storage root"), Toast.LENGTH_LONG).show();
        }
    }

    /** The folder and its four subfolders exist from the moment the grant lands, not the first download. */
    static void ensureDirs() {
        try {
            File root = new File(Environment.getExternalStorageDirectory(), "Nazzilha");
            new File(root, "Video").mkdirs();
            new File(root, "Audio").mkdirs();
            new File(root, "Images").mkdirs();
            new File(root, "Subtitles").mkdirs();
        } catch (Throwable ignored) {}
    }

    /** The settings row: switch modes, or open the same explanation when the grant is still missing. */
    static void folderTap(Activity a, Runnable after) {
        if (rootMode()) {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(a)
                    .setMessage(S.tr("الحفظ الحالي في جذر الذاكرة (Nazzilha). الرجوع إلى Download/Nazzilha؟",
                            "Files now save to Nazzilha at the storage root. Switch back to Download/Nazzilha?"))
                    .setPositiveButton(S.tr("الرجوع", "Switch back"), (d, w) -> { S.put("root_folder", false); after.run(); })
                    .setNegativeButton(S.tr("إلغاء", "Cancel"), null)
                    .show();
        } else if (granted()) {
            S.put("root_folder", true);
            ensureDirs();
            migrate(a.getApplicationContext());
            after.run();
        } else if (Build.VERSION.SDK_INT >= 30) {
            S.put("root_asked", true);
            openSystemPage(a);
        }
    }

    // ------------------------------------------------------------ saving

    /** Direct write to /Nazzilha/<folder>, then a media scan so galleries and file managers see it. Null on failure. */
    static String saveToRoot(Context ctx, File f, String folder) {
        try {
            File dir = new File(Environment.getExternalStorageDirectory(), "Nazzilha/" + folder);
            if (!dir.isDirectory() && !dir.mkdirs()) return null;
            File out = unique(dir, f.getName());
            try (InputStream in = new FileInputStream(f); OutputStream o = new FileOutputStream(out)) {
                byte[] buf = new byte[256 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            }
            String u = scan(ctx, out);
            return u != null ? u : Uri.fromFile(out).toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static File unique(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; ; i++) {
            f = new File(dir, base + " (" + i + ")" + ext);
            if (!f.exists()) return f;
        }
    }

    /** MediaScanner is asynchronous; the saved item needs its content uri now, so wait briefly. */
    private static String scan(Context ctx, File f) {
        final String[] out = new String[1];
        final CountDownLatch latch = new CountDownLatch(1);
        try {
            MediaScannerConnection.scanFile(ctx, new String[]{f.getAbsolutePath()}, null,
                    (path, uri) -> { out[0] = uri == null ? null : uri.toString(); latch.countDown(); });
            latch.await(5, TimeUnit.SECONDS);
        } catch (Throwable ignored) {}
        return out[0];
    }

    // ------------------------------------------------------------ migration

    /** Moves the existing Download/Nazzilha tree to the root folder and repoints saved items at the new files. */
    static void migrate(final Context ctx) {
        new Thread(() -> {
            try {
                File oldRoot = new File(Environment.getExternalStorageDirectory(), "Download/Nazzilha");
                File newRoot = new File(Environment.getExternalStorageDirectory(), "Nazzilha");
                if (!oldRoot.isDirectory()) return;
                ContentResolver cr = ctx.getContentResolver();
                Map<String, Item> byOld = new HashMap<>();
                for (Item it : Store.snapshot()) {
                    if (it.status != Item.DONE || it.uri == null) continue;
                    String d = dataOf(cr, it.uri);
                    if (d != null && d.startsWith(oldRoot.getAbsolutePath() + File.separator)) byOld.put(d, it);
                }
                List<File> files = new ArrayList<>();
                listRec(oldRoot, files);
                Map<String, String> moved = new HashMap<>();
                for (File f : files) {
                    String rel = oldRoot.toURI().relativize(f.toURI()).getPath();
                    File t = new File(newRoot, rel);
                    if (!t.getParentFile().isDirectory()) t.getParentFile().mkdirs();
                    if (t.exists()) t = unique(t.getParentFile(), t.getName());
                    if (f.renameTo(t) || copyOver(f, t)) moved.put(f.getAbsolutePath(), t.getAbsolutePath());
                }
                // stale rows for the old paths vanish so galleries do not list ghosts
                try { cr.delete(MediaStore.Files.getContentUri("external"), "_data LIKE ?", new String[]{oldRoot.getAbsolutePath() + "/%"}); } catch (Throwable ignored) {}
                boolean touched = false;
                for (Map.Entry<String, String> e : moved.entrySet()) {
                    String u = scan(ctx, new File(e.getValue()));
                    Item it = byOld.get(e.getKey());
                    if (it != null && u != null) { it.uri = u; touched = true; }
                }
                if (touched) Store.save();
                Store.changed(true);
                deleteEmptyDirs(oldRoot);
            } catch (Throwable ignored) {}
        }).start();
    }

    private static boolean copyOver(File from, File to) {
        try (InputStream in = new FileInputStream(from); OutputStream o = new FileOutputStream(to)) {
            byte[] buf = new byte[256 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return from.delete();
        } catch (Throwable t) { return false; }
    }

    private static String dataOf(ContentResolver cr, String uri) {
        try (Cursor c = cr.query(Uri.parse(uri), new String[]{MediaStore.MediaColumns.DATA}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Throwable ignored) {}
        return null;
    }

    private static void listRec(File f, List<File> out) {
        if (f.isFile()) { out.add(f); return; }
        File[] c = f.listFiles();
        if (c != null) for (File x : c) listRec(x, out);
    }

    private static void deleteEmptyDirs(File f) {
        File[] c = f.listFiles();
        if (c != null) for (File x : c) if (x.isDirectory()) deleteEmptyDirs(x);
        File[] left = f.listFiles();
        if (left == null || left.length == 0) f.delete();
    }
}
