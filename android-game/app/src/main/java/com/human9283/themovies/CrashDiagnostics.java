package com.human9283.themovies;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Arrays;
import java.util.Locale;
import java.util.List;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Private, user-exportable Android and native runtime diagnostics. */
public final class CrashDiagnostics {
    private static final String TAG = "TheMovies";
    private static final long MAX_FILE_BYTES = 8L * 1024L * 1024L;
    private static final long MAX_ARCHIVE_BYTES = 32L * 1024L * 1024L;

    private CrashDiagnostics() { }

    private static File logDirectory(Context context) {
        return new File(context.getFilesDir(), "logs");
    }

    public static synchronized void append(Context context, String fileName, String message) {
        File directory = logDirectory(context);
        if (!directory.isDirectory() && !directory.mkdirs()) {
            Log.e(TAG, "Cannot create diagnostics directory: " + directory);
            return;
        }
        String line = timestamp(System.currentTimeMillis()) + " " + message + "\n";
        try (FileOutputStream output = new FileOutputStream(new File(directory, fileName), true)) {
            output.write(line.getBytes(StandardCharsets.UTF_8));
            output.flush();
        } catch (IOException error) {
            Log.e(TAG, "Cannot append " + fileName, error);
        }
    }

    /** Starts a separately identifiable Java/SDL launch session. */
    public static synchronized void beginGameSession(Context context) {
        File directory = logDirectory(context);
        if (!directory.isDirectory() && !directory.mkdirs()) {
            Log.e(TAG, "Cannot create diagnostics directory: " + directory);
            return;
        }
        File current = new File(directory, "bootstrap.log");
        File previous = new File(directory, "bootstrap-previous.log");
        if (current.isFile() && !current.renameTo(previous)) {
            Log.w(TAG, "Could not rotate previous bootstrap log");
        }
        append(context, "bootstrap.log", "Game session started; pid="
            + android.os.Process.myPid() + "; sdk=" + Build.VERSION.SDK_INT);
    }

