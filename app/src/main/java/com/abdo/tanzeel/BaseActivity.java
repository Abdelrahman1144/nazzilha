package com.abdo.tanzeel;

import android.content.Context;
import android.content.res.Configuration;
import androidx.appcompat.app.AppCompatActivity;

/** Forces the app language (Arabic by default, RTL) no matter what the phone language is. */
public class BaseActivity extends AppCompatActivity {
    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(S.wrap(b)); }
    @Override public void applyOverrideConfiguration(Configuration o) {
        if (o != null) S.fix(o, getBaseContext() != null ? getBaseContext() : S.app);
        super.applyOverrideConfiguration(o);
    }
}
