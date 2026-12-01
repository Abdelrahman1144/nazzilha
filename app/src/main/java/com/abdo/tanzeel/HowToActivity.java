package com.abdo.tanzeel;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.button.MaterialButton;

/**
 * "How to download" for one site: three steps, each with a drawn illustration and a red ring around
 * the thing to tap, and a button that opens the real app. The pictures are drawn here, not taken from
 * the sites, and the page says so.
 */
public class HowToActivity extends BaseActivity {

    private float d;
    private Sites.Site site;

    private int dp(int v) { return (int) (v * d); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        site = Sites.byKey(getIntent() == null ? null : getIntent().getStringExtra("site"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(getColor(R.color.bg));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(8), dp(10), dp(16), dp(4));
        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(getColor(R.color.text));
        back.setBackgroundResource(android.R.color.transparent);
        back.setContentDescription(S.tr("رجوع", "Back"));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView title = new TextView(this);
        title.setText(S.tr("كيف أنزّل من ", "How to download from ") + site.name());
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(getColor(R.color.text));
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(top);

        TextView note = new TextView(this);
        note.setText(S.tr("صور توضيحية مرسومة داخل التطبيق، وليست صوراً من التطبيقات",
                "Drawn illustrations made inside the app, not screenshots of the sites"));
        note.setTextSize(12.5f);
        note.setTextColor(getColor(R.color.text2));
        note.setPadding(dp(22), 0, dp(22), dp(10));
        root.addView(note);

        ScrollView sc = new ScrollView(this);
        LinearLayout steps = new LinearLayout(this);
        steps.setOrientation(LinearLayout.VERTICAL);
        steps.setPadding(dp(20), 0, dp(20), dp(8));
        String[] text = Sites.steps(site);
        for (int i = 0; i < text.length; i++) {
            TextView cap = new TextView(this);
            cap.setText(text[i]);
            cap.setTextSize(16);
            cap.setTextColor(getColor(R.color.text));
            cap.setPadding(dp(2), dp(10), dp(2), dp(10));
            steps.addView(cap);
            steps.addView(shot(i), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(160)));
        }
        sc.addView(steps);
        root.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        MaterialButton open = new MaterialButton(this);
        open.setText(S.tr("افتح ", "Open ") + site.name());
        open.setTextSize(16);
        open.setCornerRadius(dp(28));
        open.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.primary)));
        open.setTextColor(getColor(R.color.on_primary));
        open.setOnClickListener(v -> openSite());
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        op.setMargins(dp(20), dp(8), dp(20), dp(20));
        root.addView(open, op);

        setContentView(root);
    }

    /**
     * A drawn mock of the share sheet. The last tile is this app's own icon with its name under it, so
     * the step that says "choose Nazzilha" shows exactly what he will be looking for in the real sheet.
     */
    private View shot(int step) {
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundResource(R.drawable.card_bg);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.addView(tile(site.icon, step == 0, null, false));
        row.addView(tile(R.drawable.ic_t_more, step == 1, null, false));
        row.addView(tile(R.drawable.ic_t_globe, false, null, false));
        row.addView(tile(0, step == 2, S.tr("نزّلها", "Nazzilha"), true));
        box.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return box;
    }

    /** One app tile in the mock, optionally ringed in red and optionally the app's own launcher icon. */
    private View tile(int iconRes, boolean ring, String label, boolean launcher) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout holder = new FrameLayout(this);
        View bg = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setColor(getColor(R.color.bg));
        g.setCornerRadius(dp(16));
        bg.setBackground(g);
        holder.addView(bg, new FrameLayout.LayoutParams(dp(56), dp(56)));
        ImageView ic = new ImageView(this);
        if (launcher) {
            ic.setImageResource(R.mipmap.ic_launcher);
            holder.addView(ic, new FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER));
        } else {
            ic.setImageResource(iconRes);
            ic.setColorFilter(getColor(R.color.text2));
            holder.addView(ic, new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER));
        }
        if (ring) {
            View r = new View(this);
            GradientDrawable rg = new GradientDrawable();
            rg.setShape(GradientDrawable.OVAL);
            rg.setStroke(dp(3), 0xFFFF4D5E);
            r.setBackground(rg);
            holder.addView(r, new FrameLayout.LayoutParams(dp(82), dp(82), Gravity.CENTER));
        }
        wrap.addView(holder, new LinearLayout.LayoutParams(dp(88), dp(88)));
        if (label != null) {
            TextView t = new TextView(this);
            t.setText(label);
            t.setTextSize(11);
            t.setTextColor(getColor(R.color.text2));
            t.setGravity(Gravity.CENTER);
            wrap.addView(t);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), 0, dp(4), 0);
        wrap.setLayoutParams(lp);
        return wrap;
    }

    /** The real app when it is installed, otherwise the site in the app's own browser. */
    private void openSite() {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(site.pkg);
            if (i != null) { startActivity(i); return; }
        } catch (Throwable ignored) { }
        try {
            startActivity(new Intent(this, LoginActivity.class).putExtra("url", site.url));
            return;
        } catch (Throwable ignored) { }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + site.pkg)));
        } catch (Throwable t) {
            Toast.makeText(this, S.tr("التطبيق غير مثبت على هذا الجهاز", "That app is not installed on this phone"), Toast.LENGTH_LONG).show();
        }
    }
}
