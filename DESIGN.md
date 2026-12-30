---
name: YourSpec
description: Calm, precision Android hardware and system diagnostics built on flat Material 3 tonal surfaces.
colors:
  technical-blue-dark: "#93C5FD"
  technical-blue-light: "#1E4E8C"
  technical-blue-container-dark: "#172D4A"
  technical-blue-container-light: "#DCE8F8"
  on-technical-blue-container-dark: "#DCEBFF"
  on-technical-blue-container-light: "#0D2847"
  slate-canvas-dark: "#111316"
  slate-surface-dark: "#171A1F"
  slate-surface-variant-dark: "#22272E"
  slate-outline-dark: "#343B45"
  slate-divider-dark: "#262C34"
  slate-ink-dark: "#E6E9EE"
  slate-ink-muted-dark: "#9AA4B2"
  slate-canvas-light: "#F6F7F9"
  slate-surface-light: "#FFFFFF"
  slate-surface-variant-light: "#EBEEF2"
  slate-outline-light: "#C8CFD8"
  slate-divider-light: "#E1E5EB"
  slate-ink-light: "#14171A"
  slate-ink-muted-light: "#55606E"
  semantic-mint-dark: "#6EE7B7"
  semantic-mint-light: "#047857"
  semantic-amber-dark: "#FCD34D"
  semantic-amber-light: "#B45309"
  semantic-coral-dark: "#FCA5A5"
  semantic-coral-light: "#B91C1C"
typography:
  display:
    fontFamily: "Roboto, sans-serif"
    fontSize: "52sp"
    fontWeight: 600
    lineHeight: 1.08
    letterSpacing: "-0.02em"
    fontFeature: "tnum"
  headline:
    fontFamily: "Roboto, sans-serif"
    fontSize: "24sp"
    fontWeight: 600
    lineHeight: 1.25
    letterSpacing: "0em"
    fontFeature: "tnum"
  title:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: 1.35
    letterSpacing: "0.01em"
  body:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: 1.45
    letterSpacing: "0.01em"
  label:
    fontFamily: "Roboto, sans-serif"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: 1.3
    letterSpacing: "0.02em"
  identifier-mono:
    fontFamily: "monospace"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: 1.35
    letterSpacing: "0em"
rounded:
  xs: "4dp"
  sm: "6dp"
  md: "12dp"
  lg: "16dp"
  xl: "20dp"
  hero: "24dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "20dp"
components:
  tonal-group:
    backgroundColor: "{colors.slate-surface-dark}"
    textColor: "{colors.slate-ink-dark}"
    rounded: "{rounded.lg}"
    padding: "6dp 16dp"
  hero-card:
    backgroundColor: "{colors.slate-surface-dark}"
    textColor: "{colors.slate-ink-dark}"
    rounded: "{rounded.hero}"
    padding: "20dp"
  button-primary:
    backgroundColor: "{colors.technical-blue-dark}"
    textColor: "#0A2540"
    rounded: "{rounded.md}"
    height: "52dp"
  button-tonal:
    backgroundColor: "{colors.slate-surface-variant-dark}"
    textColor: "{colors.slate-ink-dark}"
    rounded: "{rounded.md}"
    height: "52dp"
  state-tag:
    backgroundColor: "{colors.technical-blue-container-dark}"
    textColor: "{colors.on-technical-blue-container-dark}"
    rounded: "{rounded.sm}"
    padding: "3dp 8dp"
---

# Design System: YourSpec

## Overview
**Creative North Star: "The Quiet Instrument"**

YourSpec is designed like a calibrated laboratory instrument you can carry in your pocket: calm, legible, and free of decorative noise. Every surface serves real hardware telemetry rather than competing for attention, allowing live metrics—CPU clocks, memory pressure, battery current, thermal load—to stand out naturally against quiet neutral slate planes.

The system deliberately rejects neon cyber-telemetry aesthetics: no glowing borders, no dark-blue glassmorphism gradients, no eyebrow/kicker labels stacked above headings, no rainbow icon boxes, and no decorative ring gauges. Hierarchy comes from proportion, whitespace, tabular numerals, and a single restrained accent that gracefully yields to Material You Dynamic Color when enabled.

**Key Characteristics:**
- Flat Material 3 tonal hierarchy with zero hard drop shadows.
- One calm primary accent (**Technical Blue**) that adapts automatically to Dynamic Color on Android 12+.
- Semantic status colors (**Mint**, **Amber**, **Coral**) reserved strictly for real system conditions.
- Tabular numerals (`tnum`) on every live numeric readout; monospace restricted solely to raw technical identifiers.
- Native Android Material 3 navigation, touch targets (`≥ 48dp`), and system-scaled typography (`sp`).

