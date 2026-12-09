package com.termux.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Environment;

import com.termux.shared.termux.TermuxConstants;
import com.termux.shared.termux.shell.command.environment.TermuxShellEnvironment;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** First-run provisioning through the supported Termux package manager and PRoot-Distro. */
public final class RobotixEnvironment {
    public enum Stage {
        IDLE, VERIFY, TOOLS, ROOTFS, PACKAGES, STORAGE, CHECK, READY, FAILED
    }

    static final class Status {
        final Stage stage;
        final String detail;

        Status(Stage stage, String detail) {
            this.stage = stage;
            this.detail = detail;
        }
    }

    static final String CONTAINER = "robotix-debian";
    static final String IMAGE = "debian:trixie-slim@sha256:8aa5a7bf5a1955bddbe7d74fcdd0b91ab30e74362a8b73af672b0481b35b44a0";
    private static final String UV_URL = "https://github.com/astral-sh/uv/releases/download/0.13.13/uv-aarch64-unknown-linux-gnu.tar.gz";
    private static final String UV_SHA256 = "0fde2c32458c8679c6abfd391a99a3c313527d777859ac2331aa9882bff0aa9e";
    private static final String PREFIX = TermuxConstants.TERMUX_PREFIX_DIR_PATH;
    private static final File ROOT = new File(PREFIX, "var/lib/proot-distro/containers/" + CONTAINER);
    public static final String EXECUTABLE = PREFIX + "/bin/proot-distro";
    static final String[] PACKAGES = ("ca-certificates openssl bash-completion git curl wget openssh-client rsync zip unzip "
        + "xz-utils zstd bzip2 p7zip-full zsh chafa fzf python3 python3-pip python3-venv nodejs npm rustc cargo gcc g++ make cmake "
        + "pkg-config ffmpeg imagemagick poppler-utils fonts-dejavu-core fonts-liberation fonts-noto-core fontconfig "
        + "libnss3 libnspr4 libatk1.0-0t64 libatk-bridge2.0-0t64 libatspi2.0-0t64 libcups2t64 libdrm2 libgbm1 "
        + "libglib2.0-0t64 libasound2t64 libx11-6 libx11-xcb1 libxcb1 libxcomposite1 libxdamage1 libxext6 "
        + "libxfixes3 libxrandr2 libxkbcommon0 libpango-1.0-0 libcairo2 "
        + "iproute2 iputils-ping bind9-dnsutils ripgrep jq fd-find less nano file procps").split(" ");
    private static volatile Status status = new Status(Stage.IDLE, "");
    private static boolean running;

