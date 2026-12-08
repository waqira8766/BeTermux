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

The feature phases have yet to begin. Keep all features free and leave AI provider integration, AI chat, and CLI installations out of the app. Build and test after each phase. Use visual and device checks when a target is available.
