# Saveetha AutoBook — Android starter project (v0.1.0)

This is an Android Studio Java project for the Saveetha event-booking assistant concept.

## Included
- WebView entry point to the official Saveetha event booking page.
- Persistent local queue for multiple event booking opening times.
- Exact-alarm scheduling where Android permits it, with fallback reminders.
- Re-scheduling after device reboot.
- Default waitlist purpose `.`.
- Floating AutoBook button in the WebView screen (UI placeholder).

## Important limitation
This is **not yet an automatic booking APK**. The alarm currently raises a notification at the opening time. It does not submit Book Now or Join Waitlist. A WebView cannot reliably execute website interactions while the device is locked, and the screenshots do not reveal the portal's authenticated booking API, request format, anti-CSRF requirements, or confirmation response. Do not treat a notification as a successful booking.

To implement actual unattended booking safely, inspect the booking flow while signed in and identify the normal request and response for Book Now and Join Waitlist. Use only the same authorized user session and normal site rules; do not guess endpoints or bypass access controls.

## Build
1. Install Android Studio (current stable) with Android SDK Platform 35.
2. Open this folder (`SaveethaAutoBook`) in Android Studio.
3. Allow Gradle sync and install the required Android Gradle Plugin.
4. Connect an Android phone, enable USB debugging, and run the app.
5. To build: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The APK will appear at `app/build/outputs/apk/debug/app-debug.apk`.

## Scheduling format
- Event title: free text, e.g. `Module Assessment`
- Hall: venue number, e.g. `1731`
- Opening date: `YYYY-MM-DD`
- Opening time: `HH:MM` in 24-hour format
- Waitlist purpose: defaults to `.`

Grant notification permission. For exact alarms, enable the app's Alarms & reminders permission in Android settings if the device asks. Battery optimization and vendor-specific background restrictions may still delay reminders.
