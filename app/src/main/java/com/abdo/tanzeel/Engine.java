package com.abdo.tanzeel;

import android.content.Context;
import android.content.SharedPreferences;
import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import java.io.File;

public class Engine {
    private static boolean ready;
    /** How many extractor calls are running right now, so background maintenance can stay out of their way. */
    private static final java.util.concurrent.atomic.AtomicInteger WORK = new java.util.concurrent.atomic.AtomicInteger();

    public static synchronized void ensure(Context c) throws Exception {
        if (ready) return;
        Context app = c.getApplicationContext();
        YoutubeDL.getInstance().init(app);
        FFmpeg.getInstance().init(app);
        ready = true;
    }

    /** Starts the extractor in the background, so the first download does not pay for starting it. */
    public static void warm(final Context c) {
        new Thread(() -> { try { ensure(c); } catch (Throwable ignored) {} }, "nazz-warm").start();
    }

    /**
     * The extractor's own cache folder. The library switches caching off unless a request names one, and
     * without it every run downloads the site's player code again: several megabytes, every single time.
     */
    public static File cacheDir(Context c) {
        File d = new File(c.getCacheDir(), "ytdl");
        d.mkdirs();
        return d;
    }

    static void beginWork() { WORK.incrementAndGet(); }
    static void endWork() { WORK.decrementAndGet(); }
    static boolean busy() { return WORK.get() > 0; }

    /** Nothing runs but the caller: replacing the engine files is safe only then. */
    static boolean idleExceptSelf() { return WORK.get() <= 1; }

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

    /** The extractor version the app runs now, e.g. "2025.11.12". */
    public static String version(Context c) {
        try {
            ensure(c);
            String v = YoutubeDL.getInstance().versionName(c.getApplicationContext());
            return v == null ? "?" : v;
        } catch (Throwable t) {
            return "?";
        }
    }

    /**
     * True when this phone never refreshed the engine and the bundled one is old (over ~45 days).
     * YouTube changes weekly, so an old bundled engine is the first thing to fix, not the last.
     */
    public static boolean oldBase(Context c) {
        SharedPreferences p = c.getSharedPreferences("engine", Context.MODE_PRIVATE);
        if (p.getLong("last_update", 0) != 0) return false;
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.US);
            f.setLenient(false);
            long t = f.parse(version(c)).getTime();
            return System.currentTimeMillis() - t > 45L * 24 * 3600 * 1000;
        } catch (Throwable t) {
            return true;   // an unreadable version is treated as old
        }
    }

    public static String friendly(Throwable t) {
        String m = String.valueOf(t.getMessage());
        String l = m.toLowerCase();
        if (l.contains("sign in to confirm") || l.contains("not a bot")) return S.tr("يوتيوب رفض الطلب رغم تجربة عدة طرق. سجّل الدخول إلى حساب يوتيوب من تبويب يوتيوب (القائمة ⋮ ثم تم، احفظ الدخول) ثم أعد المحاولة.", "YouTube refused the request even after trying several ways. Sign in to your YouTube account in the YouTube tab (menu ⋮, then Done, save login) and tap Retry.");
        if (l.contains("private video") || l.contains("login required") || l.contains("log in")) return S.tr("الفيديو خاص أو يحتاج تسجيل دخول، التطبيق لا يدعمه.", "The video is private or needs a login, which is not supported.");
        if (l.contains("unsupported url")) return S.tr("هذا الرابط أو الموقع غير مدعوم.", "This link or site is not supported.");
        if (l.contains("errno 7") || l.contains("errno -2") || l.contains("no address associated")
                || l.contains("name resolution") || l.contains("unable to resolve host")
                || l.contains("network is unreachable") || l.contains("temporary failure"))
            return S.tr("لا يوجد اتصال بالإنترنت الآن. تحقق من الشبكة ثم أعد المحاولة.", "No internet connection right now. Check your network, then try again.");
        if (l.contains("timed out")) return S.tr("انتهت مهلة الاتصال. أعد المحاولة.", "The connection timed out. Try again.");
        if (l.contains("drm")) return S.tr("الفيديو محمي (DRM) ولا يمكن تنزيله.", "The video is DRM protected and cannot be downloaded.");
        if (l.contains("no subtitles") || l.contains("subtitle")) return S.tr("لا توجد ترجمة بهذه اللغة لهذا الفيديو.", "This video has no subtitles in that language.");
        if (l.contains("http error 403") || l.contains("http error 429")) return S.tr("الموقع رفض الطلب الآن رغم إعادة المحاولة بعدة طرق. جرّب بعد قليل، أو سجّل الدخول إلى يوتيوب من تبويب يوتيوب.", "The site refused the request even after retrying several ways. Try again in a little while, or sign in to YouTube in the YouTube tab.");
        if (l.contains("unavailable") || l.contains("removed")) return S.tr("الفيديو غير متاح.", "The video is unavailable.");
        if (l.contains("audio stream missing")) return S.tr("لم يوفّر الموقع ملفاً صوتياً لهذا الرابط وتعذّر استخراج الصوت من الفيديو. جرّب «MP3 الكلاسيكي» أو أعد المحاولة بعد قليل.", "The site offered no audio file for this link and extracting the sound from the video did not work. Try Classic MP3 or again in a little while.");
        if (l.contains("requested format") || l.contains("format is not available")) return S.tr("هذه الجودة غير متاحة لهذا الرابط من الموقع حالياً. جرّب جودة أخرى أو أعد المحاولة بعد قليل.", "This quality is not available for this link right now. Try another quality or again in a little while.");
        if (l.contains("data blocks")) return S.tr("الموقع لم يرسل بيانات لهذا المسار رغم إعادة التحليل. جرّب «سريع» أو جودة أخرى، أو أعد المحاولة بعد قليل.", "The site sent no data for this stream even after re-analyzing. Try Fast or another quality, or try again in a little while.");
        String s = m.replace('\n', ' ');
        return S.tr("فشل التنزيل: ", "Download failed: ") + (s.length() > 140 ? s.substring(s.length() - 140) : s);
    }
}
