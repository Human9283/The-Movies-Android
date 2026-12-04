/*
 * Android SDL entry point for the real The Movies host.
 *
 * Game files are installed in app-private storage at:
 *   <SDL internal files directory>/game/Movies.exe
 *   <SDL internal files directory>/game/Data/
 *
 * SetupActivity imports a user-prepared TAR archive into this private
 * directory. The APK never bundles original game data or generated game code.
 */
#define SDL_MAIN_HANDLED
#include <SDL.h>
#include <SDL_system.h>
#include <errno.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
#include "tm_host.h"

static int tm_mkdirs(const char *path) {
    char buffer[PATH_MAX];
    size_t length = strlen(path);
    if (!length || length >= sizeof(buffer)) return 0;
    memcpy(buffer, path, length + 1);
    for (char *p = buffer + 1; *p; ++p) {
        if (*p == '/') {
            *p = '\0';
            if (mkdir(buffer, 0700) != 0 && errno != EEXIST) return 0;
            *p = '/';
        }
    }
    return mkdir(buffer, 0700) == 0 || errno == EEXIST;
}

static int tm_is_directory(const char *path) {
    struct stat st;
    return stat(path, &st) == 0 && S_ISDIR(st.st_mode);
}

static void tm_android_redirect_stdio(const char *root) {
    char log_dir[PATH_MAX], log_file[PATH_MAX], previous_file[PATH_MAX];
    if (snprintf(log_dir, sizeof(log_dir), "%s/logs", root) >= (int)sizeof(log_dir) ||
        snprintf(log_file, sizeof(log_file), "%s/native.log", log_dir) >= (int)sizeof(log_file) ||
        snprintf(previous_file, sizeof(previous_file), "%s/native-previous.log", log_dir) >= (int)sizeof(previous_file)) {
        return;
    }
    if (!tm_mkdirs(log_dir)) return;

    /* Keep one complete prior SDL/native session while starting a clean log. */
    int append_current = 0;
    if (rename(log_file, previous_file) != 0 && errno != ENOENT) append_current = 1;
    const char *mode = append_current ? "a" : "w";
    if (freopen(log_file, mode, stdout)) setvbuf(stdout, NULL, _IOLBF, 0);
    if (freopen(log_file, "a", stderr)) setvbuf(stderr, NULL, _IOLBF, 0);
    fprintf(stderr, "[android] native log session started; pid=%ld; previous log %s\n",
            (long)getpid(), append_current ? "could not be rotated" : "preserved as native-previous.log");
}

int SDL_main(int argc, char **argv) {
    (void)argc;
    (void)argv;
    SDL_SetMainReady();

    /* The patched win32hle screen loop maps SDL finger events directly to
     * the guest's Win32 mouse. Disable SDL's duplicate touch-to-mouse path. */
    SDL_SetHint("SDL_TOUCH_MOUSE_EVENTS", "0");
    SDL_SetHint("SDL_MOUSE_TOUCH_EVENTS", "0");

    const char *root = SDL_AndroidGetInternalStoragePath();
    if (!root || !root[0]) {
        fprintf(stderr, "[android] SDL did not provide app-private storage\n");
        return 70;
    }
    tm_android_redirect_stdio(root);

    /* Keep Android's debuggerd signal handlers installed for full tombstones. */
    tm_host_install_crash_handlers(NULL);

    char dxvk_log_path[PATH_MAX];
    if (snprintf(dxvk_log_path, sizeof(dxvk_log_path), "%s/logs", root) < (int)sizeof(dxvk_log_path)) {
        setenv("DXVK_LOG_PATH", dxvk_log_path, 1);
        setenv("DXVK_LOG_LEVEL", "info", 1);
        fprintf(stderr, "[android] DXVK warning log path: %s\n", dxvk_log_path);
    }

    char game[PATH_MAX], user[PATH_MAX], system_dir[PATH_MAX], exe[PATH_MAX], data[PATH_MAX];
    char imports_json[PATH_MAX];
    if (snprintf(game, sizeof(game), "%s/game", root) >= (int)sizeof(game) ||
        snprintf(user, sizeof(user), "%s/user", root) >= (int)sizeof(user) ||
        snprintf(system_dir, sizeof(system_dir), "%s/system", root) >= (int)sizeof(system_dir) ||
        snprintf(exe, sizeof(exe), "%s/Movies.exe", game) >= (int)sizeof(exe) ||
        snprintf(data, sizeof(data), "%s/Data", game) >= (int)sizeof(data) ||
        snprintf(imports_json, sizeof(imports_json), "%s/logs/imports.json", root) >= (int)sizeof(imports_json)) {
        fprintf(stderr, "[android] app-private path is too long\n");
        return 70;
    }

    struct stat exe_stat;
    if (!tm_is_directory(game) || stat(exe, &exe_stat) != 0 || !S_ISREG(exe_stat.st_mode) ||
        !tm_is_directory(data)) {
        fprintf(stderr,
                "[android] game data not found. Copy your own installation so that\n"
                "  %s/Movies.exe\n  %s/Data/\n"
                "exist, then restart the app.\n", game, game);
        return 66;
    }

    fprintf(stderr, "[android] game root: %s\n", game);
    fprintf(stderr, "[android] user root: %s\n", user);
    fprintf(stderr, "[android] system root: %s\n", system_dir);
    fprintf(stderr, "[android] starting shared host with Android DXVK D3D9 backend\n");
    fprintf(stderr, "[android] interactive session: no automatic watchdog timeout\n");

    const tm_host_options options = {
        .game_dir = game,
        .user_dir = user,
        .system_dir = system_dir,
        .imports_json = imports_json,
        .d3d9_backend = "dxvk",
        .watchdog_seconds = 0
    };

    /* GameActivity creates this marker before SDL loads the native libraries.
     * A signal/abort leaves it behind; a normal return updates or removes it
     * so SetupActivity can offer useful recovery choices on the next launch. */
    char marker[PATH_MAX];
    if (snprintf(marker, sizeof(marker), "%s/game-launch-active", root) >= (int)sizeof(marker)) {
        marker[0] = '\0';
    }

    int result = tm_host_run(&options);
    if (marker[0]) {
        if (result == 0) {
            if (remove(marker) == 0) {
                fprintf(stderr, "[android] normal game exit; cleared launch marker\n");
            }
        } else {
            FILE *state = fopen(marker, "w");
            if (state) {
                fprintf(state, "pid=%ld\nstate=failed\nexit_code=%d\n", (long)getpid(), result);
                fclose(state);
                fprintf(stderr, "[android] host returned %d; recovery marker retained\n", result);
            } else {
                fprintf(stderr, "[android] host returned %d; cannot update recovery marker: %s\n",
                        result, strerror(errno));
            }
        }
    }
    return result;
}
