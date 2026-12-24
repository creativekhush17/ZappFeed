# ZappFeed — Block Reels, Get Life

ZappFeed is a **100% local, privacy-first Android digital wellbeing browser** built with Kotlin and Jetpack Compose. It lets you stay connected to people you follow on Instagram, YouTube, Snapchat, and X inside a filtered embedded `WebView` — **without `AccessibilityService`, VPN, or root permissions**.

## Key Features

- **Followed-Only Instagram Home Feed + Stories**
  - Keeps Stories and posts from accounts you follow intact.
  - Filters Sponsored Ads, Reels carousels, Suggested posts, and Follow suggestions at both the API JSON layer (`window.fetch` + `XMLHttpRequest` with pagination cursors preserved) and DOM layer (supporting both `<article>` and `div`-based mobile web cards).
  - Displays a clean **“You’re all caught up”** ZappFeed card at the end of followed posts instead of a blank screen, with quick **Following Feed** and **Refresh** actions.
- **Scroll-Locked Friend-Sent Reels (DM & Story)**
  - Opening a single Reel sent by a friend in a DM or Story is allowed (unless Strict Block DM & Story Reels is enabled).
  - Attempting to scroll, swipe, press keys, or auto-advance triggers a **pure-black “Reels Are Blocked By ZappFeed”** overlay, pauses all video playback, and returns straight back to your chat (automatically after 2s or immediately via button/Back).
- **YouTube, Snapchat & X Filtering**
  - Event-driven rAF-batched `MutationObserver` (zero `350ms` polling).
  - YouTube Shorts hiding / optional normal-video redirect (ad blocking defaults **OFF** for Play Store ToS safety; user-toggleable).
  - Snapchat Spotlight/Discover blocking and X For You/Explore/Trends blocking.
- **After Hours (Sleep Mode) + Real Bedtime Reminders**
  - Draggable 24-hour clock dial, wind-down buffer, per-day schedule, exempt apps, and real local `AlarmManager` notifications (`SleepReminderScheduler` + `BootReceiver`, no `SCHEDULE_EXACT_ALARM` needed).
- **Screen Time & Strict Scroll Lock**
  - Local Room database tracking daily usage and blocked counts.
  - Daily `+5 min once` extension is persisted per day in Room so reopening the browser cannot bypass limits.
  - 5-second press-and-hold friction dialog protects all blocking toggles (including `blockSecondary`) when Strict Scroll Lock is enabled.
- **Security & Privacy**
  - Strict `URI.host` parsing (`SocialPlatform.detectFromUrl`).
  - External non-platform links open in the system browser so `ZappFeedBridge` is never exposed to third-party domains.
  - `WebView`: `MIXED_CONTENT_NEVER_ALLOW`, `allowFileAccess = false`, `allowContentAccess = false`, `javaScriptCanOpenWindowsAutomatically = false`.
  - `onPermissionRequest` verifies primary origin and denies unknown/non-media browser permissions.
  - Zero analytics, zero cloud sync, zero API keys required.

## Run Locally

**Prerequisites:** Android Studio (latest stable supporting AGP 9.1 / JDK 17+)

1. Open the `ZappFeed` folder in Android Studio.
2. Wait for Gradle sync to complete. (No `.env` or `GEMINI_API_KEY` is required.)
3. Run the `app` configuration on an emulator or physical Android device (Android 7.0+ / API 24+).
4. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```

## Release & Play Store Checklist

1. **Application ID:** Set `applicationId` in `app/build.gradle.kts` (currently `com.zappfeed.app`) to your owned domain ID before the first Play Store upload.
2. **Release Signing:** Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (or configure your own upload keystore) to build a signed AAB (`./gradlew bundleRelease`).
3. **R8 / Shrinking:** `isMinifyEnabled = true` and `isShrinkResources = true` are enabled for `release`, with keep rules in `app/proguard-rules.pro`.
4. **Privacy Policy & Data Safety:** Host a simple Privacy Policy URL confirming 100% local processing (no server collection) and accurately declare `CAMERA`/`RECORD_AUDIO` (optional, WebRTC chat/calls only, never stored or transmitted by ZappFeed).
5. **Trademark Review:** Confirm store listing screenshots/descriptions clearly state ZappFeed is an independent browser not affiliated with Meta, Google, Snap, or X.
6. **Real-Device Testing:** Test Instagram login/2FA, Stories, DMs, friend-sent Reel scroll lock, Home scrolling across non-English locales, YouTube playback, Sleep notifications across reboot, and tablet `NavigationRail` layout.

## Disclaimer

ZappFeed is an independent digital wellbeing browser and is not affiliated with, endorsed by, or sponsored by Meta (Instagram), Google (YouTube), Snap (Snapchat), or X.
