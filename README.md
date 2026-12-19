# Still

A quiet, monochrome Android launcher built for focus. One clock, a few fixed essentials, and an alphabetical app drawer. No feed, no badges, no suggested apps, no accounts.

Built for Android 13 (One UI 5.1-friendly) with Kotlin and Jetpack Compose. Minimum Android version is 8.0.

<p align="center">
  <img src="docs/screenshots/home.png" width="260" alt="Still home screen with clock and four pinned apps" />
  &nbsp;
  <img src="docs/screenshots/drawer.png" width="260" alt="Still app drawer with search" />
  &nbsp;
  <img src="docs/screenshots/settings.png" width="260" alt="Still settings" />
</p>

## Install

The ready-to-install APK is:

**`dist/Still-1.0.0.apk`**

It is a debug-signed, personal-sideload build (not a Play Store release).

SHA-256: `7ea04accfe2fc0ce22bcb1c2b446baa863d0c2b199c9018ffc0dcbdafe979273` (also saved in `dist/Still-1.0.0.apk.sha256`).

**From your phone**

1. Transfer `Still-1.0.0.apk` to the phone.
2. Open it in Files and allow "Install unknown apps" for Files when prompted.
3. Install, then open Still.

**With ADB**

```bash
adb install -r dist/Still-1.0.0.apk
```

If a future build is signed with a different key, uninstall the old Still first. To remove Still, first change your default home app back to One UI Home in system settings.

## Make Still your home screen

The first time you open Still, it shows a small preview banner.

1. Tap **Set default** (on the home banner or in Settings).
2. Choose **Still** in Android's home-app prompt, then confirm with **Always** / **Set as default**.
3. Press the Home button. Still opens with no banner.

On One UI 5.1, if the prompt does not appear or the wording differs, open **Settings → Apps → Choose default apps → Home app → Still** (Samsung's wording can vary slightly by build). Still also falls back to the system Home-app settings page if its role prompt cannot open.

Pressing **Home** from any app returns to Still, and pressing **Back** at the home screen does nothing—Still stays put.

## Using Still

- **Home:** date, a large clock, up to four pinned apps in fixed positions, and one **Apps** button. Swipe up on empty home space or tap **Apps** to open the drawer.
- **App drawer:** stable alphabetical order, no reordering by usage. Search opens the keyboard only when you tap the search field.
- **Pin:** long-press an app → **Pin to home**. Four pins maximum. Long-press a home tile to unpin it.
- **Pause:** long-press an app → **Pause app** → confirm. It disappears from the drawer and leaves the home screen. To bring it back, open the drawer's sliders icon → **Paused apps** → **Restore**, then confirm.
- **Settings:** the sliders icon at the top right of the drawer. Manage default-home status, pinned apps, paused apps, theme and icon style.
- **Back:** Settings → drawer → home. Pressing **Home** from anywhere jumps straight home and clears any open drawer, sheet, or dialog.

### Appearance

- **Ink** — near-black monochrome; the default.
- **Paper** — warm off-white monochrome.
- **System** — follows Android's dark theme, still grayscale.

No mode adds an accent colour. The selected control is simply inverted ink.

**Icons** are monochrome by default. On Android 13, apps that provide a monochrome adaptive-icon layer (most Google apps and many Samsung/third-party apps) are tinted to match the theme. Other apps are desaturated. **Original** icons are an optional accessibility escape hatch if colour is needed to recognise an app.

## Design choices for less distraction

- **Stable positions, not "most used" reshuffling.** Pins stay where you put them, and the drawer is always alphabetical.
- **One obvious next action per screen.** The home screen has no grids of options; the drawer has one search field and a list.
- **No variable rewards.** No notification badges, unread counts, feeds, widgets, suggested apps or recent-apps row.
- **Friction around hiding apps.** Pausing asks for confirmation, and restoring asks again. Neither is a one-tap toggle on the main screen.
- **Quiet visuals.** Strict grayscale, one type family, generous spacing, short transitions, no decorative animation.
- **Accessible defaults.** Large touch targets, high-contrast text, system font scaling, screen-reader labels, and a home layout that adapts to landscape and large fonts.

## Privacy and permissions

- **No user-granted permissions.** No internet, notification access, usage stats, accessibility service, device admin, contacts, storage or location.
- No INTERNET permission in the manifest. There is no networking code, no analytics, no crash reporter and no advertising library.
- AndroidX adds one signature-level manifest permission, `com.still.launcher.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, to protect its own dynamically registered broadcast receivers. It is not a user permission.
- All state stays in one local Preferences DataStore file: theme, icon style, pinned apps and paused apps.
- Android backup and device transfer are disabled. Uninstalling removes the data.

## What Still does not do

Still replaces the home screen, not Android itself.

- It cannot block or uninstall apps. A paused app is hidden from **Still's drawer only**; it can still be opened from notifications, recent apps, another launcher, or system settings.
- The notification shade, lock screen, recent-apps screen and status bar remain One UI.
- No widgets, icon packs, work-profile apps, gesture shortcuts, notification badges, or app suggestions.
- No per-app usage limits, focus timer, notes or to-do list. Version 1.0 is deliberately only the launcher.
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
  LauncherViewModel.kt        LauncherApps, RoleManager and preference actions
  data/                       models, DataStore repository
  model/                      pure sync/search/pin/pause rules and clock formatting
  ui/                         Compose home, drawer, settings, sheets, theme, icons

app/src/test/java/...         15 JVM unit tests for the pure rules
docs/screenshots/             screenshots from the Android 13 emulator
dist/                         installable APK
```

### Verification performed

- 15 unit tests pass.
- `lintDebug` passes with zero errors or warnings.
- Manually exercised on an Android 13 (API 33) emulator: first-run role prompt, HOME role grant, Home/Back navigation, swipe-up and Apps-button drawer opening, search, launch-and-return, pinning four apps and hitting the four-pin limit, unpinning, pause/confirm, restore/confirm, Ink/Paper and System theme switching, Monochrome/Original icons, 12-hour and 24-hour clocks, landscape rotation, and system font scale up to 2.0×.
- A physical One UI 5.1 device was not available in the build environment. Still uses the standard `RoleManager.ROLE_HOME`, `LauncherApps` and Compose APIs, and includes the settings-page fallback described above; expect Samsung's confirmation dialog wording to differ from the AOSP/Pixel dialog shown in tests.

## APK details

- Package: `com.still.launcher`
- Version: 1.0.0 (versionCode 1)
- Minimum Android: 8.0 (API 26)
- Tested on: Android 13 (API 33)
- Target SDK: 35
- Signing: debug key from the build machine, for personal sideloading only
