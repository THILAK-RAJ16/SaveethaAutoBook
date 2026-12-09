# Saveetha AutoBook

An Android application that automates scheduled event bookings on the Saveetha event booking portal.

Saveetha AutoBook helps students schedule multiple event bookings in advance and automatically handles the booking process when the scheduled opening time arrives.

## Features

- **Automated Event Booking:** Automatically opens the booking page and performs the Book Now or Join Waitlist action.
- **Booking Confirmation Detection:** Detects and reports the booking confirmation.
- **Multiple Booking Schedules:** Maintain a persistent queue of multiple scheduled event bookings.
- **Exact Alarm Scheduling:** Uses Android exact alarms where permitted, with fallback reminders.
- **Automatic Re-scheduling:** Restores scheduled bookings after device reboot.
- **WebView Integration:** Provides access to the official Saveetha event booking portal.
- **Floating AutoBook Button:** Quick access to AutoBook functionality within the WebView screen.
- **Waitlist Support:** Supports waitlist booking with a default purpose of `.`.
- **Persistent Local Storage:** Saves scheduled booking information locally.

## How It Works

1. Open Saveetha AutoBook.
2. Access the official Saveetha event booking portal.
3. Add an event booking schedule.
4. Enter the event title, hall, opening date and opening time.
5. Save the schedule.
6. At the scheduled time, the application opens the booking page and performs the appropriate booking action.
7. The application detects the booking confirmation.
8. Repeat the process for other scheduled events.

## Scheduling Format

| Field | Format | Example |
|---|---|---|
| Event title | Free text | Module Assessment |
| Hall | Venue number | 1731 |
| Opening date | YYYY-MM-DD | 2026-12-15 |
| Opening time | HH:MM (24-hour) | 09:00 |
| Waitlist purpose | Free text | . |

## Requirements

- Android device
- Android notification permission
- Internet connection
- Access to the official Saveetha event booking portal
- Authorized student account and active login session

For reliable scheduling, grant notification permission and enable the Alarms & reminders permission if requested by Android.

Battery optimization and manufacturer-specific background restrictions may affect scheduled execution.

## Build Instructions

1. Install Android Studio.
2. Install Android SDK Platform 35.
3. Open the `SaveethaAutoBook` project in Android Studio.
4. Allow Gradle synchronization to complete.
5. Connect an Android device with USB debugging enabled.
6. Run the application.

### Generate APK

In Android Studio:

`Build → Build Bundle(s) / APK(s) → Build APK(s)`

The generated debug APK will be available at:

`app/build/outputs/apk/debug/app-debug.apk`

## Technology Stack

- Java
- Android SDK
- Android WebView
- Gradle
- Android AlarmManager
- Local persistent storage

## Permissions

The application may require:

- Internet access
- Notifications
- Exact alarms
- Boot completed receiver
- Other permissions required by its implementation

## Responsible Usage

Use the application only with your authorized student account. Follow the Saveetha portal's booking policies and avoid excessive or unauthorized booking requests.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