## Colors
A restrained neutral-slate base paired with one calm blue accent and strict semantic-only status tones. Both Dark and Light themes are first-class color schemes in `Theme.kt`, and Android 12+ users may enable Material You Dynamic Color (`dynamicDarkColorScheme` / `dynamicLightColorScheme`).

### Primary
- **Technical Blue (Dark)** (`#93C5FD`): Primary interactive accent, active charts, usage meters, and section headers on dark slate surfaces.
- **Technical Blue (Light)** (`#1E4E8C`): High-contrast primary accent for light mode.
- **Technical Blue Container (Dark / Light)** (`#172D4A` / `#DCE8F8`): Subtle tonal backing for `StateTag` pills, active indicators, and featured navigation banners (e.g., Battery Monitor).

### Neutral
- **Slate Canvas (Dark / Light)** (`#111316` / `#F6F7F9`): Edge-to-edge screen background behind tonal cards.
- **Slate Surface (Dark / Light)** (`#171A1F` / `#FFFFFF`): Primary card and `TonalGroup` surface with `tonalElevation = 1.dp`.
- **Slate Surface Variant (Dark / Light)** (`#22272E` / `#EBEEF2`): Progress tracks, nested telemetry mini-tiles, and chart backgrounds.
- **Slate Outline / Divider (Dark / Light)** (`#343B45` & `#262C34` / `#C8CFD8` & `#E1E5EB`): Hairline `0.5.dp` row separators and crisp chart/capsule strokes.
- **Slate Ink / Muted Ink (Dark / Light)** (`#E6E9EE` & `#9AA4B2` / `#14171A` & `#55606E`): Primary values and secondary labels.

### Semantic State Only
- **Semantic Mint (Dark / Light)** (`#6EE7B7` / `#047857`): Positive health or active healthy status (`Good`, verified checks).
- **Semantic Amber (Dark / Light)** (`#FCD34D` / `#B45309`): Mild warning states only.
- **Semantic Coral (Dark / Light)** (`#FCA5A5` / `#B91C1C`): Real alerts only (battery temperature `≥ 40°C`, charge level `≤ 15–20%`, failed checks).

### Named Rules
**The Accent Unity Rule.** Live gauges, charts, and interactive highlights inherit `MaterialTheme.colorScheme.primary` so enabling Material You Dynamic Color re-themes the entire instrument harmoniously.
**The Semantic Honesty Rule.** Semantic Mint, Amber, and Coral never decorate neutral icons or cards; they appear exclusively when reporting a real state or threshold warning.

## Typography
**Display / Body / Label Fonts:** Android system **Roboto** (via Material 3 default type scale in `sp`), paired with system **Monospace** strictly for raw machine identifiers.

### Hierarchy
- **Display** (SemiBold, `52sp`, `-0.02em`, `tnum`): Oversized hero readings such as live Battery percentage.
- **Headline** (SemiBold, `24sp`–`28sp`, `tnum`): Commercial device names, RAM/Storage percentages, and peak CPU frequency callouts.
- **Title** (SemiBold, `16sp`, `0.01em`): Card titles, section headers, and navigation banners.
- **Body** (Regular/Medium, `14sp`, `1.45` line-height): Key/value specification labels and numeric values (`tnum` on values).
- **Label** (Medium, `12sp`, `0.02em`): Chart axis/summary labels, `StateTag` text, and bottom navigation labels.
- **Identifier Mono** (Medium, `12sp`, `monospace`): Strictly for kernel versions, package names, IP addresses, build IDs, and codec identifiers.

### Named Rules
**The Value-Over-Label Rule.** Numeric telemetry values must always outsize or outweigh their captions so live readings scan before labels.

## Layout
- **Single-column mobile rhythm:** `LazyColumn` with `16.dp` horizontal outer padding and `16.dp` vertical spacing between hero/feature cards (`8.dp` on dense specification lists).
- **8-point spacing grid:** Spacing increments stay aligned to `4dp`, `8dp`, `12dp`, `16dp`, and `20dp`.
- **Two-column compact pairs:** Quick vitals (`RAM` / `Storage`) and capacity specs use equal-weight `Row` pairs (`12.dp` or `16.dp` gap) to keep primary vitals visible above the fold.
- **Thumb-zone primary actions:** Export actions (`Share report`, `Export JSON`) sit at the bottom of the Dashboard in full-width `52.dp` buttons.

