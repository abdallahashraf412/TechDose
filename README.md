# Tech Dose (by TechDoseEG)

A modular, multi-section Android app built for the **TechDoseEG** Facebook community (`https://www.facebook.com/TechDoseEG`), launching with **5 distinct home-screen clock widgets**.

## Sections

- **Home** — Tech Dose brand hub featuring the active **Clock Widgets** section and roadmap cards for upcoming sections (*System & Battery*, *Quick Tools*, *Wallpapers & Setups*).
- **Clocks** — Live ticking gallery of all 5 clock widget styles with one-tap **Add** (pins to home screen) and **Customize** buttons.
- **More** — Active placed-widgets manager (tap any widget to edit), **Follow TechDoseEG on Facebook** button, manual install instructions, and app info.

## The 5 Clock Widget Styles

1. **Simple** — Clean minimalist digital clock with adaptive light/dark card (`values/` & `values-night/`).
2. **Nothing Style** — Matte black pill card, monospace spaced digits, uppercase date row, and signature Nothing red dot accent.
3. **Material You** — Expressive super-rounded container with pill date chip and **real Android 12+ dynamic wallpaper colors** (`values-v31/` & `values-night-v31/`).
4. **iOS Style** — Translucent frosted glassmorphism card with the date stacked above bold rounded time and soft readability shadows.
5. **My Own Style** — Tech Dose signature widget with vertical accent bar and customizable:
   - Card appearance (**Dark**, **Light**, **Clear**)
   - Accent color (**Cyan**, **Emerald**, **Amber**, **Violet**, **Rose**)
   - Custom signature tag (defaults to **`TECH DOSE`**)

All 5 widgets use Android's native `TextClock` (zero background polling, battery-friendly), support **Auto / 12h / 24h** formats, optional **date** & **seconds**, responsive font scaling when resized, Android 12+ reconfiguration (`widgetFeatures="reconfigurable"`), and tap-to-open system Clock alarms.

## Architecture

Each of the 5 styles is registered as its own `AppWidgetProvider` so all 5 appear side-by-side inside the Android widget picker, while sharing a single base class and configuration flow:

- `app/src/main/java/com/techdoseeg/app/data/WidgetModels.kt` — `WidgetStyle`, `TimeFormat`, `CustomSurface`, `CustomAccent`, `WidgetConfig`, `WidgetPrefs`
- `app/src/main/java/com/techdoseeg/app/widgets/BaseClockWidgetProvider.kt` — Shared `RemoteViews` rendering, responsive sizing, click intents
- `app/src/main/java/com/techdoseeg/app/widgets/ClockWidgetProviders.kt` — 5 concrete providers (`Simple`, `Nothing`, `MaterialYou`, `Ios`, `Custom`)
- `app/src/main/java/com/techdoseeg/app/ui/WidgetPreviewHelper.kt` — Inflates real widget layouts for live in-app previews
- `app/src/main/java/com/techdoseeg/app/MainActivity.kt` — 3-tab hub (`Home`, `Clocks`, `More`)
- `app/src/main/java/com/techdoseeg/app/WidgetConfigActivity.kt` — Per-widget & default style configurator

## Build & Install

```bash
./gradlew assembleDebug
```

Output APK:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install to a connected device or emulator:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
