package com.abdo.tanzeel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsUi {
    private final Activity a;
    private final LinearLayout box;
    private final float d;

    SettingsUi(Activity a, LinearLayout box) { this.a = a; this.box = box; d = a.getResources().getDisplayMetrics().density; }

    private int dp(int v) { return (int) (v * d); }

    void build() {
        // keep the title (first child), drop the rest
        while (box.getChildCount() > 1) box.removeViewAt(1);

        LinearLayout c = section(S.tr("المظهر واللغة", "Appearance and language"));
        String[] langs = {S.tr("حسب الهاتف", "Follow the phone"), "العربية", "English"};
        int lp = "ar".equals(S.langPref()) ? 1 : "en".equals(S.langPref()) ? 2 : 0;
        choice(c, S.tr("اللغة", "Language"), langs[lp], () -> pick(S.tr("اللغة", "Language"),
                langs, lp, i -> { S.put("lang", i == 1 ? "ar" : i == 2 ? "en" : "auto"); a.recreate(); }));
        choice(c, S.tr("السمة", "Theme"), new String[]{S.tr("حسب النظام", "System"), S.tr("فاتح", "Light"), S.tr("داكن", "Dark")}[S.theme()],
                () -> pick(S.tr("السمة", "Theme"), new String[]{S.tr("حسب النظام", "System"), S.tr("فاتح", "Light"), S.tr("داكن", "Dark")}, S.theme(),
                        i -> { S.put("theme", i); S.applyTheme(); }));

        c = section(S.tr("الإشعارات", "Notifications"));
        toggle(c, S.tr("إشعار تقدّم التنزيل", "Download progress"), S.notifProgress(), v -> S.put("n_prog", v));
        toggle(c, S.tr("إشعار عند اكتمال التنزيل", "Download completed"), S.notifDone(), v -> S.put("n_done", v));

        c = section(S.tr("التنزيل", "Downloads"));
        choice(c, S.tr("مجلد الحفظ", "Save folder"), Storage.summary(), () -> Storage.folderTap(a, this::build));
        String[] nums = {"1", "2", "3"};
        choice(c, S.tr("تنزيلات متزامنة على Wi-Fi", "Simultaneous downloads on Wi-Fi"), String.valueOf(S.maxWifi()),
                () -> pick(S.tr("على Wi-Fi", "On Wi-Fi"), nums, S.maxWifi() - 1, i -> { S.put("max_wifi", i + 1); build(); }));
        choice(c, S.tr("تنزيلات متزامنة على بيانات الجوال", "Simultaneous downloads on mobile data"), String.valueOf(S.maxMobile()),
                () -> pick(S.tr("على بيانات الجوال", "On mobile data"), nums, S.maxMobile() - 1, i -> { S.put("max_mobile", i + 1); build(); }));
        int[] speeds = {0, 500, 1024, 2048, 5120};
        String[] speedNames = {S.tr("بدون حد", "Unlimited"), "500 KB/s", "1 MB/s", "2 MB/s", "5 MB/s"};
        int cur = 0; for (int i = 0; i < speeds.length; i++) if (speeds[i] == S.speedKb()) cur = i;
        final int curF = cur;
        choice(c, S.tr("حد السرعة", "Speed limit"), speedNames[cur],
                () -> pick(S.tr("حد السرعة", "Speed limit"), speedNames, curF, i -> { S.put("speed", speeds[i]); build(); }));
        toggle(c, S.tr("السماح بالتنزيل ببيانات الجوال", "Allow downloads on mobile data"), S.mobileData(), v -> S.put("mobile", v));

        c = section(S.tr("الحسابات", "Accounts"));
        choice(c, S.tr("المتصفح وتسجيل الدخول", "Browser and sign-in"), Cookies.exists(a) ? S.tr("مسجّل دخول", "Signed in") : S.tr("غير مسجّل", "Not signed in"),
                () -> a.startActivityForResult(new Intent(a, LoginActivity.class), 77));
        choice(c, S.tr("مسح كل بيانات الدخول", "Clear all login data"), "", () ->
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(a).setMessage(S.tr("مسح الدخول لكل المواقع من هذا الجهاز؟", "Clear logins for all sites on this phone?"))
                        .setPositiveButton(S.tr("مسح", "Clear"), (x, y) -> { Cookies.clear(a); Toast.makeText(a, S.tr("تم المسح", "Cleared"), Toast.LENGTH_SHORT).show(); build(); })
                        .setNegativeButton(S.tr("إلغاء", "Cancel"), null).show());

        c = section(S.tr("حول", "About"));
        String ver = "?";
        try {
            android.content.pm.PackageInfo pi = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            ver = pi.versionName + " (" + pi.getLongVersionCode() + ")";
        } catch (Throwable ignored) {}
        choice(c, S.tr("نزّلها", "Nazzilha"), ver, () -> {});
        choice(c, S.tr("المحرك", "Engine"), Engine.version(a), () -> {
            Toast.makeText(a, S.tr("جاري تحديث المحرك…", "Updating the engine…"), Toast.LENGTH_SHORT).show();
            new Thread(() -> {
                String r;
                try { r = Engine.update(a); } catch (Throwable t) { r = null; }
                final String res = r;
                a.runOnUiThread(() -> {
                    Toast.makeText(a, res == null ? S.tr("تعذّر التحديث الآن، أعد المحاولة بعد قليل", "Could not update now, try again in a little while")
                            : S.tr("المحرك الآن: ", "Engine now: ") + res, Toast.LENGTH_LONG).show();
                    build();
                });
            }).start();
        });
        TextView note = new TextView(a);
        note.setText(S.tr("المحرك يتحدّث تلقائياً كل مرة تفتح التطبيق. حمّل فقط ما هو لك أو مسموح لك.", "The engine updates itself every time you open the app. Download only content that is yours or permitted."));
        note.setTextColor(a.getColor(R.color.text2)); note.setTextSize(13);
        note.setPadding(dp(24), dp(12), dp(24), dp(8));
        box.addView(note);

        TextView credit = new TextView(a);
        String name = "ᎪᏰᎠᎬᏞᏒᎪᎻᎷᎪᏁ \u2665";
        android.text.SpannableString cs = new android.text.SpannableString(name);
        cs.setSpan(new android.text.style.ForegroundColorSpan(0xFFE53935), name.length() - 1, name.length(), 0);
        credit.setText(cs);
        try { credit.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(a, R.font.noto_cherokee)); } catch (Throwable ignored) {}
        credit.setTextColor(a.getColor(R.color.text2)); credit.setTextSize(14);
        credit.setGravity(Gravity.CENTER);
        credit.setPadding(dp(24), dp(20), dp(24), dp(28));
        box.addView(credit);
    }

    private LinearLayout section(String title) {
        TextView t = new TextView(a);
        t.setText(title); t.setTextColor(a.getColor(R.color.primary)); t.setTextSize(14); t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(24), dp(16), dp(24), dp(6));
        box.addView(t);
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.card_bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(16), 0, dp(16), 0);
        box.addView(c, lp);
        return c;
    }

    private LinearLayout row(LinearLayout c) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(16), dp(12), dp(16), dp(12));
        r.setMinimumHeight(dp(56));
        c.addView(r, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private TextView label(String s) {
        TextView t = new TextView(a);
        t.setText(s); t.setTextColor(a.getColor(R.color.text)); t.setTextSize(15);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return t;
    }

    private void choice(LinearLayout c, String name, String value, Runnable click) {
        LinearLayout r = row(c);
        r.addView(label(name));
        TextView v = new TextView(a);
        v.setText(value); v.setTextColor(a.getColor(R.color.text2)); v.setTextSize(13);
        v.setMaxWidth(dp(150));
        r.addView(v);
        r.setOnClickListener(x -> click.run());
    }

    interface BoolCb { void on(boolean v); }
    private void toggle(LinearLayout c, String name, boolean on, BoolCb cb) {
        LinearLayout r = row(c);
        r.addView(label(name));
        MaterialSwitch sw = new MaterialSwitch(a);
        sw.setChecked(on);
        sw.setOnCheckedChangeListener((b, v) -> cb.on(v));
        r.addView(sw);
        r.setOnClickListener(x -> sw.toggle());
    }

    interface IntCb { void on(int i); }
    private void pick(String title, String[] items, int cur, IntCb cb) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(a).setTitle(title).setSingleChoiceItems(items, cur, (dlg, i) -> { dlg.dismiss(); cb.on(i); build(); }).show();
    }
}
