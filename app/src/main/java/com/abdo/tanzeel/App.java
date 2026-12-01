package com.abdo.tanzeel;

import android.app.Application;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        S.init(this);
        S.applyTheme();
        S.applyLocale();
    }
}
