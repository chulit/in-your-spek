# YourSpec (`id.yourspec.app`)

Native Android hardware & system diagnostics app built with **Kotlin** and **Jetpack Compose (Material 3)** — clean, lightweight, and ad-free.

## Features

### Core Monitoring & Specs
- **Dashboard:** Live CPU per-core frequencies, RAM & internal storage bars, battery status/temperature/power draw, uptime vs deep sleep, and **Share Text / JSON Report**.
- **Hardware:** SoC/platform, board, architecture, ABIs, frequency range, OpenGL ES, display resolution/DPI/refresh rate/size, memory, storage, and hardware feature flags.
- **System:** Device identity, Android version, API level, security patch, build ID, bootloader, baseband/radio, kernel, ART runtime, and basic root/emulator check.
- **Battery:** Live charge level, status, health, plugged source, voltage, current (mA), power (W), temperature, technology, charge counter, estimated capacity, and cycle count (Android 14+).
- **Network:** Active transport (Wi-Fi/Cellular/Ethernet/VPN), IPv4/IPv6 addresses, Wi-Fi SSID/RSSI/link speed/frequency, and operator details.
- **Camera:** Camera2 API sensor specs (megapixels, pixel array, aperture, focal length, ISO range, RAW capability, flash, hardware level).
- **Sensors:** Full sensor list + live multi-axis waveform chart rendered with Compose `Canvas`.
- **Apps & Permissions:** Searchable installed apps list (User/All filter) with requested permissions inspector dialog.
- **Benchmarks & Benchmark Labs:** Full suite or individual CPU 1T/MT, RAM copy, and sequential 32 MB storage read/write benchmarks.

### Hardware Tests (12 Tests)
1. Flashlight (torch toggle)
2. Vibrator pulse
3. Display dead-pixel fullscreen color cycle
4. Multitouch canvas
5. Hardware buttons key event listener
6. Backlight slider
7. Charging readout
8. Speakers tone test
9. Earpiece tone test
10. Headset connection detection
11. Microphone live amplitude meter
12. BiometricPrompt verification

### Pro Tools & System Integrations
- **Floating Monitor Overlay:** Draggable always-on-top window (`SYSTEM_ALERT_WINDOW` + `ForegroundService`) displaying live CPU peak clock, RAM %, battery %, temp, and wattage.
- **Battery Monitor 2:** Local SQLite battery history store with estimated Screen-On Time (SOT), screen-off time, and discharge rate (%/hr).
- **Home Screen Widget:** `AppWidgetProvider` showing live battery, RAM, and storage stats.
- **Integrity Check:** Root, emulator, debuggable build, verified boot state, bootloader lock status, and build tags.
- **USB Accessories Check:** Connected USB host devices with VID/PID.
- **Wi-Fi Scan:** Nearby access points with RSSI and frequency.
- **Bluetooth Paired Devices:** Bonded Classic/BLE/Dual devices list.
- **GPS Tools:** GPS/network provider status, latitude, longitude, and accuracy.
- **Network Mapper (LAN):** Discovers reachable hosts and open port hints on the local IPv4 subnet.
- **Usage Stats (Last 24h):** Foreground screen time per app via `UsageStatsManager` (`PACKAGE_USAGE_STATS`).
- **Task Manager & Memory:** App heap, system RAM pressure, low-memory state, and visible processes.
- **Shizuku Detection & Play Integrity Readiness:** Detects Shizuku installation and clearly notes backend requirement for Play Integrity attestation.
- **Curated Offline SoC Database:** Maps raw platform IDs (Snapdragon, Dimensity, Tensor, Exynos) to commercial names, process nodes, GPUs, and core layouts.
- **GPU Benchmark & Reference Rankings:** Offscreen OpenGL ES 2.0 shader benchmark + offline reference tier comparison.
- **Appearance Settings:** Persistent **Dark Mode** and Material You **Dynamic Color** toggles (in **More → Appearance**).
- **GitHub Actions CI:** Automatic unit test + debug APK build workflow (`.github/workflows/android.yml`) uploading `yourspec-debug-apk` artifacts.

## Tech Stack
- **Language:** Kotlin `2.0.21`
- **UI:** Jetpack Compose (Material 3, Compose BOM `2024.12.01`, Navigation Compose `2.8.5`)
- **Build:** Gradle `8.8`, AGP `8.6.1`, `compileSdk 35`, `targetSdk 35`, `minSdk 24`
- **Architecture:** Single-module MVVM (`Repository` + `StateFlow` + `Coroutines`)

## Build & Test
```bash
gradle testDebugUnitTest assembleDebug --no-daemon
```

Signed release build (via environment variables — never commit keystores to git):
```bash
KEYSTORE_PATH=/path/to/release.jks KEYSTORE_PASSWORD=... KEY_ALIAS=... KEY_PASSWORD=... \
  gradle assembleRelease --no-daemon
```

Install the generated debug APK onto a connected device or emulator:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