    public static void installJavaExceptionHandler(Context context) {
        final Context app = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            StringWriter stack = new StringWriter();
            error.printStackTrace(new PrintWriter(stack));
            append(app, "java-crash.log",
                "Uncaught exception on thread " + thread.getName() + "\n" + stack);
            if (previous != null) {
                previous.uncaughtException(thread, error);
            } else {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        });
    }

    /** Snapshot Android's recorded exits from the preceding process before starting the game again. */
    public static void capturePreviousExitInfo(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            append(context, "android-exit-history.txt",
                "ApplicationExitInfo is unavailable before Android 11 (API 30).");
        } else {
            File directory = logDirectory(context);
            if (!directory.isDirectory() && !directory.mkdirs()) {
                Log.e(TAG, "Cannot create diagnostics directory: " + directory);
            } else {
                /* Keep API-30-only platform references in a version-specific class.
                 * The class is not loaded on API 24-29, avoiding verifier failures. */
                Api30Impl.capture(context, directory);
            }
        }
        writeDeviceInfo(context);
    }

    private static void writeDeviceInfo(Context context) {
        StringBuilder text = new StringBuilder();
        text.append("package=").append(context.getPackageName()).append('\n');
        text.append("collected=").append(timestamp(System.currentTimeMillis())).append('\n');
        text.append("manufacturer=").append(Build.MANUFACTURER).append('\n');
        text.append("model=").append(Build.MODEL).append('\n');
        text.append("device=").append(Build.DEVICE).append('\n');
        text.append("product=").append(Build.PRODUCT).append('\n');
        text.append("android_release=").append(Build.VERSION.RELEASE).append('\n');
        text.append("sdk_int=").append(Build.VERSION.SDK_INT).append('\n');
        text.append("supported_abis=");
        for (int i = 0; i < Build.SUPPORTED_ABIS.length; i++) {
            if (i > 0) text.append(',');
            text.append(Build.SUPPORTED_ABIS[i]);
        }
        text.append('\n');
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            text.append("app_version=").append(info.versionName).append('\n');
            text.append("app_version_code=").append(info.versionCode).append('\n');
        } catch (Exception error) {
            text.append("app_version_error=").append(error).append('\n');
        }
        writeText(new File(logDirectory(context), "device-info.txt"), text.toString());
    }

    public static String summary(Context context) {
        StringBuilder summary = new StringBuilder();
        File directory = logDirectory(context);
        String[] important = {
            "native.log", "native-previous.log", "bootstrap.log",
            "bootstrap-previous.log", "java-crash.log", "android-exit-history.txt"
        };
        for (String name : important) {
            File file = new File(directory, name);
            summary.append(name).append(": ");
            if (!file.isFile()) {
                summary.append("нет\n");
            } else {
                summary.append(String.format(Locale.US, "%.1f КиБ", file.length() / 1024.0))
                    .append(", изменён ").append(timestamp(file.lastModified())).append('\n');
            }
        }
        summary.append("Последнее завершение: ").append(latestExitSummary(directory)).append('\n');
        File[] traces = directory.listFiles((dir, name) -> name.startsWith("system-trace-"));
        summary.append("Системные tombstone/trace-файлы: ").append(traces == null ? 0 : traces.length)
            .append("\nФатальные сигналы обрабатывает Android debuggerd; экспортируется ApplicationExitInfo.");
        return summary.toString();
    }

    private static String latestExitSummary(File directory) {
        File history = new File(directory, "android-exit-history.txt");
        if (!history.isFile()) return "данных пока нет";
        String timestamp = null;
        String reason = null;
        String status = null;
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(new FileInputStream(history), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (timestamp == null && line.startsWith("timestamp=")) timestamp = line.substring(10);
                else if (reason == null && line.startsWith("reason=")) reason = line.substring(7);
                else if (status == null && line.startsWith("status_or_signal=")) status = line.substring(17);
                if (timestamp != null && reason != null && status != null) break;
            }
        } catch (IOException error) {
            return "не удалось прочитать историю: " + error.getMessage();
        }
        if (reason == null) return "Android не вернул сведения о предыдущем завершении";
        return reason + (status == null ? "" : ", status/signal=" + status)
            + (timestamp == null ? "" : ", " + timestamp);
    }

    private static void writeText(File destination, String content) {
        File parent = destination.getParentFile();
        if (parent != null && !parent.isDirectory()) parent.mkdirs();
        try (FileOutputStream output = new FileOutputStream(destination, false)) {
            output.write(content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            Log.e(TAG, "Could not write " + destination, error);
        }
    }

    private static String timestamp(long millis) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US);
        format.setTimeZone(TimeZone.getDefault());
        return format.format(new Date(millis));
    }

    /** APIs and types introduced in Android 11 (API 30). */
    private static class Api30Impl {
        private static final int MAX_EXIT_RECORDS = 8;
        private static final long MAX_TRACE_BYTES = 16L * 1024L * 1024L;

        static void capture(Context context, File directory) {
            ActivityManager manager = (ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            if (manager == null) {
                append(context, "android-exit-history.txt", "ActivityManager unavailable.");
                return;
            }

            try {
                List<ApplicationExitInfo> records = manager.getHistoricalProcessExitReasons(
                    context.getPackageName(), 0, MAX_EXIT_RECORDS);
                File history = new File(directory, "android-exit-history.txt");
                try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                        new FileOutputStream(history, false), StandardCharsets.UTF_8))) {
                    writer.println("Android historical process exits for " + context.getPackageName());
                    writer.println("Collected: " + timestamp(System.currentTimeMillis()));
                    if (records == null || records.isEmpty()) {
                        writer.println("No historical process-exit records were returned.");
                    } else {
                        ApplicationExitInfo traceRecord = null;
                        for (ApplicationExitInfo record : records) {
                            writer.println();
                            writer.println("timestamp=" + timestamp(record.getTimestamp()));
                            writer.println("reason=" + reasonName(record.getReason())
                                + " (" + record.getReason() + ")");
                            writer.println("pid=" + record.getPid());
                            writer.println("process=" + record.getProcessName());
                            writer.println("status_or_signal=" + record.getStatus());
                            writer.println("description=" + record.getDescription());
                            writer.println("pss_kb=" + record.getPss() + " rss_kb=" + record.getRss());
                            if (traceRecord == null
                                    && (record.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE
                                        || record.getReason() == ApplicationExitInfo.REASON_ANR)) {
                                traceRecord = record;
                            }
                        }
                        if (traceRecord != null) {
                            String traceName = "system-trace-" + traceRecord.getTimestamp()
                                + "-" + traceRecord.getPid()
                                + (traceRecord.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE
                                    ? ".tombstone.pb" : ".trace");
                            try (InputStream trace = traceRecord.getTraceInputStream()) {
                                if (trace != null) {
                                    long saved = copyLimited(trace, new File(directory, traceName), MAX_TRACE_BYTES);
                                    writer.println();
                                    writer.println("trace_file=" + traceName);
                                    writer.println("trace_bytes_saved=" + saved);
                                    if (saved == MAX_TRACE_BYTES) writer.println("trace_note=limited to 16 MiB");
                                } else {
                                    writer.println();
                                    writer.println("trace_file=unavailable (Android may have evicted it or no trace was produced)");
                                }
                            } catch (Exception traceError) {
                                writer.println("trace_error=" + traceError);
                            }
                        } else {
                            writer.println();
                            writer.println("trace_file=not requested (no native crash or ANR in recent history)");
                        }
                    }
                }
            } catch (Exception error) {
                Log.e(TAG, "Could not query Android process-exit history", error);
                append(context, "android-exit-history.txt", "Query failed: " + error);
            }
        }

        private static long copyLimited(InputStream input, File destination, long limit) throws IOException {
            long copied = 0;
            try (OutputStream output = new BufferedOutputStream(new FileOutputStream(destination, false))) {
                byte[] buffer = new byte[32 * 1024];
                while (copied < limit) {
                    int count = input.read(buffer, 0, (int)Math.min(buffer.length, limit - copied));
                    if (count < 0) break;
                    output.write(buffer, 0, count);
                    copied += count;
                }
            }
            return copied;
        }

        private static String reasonName(int reason) {
            switch (reason) {
                case ApplicationExitInfo.REASON_EXIT_SELF: return "EXIT_SELF";
                case ApplicationExitInfo.REASON_SIGNALED: return "SIGNALED";
                case ApplicationExitInfo.REASON_LOW_MEMORY: return "LOW_MEMORY";
                case ApplicationExitInfo.REASON_CRASH: return "CRASH";
                case ApplicationExitInfo.REASON_CRASH_NATIVE: return "CRASH_NATIVE";
                case ApplicationExitInfo.REASON_ANR: return "ANR";
                case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE: return "INITIALIZATION_FAILURE";
                case ApplicationExitInfo.REASON_DEPENDENCY_DIED: return "DEPENDENCY_DIED";
                case ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE: return "EXCESSIVE_RESOURCE_USAGE";
                case ApplicationExitInfo.REASON_USER_REQUESTED: return "USER_REQUESTED";
                case ApplicationExitInfo.REASON_USER_STOPPED: return "USER_STOPPED";
                case ApplicationExitInfo.REASON_OTHER: return "OTHER";
                default: return "UNKNOWN";
            }
        }
    }

    public static void exportTo(Context context, Uri destination) throws IOException {
        OutputStream raw = context.getContentResolver().openOutputStream(destination, "w");
        if (raw == null) throw new IOException("Android did not open the selected destination");
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(raw))) {
            addText(zip, "diagnostics/README.txt",
                "The Movies Android private diagnostic export.\n"
                + "Includes application logs, Android process-exit metadata and any tombstone trace "
                + "made available by Android. Game files and user content are excluded.\n");
            addText(zip, "diagnostics/export-info.txt",
                "exported=" + timestamp(System.currentTimeMillis()) + "\n"
                + "package=" + context.getPackageName() + "\n");
            File[] files = logDirectory(context).listFiles();
            if (files == null) throw new IOException("Diagnostics directory is unavailable");
            Arrays.sort(files, (left, right) -> Long.compare(right.lastModified(), left.lastModified()));
            long remaining = MAX_ARCHIVE_BYTES;
            for (File file : files) {
                if (!file.isFile() || remaining <= 0) continue;
                long limit = Math.min(file.length(), Math.min(MAX_FILE_BYTES, remaining));
                if (limit > 0) remaining -= addFileTail(zip, file, limit);
            }
            zip.finish();
        }
    }

    private static long addFileTail(ZipOutputStream zip, File file, long limit) throws IOException {
        long offset = Math.max(0L, file.length() - limit);
        zip.putNextEntry(new ZipEntry("logs/" + file.getName() + (offset > 0 ? ".tail" : "")));
        long skipped = 0;
        long written = 0;
        try (InputStream input = new BufferedInputStream(new FileInputStream(file))) {
            while (skipped < offset) {
                long n = input.skip(offset - skipped);
                if (n <= 0) {
                    if (input.read() < 0) break;
                    n = 1;
                }
                skipped += n;
            }
            byte[] buffer = new byte[32 * 1024];
            long remaining = Math.min(limit, Math.max(0L, file.length() - skipped));
            while (remaining > 0) {
                int count = input.read(buffer, 0, (int)Math.min(buffer.length, remaining));
                if (count < 0) break;
                zip.write(buffer, 0, count);
                written += count;
                remaining -= count;
            }
        }
        zip.closeEntry();
        return written;
    }

    private static void addText(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
