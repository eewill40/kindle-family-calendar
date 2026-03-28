# Kindle Family Calendar

A Material Design 3 Android calendar app with multi-account CalDAV sync for Apple iCloud calendars. Built with Kotlin, MVVM architecture, and modern Android libraries.

## Features

### Multi-Account CalDAV Sync
- Add multiple Apple iCloud accounts with app-specific passwords
- Secure credential storage using EncryptedSharedPreferences
- Background sync every 5 minutes using WorkManager
- Automatic sync on boot

### Calendar Views
- **Month View**: Grid layout with color-coded event dots, swipe navigation
- **Day View**: 24-hour timeline with event blocks, tap-to-add functionality
- "Today" button for quick navigation
- Configurable auto-return timer

### Event Management
- Quick add dialog with title, time, and calendar selection
- Color picker for event categorization
- Local SQLite/Room database for caching
- Support for all-day events

### UI/UX
- Material Design 3 theming
- Optional kiosk mode (disable back button)
- Auto-return to "Today" after inactivity

## Tech Stack

- **Language**: Kotlin
- **Architecture**: MVVM (Model-View-ViewModel)
- **Database**: Room (SQLite)
- **Background Tasks**: WorkManager
- **UI**: Material Components, ViewBinding
- **Security**: EncryptedSharedPreferences
- **CalDAV**: android-calendardav library
- **Build**: Gradle (Kotlin DSL)

## Project Structure

```
kindle-family-calendar/
├── app/
│   ├── src/main/
│   │   ├── java/com/kindlecalendar/app/
│   │   │   ├── data/
│   │   │   │   ├── local/       # Room database, DAO
│   │   │   │   ├── model/       # Entity classes
│   │   │   │   └── repository/  # Data repositories
│   │   │   ├── receiver/        # Boot receiver
│   │   │   ├── ui/
│   │   │   │   ├── calendar/    # Calendar fragments
│   │   │   │   └── *Activity.kt # Main activities
│   │   │   ├── util/            # Helpers, extensions
│   │   │   └── work/            # WorkManager workers
│   │   ├── res/
│   │   │   ├── layout/          # XML layouts
│   │   │   ├── values/          # Strings, colors, themes
│   │   │   ├── menu/            # Navigation menus
│   │   │   ├── navigation/      # Nav graph
│   │   │   └── drawable/        # Custom drawables
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK 34 (target), 26 (minimum)
- Android device or emulator running API 26+

## Setup Instructions

### 1. Clone/Open the Project

```bash
# Open in Android Studio
# File -> Open -> Select the kindle-family-calendar directory
```

### 2. Sync Gradle

- Click "Sync Now" when prompted
- Or go to File -> Sync Project with Gradle Files

### 3. Configure Your Device

- Connect an Android device (API 26+) or start an emulator
- Enable USB debugging on physical devices

### 4. Build and Run

```bash
# From Android Studio
# Click the Run button (green play icon)

# Or from command line
cd kindle-family-calendar
./gradlew assembleDebug
```

### 5. Build APK

```bash
# Debug APK
./gradlew assembleDebug

# Release APK (requires signing configuration)
./gradlew assembleRelease
```

The APK will be located at:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

## Using the App

### Adding an iCloud Account

1. Open the app
2. Tap the settings icon in the toolbar
3. Tap "Add Account"
4. Enter your iCloud email and app-specific password
   - Get app-specific passwords from: [appleid.apple.com](https://appleid.apple.com)
5. Tap "Save"

### Creating Events

1. **Month View**: Tap any day to navigate to that day
2. **Day View**: Tap any time slot to create an event
3. Fill in event details:
   - Title (required)
   - Start/End time
   - Calendar selection
   - Color
4. Tap "Save"

### Syncing

- Automatic sync occurs every 5 minutes
- Manual sync: Go to Settings -> "Sync Now"
- Sync status is shown in Settings

## Permissions

The app requires the following permissions:

- `INTERNET` - CalDAV sync
- `ACCESS_NETWORK_STATE` - Check network connectivity
- `RECEIVE_BOOT_COMPLETED` - Restart sync on device boot
- `WAKE_LOCK` - Ensure sync completes
- `POST_NOTIFICATIONS` - Sync notifications (Android 13+)

## Configuration

### Auto-Return Timer

Set how long the app waits before returning to "Today":
1. Go to Settings
2. Enter seconds in "Auto-return to Today"
3. Default: 30 seconds

### Sync Interval

Set how often to sync calendars:
1. Go to Settings
2. Enter minutes in "Sync Interval"
3. Default: 5 minutes

### Kiosk Mode

Disable back button for dedicated display use:
1. Go to Settings
2. Toggle "Kiosk Mode"

## Development

### Running Tests

```bash
./gradlew test
./gradlew connectedAndroidTest
```

### Code Style

This project follows the [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html).

### Logging

The app uses Timber for logging. Debug logs are visible via Logcat:

```bash
adb logcat -s Timber
```

## Troubleshooting

### CalDAV Sync Issues

1. Verify app-specific password is correct
2. Check internet connectivity
3. Review logs: `adb logcat -s SyncWorker`

### Build Errors

1. Clean and rebuild: `./gradlew clean build`
2. Invalidate caches: File -> Invalidate Caches / Restart

## License

This project is for personal use.

## Acknowledgments

- [android-calendardav](https://github.com/amitshekhariitbhu/AndroidCalendarDAV) - CalDAV library
- Material Design 3 - UI components
- Room, WorkManager, and other AndroidX libraries
