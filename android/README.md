# Purdue Pete's Plate Android MVP

This is a local-testing Android MVP, not production identity authentication.
The login fields are matched against profiles stored on this device. They are
**not** secure account credentials and must be replaced with real Supabase
Auth/identity verification before a store release.

## Prerequisites

- Android Studio Ladybug or newer, or Android SDK Platform 35 and Build Tools.
- JDK 21.
- Android Emulator package from Android Studio SDK Manager if using an emulator.
- A phone in Developer mode with USB debugging, or an emulator.
- A Supabase project URL and publishable (anon) key.

## Configure

1. Copy `local.properties.example` to `local.properties`.
2. Set `sdk.dir` and, for live menu reads, `supabaseUrl` and
   `supabasePublishableKey`. Keep the publishable key only; never use a
   `service_role`/secret key in the app.
3. Open `android/` in Android Studio and allow Gradle sync.

If Android Studio reports "The Android Emulator is not installed" or
"SDK emulator directory is missing," open **Tools -> SDK Manager -> SDK Tools**
and install **Android Emulator**. A physical phone is also enough for testing;
the emulator is not required.

The wrapper bootstrap downloads the official Gradle wrapper JAR if it is absent.
For reproducible wrapper use, Android Studio can run `gradle wrapper` after
Gradle is installed. Wrapper distribution metadata is included at
`gradle/wrapper/gradle-wrapper.properties`.

## Run

From this repository:

```powershell
cd android
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

Or use **Run 'app'** in Android Studio.

On first launch, tap **Create local test profile**. Enter a last name and DOB,
then log in with the same values. Login is case-insensitive. Turning on
**Remember my device** skips login on later launches; turning it off requires
login again after app restart. Logout clears the device-session state.

The app caches menus and meal logs locally in Room and stores profile/device
preferences locally. Supabase menu reads are anonymous shared reads through
the publishable key. If configuration is absent or network fails, the app
shows a clear offline/closed state and may use cached menu data.

The MVP profile also stores measurements, goal, meals-per-day, and editable
macro targets. Menu items support serving quantities, one-tap remove/undo,
goal-aware recommendations, and immediate remaining-macro recalculation.
Meal inserts are recorded in a durable local sync outbox with retry metadata.
Because this testing flow intentionally has no production identity, remote
meal writes remain deferred until secure authenticated sync is enabled.

## Tests

```powershell
.\gradlew.bat testDebugUnitTest
```

Tests cover case-insensitive last-name matching and remembered-device login
policy. The Unicode OneDrive path can break Gradle test discovery in some
tooling; run tests from an ASCII copy when that occurs. Instrumented device
testing is still required for Compose navigation, DataStore, Room, and actual
USB debugging.

## Store-release warning

Before store release, replace local-name/DOB auth with real identity auth,
server-side verification, account recovery, RLS-aware user storage, privacy
disclosures, account deletion, secure storage review, and release signing.
