# Karmic Reel Counter · 2.0 preview

[Download the signed Android APK](https://raw.githubusercontent.com/jediluvs2kill/karmic-reel-counter-/main/downloads/Karmic-Reel-Counter-2.0.apk) · [SHA-256](downloads/SHA256SUMS)

Android 8.0 or later. Instagram only. This is a test-signed sideload build. It has passed session logic checks and signing verification. Live compatibility with Instagram is unverified. A future build signed by another key will require uninstalling this one, which deletes history.

## First run

1. Install the APK and open Karmic Reel Counter.
2. Turn on tracking. Read the disclosure and open Android Accessibility settings. Enable Karmic Reel Counter only if you trust the build. Android may restrict sideloaded accessibility services.
3. Open the Instagram Reels tab. The optional draggable badge shows distinct detected items in this session. Return to the dashboard for completed visits.
4. Pick a 5, 10 or 20 minute reminder for a brief on-screen prompt once per continuous session. Off is the default. Erasing local history also pauses tracking.

## How to read the numbers

- A visible viewer must expose recognized Instagram view IDs or a selected Reels tab and viewer controls. Two matching samples at least 100 ms apart confirm a visit. Extremely fast swipes can be missed.
- Author and the first 48 characters of a caption or audio label form an in-memory identifier. Similar captions may merge. Changing labels may split a visit. No stable Instagram media ID is available to this detector.
- A → B → A in one session means two distinct Reels and three visits. Losing the viewer ends a session. The same Reel can count again in a later session.
- Watched means at least three seconds visible. Skipped means less. These are screen-time estimates, including pauses, not measurements of playback, attention or dopamine.
- Today, seven days and thirty days use local calendar dates. Visits are assigned to the start hour. Tap an hour to inspect the visit count. The daily chart always shows 30 days. Lifetime starts at installation or the last reset.

## Privacy

Android accessibility is powerful. This service requests events only from com.instagram.android and checks the foreground package before examining labels. Only start time, duration and a first-visit flag go into local SQLite. No network permission, analytics SDK, Usage Access or general overlay permission. Backups disabled. Turn off the service in Android settings to revoke access.

## Build and verify

The uploaded Kotlin sketch was rewritten in platform Java. Open this folder as a Gradle project with JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3 and SDK 35. No wrapper bundled. Run `gradle :app:assembleDebug` with Gradle installed. The included preview was compiled directly with ECJ 3.39 and SDK 35 build tools (AAPT2, D8, zipalign, apksigner). The private preview key is excluded. Gradle builds will not have the same signature.

    javac -d build/tests app/src/main/java/com/reelscounter/Session.java tests/SessionTest.java
    java -ea -cp build/tests com.reelscounter.SessionTest
    sha256sum -c downloads/SHA256SUMS
    apksigner verify --verbose downloads/Karmic-Reel-Counter-2.0.apk

## Phone validation

Start with tracking off and check that browsing adds nothing. Enable tracking. View A for five seconds, B for one second, then A for five seconds. Expect two session uniques, three visits and one skip. Check whether liking A changes the number. Switch to the home screen and verify the badge disappears. Check ordinary feed videos, messages, screen lock and different Instagram languages for false counts. If the badge never appears, the current Instagram layout may expose different accessibility labels.
