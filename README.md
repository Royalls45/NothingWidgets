# Glyph Widgets

Android home screen widgets inspired by Nothing OS: three clock faces, weather, daily steps, two battery displays, screen time, timer, water counter, quotes, notes, world clocks, day progress, the next calendar event, active media controls, and quick links to Wi-Fi, Bluetooth, and display settings. The widgets use Android `RemoteViews` and Java; weather comes from Open-Meteo and needs an internet connection. No Nothing code, logo, or font assets are included.

## Build and install

1. Open this folder in Android Studio with JDK 17, Gradle 8.9, and Android SDK Platform 35 available, then sync the Gradle project.
2. Select a connected Android phone or emulator running Android 8.0 or newer and press **Run**.
3. Open **Glyph Widgets** and set a city. Grant calendar access, activity recognition for steps, Usage access for screen time, or notification-listener access for media controls only if you use those widget types.
4. Open **Glyph Widgets** and use **Добавить на главный экран** on a catalog card. The launcher asks for confirmation and then the app opens the editor for that widget instance. Otherwise, use the launcher widget picker as described in the app.

The digital, Metro, Orbit, battery and Life in Dots widgets declare Android's keyguard widget category. A lock-screen host is optional and manufacturer-dependent, so they appear there only on devices whose system provides that host. Other widgets stay on the home screen because they can show personal or detailed information.

Each placed widget keeps its own city, note, clock format, and accent color. Timer, water, and quote state is also stored per widget instance; removing the widget clears its saved instance data. App settings provide defaults for newly placed widgets. Red, white, and blue accents are available; custom widget colors are applied by supported Android versions, while older versions retain the built-in red accents in some controls.

The calendar widget reads the next event from the calendars enabled on the device. It asks for calendar permission only when the user taps the calendar permission button in the app; without access it shows a setup state.

The media widget reads the active media session and sends play, pause, previous, and next commands. Android requires the user to enable this app as a notification listener in system settings. If access is off or no player is active, the widget shows a setup or empty state.

The project targets Android 15 (API 35). This workspace does not include a Gradle wrapper or a prebuilt APK.

## Build the APK on GitHub

The workflow in `.github/workflows/android-apk.yml` builds a debug APK on every push and can also be started manually from the repository's **Actions** tab. After the run succeeds, open the run, find **Artifacts**, and download `glyph-widgets-debug-apk` (a ZIP containing `app-debug.apk`). The artifact is retained for 14 days.

## Data and refresh behavior

- The clock is an Android `TextClock`, so it ticks locally each minute without a network request.
- Weather is fetched for the city entered in settings using Open-Meteo's public geocoding and forecast endpoints.
- Steps use the phone's hardware step-counter sensor. The first reading establishes today's baseline; readings are refreshed when the widget updates or the app is opened.
- Battery percentage is read from Android's sticky battery status.
- Screen time sums foreground usage reported by Android after the user enables Usage access.
- Android may defer periodic widget updates to conserve battery. Opening the app refreshes available data; widget update schedules remain subject to Android's battery policy.