    private RobotixEnvironment() {}

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("robotix_environment", Context.MODE_PRIVATE);
    }

    static boolean supportsDebian() {
        return Build.VERSION.SDK_INT >= 24 && android.os.Process.is64Bit() && Build.SUPPORTED_ABIS.length > 0
            && "arm64-v8a".equals(Build.SUPPORTED_ABIS[0]);
    }

    public static boolean useNativeByDefault(Context context) {
        return preferences(context).getBoolean("native", false);
    }

    static void useNativeByDefault(Context context, boolean nativeEnvironment) {
        preferences(context).edit().putBoolean("native", nativeEnvironment).apply();
    }

    public static boolean isReady(Context context) {
        return supportsDebian() && IMAGE.equals(preferences(context).getString("verified_image", ""))
            && new File(EXECUTABLE).canExecute() && new File(ROOT, "rootfs/usr/bin/bash").canExecute()
            && new File(ROOT, "rootfs/usr/local/bin/uv").canExecute();
    }

    public static String[] loginArguments(Context context) {
        String[] base = loginArguments(com.termux.shared.android.PermissionUtils
            .checkAndRequestLegacyOrManageExternalStoragePermission(context, -1, false)
            && Environment.getExternalStorageDirectory().canRead());
        if (!TermuxInstaller.installRobotixShell(context)) return base;
        List<String> args = new ArrayList<>(Arrays.asList(base));
        int containerIndex = args.size() - 1;
        String home = TermuxConstants.TERMUX_HOME_DIR_PATH;
        args.addAll(containerIndex, Arrays.asList("--env", "ROBOTIX_PLUGINS=" + home + "/.zsh/plugins",
            "--env", "ROBOTIX_SUGGESTIONS=" + (com.betermux.features.BeTermuxSettings.isZshPluginsEnabled(context) ? "1" : "0")));
        Collections.addAll(args, "--", "/bin/sh", home + "/.termux/robotix-v1/start");
        return args.toArray(new String[0]);
    }

    static String[] loginArguments(boolean sharedStorage) {
        String home = TermuxConstants.TERMUX_HOME_DIR_PATH;
        List<String> args = new ArrayList<>(Arrays.asList("login", "--isolated", "--bind", home + ":" + home,
            "--bind", home + ":/mnt/termux"));
        if (sharedStorage) {
            String shared = Environment.getExternalStorageDirectory().getAbsolutePath();
            Collections.addAll(args, "--bind", shared + ":" + shared, "--bind", shared + ":/sdcard");
        }
        args.add(CONTAINER);
        return args.toArray(new String[0]);
    }

    static Status status() {
        return status;
    }

    static synchronized void start(Context context) {
        if (running) return;
        Context app = context.getApplicationContext();
        running = true;
        status = new Status(Stage.VERIFY, "");
        new Thread(() -> {
            try {
                install(app);
                status = new Status(Stage.READY, "");
            } catch (Exception error) {
                status = new Status(Stage.FAILED, error.getMessage() == null ? error.toString() : error.getMessage());
            } finally {
                synchronized (RobotixEnvironment.class) {
                    running = false;
                }
            }
        }, "robotix-provisioning").start();
    }

    private static void install(Context context) throws IOException, InterruptedException {
        if (!supportsDebian()) throw new IOException("Debian requires an ARM64 Android 7 or later device.");
        if (isReady(context)) return;
        File files = context.getFilesDir();
        if (files.getUsableSpace() < 3L * 1024 * 1024 * 1024) {
            throw new IOException("Free at least 3 GB of internal storage before installing Debian and the toolchain.");
        }

        String apt = PREFIX + "/bin/apt-get";
        run(context, Stage.TOOLS, apt, "-o", "Acquire::Retries=3", "update");
        run(context, Stage.TOOLS, apt, "-o", "Acquire::Retries=3", "-y", "install", "proot-distro");
        File manifest = new File(ROOT, "manifest.json");
        if (!ROOT.exists()) {
            run(context, Stage.ROOTFS, EXECUTABLE, "install", "--name", CONTAINER,
                "--architecture", "linux/arm64", IMAGE);
        }
        if (!manifest.isFile() || !readManifest(manifest).contains(IMAGE)) {
            throw new IOException("The existing Debian container does not match the pinned Debian image.");
        }
        guest(context, Stage.ROOTFS, ". /etc/os-release; test \"$VERSION_CODENAME\" = trixie; test \"$(dpkg --print-architecture)\" = arm64");
        guest(context, Stage.PACKAGES, "export DEBIAN_FRONTEND=noninteractive; "
            + "apt-get -o Acquire::Retries=3 -o Acquire::https::Timeout=45 update; "
            + "dpkg --configure -a || apt-get -o Acquire::Retries=3 -y -f install; "
            + "apt-get -o Acquire::Retries=3 -y --no-install-recommends install " + android.text.TextUtils.join(" ", PACKAGES)
            + "; apt-get clean");
        guest(context, Stage.PACKAGES, "tmp=$(mktemp -d); trap 'rm -f \"$tmp/uv.tar.gz\" \"$tmp/uv\" \"$tmp/uvx\"; rmdir \"$tmp\"' EXIT; "
            + "curl -fsSL --retry 3 --max-time 180 '" + UV_URL + "' -o \"$tmp/uv.tar.gz\"; "
            + "printf '%s  %s\\n' '" + UV_SHA256 + "' \"$tmp/uv.tar.gz\" | sha256sum -c -; "
            + "tar -xzf \"$tmp/uv.tar.gz\" --strip-components=1 -C \"$tmp\" "
            + "uv-aarch64-unknown-linux-gnu/uv uv-aarch64-unknown-linux-gnu/uvx; "
            + "install -m 0755 \"$tmp/uv\" \"$tmp/uvx\" /usr/local/bin/");
        guest(context, Stage.STORAGE, "test -d /mnt/termux; test -w /mnt/termux; test -w /root");
        guest(context, Stage.CHECK, "for tool in git curl wget ssh rsync zip unzip python3 pip3 uv node npm npx rustc cargo "
            + "gcc g++ make cmake pkg-config ffmpeg ffprobe convert pdftotext openssl rg jq fdfind; do command -v \"$tool\"; done; "
            + "venv=$(mktemp -d); trap 'rm -r -- \"$venv\"' EXIT; "
            + "python3 -m venv --without-pip \"$venv\"; \"$venv/bin/python\" -V; "
            + "curl -fsSI --max-time 25 https://deb.debian.org/debian/ >/dev/null; uv --version");
        if (!preferences(context).edit().putString("verified_image", IMAGE).commit()) {
            throw new IOException("Could not save the provisioning result.");
        }
    }

    private static String readManifest(File file) throws IOException {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new java.io.FileReader(file))) {
            int value;
            while ((value = reader.read()) != -1) {
                if (result.length() >= 262144) throw new IOException("The container manifest is too large.");
                result.append((char) value);
            }
        }
        return result.toString();
    }

    private static void guest(Context context, Stage stage, String command) throws IOException, InterruptedException {
        List<String> args = new ArrayList<>();
        args.add(EXECUTABLE);
        Collections.addAll(args, loginArguments(false));
        Collections.addAll(args, "--", "/bin/sh", "-ec", command);
        run(context, stage, args.toArray(new String[0]));
    }

    private static void run(Context context, Stage stage, String... args) throws IOException, InterruptedException {
        status = new Status(stage, "");
        ProcessBuilder builder = new ProcessBuilder(args);
        builder.directory(new File(TermuxConstants.TERMUX_HOME_DIR_PATH));
        builder.environment().putAll(new TermuxShellEnvironment().getEnvironment(context, false));
        builder.environment().remove("LD_LIBRARY_PATH");
        builder.environment().remove("LD_PRELOAD");
        builder.environment().put("DEBIAN_FRONTEND", "noninteractive");
        builder.environment().put("PYTHONUNBUFFERED", "1");
        builder.redirectErrorStream(true);
        Process process = builder.start();
        ArrayDeque<String> tail = new ArrayDeque<>();
        try {
            process.getOutputStream().close();
            try (BufferedReader log = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                for (String line; (line = log.readLine()) != null;) {
                    String clean = line.replaceAll("\\p{Cntrl}", "").trim();
                    if (clean.isEmpty()) continue;
                    if (clean.length() > 180) clean = clean.substring(0, 180);
                    if (tail.size() == 5) tail.removeFirst();
                    tail.addLast(clean);
                    status = new Status(stage, clean);
                }
            }
            int result = process.waitFor();
            if (result != 0) throw new IOException(stage + " (exit " + result + ")\n" + android.text.TextUtils.join("\n", tail));
        } finally {
            process.destroy();
        }
    }
}
