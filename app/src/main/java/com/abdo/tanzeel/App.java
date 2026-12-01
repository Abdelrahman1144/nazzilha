package com.abdo.tanzeel;

import android.app.Application;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        S.init(this);
        S.applyTheme();
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.getEmptyLocaleList());
    }
}
