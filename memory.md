# BeTermux development memory

## Verified baseline

- Repository: `waqira8766/BeTermux`. Baseline before the local fixes: `1bb64e9`.
- Android modules: `app`, `terminal-emulator`, `terminal-view`, and `termux-shared`. Keep the native Termux PTY, terminal renderer, package compatibility, and GPL attribution.
- Toolchain: JDK 17, Gradle wrapper 9.2.1, Android SDK 36, build-tools 35.0.0, and NDK 29.0.14206865. In the cloud workspace, source `/workspace/.betermux-tools/activate.sh` before running Gradle.
- Verified with `./gradlew --no-daemon --max-workers=4 :app:assembleDebug :app:testDebugUnitTest :terminal-emulator:testDebugUnitTest`. The app suite passed 101 tests and the terminal-emulator suite passed 151. The signed universal debug APK was verified, including the embedded bootstrap for each of the four ABIs. No Android target was available for a launch check.

## Baseline fixes

- Verify downloaded and cached bootstrap archives before embedding them in the native library. Use the right upstream release for the Android 7 and Android 5 variants.
- Remove stale tests for implementations already removed from the app. Retain tests for settings, zoom, and workspace layout. Use a temporary directory for session-state persistence tests.

## Approved development sequence

0. Refresh the baseline and record device measurements.
1. Build the adaptive workspace shell and persistent, resizable terminal splits.
2. Add file and folder attachments with quoted path insertion.
3. Extend the file manager and add an editor.
4. Improve localhost port discovery and dockable Dev Browser previews.
5. Improve terminal history, selection, image rendering, gestures, and toolbar customization.
6. Profile and validate on Android tablets with 6 GB RAM, then build the signed universal APK.

[`AGENTS.md`](AGENTS.md) records the UI, accessibility, performance, and product rules for future changes.

## Phase 1 progress

- The running app now opens a second live session from **More → Split terminal**. `TerminalSplitLayout` keeps both native terminal views mounted while switching between stacked and side-by-side layouts based on window width.
- Touch, keyboard, and accessibility actions resize the divider. The divider ratio is saved per workspace. The pane pair and focus can be restored after activity recreation when both sessions still exist. Closing the split keeps the selected session visible and leaves the other session tab available.
- The selected pane receives hardware keys and extra-key toolbar input. Output is routed to the appropriate visible terminal view.
- The debug APK build, 102 app tests, and 151 terminal-emulator tests passed. Regression coverage includes the toolbar action, sizing at compact and wide widths, accessible resizing, and retaining the chosen view on close.
- The checkpoint also saves pane assignments by workspace and remaps saved handles when the service recreates sessions. On-device touch, IME, rotation, and shell restoration checks remain open.

## Phase 2 attachment import

- **+ → Attach files**, **More → Attach files**, and the extra-keys attachment button open the Android picker for multiple documents or a folder. Clipboard image import remains available.
- Imports stream into `~/attachments` and keep folder structure. An unsuccessful import removes its partial files. Successful imports are kept for shell access and can be managed from the file manager.
- Paths are shell-quoted and pasted into the originating terminal while it is focused. If focus or the session changes, the paths are copied to the clipboard. The paste contains no Enter key or line break.
- The universal debug APK built and passed signature verification. All 105 app tests and 151 terminal-emulator tests passed, including folder copy, rollback after a failed import, filename sanitization, and shell quoting.
- Android picker interaction and clipboard behavior still need an on-device check. If the activity is destroyed during an import, a successful copy remains on disk and the automatic paste is skipped.

## Phases 3–6 checkpoint

- The existing editor loads bounded UTF-8 documents off the main thread. It checks for external changes before replacing a file, preserves local drafts, and offers a bounded undo history and literal find and replace.
- A live port's menu can open a loopback preview beside the terminal on wide screens. The dock has reload, close, and a handoff to the existing Dev Browser. It pauses when hidden and destroys its WebView on close. The scanner remembers a bounded set of loopback ports entered in the browser.
- The terminal supports small single-sequence OSC 1337 images, copying full selected lines, and recalling OSC 133 command text from the current session. The extra-keys configuration is accessible from the terminal menu. Pinch zoom and tap-to-show-keyboard are configurable.
- Inline images retain at most eight bounded payloads per emulator, and each view retains up to four decoded images. Draft files, undo history, and preview instances also have fixed limits. Physical 6 GB tablet profiling, accessibility checks, and device launch are outstanding because the cloud machine has no Android target or KVM.

## Final build checkpoint

- The file manager and workspace file tabs share bounded loading, draft recovery, and conflict-checked saves. Both code editors offer find and replace.
- Debug and release builds passed. All 108 app tests and 152 terminal-emulator tests passed. APK signature verification and byte comparison of the embedded Termux archives passed for all four architectures.
- Universal release APK: `app/build/outputs/apk/release/BeTermux-v1.0.0-upgrade_universal.apk`. This uses the repository's existing test signing key. SHA-256: `20bec426e25e6706e9c360b488191b470aec8375cda3f9a34eb1d82f939b00ff`.

## Extra Keys text-input IME

