package com.human9283.themovies;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Process;
import android.util.Log;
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
        CrashDiagnostics.installJavaExceptionHandler(this);
        CrashDiagnostics.beginGameSession(this);
        CrashDiagnostics.append(this, "bootstrap.log",
            "GameActivity.onCreate begin; pid=" + Process.myPid());
        writeLaunchMarker();
        super.onCreate(state);
        CrashDiagnostics.append(this, "bootstrap.log", "GameActivity.onCreate returned from SDLActivity");
    }

    private void writeLaunchMarker() {
        File marker = new File(getFilesDir(), "game-launch-active");
        String contents = "pid=" + Process.myPid() + "\nstate=running\n"
            + "started_at_ms=" + System.currentTimeMillis() + "\n";
        try (FileOutputStream output = new FileOutputStream(marker, false)) {
            output.write(contents.getBytes(StandardCharsets.UTF_8));
            output.getFD().sync();
        } catch (IOException error) {
            Log.e(TAG, "Could not persist game-launch marker", error);
            CrashDiagnostics.append(this, "bootstrap.log", "Could not persist launch marker: " + error);
        }
    }

    @Override protected void onResume() {
        CrashDiagnostics.append(this, "bootstrap.log", "GameActivity.onResume begin");
        super.onResume();
        CrashDiagnostics.append(this, "bootstrap.log", "GameActivity.onResume complete");
    }

    @Override protected void onPause() {
        CrashDiagnostics.append(this, "bootstrap.log", "GameActivity.onPause");
        super.onPause();
    }

    @Override protected void onDestroy() {
        CrashDiagnostics.append(this, "bootstrap.log", "GameActivity.onDestroy; changingConfigurations="
            + isChangingConfigurations());
        super.onDestroy();
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        CrashDiagnostics.append(this, "bootstrap.log",
            "Configuration changed: orientation=" + configuration.orientation);
    }

    @Override protected String[] getLibraries() {
        String[] libraries = { "SDL2", "SDL2_ttf", "dxvk_d3d9", "main" };
        CrashDiagnostics.append(this, "bootstrap.log",
            "SDLActivity requested native libraries: SDL2, SDL2_ttf, dxvk_d3d9, main");
        Log.i(TAG, "Loading SDL2, SDL2_ttf, DXVK D3D9 and native game host");
        return libraries;
    }
}
