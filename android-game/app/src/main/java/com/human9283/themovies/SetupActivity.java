package com.human9283.themovies;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.AssetManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.widget.Toast;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

public final class SetupActivity extends Activity {
    private static final int PICK_GAME_ARCHIVE = 4103;
    private static final int ARCHIVE_BUFFER_SIZE = 256 * 1024;
    private File gameDir;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        gameDir = new File(getFilesDir(), "game");
        recoverPreviousInstall();
        if (validInstall()) {
            if (hasPreviousIncompleteLaunch()) {
                showLaunchRecoveryDialog();
            } else {
                launchGame();
            }
            return;
        }
        if (hasBundledGameArchive()) {
            installBundledGameArchive();
        } else {
            showArchiveImportPrompt();
        }
    }

    private void recoverPreviousInstall() {
        File backup = new File(getFilesDir(), "game-previous");
        if (!gameDir.exists() && new File(backup, "Movies.exe").isFile()
                && new File(backup, "Data").isDirectory()) {
            backup.renameTo(gameDir);
        }
    }

    private boolean validInstall() {
        return new File(gameDir, "Movies.exe").isFile() && new File(gameDir, "Data").isDirectory();
    }

    private File launchMarker() {
        return new File(getFilesDir(), "game-launch-active");
    }

    private boolean hasPreviousIncompleteLaunch() {
        File marker = launchMarker();
        if (!marker.isFile()) return false;
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(new FileInputStream(marker), StandardCharsets.UTF_8))) {
            String pidLine = reader.readLine();
            String stateLine = reader.readLine();
            long previousPid = -1;
            if (pidLine != null && pidLine.startsWith("pid=")) {
                previousPid = Long.parseLong(pidLine.substring(4).trim());
            }
            boolean failedExit = "state=failed".equals(stateLine);
            return failedExit || previousPid != Process.myPid();
        } catch (Exception error) {
            android.util.Log.w("TheMovies", "Could not read previous game-launch marker", error);
            return true;
        }
    }

    private void showLaunchRecoveryDialog() {
        File logFile = new File(new File(getFilesDir(), "logs"), "native.log");
        String logInfo = logFile.isFile()
            ? String.format(Locale.US, "Журнал: files/logs/native.log (%.1f КиБ).",
                logFile.length() / 1024.0)
            : "Нативный журнал пока не создан.";
        new AlertDialog.Builder(this)
            .setTitle("Предыдущий запуск The Movies завершился некорректно")
            .setMessage("Игровые данные сохранены. Android не предлагает очистку кэша автоматически после каждого сбоя.\n\n"
                + logInfo + "\n\nМожно повторить запуск, скопировать журнал ошибки или очистить только временный кэш приложения. "
                + "Установленные игровые файлы и пользовательские данные при этом не удаляются.")
            .setItems(new String[] {
                "Повторить запуск",
                "Скопировать журнал ошибки",
                "Очистить временный кэш и повторить",
                "Выход"
            }, (dialog, which) -> {
                if (which == 0) {
                    launchMarker().delete();
                    launchGame();
                } else if (which == 1) {
                    copyNativeLog();
                } else if (which == 2) {
                    clearDirectoryContents(getCacheDir());
                    clearDirectoryContents(getCodeCacheDir());
                    launchMarker().delete();
                    Toast.makeText(this, "Временный кэш очищен; игровые файлы сохранены",
                        Toast.LENGTH_LONG).show();
                    launchGame();
                } else {
                    finish();
                }
            })
            .setCancelable(false)
            .show();
    }

    private void copyNativeLog() {
        File logFile = new File(new File(getFilesDir(), "logs"), "native.log");
        String report = readNativeLogTail(logFile);
        ClipboardManager clipboard = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(this, "Не удалось открыть буфер обмена", Toast.LENGTH_LONG).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("The Movies native.log", report));
        Toast.makeText(this, "Последняя часть native.log скопирована", Toast.LENGTH_LONG).show();
    }

    private String readNativeLogTail(File file) {
        if (!file.isFile()) return "files/logs/native.log не найден.";
        final int maxBytes = 256 * 1024;
        try (RandomAccessFile input = new RandomAccessFile(file, "r")) {
            long length = input.length();
            long start = Math.max(0, length - maxBytes);
            input.seek(start);
            byte[] bytes = new byte[(int)(length - start)];
            input.readFully(bytes);
            return "The Movies native.log (последние " + bytes.length + " байт из "
                + length + ")\n\n" + new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception error) {
            return "Не удалось прочитать native.log: " + error;
        }
    }

    private void clearDirectoryContents(File directory) {
        File[] children = directory.listFiles();
        if (children == null) return;
        for (File child : children) deleteRecursively(child);
    }

    private void deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursively(child);
            }
        }
        if (file.exists() && !file.delete()) {
            android.util.Log.w("TheMovies", "Could not delete temporary cache entry: " + file);
        }
    }

    private boolean hasBundledGameArchive() {
        // Probe the exact asset directly. AssetManager.list("") is only a
        // directory listing and must not decide whether a large bundled
        // archive can be opened.
        try (InputStream input = getAssets().open("game-data.tar")) {
            int first = input.read();
            int second = input.read();
            return first == 0x1f && second == 0x8b;
        } catch (Exception error) {
            android.util.Log.w("TheMovies", "Bundled game-data asset unavailable; falling back to user import", error);
            return false;
        }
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

    private interface ArchiveOpener {
        InputStream open() throws Exception;
    }

    private void installBundledGameArchive() {
        installArchive(() -> {
            InputStream asset = new BufferedInputStream(
                getAssets().open("game-data.tar", AssetManager.ACCESS_STREAMING),
                ARCHIVE_BUFFER_SIZE
            );
            try {
                // Android's default GZIPInputStream buffer is small. A large
                // buffered source avoids a very high number of tiny asset reads
                // while expanding the multi-gigabyte game archive.
                return new GZIPInputStream(asset, ARCHIVE_BUFFER_SIZE);
            } catch (Exception error) {
                asset.close();
                throw error;
            }
        });
    }

    private void installGameArchive(Uri archiveUri) {
        installArchive(() -> {
            InputStream input = getContentResolver().openInputStream(archiveUri);
            return input == null ? null : new BufferedInputStream(input, ARCHIVE_BUFFER_SIZE);
        });
    }

    private void installArchive(ArchiveOpener opener) {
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
                InputStream archive = opener.open();
                if (archive == null) throw new Exception("Не удалось открыть архив игровых данных");
                final long installStartedAt = SystemClock.elapsedRealtime();
                BundledGameInstaller.install(this, gameDir, archive,
                    (done, total, filesDone, totalFiles, currentFile) -> runOnUiThread(() -> {
                        int percent = total > 0 ? (int) Math.min(1000, done * 1000L / total) : 0;
                        long elapsedMs = Math.max(1L, SystemClock.elapsedRealtime() - installStartedAt);
                        double speedMiB = done / (1024.0 * 1024.0) / (elapsedMs / 1000.0);
                        progress.setProgress(percent);
                        progress.setMessage(String.format(Locale.US,
                            "Распаковка и проверка: %d%% (%d/%d файлов)\n%.1f МиБ/с\n%s",
                            percent / 10, filesDone, totalFiles, speedMiB,
                            currentFile == null ? "" : currentFile));
                    }));
                runOnUiThread(() -> {
                    progress.dismiss();
                    launchGame();
                });
            } catch (Exception error) {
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
        }, "game-data-install").start();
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
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }
}