- The native `EditText` already supplied a normal text input connection. Window-focus restoration unconditionally requested focus on the terminal view. The terminal focus listener also scheduled the keyboard helper against the terminal, and that helper requested focus before showing the keyboard. Either path could replace the text editor's connection with the terminal's raw connection after the editor had already opened Gboard.
- The visible toolbar page now determines input ownership. Both terminal panes are prevented from taking focus or serving an input connection while the text page is active. Terminal keyboard callbacks check that the terminal still owns input before showing or restarting it. The native editor keeps its composing buffer and advertises text autocorrect and the existing Send action. Tapping the terminal or selecting the extra-keys page returns to raw terminal input.
- The Robolectric regression uses the actual toolbar editor layout and terminal view. It checks EditorInfo, rejects attempted focus theft from both panes, streams output while composing, commits an emoji through the same connection, and verifies that raw input returns on leaving the text page.
- The universal release APK built and passed signature verification. All 109 app tests and 152 terminal-emulator tests passed. The local IME build SHA-256 is `f9c60880830d8a571d32bb5356ff499624c47c6707c4347e513ff3d5abe5ace3`.
- The user confirmed on a Redmi Pad Pro that the Gboard regression is fixed in the signed IME test build. They also reported excellent performance from manually installed Debian 13 Minimal ARM64 through PRoot. Neither observation verifies the new Robotix provisioning path.

## Robotix Terminal upgrade

- Clean installs on supported ARM64 devices provision Termux first, then use its PRoot-Distro package to install digest-pinned Debian 13 Trixie. The setup screen reports command stages, supports retry and native recovery, and opens a Debian terminal after readiness checks. Native Termux remains a separate session type and the fallback on other architectures.
- The persistent Debian rootfs has 64 explicitly selected ARM64 packages for development, media, PDF processing, networking and browser runtime dependencies. UV is installed from a checksum-pinned ARM64 archive. PRoot runs ARM64 directly and binds the Termux home and, when Android permits access, shared storage. The installer requires internet and 3 GB of free internal storage.
- Robotix adds a terminal icon, refined session tabs and appearance controls for wallpaper framing, opacity, dimming, blur on Android 12+, background transparency, font import and sizing, cursor shape, schemes and accents. The existing Extra Keys IME ownership and regression test are preserved.
- Host checks verified the pinned OCI digest chain, Debian 13 ARM64 identity, the UV archive and signed Debian ARM64 APT metadata. APT resolved all 64 packages in simulation. The final release build passed with 112 app tests and 152 terminal-emulator tests. APK v1 and v2 signatures verified with the repository's existing test key. All four embedded native Termux bootstraps matched the input archives byte for byte.
- Final universal APK: `app/build/outputs/apk/release/BeTermux-v1.0.0-upgrade_universal.apk`. SHA-256: `7389b072e2889afe5452d29b2bbc76e8bc96cb3696b56ed28a57544a011e3cc0`.
- No Android device was attached to the build host. Clean-install provisioning, actual package execution, storage grants, retry after interruption, wallpaper rendering, Gboard behavior on this build, and startup and RAM measurements on a 6 GB tablet still need device verification. The Redmi Pad Pro confirmation above applies to the prior IME build and manually installed Debian.

## Robotix shell and terminal graphics

- Started from the published Robotix preview at `840ec35`. The Android activity, theme controls, wallpaper, Extra Keys focus fix and layout remain on the same entry points.
- Added `app/src/main/assets/robotix/` with a compact, width-aware workstation startup in the interactive shell. Zsh shows two short wireframe frames using its own timer and prints measured CPU architecture and online core count, RAM, storage, OS and uptime. Shell commands can refresh the snapshot or replay the animation. The prompt uses compact paths, Git branch and dirty state, active Python environments and failed-command status.
- `RobotixEnvironment` launches an app-managed interactive profile in Debian, includes Zsh and Chafa for fresh provisioning, and retains Bash for upgrades where Zsh is absent. Existing Debian users can run `robotix_enable_zsh` to add both packages. `TermuxInstaller` stages versioned profile files separately from user files and opts in generated native Zsh configurations. It preserves custom native rc files. The existing bundled MIT autosuggestions and BSD-3-Clause syntax highlighting provide history ghost text and token highlighting. Their notices now ship in the APK. Zsh's own widgets provide menu completion, spelling candidates, Right acceptance and Ctrl+R search.
- `TerminalEmulator` and `TerminalView` implement the Kitty direct-data display subset, bounded chunking, image placement and deletion, scrolling, and asynchronous bitmap decoding on the existing terminal canvas. `img` uses PNG/JPEG/WebP, thumbnail conversion for larger inputs, and opt-in Chafa symbol fallback. Legacy OSC 1337 support remains. Kitty raw pixels, animation frames, host files and shared memory are unsupported. Column reflow discards images rather than leaving misplaced overlays.
- The shell-stage app tests and Kitty-stage emulator tests passed. Linux PTY checks at 44 and 90 columns covered the banner, exit status, valid and invalid command highlighting, ghost text, Right acceptance, completion, reverse search and PNG output. Signed APT metadata resolved Debian ARM64 Zsh and Chafa. The host has no Android device or KVM, so fresh provisioning, in-place upgrade, canvas rendering, Gboard, device rotation, and 6 GB performance measurements still require hardware.
- Final release build passed with 112 app tests and 154 emulator tests. APT resolved all 66 explicit Debian ARM64 packages. The signed universal and ARM64 APKs retain package `com.termux`, version code 31 and the prior preview certificate. The universal APK contains all four verified native bootstraps, and includes the tested shell scripts and license notices byte for byte.
- Universal SHA-256: `3f1ef1e4bd8d92ed6e33ae3dd339f94334dc82794e7294e9a198461d685167e0`. ARM64 SHA-256: `6f982de792fc4cd99fef6c447b9dd9253008ee6995b415f56bc7c5996436cb0b`.
