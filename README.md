# SOT Widget / Studio

Native Android home-screen usage dashboard and layer editor for Android 10 and later. No backend, internet permission, account, advertising, or root access.

## Install

Open Actions → Build Android APK → latest successful run → Artifacts → sot-widget-apk. Extract the ZIP, install app-debug.apk, and open SOT Studio. Grant usage access. Optionally enable SOT Widget home refresh in Android Accessibility settings. Sideloaded apps on newer Android versions may need **Allow restricted settings** in app info before accessibility can be enabled. Pin a widget from the app or long press the home screen → Widgets → SOT Widget. Edit the default or individual widget by selecting it in the app; tap Save / apply.

## Features

- Daily interactive screen time (not ambient display), unlock count, percentage of local calendar day, screen-on intervals across the day, hourly bars, ranked foreground apps, longest and average session, first unlock, last updated.
- Per-widget designs: layers, drag placement, dimensions, font, custom TTF/OTF, rotation, color, opacity, labels, alignment, primitive shapes, text, transparent canvas, presets and JSON copy/paste. Font files are local and must be imported separately when moving a design.
- Tap widget to refresh. Optional accessibility service sees window-state package names to detect launcher entry, refresh immediately and every 60 seconds while detected on home; stops its timer off home or on screen off. Android's 30-minute scheduled fallback can still run off home. No window contents or event text are read or stored.
- Android UsageStatsManager reconstructs today from recent events; no polling is required while using other apps. App time is an estimate of foreground activity while interactive and unlocked; split-screen, missing OEM events, and keyguard behavior can affect results. Unlock counts are keyguard-hidden events, not necessarily biometric unlocks. No historical archive yet.

## Build locally

Open in Android Studio or install JDK 17, Android SDK 35 and Gradle 8.9, then run `gradle :app:assembleDebug`. APK: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions builds debug APKs; Android may require uninstalling an earlier debug build if the signing key changes.

## Device testing

Grant usage access, place widget, use another app for two minutes, return home, verify the new interval and app ranking. Stay on home for one minute, lock/unlock, compare to Digital Wellbeing, resize and add a second widget. ColorOS may suspend optional home detection; test background management and restricted settings. Without accessibility, tap refresh or use the scheduled fallback.

## Stable APK updates (v0.2.4 onward)
Set repository Actions secret `SOT_SIGNING_BUNDLE` to the private signing bundle supplied to the owner. The workflow validates the pinned certificate and builds a signed release APK. Never commit the bundle or key. Keep a secure offline backup. Earlier debug builds used ephemeral keys and may require a one-time uninstall; export widget designs first. Later releases with the same certificate and increasing version codes install in place. Enable Usage Access and optional Home Refresh accessibility service after the migration. Home detection uses accessibility events plus a short foreground-event fallback while the phone is unlocked.

## v0.2.6: event-only home refresh
Reverts the foreground-service fallback in v0.2.5. No notification permission or foreground service. No recurring polling or scheduled widget updates. Enable Usage Access and Home Refresh accessibility service. Launcher transitions trigger a debounced refresh; unlock and transient system windows trigger a one-shot UsageStats foreground lookup. Tap remains a manual fallback. The editor reports the last successful home-entry update separately. Android/ColorOS can miss window transitions or stop accessibility; this is best-effort, not a launcher visibility API. Same release signing and higher versionCode enable in-place updates.

## v0.2.7: current time cursor and direct APK
The 24h timeline now has a high-contrast current-time crossbar, enabled by default for existing designs, with its own visibility toggle and thickness control. It uses the snapshot timestamp and updates on the existing home-entry/tap refresh; it does not introduce a timer. The timeline follows the device-local day boundaries. Signed APKs are published to GitHub Releases for direct downloading without an Actions artifact ZIP: https://github.com/bhargavkalita47/sot-widget/releases/latest
