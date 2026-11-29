package com.human9283.themovies;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

public final class SetupActivity extends Activity {
    private static final int CREATE_DIAGNOSTICS = 4102;
    private static final int PICK_GAME_ARCHIVE = 4103;
    private File gameDir;
    private File pendingDiagnostics;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Diagnostics.init(this);
        gameDir = new File(getFilesDir(), "game");
        recoverPreviousInstall();
        if (validInstall()) {
            showInstalledMenu();
        } else if (BundledGameInstaller.hasBundledGame(this)) {
            installBundledGame();
        } else if (BundledGameInstaller.hasBundledManifest(this)) {
            showArchiveImportPrompt();
        } else {
            showPackageError();
        }
    }

    private void installBundledGame() {
        ProgressDialog progress = new ProgressDialog(this);
        progress.setTitle("Установка The Movies");
        progress.setMessage("Подготовка игровых данных...");
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progress.setMax(1000);
        progress.setProgress(0);
        progress.setCancelable(false);
        progress.show();

        new Thread(() -> {
            try {
                BundledGameInstaller.install(this, gameDir, (done, total, filesDone, totalFiles) ->
                    runOnUiThread(() -> {
                        int percent = total > 0 ? (int) Math.min(1000, done * 1000L / total) : 0;
                        progress.setProgress(percent);
                        progress.setMessage(String.format(Locale.US,
                            "Распаковка игровых данных: %d%% (%d/%d файлов)",
                            percent / 10, filesDone, totalFiles));
                    }));
                runOnUiThread(() -> {
                    progress.dismiss();
                    Diagnostics.log("Bundled game data installed and SHA-256 verified");
                    launchGame();
                });
            } catch (Exception error) {
                Diagnostics.log("Bundled game installation failed: " + error);
                runOnUiThread(() -> {
                    progress.dismiss();
                    new AlertDialog.Builder(this)
                        .setTitle("Не удалось установить игру")
                        .setMessage(error.getMessage() == null ? error.toString() : error.getMessage())
                        .setPositiveButton("Повторить", (d, w) -> installBundledGame())
                        .setNegativeButton("Выход", (d, w) -> finish())
                        .setCancelable(false)
                        .show();
                });
            }
        }, "bundled-game-installer").start();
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

    private void showInstalledMenu() {
        new AlertDialog.Builder(this)
            .setTitle("The Movies")
            .setMessage("Файлы игры найдены. Можно запустить игру или экспортировать диагностические данные.")
            .setCancelable(false)
            .setPositiveButton("Запустить игру", (d, w) -> launchGame())
            .setNeutralButton("Экспорт диагностики", (d, w) -> exportDiagnostics())
            .setNegativeButton("Выход", (d, w) -> finish())
            .show();
    }

    private void showArchiveImportPrompt() {
        new AlertDialog.Builder(this)
            .setTitle("Установка The Movies")
            .setMessage("Скачайте архив game-data-cd1.1.tar из того же приватного релиза, затем выберите его здесь. Приложение распакует игру в своё закрытое хранилище и проверит SHA-256 каждого файла. Папку игры или ISO выбирать не нужно.")
            .setCancelable(false)
            .setPositiveButton("Выбрать архив", (d, w) -> pickArchive())
            .setNegativeButton("Выход", (d, w) -> finish())
            .show();
    }

    private void showPackageError() {
        new AlertDialog.Builder(this)
            .setTitle("Неполный пакет приложения")
            .setMessage("В APK отсутствует манифест игровых данных. Установите актуальную сборку The Movies Android. Выбор папки Windows или ISO не поддерживается.")
            .setCancelable(false)
            .setPositiveButton("Выход", (d, w) -> finish())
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

    private void exportDiagnostics() {
        try {
            pendingDiagnostics = Diagnostics.createArchive(this);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/zip");
            intent.putExtra(Intent.EXTRA_TITLE, "the-movies-diagnostics.zip");
            startActivityForResult(intent, CREATE_DIAGNOSTICS);
        } catch (Exception error) {
            Diagnostics.log("Diagnostics export failed: " + error);
            new AlertDialog.Builder(this).setTitle("Ошибка экспорта")
                .setMessage(error.toString())
                .setPositiveButton("OK", null).show();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == CREATE_DIAGNOSTICS) {
            if (result == RESULT_OK && data != null && data.getData() != null && pendingDiagnostics != null) {
                try (InputStream input = new java.io.FileInputStream(pendingDiagnostics);
                     OutputStream output = getContentResolver().openOutputStream(data.getData())) {
                    if (output == null) throw new Exception("Could not open destination");
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                    Toast.makeText(this, "Диагностика сохранена", Toast.LENGTH_LONG).show();
                    Diagnostics.log("Diagnostics archive exported");
                } catch (Exception error) {
                    Diagnostics.log("Diagnostics archive copy failed: " + error);
                    Toast.makeText(this, "Не удалось сохранить архив: " + error, Toast.LENGTH_LONG).show();
                }
            }
            if (pendingDiagnostics != null) pendingDiagnostics.delete();
            pendingDiagnostics = null;
            return;
        }
        if (request == PICK_GAME_ARCHIVE) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                installGameArchive(data.getData());
            } else {
                showArchiveImportPrompt();
            }
        }
    }

    private void launchGame() {
        Diagnostics.log("Launching game activity");
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }

}
