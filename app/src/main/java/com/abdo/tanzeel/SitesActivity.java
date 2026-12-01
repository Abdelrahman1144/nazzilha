package com.abdo.tanzeel;

import android.content.Intent;
import android.graphics.Typeface;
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
import com.google.android.material.button.MaterialButton;

/** The list of sites behind the "how to download" entry in the More tab: one card each, then its steps. */
public class SitesActivity extends BaseActivity {

    private float d;
    private int dp(int v) { return (int) (v * d); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;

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
        title.setText(S.tr("كيف أنزّل", "How to download"));
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(getColor(R.color.text));
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(top);

        TextView note = new TextView(this);
        note.setText(S.tr("اختر الموقع لترى الخطوات الثلاث", "Pick a site to see the three steps"));
        note.setTextSize(13);
        note.setTextColor(getColor(R.color.text2));
        note.setPadding(dp(22), 0, dp(22), dp(10));
        root.addView(note);

        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), 0, dp(16), dp(20));
        for (final Sites.Site s : Sites.ALL) box.addView(card(s));
        sc.addView(box);
        root.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private View card(final Sites.Site s) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);      // icon and name on the left, button on the right, in every language
        card.setBackgroundResource(R.drawable.card_bg);
        card.setPadding(dp(16), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.bottomMargin = dp(10);
        card.setLayoutParams(cp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(s.icon);
        logo.setColorFilter(getColor(R.color.primary));
        card.addView(logo, new LinearLayout.LayoutParams(dp(36), dp(36)));

        TextView name = new TextView(this);
        name.setText(s.name());
        name.setTextSize(17);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(getColor(R.color.text));
        name.setPadding(dp(14), 0, dp(8), 0);
        card.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton how = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        how.setText(S.tr("كيف أبدأ", "How to start"));
        how.setTextSize(14);
        how.setCornerRadius(dp(20));
        how.setInsetTop(0); how.setInsetBottom(0);
        how.setTextColor(getColor(R.color.primary));
        how.setOnClickListener(v -> startActivity(new Intent(this, HowToActivity.class).putExtra("site", s.key)));
        card.addView(how, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));

        card.setOnClickListener(v -> open(s));
        return card;
    }

    /** The site's own app when it is installed, otherwise the site in the app's browser. */
    private void open(Sites.Site s) {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(s.pkg);
            if (i != null) { startActivity(i); return; }
        } catch (Throwable ignored) { }
        try {
            startActivity(new Intent(this, LoginActivity.class).putExtra("url", s.url));
        } catch (Throwable ignored) { }
    }
}
