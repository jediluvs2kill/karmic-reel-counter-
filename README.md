# Karmic Glass 3.2 · Instagram Reel Counter

[Download Glass 3.2 for Android](https://raw.githubusercontent.com/jediluvs2kill/karmic-reel-counter-/main/downloads/Karmic-Glass-3.2.apk) · [SHA-256](downloads/SHA256SUMS) · [Original 2.0 APK](downloads/Karmic-Reel-Counter-2.0.apk)
 
## Counter check in 3.2
 
When Android returns no active screen, Glass uses interactive window metadata to find the active or focused Instagram application window matching its event ID. A recent Instagram event source can also supply the layout. Only Instagram content is scanned. No new network permission.

Update over Glass 3.0 or 3.1. Under Settings, use Test floating number to show TEST 123 for five seconds without recording a visit. This requires a connected accessibility service. With the bubble enabled, Waiting on Instagram indicates that the screen has no confirmed Reel. A visible, unfocused comment field no longer suppresses detection. The detector recognizes more viewer labels and skips password fields. Diagnostic flags indicate whether viewer, author or caption evidence was found. No label text is saved. Real-device validation pending.

## Tracking recovery in 3.1

Install over Glass 3.0 without uninstalling. The signing certificate, application ID and database schema are unchanged. Keep the separate 2.0 app paused. In Glass Settings, enable tracking and the floating count. Open Instagram Reels and check three distinct videos for several seconds each. Return to Settings and refresh the diagnostics.

- No fresh Instagram event or disconnected service — toggle Glass off and on in Android Accessibility and reopen Reels.
- Events arrive without a detection — check the last scan message. Close comments and use the full-screen Reels tab.
- Detections arrive without a save — change Reels or leave the viewer to finish the visit.
- Visits save without a bubble — check the floating count switch and use Reset counter and open Instagram.

The diagnostics contain local timestamps and status labels only. They reset when the process restarts. Glass retries temporary screen gaps, avoids delaying scans during bursts, and checks again after unlock. A stopped Android service still requires system reconnection. Live device testing remains pending.

## Start here

Glass installs separately under com.reelscounter.glass because the old preview signing key was temporary. Keep the original installed to retain its history. Turn off tracking there before switching to Glass. Version 3 starts a new local history. Android 8.0 or later. Test signed, live layout and detection on v3 still require device verification.

1. Open Glass → Settings. Turn on tracking and read the disclosure. If you trust the app, enable Karmic Glass in Android Accessibility settings.
2. Open Instagram and swipe through a few Reels. Return to Overview after leaving the viewer to see completed visits.
3. Choose Today, 7 days or 30 days. Tap a chart bar to see its recorded duration. Settings controls the draggable session badge and optional 5, 10 or 20 minute reminder.

## Reading the dashboard

- Overview compares the share of visits lasting at least ten seconds with their share of time. The dial shows visits lasting at least three seconds as a percentage of all visits.
- Patterns groups visits separated by less than a minute. Quick returns are breaks lasting one to ten minutes inclusive. Gaps are excluded from viewing time. Time beyond five minutes is the sum of time above five minutes per group. Groups are clipped at the start of the selected period.
- Distinct counts and reminders still use the detector's continuous session, which ends when the viewer disappears. Opening a different app briefly can therefore reset the badge even if Patterns groups the visits together.
- Visit duration uses four bands. Median and 90th percentile use nearest rank. The skip streak resets on a watched visit or a minute away. Visits per minute uses recorded viewing time.
- Late night means visits starting at 23:00 through 05:59 local time. Hours and days use visit start time. The daily chart always spans 30 days. Today is partial. The previous period is a full block of calendar days.
- These are on-screen estimates, including pauses. They cannot establish attention, playback completion or intent.

## How to read the numbers

- A visible viewer must expose recognized Instagram view IDs or a selected Reels tab and viewer controls. Two matching samples at least 100 ms apart confirm a visit. Extremely fast swipes can be missed.
- Author and the first 48 characters of a caption or audio label form an in-memory identifier. Similar captions may merge. Changing labels may split a visit. No stable Instagram media ID is available to this detector.
- A → B → A in one session means two distinct Reels and three visits. Losing the viewer ends a session. The same Reel can count again in a later session.
- Watched means at least three seconds visible. Skipped means less. These are screen-time estimates, including pauses, not measurements of playback, attention or dopamine.
- Today, seven days and thirty days use local calendar dates. Visits are assigned to the start hour. Tap an hour to inspect screen time. The daily chart always shows 30 days. Lifetime starts at installation or the last reset.

## Privacy

Android accessibility is powerful. This service requests events only from com.instagram.android and checks the foreground package before examining labels. Only start time, duration and a first-visit flag go into local SQLite. No network permission, analytics SDK, Usage Access or general overlay permission. Backups disabled. Turn off the service in Android settings to revoke access.

## Build and verify

The uploaded Kotlin sketch was rewritten in platform Java. Open this folder as a Gradle project with JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3 and SDK 35. No wrapper bundled. Run `gradle :app:assembleDebug` with Gradle installed. The included preview was compiled directly with ECJ 3.39 and SDK 35 build tools (AAPT2, D8, zipalign, apksigner). The private preview key is excluded. Gradle builds will not have the same signature.

    javac -d build/tests app/src/main/java/com/reelscounter/Session.java app/src/main/java/com/reelscounter/Patterns.java app/src/main/java/com/reelscounter/ScanPolicy.java app/src/main/java/com/reelscounter/ReelSignals.java tests/*.java
    java -ea -cp build/tests com.reelscounter.SessionTest
    java -ea -cp build/tests com.reelscounter.PatternsTest
    sha256sum -c downloads/SHA256SUMS
    apksigner verify --verbose downloads/Karmic-Glass-3.1.apk

## Phone validation

Start with tracking off and check that browsing adds nothing. Enable tracking. View A for five seconds, B for one second, then A for five seconds. Expect two session uniques, three visits and one skip. Check whether liking A changes the number. Switch to the home screen and verify the badge disappears. Check ordinary feed videos, messages, screen lock and different Instagram languages for false counts. If the badge never appears, the current Instagram layout may expose different accessibility labels.
