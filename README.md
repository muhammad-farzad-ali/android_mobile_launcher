# Still

A quiet Android launcher built for focus. One clock, up to four fixed essentials, an alphabetical app drawer, and a few optional tools that stay out of the way. No feed, no badges, no suggested apps, no accounts.

Built for Android 13 (One UI 5.1-friendly) with Kotlin and Jetpack Compose. Minimum Android version is 8.0.

**Still 1.3** lets you add and remove both world clocks and weather cities. It keeps the **World** screen (defaults: Berlin, Islamabad and Brisbane; weather for Sialkot and Weimar), One Next Step, Brain dump, guided Essentials setup, Bare home, calm focus timer, and named themes (Tokyo Night, Catppuccin, Dracula). **Ink monochrome remains the default.**

<p align="center">
  <img src="docs/screenshots/home.png" width="255" alt="Still home screen: clock, One Next Step card, four pinned apps, Focus, World and Apps buttons" />
  &nbsp;
  <img src="docs/screenshots/drawer.png" width="255" alt="Still app drawer with search, Brain dump and Settings buttons" />
  &nbsp;
  <img src="docs/screenshots/settings.png" width="255" alt="Still settings: default home, Essentials, Bare home, quiet tools and paused apps" />
</p>

## Install

The ready-to-install APK is:

**`dist/Still-1.3.0.apk`**

It is a debug-signed, personal-sideload build (not a Play Store release).

SHA-256: `b680b670cbbef1e378b5467b933773affaaab043a8c0d024d416a24263d023bf` (also saved in `dist/Still-1.3.0.apk.sha256`).

**From your phone**

1. Transfer `Still-1.3.0.apk` to the phone.
2. Open it in Files and allow "Install unknown apps" for Files when prompted.
3. Install, then open Still. Updating over 1.0, 1.1 or 1.2 keeps pins, paused apps, theme and other settings.

**With ADB**

```bash
adb install -r dist/Still-1.3.0.apk
```

If a future build is signed with a different key, uninstall the old Still first. To remove Still, first change your default home app back to One UI Home in system settings.

## First setup

On a fresh install, Still opens with a one-time picker:

1. Pick up to four apps for your home screen. Selection order becomes home order, so the first app picked lands in the first fixed spot.
2. Tap **Pin 4 apps** (or **Start with empty home**), or **Skip for now** / Back to decide later.
3. Tap **Set default** on the preview banner, choose **Still**, then **Always / Set as default**.

Upgrades from 1.0 already have stored preferences, so they skip first-run setup and go straight to the home screen.

<p align="center">
  <img src="docs/screenshots/setup.png" width="255" alt="Still first setup: pick up to four apps with four selected" />
</p>

