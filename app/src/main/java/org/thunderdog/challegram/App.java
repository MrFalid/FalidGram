package org.thunderdog.challegram;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

public class App extends Application {

    private static App instance;
    private SharedPreferences prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        prefs = getSharedPreferences("falidgram", Context.MODE_PRIVATE);
    }

    public static App inst() {
        return instance;
    }

    public SharedPreferences prefs() {
        return prefs;
    }
}
