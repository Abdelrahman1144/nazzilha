package com.abdo.tanzeel;

import java.util.Arrays;
import java.util.List;

/**
 * The sites on the Download tab and the steps for each one's "how to download" page. Step three is
 * always the same because it is the same Android share sheet, which lists this app under its name.
 */
final class Sites {

    static final class Site {
        final String key, ar, en, pkg, url;
        final int icon;
        Site(String key, String ar, String en, String pkg, String url, int icon) {
            this.key = key; this.ar = ar; this.en = en; this.pkg = pkg; this.url = url; this.icon = icon;
        }
        String name() { return S.tr(ar, en); }
    }

    static final List<Site> ALL = Arrays.asList(
            new Site("youtube", "يوتيوب", "YouTube", "com.google.android.youtube", "https://m.youtube.com", R.drawable.ic_t_youtube),
            new Site("whatsapp", "حالة واتساب", "WhatsApp status", "com.whatsapp", "https://www.whatsapp.com", R.drawable.ic_t_whatsapp),
            new Site("tiktok", "تيك توك", "TikTok", "com.zhiliaoapp.musically", "https://www.tiktok.com", R.drawable.ic_t_tiktok),
            new Site("pinterest", "بينترست", "Pinterest", "com.pinterest", "https://www.pinterest.com", R.drawable.ic_t_pinterest),
            new Site("snapchat", "سناب شات", "Snapchat", "com.snapchat.android", "https://www.snapchat.com", R.drawable.ic_t_snapchat),
            new Site("instagram", "إنستجرام", "Instagram", "com.instagram.android", "https://www.instagram.com", R.drawable.ic_t_instagram),
            new Site("x", "إكس", "X", "com.twitter.android", "https://x.com", R.drawable.ic_t_x),
            new Site("threads", "ثريدز", "Threads", "com.instagram.barcelona", "https://www.threads.net", R.drawable.ic_t_threads),
            new Site("soundcloud", "ساوند كلاود", "SoundCloud", "com.soundcloud.android", "https://soundcloud.com", R.drawable.ic_t_soundcloud)
    );

    static Site byKey(String key) {
        for (Site s : ALL) if (s.key.equals(key)) return s;
        return ALL.get(0);
    }

    /** The three steps. Step three names this app, which is what the share sheet shows. */
    static String[] steps(Site s) {
        String app = S.tr("نزّلها", "Nazzilha");
        if ("whatsapp".equals(s.key)) {
            return new String[]{
                    S.tr("١. افتح واتساب، ثم «الحالة»، واضغط «مشاركة» على الحالة", "1. Open WhatsApp, then Status, and tap Share on the status"),
                    S.tr("٢. اضغط «المزيد» في قائمة المشاركة", "2. Tap More in the share sheet"),
                    S.tr("٣. اختر «", "3. Choose \"") + app + S.tr("» من نفس القائمة", "\" in the same list")
            };
        }
        return new String[]{
                S.tr("١. افتح ", "1. Open ") + s.name() + S.tr("، اختر الفيديو، ثم اضغط «مشاركة»", ", pick the video, then tap Share"),
                S.tr("٢. اضغط «المزيد» في قائمة المشاركة", "2. Tap More in the share sheet"),
                S.tr("٣. اختر «", "3. Choose \"") + app + S.tr("» من نفس القائمة", "\" in the same list")
        };
    }
}