## Elevation & Depth
YourSpec uses **flat tonal layering** with **no hard drop shadows** and no glowing borders. Depth is communicated strictly through surface value shifts between the Slate Canvas, elevated Slate Surface cards (`tonalElevation = 1.dp`), and inset Slate Surface Variant tracks/tiles.

### Named Rules
**The Hairline Rule.** Separate rows inside a `TonalGroup` with a single `0.5.dp` `HorizontalDivider` using `outlineVariant`; never nest bordered boxes inside cards.

## Shapes
Generous, consistent Material 3 rounded rectangles soften technical density without feeling playful:
- **Hero & primary feature cards:** Large rounded corners (`24.dp` radius on Dashboard Hero and Battery feature cards).
- **Secondary feature tiles & banners:** `20.dp` radius (RAM/Storage vitals, CPU frequency graph card, Battery Monitor banner).
- **Standard spec groups:** `16.dp` radius (`TonalGroup`, `SectionCard`).
- **Buttons & inset mini-tiles:** `12.dp`–`14.dp` radius (primary/tonal actions, brand badge, telemetry chips).
- **State tags & progress bars:** `6.dp` radius for `StateTag`; `3.dp`–`4.dp` rounded pill ends for horizontal progress bars and CPU core bars.

## Components
- **TopAppBar & NavigationBar:** Clean Material 3 top bar showing the screen title (no version pills or floating badges) and a 5-destination bottom `NavigationBar` (`Dashboard`, `Hardware`, `System`, `Battery`, `More`) on top-level screens; back arrow (`ArrowBack`) on nested routes.
- **TonalGroup & SectionHeader:** Grouped specification card (`surface`, `tonalElevation = 1.dp`, `16.dp` radius, `6dp 16dp` padding) headed by a `titleSmall` label in `primary` with optional right-aligned `tnum` trailing metadata.
- **DataRow:** Scannable key/value row (`0.42f` label / `0.58f` right-aligned value, `11.dp` vertical padding) with `0.5.dp` divider and optional `monospace` flag strictly for identifiers.
- **UsageMeter:** Label + `tnum` primary value, `6.dp` rounded `LinearProgressIndicator` on `surfaceVariant`, and optional secondary caption.
- **StateTag:** Compact tonal pill (`6.dp` radius, `3dp 8dp` padding, `labelSmall` `tnum`) used strictly for real binary or categorical states (`Charging`, `Discharging`, `82% health`).
- **Primary & Tonal Buttons:** `52.dp` height, `14.dp` radius, leading `18.dp` icon + concise action label (`Share report`, `Export JSON`).
- **Signature — Live CPU Frequency Graph Card:** Combines a peak `tnum` readout, a 32-sample smooth cubic Bezier rolling area/line `Canvas` chart (horizontal reference grid, soft vertical accent fade, live dot marker), and a compact per-core vertical bar chart (`C0`–`C7`).
- **Signature — Animated Liquid Battery Cell & Capacity Blueprint Bar:** Vertical rounded capsule with dual-phase animated sine-wave liquid fill (faster cadence + bolt icon when charging), paired with a smooth cubic Bezier `Current` sparkline (`Min`/`Avg`/`Max`) and a segmented `now` / `full` / hatched-wear `design` bar rendered in cohesive accent tones.

## Do's and Don'ts
### Do:
- **Do** use Material 3 color roles (`primary`, `surface`, `surfaceVariant`, `outlineVariant`, `error`) so light/dark themes and Dynamic Color stay accurate.
- **Do** apply `fontFeatureSettings = "tnum"` on every numeric metric, counter, clock speed, and percentage.
- **Do** keep interactive controls at least `48.dp` tall/wide (`52.dp` for primary action buttons).
- **Do** label unavailable or Android-restricted telemetry honestly as `N/A` or `Restricted`.
- **Do** animate live bar and wave transitions smoothly using `animateFloatAsState` / `rememberInfiniteTransition`.

### Don't:
- **Don't** add glowing neon borders, outer drop shadows, or cyber-telemetry gradients.
- **Don't** place uppercase eyebrow/kicker labels above headings.
- **Don't** nest bordered cards inside other bordered cards or use `HorizontalDivider` thicker than `0.5.dp` inside spec lists.
- **Don't** use `FontFamily.Monospace` for prose labels, headings, or ordinary numeric stats.
- **Don't** use semantic Mint, Amber, or Coral colors purely for decoration or multi-colored icon avatars.
