package com.human9283.themovies;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.util.Log;
import org.libsdl.app.SDLActivity;

public final class GameActivity extends SDLActivity {
    private static final String TAG = "TheMovies";

    @Override public void setOrientationBis(int width, int height, boolean resizable, String hint) {
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
    }

    @Override protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
    }

    @Override protected String[] getLibraries() {
        Log.i(TAG, "Loading SDL2, SDL2_ttf, DXVK D3D9 and native game host");
        return new String[] { "SDL2", "SDL2_ttf", "dxvk_d3d9", "main" };
    }
}