On One UI 5.1, if the default-home prompt does not appear or the wording differs, open **Settings → Apps → Choose default apps → Home app → Still** (Samsung's wording can vary slightly by build). Still falls back to the system Home-app settings page if its role prompt cannot open.

Pressing **Home** from any app returns to Still, and pressing **Back** at the home screen does nothing—Still stays put.

## Using Still

- **Home:** date, a large clock, an optional **Next** card when One Next Step is set, an optional active focus strip, up to four pinned apps, and three quiet pills: **Focus**, **World** and **Apps**. Swipe up on empty home space or tap **Apps** to open the drawer.
- **App drawer:** stable alphabetical order, no reordering by usage. Search opens the keyboard only when you tap the search field. The top right has **Brain dump** (note icon) and **Settings** (sliders icon).
- **Pin:** long-press an app → **Pin to home** (four maximum). Long-press a home tile to unpin it. Or use **Settings → Essentials → Edit** to choose the four in one place.
- **Pause:** long-press an app → **Pause app** → confirm. It disappears from the drawer and leaves the home screen. Restore it in **Settings → Paused apps → Restore**, then confirm.
- **Back:** Brain dump → Settings → drawer → home. Pressing **Home** from anywhere jumps straight home and clears any open drawer, sheet or dialog.

### One Next Step

A single optional line for the one thing that matters next. It is not a task list.

- Set it from **Settings → Quiet tools → One Next Step**, or tap the **Next** card on home to edit it.
- Up to 120 characters, shown on home over at most two lines. No dates, counts, overdue states, reminders or badges.
- **Clear next step** removes it from home. Home stays clean until you set another.
- While a focus block is active, the Next card steps aside because the focus strip already shows the task.

### Focus block

A calm, silent timer for one small step.

- Tap **Focus** on home, optionally add a task (prefilled from One Next Step), choose **10**, **25** or **45 minutes**, then **Start**.
- During a block, home shows a focus strip with the task, whole minutes remaining and a thin progress line. **Focus** is replaced by the strip; only **Apps** remains at the bottom. **End** stops the block early.
- Remaining time is rounded up to whole minutes—there are no ticking seconds, scores, streaks or history. The progress line is the only continuous movement.
- When time is up, a **Focus complete** note offers **Done** or **Add 5 more minutes** (a fresh five-minute block with the same task).
- Nothing is blocked or closed. The timer keeps wall-clock time while you use other apps, but it is intentionally silent: no sound, vibration, alarm or notification. If you leave Still, the completion note waits for you when you return.
- An active block survives rotation and app restarts. If it ended while Still was not running, the completion note appears on the next launch within six hours; older expired blocks are discarded quietly.

### Brain dump

A quick place to put a thought down so it stops circling.

- Tap the **note icon** at the top of the app drawer, or **+** on the Brain dump screen, to open the capture sheet. The keyboard is ready immediately.
- **Save thought** stores it locally. It never appears on home, never gets a badge or count there, and never becomes a reminder.
- View saved thoughts through **Settings → Quiet tools → Brain dump → View**, or the **Saved thoughts (N)** link inside the capture sheet.
- Thoughts are listed newest first with a timestamp and two quiet actions: **Share** (Android's share sheet) and **Delete** (asks for confirmation). Maximum 1000 characters per thought; no limit on the number of thoughts.

### Bare home

**Settings → Home → Bare home** hides pinned apps and the Next card. The clock, date, **Focus** and **Apps** stay. An active focus strip still shows while a block is running, since you started it deliberately.

### Essentials

**Settings → Home → Essentials → Edit** opens the same four-app picker used at first setup, pre-selected with your current pins. Unselect one to swap, or save with none selected to clear home. Paused apps are left out of the picker until restored.

### Appearance

Six themes, all with neutral body text and one accent colour for high-emphasis controls (primary button, selected segment, switch, focus progress, pinned bookmark, selection check):

- **Ink** — near-black monochrome; the default.
- **Paper** — warm off-white monochrome.
- **Tokyo Night** — deep navy `#1A1B26` with a soft blue accent `#7AA2F7`.
- **Catppuccin** (Mocha) — dark violet `#1E1E2E` with a mauve accent `#CBA6F7`.
- **Dracula** — charcoal `#282A36` with a purple accent `#BD93F9`.
- **System** — follows Android's dark theme, using Ink or Paper.

The chooser shows a small swatch for each theme. At system font scale 1.5× and above it switches to one column so every theme name stays readable.

**Icons** are monochrome by default in every theme. On Android 13, apps that provide a monochrome adaptive-icon layer (most Google apps and many Samsung/third-party apps) are tinted to match the theme text colour. Other apps are desaturated. **Original** icons are an optional accessibility escape hatch if colour is needed to recognise an app.

<p align="center">
  <img src="docs/screenshots/theme-tokyo-night.png" width="200" alt="Tokyo Night home screen" />
  &nbsp;
  <img src="docs/screenshots/theme-catppuccin.png" width="200" alt="Catppuccin home screen" />
  &nbsp;
  <img src="docs/screenshots/theme-dracula.png" width="200" alt="Dracula home screen" />
  &nbsp;
  <img src="docs/screenshots/themes.png" width="200" alt="Theme chooser in Still settings" />
</p>


### World: time zones and weather

Tap **World** on home (the sun icon) to open a single calm screen; Back returns home. The home screen itself stays uncluttered.

- **Time zones:** each row shows the city and country, local time (12- or 24-hour following Android's setting), local date, and a Today / Tomorrow / Yesterday label relative to the phone's date. Daylight saving is handled by the time-zone rules (for example Berlin CET/CEST), and the clocks refresh at each minute boundary. The defaults are Berlin, Islamabad and Brisbane.
- **Add a time zone:** tap **+** beside **Time zones** to open the searchable picker. It offers a curated set of major world cities with country names plus every other IANA time zone (for example `Europe/Paris` or `Asia/Ust-Nera`), each with its current time. Search by city, country or zone id. Zones already on World are hidden, so the same zone cannot be added twice.
- **Remove a time zone:** tap the **×** at the right of a clock row. Removing all clocks leaves a quiet "No time zones yet" card; add one again from the same picker.
- **Weather:** each card shows current temperature in °C, a condition label with a small monochrome weather glyph, today's high and low, and when the reading was last updated. Defaults are Sialkot (Pakistan · Punjab) and Weimar (Germany · Thuringia).
- **Add a weather city:** tap **+** beside **Weather**, type a city name, then **Search** (or the keyboard's search key). Results come from Open-Meteo's geocoding API and show region and country so repeated names can be told apart. Tap a result to add it; it is fetched immediately. Places already on World are marked **Added** and cannot be selected again.
- **Remove a weather city:** tap the **×** on its card. Its cached reading is removed too. Removing the last city leaves a quiet "No weather cities yet" card.
- **Data source:** [Open-Meteo](https://open-meteo.com/), with no API key and no account. Forecast requests contain only fixed coordinates for the cities on your list; geocoding requests contain only the city name you typed. Still does not request or send device location.
- **Caching and refresh:** readings are cached locally for 30 minutes. Opening World uses fresh cache when available; otherwise it fetches any missing or stale cities. **Refresh** always asks for new readings. If the network fails, saved readings remain visible with a quiet note ("Couldn't refresh weather. Showing saved data."); with no cache, the cards say "Not loaded" and the note explains that weather is unavailable. Tapping the attribution opens Open-Meteo in the browser.
- **Units:** temperatures are Celsius. Switching to Fahrenheit is not part of 1.3.

<p align="center">
  <img src="docs/screenshots/world.png" width="245" alt="Still World screen with editable clocks and weather cities" />
  &nbsp;
  <img src="docs/screenshots/add-time-zone.png" width="245" alt="Add time zone picker with search and current local times" />
  &nbsp;
  <img src="docs/screenshots/add-weather-city.png" width="245" alt="Add weather city search results with region and country" />
</p>

## Design choices for less distraction

- **Stable positions, not "most used" reshuffling.** Pins stay where you put them, and the drawer is always alphabetical.
- **Quiet tools are off home until used.** The Next card appears only when set. Focus is a strip only while running. Brain dump lives behind one icon in the drawer and never shows a badge.
- **No variable rewards.** No notification badges, unread counts, feeds, widgets, suggested apps or recent-apps row.
- **No guilt mechanics.** No streaks, scores, charts, overdue red, or failure states. Ending a focus block early is one tap and a plain "Focus ended." note.
- **Friction around hiding apps.** Pausing asks for confirmation, and restoring asks again. Neither is a one-tap toggle on the main screen.
- **Quiet visuals.** Generous spacing, one type family, short transitions, no decorative animation. Ink and Paper stay strictly grayscale; the named themes add one restrained accent.
- **Accessible defaults.** Large touch targets, high-contrast text, system font scaling (tested to 2.0×), screen-reader labels, and a home layout that adapts to landscape.

## Privacy and permissions

- **No runtime permissions.** Still never asks for location, notifications, alarms, vibration, microphone, usage stats, accessibility service, device admin, contacts or storage.
- **INTERNET** is the only normal permission in the manifest. It is used solely for HTTPS requests to Open-Meteo: `api.open-meteo.com` for weather when World is opened with missing/stale cache or when you tap **Refresh**, and `geocoding-api.open-meteo.com` only when you search for a city to add. Forecast requests contain only the fixed coordinates of your weather cities; geocoding requests contain only the text you typed in the city search. No location, account, device ID or launcher data is sent. As with any web request, Open-Meteo receives the connection's IP address.
- No other networking code, analytics, crash reporter or advertising library.
- The focus timer uses no notification, alarm or foreground service; it is deliberately silent outside Still.
- AndroidX adds one signature-level manifest permission, `com.still.launcher.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, to protect its own dynamically registered broadcast receivers. It is not a user permission.
- Launcher state stays in one local Preferences DataStore file: theme, icon style, pinned and paused apps, One Next Step, brain-dump thoughts, setup state, any active focus block, your world-clock list, your weather-city list, and the latest cached weather readings.
- Brain-dump thoughts are only shared when you explicitly tap **Share**.
- Android backup and device transfer are disabled. Uninstalling removes the data and the cached weather.

## What Still does not do

Still replaces the home screen, not Android itself.

- It cannot block or uninstall apps. A paused app is hidden from **Still's drawer only**; it can still be opened from notifications, recent apps, another launcher, or system settings.
- The focus timer is not an alarm. It does not ring, vibrate or post a notification while you are in another app. The completion note appears inside Still when you are there or when you come back. It does not hide apps during a block.
- Brain dump is not a notes app or to-do list: no folders, tags, search, reminders, sync or export beyond the system Share sheet.
- The notification shade, lock screen, recent-apps screen and status bar remain One UI.
- Weather is current conditions plus today's high/low only: no hourly forecast, radar, precipitation alerts or severe-weather warnings. Weather cities come from Open-Meteo's geocoding search; there is no manual latitude/longitude entry.
- World clocks and weather cities stay in the order you add them; drag-to-reorder is not included. Temperature units are Celsius only.
- No widgets, icon packs, work-profile apps, gesture shortcuts, notification badges, app suggestions, usage limits or AI assistant.
- Interface text is English and right-to-left layouts are not specifically tested. The primary user profile is supported; secondary/work profiles are not shown.

## Build and test

Requirements:

- JDK 17
- Android SDK Platform 35 and Build-Tools 35.0.0
- `local.properties` with `sdk.dir=/path/to/Android/Sdk` (already ignored by Git)

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Project layout:

```text
app/src/main/java/com/still/launcher/
  MainActivity.kt             single activity: HOME target + preview entry
  LauncherViewModel.kt        LauncherApps, RoleManager, focus timer and preferences actions
  data/                       models, DataStore repository, codecs, weather + geocoding service/parsers/cache
  model/                      pure list/pin, brain-dump, focus, clock, world-clock catalog and weather rules
  ui/                         Compose home, drawer, settings, setup, brain dump, World + add screens, sheets, theme, icons

app/src/test/java/...         67 JVM unit tests for the pure rules, catalogs, parsers and codecs
docs/screenshots/             screenshots from the Android 13 emulator
dist/                         installable APK
```

### Verification performed

- 67 unit tests pass (app arrangement, pins, Essentials selection, brain-dump rules and codec, focus timing/restore rules, clock/timestamp formatting, world-clock date labels and DST, time-zone catalog search/filtering, world-clock and weather-city codecs, duplicate-place detection, WMO weather mapping, Open-Meteo forecast + geocoding parsing, weather cache codec and request URLs).
- `lintDebug` passes with zero errors or warnings.
- Manually exercised on an Android 13 (API 33) emulator:
  - fresh install → first-run Essentials picker → pin four → home; skip/cancel and Essentials edit/cancel; upgrade from 1.0 with stored pins skipping setup and keeping data;
  - first-run role prompt, HOME role grant, Home/Back navigation, swipe-up and Apps-button drawer opening, search, launch-and-return;
  - pin limit, unpin, pause/confirm, restore/confirm;
  - One Next Step set, display on home, edit sheet, clear, and hiding while focus is active;
  - focus start (10/25/45), active strip, early End, completion note, Add 5 more minutes, process restart with an active block, and completion restored after process death and elapsed time;
  - brain dump capture with keyboard, save, list, Share chooser, Delete confirmation, empty state;
  - Bare home on/off;
  - World screen: live Berlin / Islamabad / Brisbane clocks, real Open-Meteo readings for Sialkot and Weimar, manual refresh, offline fallback with saved readings, offline no-cache error state, recovery after reconnecting, and the 2.0× stacked layout;
  - editable World: search and add Tokyo, remove Berlin, search Open-Meteo geocoding for Lahore, add it with immediate weather, remove Sialkot, confirm an already-added city is marked "Added" and disabled;
  - all six themes, Monochrome/Original icons, 12-hour and 24-hour clocks, landscape rotation, and system font scale up to 2.0×.
- Still 1.0 was installed on a Galaxy A32 running Android 13 / One UI 5.1. The 1.1 and 1.2 test passes used the Android 13 emulator, with each release installed over the previous one on the Galaxy A32. The 1.3 feature pass used the emulator and was installed over 1.2 on the Galaxy A32. Still uses the standard `RoleManager.ROLE_HOME`, `LauncherApps`, HTTPS and Compose APIs, and includes the settings-page fallback described above; expect Samsung's confirmation dialog wording to differ from the AOSP/Pixel dialog shown in tests.

## APK details

- Package: `com.still.launcher`
- Version: 1.3.0 (versionCode 4)
- Minimum Android: 8.0 (API 26)
- Tested on: Android 13 (API 33)
- Target SDK: 35
- Network: HTTPS requests to Open-Meteo only while World is open, refreshing, or searching for a weather city; cached readings otherwise
- Signing: debug key from the build machine, for personal sideloading only
