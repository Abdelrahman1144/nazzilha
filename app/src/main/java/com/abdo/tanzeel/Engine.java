package com.abdo.tanzeel;

import android.content.Context;
import android.content.SharedPreferences;
import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;

public class Engine {
    private static boolean ready;

    public static synchronized void ensure(Context c) throws Exception {
        if (ready) return;
        Context app = c.getApplicationContext();
        YoutubeDL.getInstance().init(app);
        FFmpeg.getInstance().init(app);
        ready = true;
    }

    /** Updates yt-dlp. Returns status text. */
    public static synchronized String update(Context c) throws Exception {
        ensure(c);
        Context app = c.getApplicationContext();
        YoutubeDL.UpdateStatus s = YoutubeDL.getInstance().updateYoutubeDL(app, YoutubeDL.UpdateChannel._STABLE);
        app.getSharedPreferences("engine", Context.MODE_PRIVATE).edit().putLong("last_update", System.currentTimeMillis()).apply();
        String v = YoutubeDL.getInstance().versionName(app);
        return (s == YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE ? "up to date" : "updated") + (v != null ? " (" + v + ")" : "");
    }

    public static boolean dueForUpdate(Context c) {
        SharedPreferences p = c.getSharedPreferences("engine", Context.MODE_PRIVATE);
        return System.currentTimeMillis() - p.getLong("last_update", 0) > 3L * 24 * 3600 * 1000;
    }

    public static String friendly(Throwable t) {
        String m = String.valueOf(t.getMessage());
        String l = m.toLowerCase();
        if (l.contains("sign in to confirm") || l.contains("not a bot")) return S.tr("يوتيوب طلب تأكيد أنك لست روبوت. جرّب لاحقاً، المحرك يتحدّث تلقائياً كل مرة تفتح التطبيق.", "YouTube asked to confirm you are not a bot. Try later; the engine updates itself each time you open the app.");
        if (l.contains("private video") || l.contains("login required") || l.contains("log in")) return S.tr("الفيديو خاص أو يحتاج تسجيل دخول، التطبيق لا يدعمه.", "The video is private or needs a login, which is not supported.");
        if (l.contains("unsupported url")) return S.tr("هذا الرابط أو الموقع غير مدعوم.", "This link or site is not supported.");
        if (l.contains("unable to resolve host") || l.contains("network is unreachable") || l.contains("timed out")) return S.tr("مشكلة اتصال بالإنترنت.", "Internet connection problem.");
        if (l.contains("drm")) return S.tr("الفيديو محمي (DRM) ولا يمكن تنزيله.", "The video is DRM protected and cannot be downloaded.");
        if (l.contains("http error 403") || l.contains("http error 429")) return S.tr("الموقع رفض الطلب مؤقتاً. جرّب بعد قليل أو أعد فتح التطبيق ليتحدّث المحرك.", "The site refused the request for now. Try again soon or reopen the app to update the engine.");
        if (l.contains("unavailable") || l.contains("removed")) return S.tr("الفيديو غير متاح.", "The video is unavailable.");
        String s = m.replace('\n', ' ');
        return S.tr("فشل التنزيل: ", "Download failed: ") + (s.length() > 140 ? s.substring(s.length() - 140) : s);
    }
}
