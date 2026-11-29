package com.human9283.themovies;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import java.io.File;
import java.io.InputStream;
import java.util.Locale;

public final class SetupActivity extends Activity {
    private static final int PICK_GAME_ARCHIVE = 4103;
    private File gameDir;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Diagnostics.init(this);
        gameDir = new File(getFilesDir(), "game");
        recoverPreviousInstall();
        if (validInstall()) {
            launchGame();
        } else {
            showArchiveImportPrompt();
        }
    }

    private void recoverPreviousInstall() {
        File backup = new File(getFilesDir(), "game-previous");
        if (!gameDir.exists() && new File(backup, "Movies.exe").isFile()
                && new File(backup, "Data").isDirectory()) {
            if (backup.renameTo(gameDir)) {
                Diagnostics.log("Recovered previous game installation after an interrupted replacement");
            } else {
                Diagnostics.log("Could not restore previous game installation from " + backup);
            }
        }
    }

    private boolean validInstall() {
        return new File(gameDir, "Movies.exe").isFile() && new File(gameDir, "Data").isDirectory();
    }

    private void showArchiveImportPrompt() {
        new AlertDialog.Builder(this)
            .setTitle("Установка The Movies")
            .setMessage("Сначала подготовьте архив из собственной копии The Movies по инструкции docs/GAME-DATA.md с помощью tools/package_user_install.py. Выберите полученный game-data.tar. Приложение проверит SHA-256 каждого файла и установит игру в своё закрытое хранилище.")
            .setCancelable(false)
            .setPositiveButton("Выбрать архив", (d, w) -> pickArchive())
            .setNegativeButton("Выход", (d, w) -> finish())
            .show();
    }

    private void pickArchive() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
            "application/x-tar", "application/octet-stream"
        });
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(i, PICK_GAME_ARCHIVE);
    }

    private void installGameArchive(Uri archiveUri) {
        ProgressDialog progress = new ProgressDialog(this);
        progress.setTitle("Установка The Movies");
        progress.setMessage("Проверка и распаковка игровых данных...");
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progress.setMax(1000);
        progress.setProgress(0);
        progress.setCancelable(false);
        progress.show();

        new Thread(() -> {
            try {
                InputStream archive = getContentResolver().openInputStream(archiveUri);
                if (archive == null) throw new Exception("Не удалось открыть выбранный архив");
                BundledGameInstaller.install(this, gameDir, archive, (done, total, filesDone, totalFiles) ->
                    runOnUiThread(() -> {
                        int percent = total > 0 ? (int) Math.min(1000, done * 1000L / total) : 0;
                        progress.setProgress(percent);
                        progress.setMessage(String.format(Locale.US,
                            "Распаковка и проверка: %d%% (%d/%d файлов)",
                            percent / 10, filesDone, totalFiles));
                    }));
                runOnUiThread(() -> {
                    progress.dismiss();
                    Diagnostics.log("External CD 1.1 game-data archive installed and SHA-256 verified");
                    launchGame();
                });
            } catch (Exception error) {
                Diagnostics.log("External game-data archive import failed: " + error);
                runOnUiThread(() -> {
                    progress.dismiss();
                    new AlertDialog.Builder(this)
                        .setTitle("Не удалось установить игровые данные")
                        .setMessage(error.getMessage() == null ? error.toString() : error.getMessage())
                        .setPositiveButton("Выбрать архив", (d, w) -> pickArchive())
                        .setNegativeButton("Выход", (d, w) -> finish())
                        .setCancelable(false)
                        .show();
                });
            }
        }, "external-game-archive-import").start();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_GAME_ARCHIVE) return;
        if (result == RESULT_OK && data != null && data.getData() != null) {
            installGameArchive(data.getData());
        } else {
            showArchiveImportPrompt();
        }
    }

    private void launchGame() {
        Diagnostics.log("Launching game activity");
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }

}
