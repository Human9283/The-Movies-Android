package com.human9283.themovies;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.util.Log;
import android.os.Process;
import org.libsdl.app.SDLActivity;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class GameActivity extends SDLActivity {
    private static final String TAG = "TheMovies";

    @Override public void setOrientationBis(int width, int height, boolean resizable, String hint) {
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
    }

    @Override protected void onCreate(android.os.Bundle state) {
        writeLaunchMarker();
        super.onCreate(state);
    }

    private void writeLaunchMarker() {
        File marker = new File(getFilesDir(), "game-launch-active");
        String contents = "pid=" + Process.myPid() + "\\nstate=running\\n"
            + "started_at_ms=" + System.currentTimeMillis() + "\\n";
        try (FileOutputStream output = new FileOutputStream(marker, false)) {
            output.write(contents.getBytes(StandardCharsets.UTF_8));
            output.getFD().sync();
        } catch (IOException error) {
            Log.e(TAG, "Could not persist game-launch marker", error);
        }
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
    }

    @Override protected String[] getLibraries() {
        Log.i(TAG, "Loading SDL2, SDL2_ttf, DXVK D3D9 and native game host");
        return new String[] { "SDL2", "SDL2_ttf", "dxvk_d3d9", "main" };
    }
}
