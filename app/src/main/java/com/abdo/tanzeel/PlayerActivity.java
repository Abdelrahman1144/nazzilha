package com.abdo.tanzeel;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

public class PlayerActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context b) { super.attachBaseContext(S.wrap(b)); }
    private VideoView video;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_player);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Uri uri = Uri.parse(getIntent().getStringExtra("uri"));
        boolean audio = getIntent().getBooleanExtra("audio", false);
        ((TextView) findViewById(R.id.tvTitle)).setText(getIntent().getStringExtra("title"));
        if (audio && !getIntent().getBooleanExtra("image", false)) {
            ImageView art = findViewById(R.id.ivArt);
            art.setVisibility(View.VISIBLE);
            Images.load(getIntent().getStringExtra("thumb"), art);
        }
        if (getIntent().getBooleanExtra("image", false)) {
            ImageView art = findViewById(R.id.ivArt);
            art.setAlpha(1f); art.setVisibility(View.VISIBLE);
            art.setImageURI(uri);
            findViewById(R.id.video).setVisibility(View.GONE);
            return;
        }
        video = findViewById(R.id.video);
        MediaController mc = new MediaController(this);
        mc.setAnchorView(video);
        video.setMediaController(mc);
        video.setVideoURI(uri);
        video.setOnPreparedListener(mp -> video.start());
        video.setOnErrorListener((mp, w, e) -> {
            Toast.makeText(this, S.tr("تعذّر التشغيل هنا، سيُفتح في تطبيق آخر", "Cannot play here, opening in another app"), Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri, getContentResolver().getType(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
            } catch (Exception ignored) {}
            finish();
            return true;
        });
    }

    @Override protected void onPause() { super.onPause(); if (video != null && video.isPlaying()) video.pause(); }
}
