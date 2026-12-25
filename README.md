# Tech Dose (by TechDoseEG)

A modular, multi-section Android app built for the **TechDoseEG** Facebook community (`https://www.facebook.com/TechDoseEG`), featuring **5 interactive, deeply customizable home-screen clock widgets**.

## What's New in v1.1.0

- **Interactive Tap Action (Open Any App)** — Choose what happens when you tap each clock widget:
  - **System Clock** (Alarms view)
  - **Tech Dose** app
  - **Pick Any Installed App** — searchable list with real app icons (`MAIN`/`LAUNCHER` query configured for Android 11+)
  - **Off** (disable tap)
- **Font Picker (all 5 styles)** — Switch between **Auto**, **Light**, **Bold**, **Mono**, **Serif**, and **Tall (Condensed)** using `RemoteViews`-safe nested `TextClock` layouts.
- **Card Style Picker (all 5 styles)** — Switch between **Auto**, **Dark**, **Light**, **Glass**, and **Clear** (transparent with readability shadows).
- **Fit & Alignment (all 5 styles)** — Control **Fit & Size** (**Compact**, **Normal**, **Large**, **Fill**) and **Alignment** (**Left**, **Center**, **Right**).
- **Accent Color** — Available on both **My Own Style** and **Nothing Style** (**Cyan**, **Mint**, **Gold**, **Violet**, **Rose**, **Red**).

## The 5 Clock Widget Styles

1. **Simple** — Clean minimalist digital clock with adaptive light/dark card.
2. **Nothing Style** — Matte black pill card, monospace spaced digits, uppercase date row, and customizable red/accent dot badge.
3. **Material You** — Expressive super-rounded container with pill date chip and **Android 12+ dynamic wallpaper colors**.
4. **iOS Style** — Translucent frosted glassmorphism card with date stacked above bold time and soft shadows.
5. **My Own Style** — Tech Dose signature widget with vertical accent bar, customizable tag (default: **`TECH DOSE`**), and full font/style/fit controls.

## Direct Downloads

- **Latest Release**: https://github.com/abdallahashraf412/TechDose/releases
- **v1.1.0 APK**: https://github.com/abdallahashraf412/TechDose/raw/main/releases/TechDose-v1.1.0.apk

## Build From Source

```bash
./gradlew assembleRelease
```
