# BeTermux

[![Latest release](https://img.shields.io/github/v/release/kurixutian/BeTermux?label=release)](https://github.com/kurixutian/BeTermux/releases/latest)
[![Android 7+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](#installation)
[![License: GPLv3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE.md)

BeTermux is a customized terminal emulator for Android with a modern Warp-inspired interface, tabbed workflow, integrated Dev Browser with Eruda DevTools, enhanced File Manager with multi-format previews, and process termination safety. It installs under `com.termux` and remains 100% compatible with the entire [Termux package ecosystem](https://github.com/termux/termux-packages).

> **Latest release:** `v2026.11.20-113789c` — [**Download the APK →**](https://github.com/kurixutian/BeTermux/releases/latest)

---

## Contents

- [Features](#features)
  - [Warp-Inspired Design & Toolbar](#warp-inspired-design--toolbar)
  - [Integrated Dev Browser](#integrated-dev-browser)
  - [Enhanced File Manager & Multi-Format Viewer](#enhanced-file-manager--multi-format-viewer)
  - [Process Safety & Session Protection](#process-safety--session-protection)
  - [Unified Tabbed Workflow](#unified-tabbed-workflow)
  - [Package & SSH Management](#package--ssh-management)
  - [Built-In Backup & Restore](#built-in-backup--restore)
- [Installation](#installation)
- [Building from source](#building-from-source)
- [Credits & license](#credits--license)

---

## Features

### Robotix Terminal

- On ARM64 Android 7 or later, a fresh install prepares the native Termux bootstrap and then provisions a persistent Debian 13 Trixie environment. Keep the app open during the first setup and allow at least 3 GB of free internal storage. Setup requires an internet connection.
- Setup verifies a pinned Debian image and installs the ARM64 development packages using Debian APT. It includes Git, Python and UV, Node.js and npm, Rust, C/C++ tools, FFmpeg, ImageMagick, Poppler, fonts, and browser libraries. A browser binary, desktop environment, and AI tools are left to the user.
- Use **+ → Native Termux** for the native shell. **+ → Debian terminal** opens Debian or retries its setup. Inside Debian, the Termux home is available at `/mnt/termux`, and Android shared storage is available at `/sdcard` when Android grants access. Debian's `/root` persists between sessions.
- **Robotix Appearance** includes live wallpaper framing, image opacity, terminal transparency, dimming, Android 12+ blur, font import and sizing, cursor shape, color schemes, and accent settings.

### Development workspace

- **Split terminal** under **More** opens two live sessions. Drag the divider or focus it and use the arrow keys. The workspace remembers its pane assignments, focus, and divider position when the sessions can be restored.
- **Attach files** under **+** imports files or folders into `~/attachments` and inserts shell-quoted paths without pressing Enter.
- The text editor handles UTF-8 source files up to 512 KiB. Use **More → Find and replace** or **Undo** in the text editor. Drafts are kept locally and saves check for external changes.
- On a wide window, long-press a live port and choose **Open beside terminal**. The dock can reload the page or hand it off to the full Dev Browser for inspection.
- The terminal context menu opens **Session command history** for shells that report command text with OSC 133. **Edit extra keys** opens the Termux configuration. Run `termux-reload-settings` after saving it.
- Small inline images can be shown with a single OSC 1337 `File=inline=1` sequence. Use base64 data that fits within the 8 KiB OSC limit. Images are tracked in a bounded scrollback cache and cleared when the terminal reflows. Multipart images and other graphics protocols are outside this implementation.

### Warp-Inspired Design & Toolbar
- **Distilled 4-Action Toolbar**: Cleaned up the cluttered header into 4 clear controls: `Files`, `Extra Keys`, `+ (New Tab)`, and an overflow `⋮ More` popup menu.
- **Deep Slate/Charcoal Visual Palette**: High-contrast, modern dark UI styling inspired by modern desktop terminals like Warp.
- **Accent Theming & Color Schemes**: Customize primary accent colors and switch between terminal color themes (Dracula, Nord, Tokyo Night, Gruvbox, etc.) or design your own ANSI palette.

### Integrated Dev Browser
- **Built-in Web Preview**: Test local web servers and web apps directly inside BeTermux without switching out of the app.
- **Eruda DevTools Injection**: Inspect elements, view console logs, inspect network calls, and run DOM debugging tools directly on mobile.
- **Smart Local Port Shortcuts**: Quick one-tap address bar presets for common local development ports (`3000`, `5173`, `8000`, `8080`, etc.).
- **Browsing History & Navigation**: Forward, back, refresh, and history tracking built into the browser interface.

### Enhanced File Manager & Multi-Format Viewer
- **Real-Time Live Search**: Instantly filter files and folders as you type in your home directory and shared storage.
- **Multi-Format Previews**: View files directly in-app:
  - **Images**: High-resolution image viewer with automatic bitmap downsampling to prevent memory leaks (OOM).
  - **PDF Documents**: Native rendered PDF page previews with page recycling.
  - **Markdown & Code**: Formatted Markdown rendering and built-in code/script editor.
- **Storage Switcher**: Seamlessly toggle between private Termux `$HOME` and device Shared Storage (`/sdcard`).

### Process Safety & Session Protection
- **Accidental Termination Guard**: Prevents closing terminal sessions when background tasks, compilations, or CLI agents (like OpenCode or Python scripts) are actively running.
- **Process Confirmation Dialog**: Warns with active process names and PIDs before session destruction, with a "Do not ask again" preference.

### Unified Tabbed Workflow
- **Multi-Tab Architecture**: Open and manage multiple concurrent terminal sessions, browser instances, and file previews in a clean top tab strip.
- **One-Tap Controls**: Tap `×` to close, tap `+` to add a session, and long-press to rename or customize sessions.

### Package & SSH Management
- **Visual Package Manager**: Search, install, update, and remove packages from the Termux repository with visual confirmation.
- **SSH Connection Manager**: Store host profiles, ports, usernames, and SSH keys for one-tap remote server management.

### Built-In Backup & Restore
- **Complete Environment Backup**: Create compressed `.tar.gz` backups of your `$HOME` directory or full system environment.
- **One-Tap Restore**: Restore projects, dotfiles, and configurations using the Android system file picker with universal tar support.

---

## Installation

**Requires Android 7.0+.** BeTermux installs under `com.termux` with a matching release signature, enabling a seamless in-place upgrade over BeTermux without losing your home directory, packages, or session data.

Download the APK from the [**latest release**](https://github.com/kurixutian/BeTermux/releases/latest):

| APK | Description |
|-----|-------------|
| `universal` | All-in-one APK for all CPU architectures |
| `arm64-v8a` | 64-bit ARM devices (most modern Android phones) |
| `armeabi-v7a` | 32-bit ARM devices |
| `x86_64` | 64-bit x86 emulators / devices |
| `x86` | 32-bit x86 emulators / devices |

---

## Building from source

Requires **JDK 17** and the Android SDK.

```bash
git clone https://github.com/kurixutian/BeTermux.git
cd BeTermux

# Release app (installs as com.termux)
./gradlew assembleRelease
```

Built APKs are written to `app/build/outputs/apk/release/`.

---

## Credits & license

BeTermux is forked from the [**Termux**](https://github.com/termux/termux-app) open source project by Fredrik Fornwall, Henrik Grimler & the Termux community. All credit for the terminal engine and Linux environment belongs upstream.

Licensed under the **GNU GPLv3**. See [LICENSE.md](LICENSE.md).

### Robotix interactive shell

App-created Debian sessions use Zsh once it is installed. Fresh provisioning includes Zsh and Chafa. If you upgraded a Debian installation from an earlier Robotix build, run `robotix_enable_zsh` in its Bash session to install both through Debian APT. The guest continues to source your existing Zsh or Bash configuration. Native Termux loads Robotix from BeTermux-generated Zsh configurations. To opt in from a custom native Zsh configuration, source `~/.termux/robotix-v1/shell.zsh` after setting `ROBOTIX_DIR=$HOME/.termux/robotix-v1` and `ROBOTIX_PLUGINS=$HOME/.zsh/plugins`.

- Press **Right** at the end of the line or **Ctrl+F** to accept a history suggestion. Press **Tab** for completion, **Shift+Tab** to move backward through choices, **Ctrl+X** then **c** for spelling correction, and **Ctrl+R** to search history. These keys also work from Extra Keys when present in your toolbar. Press **Enter** separately to run the resulting command.
- The startup workstation prints the block wordmark, perspective rotor, resource gauges and live Linux system profile using ANSI character cells. The rotor loops in the focused pane while the prompt is idle. Typing holds the last frame, and the next prompt resumes it. Backgrounding the app or enabling Android Battery Saver suspends the animation. Set `ROBOTIX_MOTION=0` for a static startup. Use `robotix_status` to refresh readings or `robotix_spin` to restore the animated panel after scrolling or resizing. Android may restrict access to CPU utilization. The workstation then uses a readable load average or marks the measurement unavailable.
- The one-line prompt shows directory, Git branch and worktree state, command success or exit code, elapsed time in Zsh, and the active Python environment when present. The packaged [Nerd Fonts](https://github.com/ryanoasis/nerd-fonts/tree/v3.4.0/patched-fonts/NerdFontsSymbolsOnly) icon subset draws just the prompt symbols in the terminal canvas.
- Run `img "render.png"` to draw a preview in the terminal. PNG, JPEG and WebP are supported by Android's decoder. Larger images are downsampled with ImageMagick before transfer. Use `ROBOTIX_IMAGE_MODE=symbols img "render.png"` with Chafa when using a terminal without supported graphics.
- Native rendering supports the Kitty direct-data display path for encoded images, bounded chunked transfers, transmit-by-ID followed by placement, and deletion. The terminal also retains its existing OSC 1337 support. Graphics stay with scrollback on ordinary scrolling. Column reflow clears image placements. Raw-pixel Kitty formats, shared memory, host file transfers and animation frames are outside the implemented subset.

The app reuses its bundled zsh-autosuggestions (MIT) and zsh-syntax-highlighting (BSD-3-Clause). Their license notices are included in `app/src/main/assets/licenses`. Zsh and Chafa come from the distribution package manager.
