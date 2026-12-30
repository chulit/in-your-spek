# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Primary users are Android power users and enthusiasts who monitor their phone's hardware specifications, temperatures, CPU frequencies, battery health/drain, and overall performance in daily use. Secondary use cases include checking hardware condition via built-in tests and inspecting device/OS details for troubleshooting or sharing reports.

## Product Purpose
YourSpec (`id.yourspec.app`) is a lightweight, ad-free Android hardware and system diagnostics app that surfaces accurate, real-time device telemetry, static hardware/OS specifications, battery history, benchmarks, and interactive hardware checks in one place. Success means users can inspect accurate readings at a glance (including dynamic OEM marketing names and commercial SoC names) without bloat, ads, or unnecessary permissions.

## Positioning
Lightweight, free, ad-free, and fully local/offline-first Android diagnostics with zero telemetry tracking, small per-ABI signed release APKs, and direct in-app OTA updates from GitHub Releases (`chulit/in-your-spek`).

## Operating Context
- Daily checks on personal Android phones (minSdk 24, compileSdk/targetSdk 35), including high-refresh-rate modern devices and Android 14+ restrictions (e.g., restricted cycle count, `display` APIs via `DisplayManager`).
- Quick ambient monitoring via 4 Home Screen widget sizes and an optional draggable Floating Monitor overlay.
- Automated CI/CD builds and signed per-ABI release publishing via GitHub Actions (`softprops/action-gh-release@v2`), consumed directly by the app's in-app OTA updater.

## Capabilities and Constraints
- **Core monitoring:** Live Dashboard (device identity, uptime/deep sleep, RAM & storage, battery & thermal, live CPU frequency graph & per-core bars), Hardware (SoC, CPU clusters, GPU, display, memory/ZRAM, storage, BT/audio/codecs, feature flags), System (OS, build, kernel, security, root/emulator), Battery (live liquid cell hero, telemetry, live current sparkline, capacity & wear bar, Battery Monitor navigation), Network, Camera (Camera2), Sensors (live multi-axis waveform), Apps & Permissions, Benchmarks & Benchmark Labs (CPU 1T/MT, RAM, Storage, GPU shader + reference tiers).
- **Hardware tests (12):** Flashlight, vibrator, display dead-pixel, multitouch, hardware buttons, backlight, charging, speakers, earpiece, headset, microphone, biometric prompt.
- **Pro tools & integrations:** Floating Monitor overlay, Battery Monitor 2 (SQLite history with SOT/drain), 4 Home Screen widgets, Integrity Check, USB Accessories, Wi-Fi Scan, Bluetooth paired devices, GPS Tools, Network Mapper (LAN), Usage Stats (24h), Task Manager & Memory, Shizuku status, offline curated SoC database, dynamic OEM marketing name resolver (`DeviceNameResolver`), Share Text/JSON report export, Dark/Light mode and Material You Dynamic Color toggles.
- **Technical constraints:** Native Android only (`Kotlin 2.0.21`, Jetpack Compose Material 3, single-module MVVM with `Repository` + `StateFlow` + `Coroutines`). Keep per-ABI release APKs small via R8 minification, resource shrinking, and legacy native library packaging. Never commit keystores to git.
- **Language:** Current UI uses English for universal technical terms; bilingual Indonesian/English (ID/EN) localization support is a committed product direction (implementation undecided / pending).
- **Distribution:** Do not share APK links/paths directly in chat; releases are distributed via GitHub Releases and in-app OTA updates.

## Brand Commitments
- **Name:** YourSpec (`id.yourspec.app`)
- **Repository:** `https://github.com/chulit/in-your-spek`
- **Voice:** Clear, direct, technical without jargon bloat; accurate labeling (never fabricate readings unavailable due to Android OS restrictions — mark them as `N/A` or `Restricted`).

## Evidence on Hand
- Codebase: `/home/antigravity/YourSpec` (Kotlin + Jetpack Compose, 17 passing unit tests across `BatteryHistoryDbTest`, `BrandAndOtaTest`, `DeviceFormattersTest`, `DeviceReportBuilderTest`, `SocAndRankingsTest`, and `UpdateCheckerTest`).
- Documentation: `/home/antigravity/YourSpec/README.md`.
- Real device verification context: Tested on modern POCO device (Android 17 / API 37, `MT6991Z` → Dimensity 9500s, `arm64-v8a`), informing dynamic `DeviceNameResolver` and `SocDatabase` entries.
- No marketing testimonials, store ratings, or external analytics claims exist (do not fabricate).

## Product Principles
1. **Honesty over fabrication:** Show real hardware and OS data, explicitly indicating OS-restricted or unavailable fields rather than guessing or faking numbers.
2. **Offline-first & lightweight:** Keep diagnostics fast, private, ad-free, and compact in per-ABI release size; network calls are reserved strictly for user-initiated GitHub Releases OTA checks/downloads.
3. **Glanceable daily monitoring:** Surface live vitals (battery, RAM, storage, CPU trend, device identity) immediately without burying them behind menus or long lists.
4. **Native Android integrity:** Stay pure Kotlin + Jetpack Compose Material 3, honoring Android platform conventions, Dynamic Color, dark/light modes, and modern API restrictions.

## Accessibility & Inclusion
- Maintain clear contrast in both light and dark modes (including Material You Dynamic Color).
- Respect system font scaling (`sp` units throughout).
- Keep interactive touch targets at least `48×48 dp` (with minimum `44–48 dp` hit areas on primary actions).
