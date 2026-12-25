# Calendar M3

A modern **Material 3 Expressive** monthly calendar home screen widget for Android 12+ (API 31+), inspired by the classic *Month: Calendar Widget* and rebuilt from scratch with **Jetpack Glance**, **Jetpack Compose**, and pure **Material You Dynamic Color**.

- **Zero ads. Zero analytics. Zero trackers.**
- **No `INTERNET` permission** — your calendar events and contacts physically cannot leave your device.
- **Languages:** English (`en`) & Ukrainian (`uk`) with instant in-app switching.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/home_widget.png" width="19%" alt="Home screen 4x4 widget" />
  <img src="docs/screenshots/04_agenda_popup.png" width="19%" alt="Day Agenda Popup" />
  <img src="docs/screenshots/05_month_picker.png" width="19%" alt="Month & Year Switcher Popup" />
  <img src="docs/screenshots/themes_gallery.png" width="19%" alt="Widget Themes Gallery" />
  <img src="docs/screenshots/03_settings.png" width="19%" alt="Settings & Made in Ukraine" />
</p>

---

## Features

- **Clean 4×4+ Monthly Grid (No Clutter, No Arrows)**
  - Clean header with menu (`☰`), month title, and add-event (`+`) button — zero navigation arrows cluttering the widget.
  - Minimum size locked to **4×4** (freely resizable wider/taller: 4×4, 4×5, 5×5, etc.) so every date, indicator, and Today marker stays balanced and unclipped.
  - Tap the **month title** to open a translucent M3 Month/Year switcher popup and jump to any month or snap back to Today in one tap.
- **6 Dynamic Material You Themes**
  - **Month Classic M3** — signature tonal header band & overlapping circular `+` FAB in Dynamic Color.
  - **M3 Expressive** — unified card with expressive **Wave/Cookie** `+` FAB matching Pixel widgets.
  - **Surface Minimal**, **Translucent Glass** (adjustable background opacity), **AMOLED Contrast**, and **Tonal Accent**.
- **Events, Birthdays & Indicators**
  - Reads all synced calendars (`CalendarContract`) with per-widget calendar filtering grouped by account.
  - Optional Contacts birthdays integration (`READ_CONTACTS`) with automatic age calculation and a miniature **gift icon (🎁)** right under birthday dates.
  - Customizable **Today marker shape** (Circle, Squircle, Wave/Cookie), **indicator style** (Dots or Bars), **indicator color mode** (Original calendar colors or Material You), weekend highlighting, ISO week numbers, adjacent-month indicators, and optional lunar day display.
- **Independent Per-Widget Configuration**
  - Place as many widgets on your home screen as you like — each widget gets its own independent configuration section (theme, opacity, calendars, custom section label, first day of week, tap behavior).
  - Tapping `☰` on any widget opens the app directly to that widget's settings.
- **Translucent Day Agenda Popup**
  - Tap any day on the widget to view all events & birthdays for that date in a floating M3 Expressive popup over your home screen — step between days, open an event in your calendar app, or tap **Add event** pre-filled for that date.
- **Automatic Sync**
  - Reacts automatically to system calendar updates via WorkManager `ContentUriTrigger` and rolls over Today cleanly at midnight.

---

## Privacy & Permissions

Calendar M3 does **not** declare `android.permission.INTERNET` in its [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml). All data stays strictly on your device.

| Permission | Purpose | Required? |
|---|---|---|
| `READ_CALENDAR` | Read your synced Google & device calendar events | Yes |
| `READ_CONTACTS` | Display friends' birthdays with gift badge & age | Optional |
| `RECEIVE_BOOT_COMPLETED` | Reschedule midnight rollover & calendar sync after reboot | Automatic |

---

## Installation

1. Download the latest signed `app-release.apk` from [**GitHub Releases**](https://github.com/kirdeleg/calendar-widget-m3/releases/latest).
2. Install the APK on your Android 12+ device.
3. Open **Calendar M3**, grant Calendar access (and optionally Contacts for birthdays), customize your theme, and tap **Add 4×4** (or add **Month Calendar M3** from your launcher's widget picker).

> Tip: Works seamlessly with [Obtainium](https://github.com/ImranR98/Obtainium) for automatic updates directly from GitHub Releases.

---

## Building from Source

Requirements: **JDK 17**, **Android SDK (API 36)**, Gradle wrapper included.

```bash
git clone https://github.com/kirdeleg/calendar-widget-m3.git
cd calendar-widget-m3
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

For local release builds, configure your own keystore in `local.properties` (excluded from Git):

```properties
signing.storeFile=/path/to/release.jks
signing.storePassword=...
signing.keyAlias=...
signing.keyPassword=...
```

---

## Made in Ukraine 🇺🇦

This widget was created in Ukraine during Russian missile and drone bombings.
It is completely free and has no ads or trackers. If you enjoy using it, please consider supporting Ukraine:

- **UNITED24** (official fundraising platform of Ukraine): https://u24.gov.ua/donate
- **Come Back Alive** (largest Ukrainian defense & humanitarian charity): https://savelife.in.ua/en/donate-en/

---

## License

**All Rights Reserved (Source-Available)** — see [`LICENSE`](LICENSE) for full terms.
The source code is published for transparency, security auditing, and personal builds only. Redistribution of modified or rebranded builds is not permitted without written permission.
