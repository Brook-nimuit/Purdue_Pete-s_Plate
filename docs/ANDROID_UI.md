# Android UI

This is the beginner-friendly roadmap for the Purdue Pete's Plate Android
frontend. The backend and shared Supabase menu workflow are complete enough to
begin frontend planning and implementation.

Completed phases are marked with a green check mark: ✅

## Android terms in plain English

- **Kotlin**: the programming language used to build Android apps.
- **Android Studio**: the editor/toolchain used to write, run, and test Android
  apps.
- **Gradle**: the build system that downloads dependencies and creates the
  installable APK/app bundle.
- **Jetpack Compose**: the modern Android UI toolkit for describing screens
  with Kotlin instead of XML layouts.
- **ViewModel**: keeps screen state alive during configuration changes such as
  rotation.
- **Repository**: the one place app features use to read/write data. It decides
  whether data comes from the local phone or Supabase.
- **Room**: the local SQLite database on the phone. It survives app restarts.
- **DataStore**: a small local preference store for values such as
  "remember this device."
- **WorkManager**: Android's reliable background scheduler for retries after
  restarts or power-saving.
- **Supabase**: the remote database/auth service. The app should use only the
  publishable key.
- **APK**: an Android install file used for testing.
- **AAB**: the Android App Bundle uploaded to Google Play.
- **Emulator**: a virtual Android phone on a computer.
- **Physical phone**: the fastest way to test real Android behavior such as
  background restrictions and app restart.

## Product split

### User app

The user app is the primary Play Store product.

Initial capabilities:

- Supabase sign-in/sign-up
- User profile and macro targets
- Shared current-period menu
- Goal-aware meal recommendation
- Fast meal logging
- Remaining macro totals
- Local-first persistence
- Supabase sync
- Basic Purdue-themed UI
- Closed-date and offline states

Later capabilities:

- Home-screen widget
- One-tap recommended plate logging
- Meal schedule editing
- Macro overrides
- Daily summaries
- Optional historical charts

### Admin scaffold

The admin side is separate from the Play Store user app.

Initial scaffold:

- Protected Supabase Auth/admin role
- Read-only scraper status
- Manual menu refresh
- Test-date selection
- Active-period override
- Closed/open state preview
- Command-style action panel

Later commands:

- Set simulated date/time
- Switch breakfast/lunch/dinner
- Change app-wide theme or announcement
- Clear test cache
- Replay a historical scrape
- Preview a future UI state

The production app must never contain the Supabase secret key or production
admin controls.

## Beginner-friendly implementation order

1. **Create the Android shell**
   - A blank app with one screen.
   - Establish the white/black/Purdue-gold theme.
2. **Add local login state**
   - Last name + DOB.
   - Remember-device toggle.
   - Stored login preference.
3. **Add local profile/menu data**
   - Room database for the active menu and meal logs.
4. **Add Supabase menu reads**
   - Read shared menu periods/items using the publishable key.
5. **Add recommendation/logging**
   - Show remaining macros.
   - Log meals locally first.
6. **Add sync/retry**
   - Queue failed Supabase writes.
   - Retry after restart/power-saving.
7. **Add Play Store and widget work**
   - Only after core logging is reliable.

## MVP profile and auth caveat

The normal user flow starts with a profile setup page and does not expose an
MVP login. The profile is local to the device and is not secure identity
authentication. Before Play Store release, replace the local MVP flow with
verified Supabase Auth or another secure identity provider.

## UI visual direction

### MVP

- White background
- Black text
- Purdue gold used for primary actions and progress
- High contrast
- Large tap targets
- Minimal cards
- No decorative gradients
- No unnecessary animation or illustration

### Core visual hierarchy

1. Active meal
2. Remaining macros
3. Recommended plate
4. Log plate
5. Full menu
6. Profile

The primary interaction should be:

> Open app -> see recommended plate -> log it in one or two taps.

## Recommended architecture

```text
Compose UI
    -> ViewModel
    -> Repository
    -> Room local database
    -> Supabase remote services
```

Recommended Android technologies:

- Kotlin
- Jetpack Compose
- Navigation Compose
- Room
- DataStore
- WorkManager
- Supabase Kotlin SDK
- Hilt or Koin
- Glance for a future widget
- Firebase Crashlytics or another crash reporter

The UI layer should not call Supabase directly. Screen ViewModels should depend
on repositories, and repositories should decide whether data comes from Room
or Supabase.

## First vertical UI slice

The first implementation target:

> A user signs in, sees the current shared Tower Dining menu, logs breakfast,
> and immediately sees remaining macros update.

Required screens:

1. Sign in/up
2. Home/recommendation
3. Full menu
4. Logging/edit servings
5. Profile

Required behavior:

- Read menu from Supabase
- Cache active menu in Room
- Read/write profile
- Write meal logs locally first
- Attempt Supabase sync
- Recalculate remaining macros immediately
- Survive app restart
- Show closed/offline states

## Roadmap

### Phase 1: Android foundation

Status: ✅ Implemented MVP

- Create Android project
- Configure package name and signing
- Configure environment-based Supabase URL/key
- Add Compose, Navigation, Room, DataStore, and Supabase SDK
- Implement repository interfaces
- Implement authentication
- Create the profile table integration

### Phase 2: Menu and recommendation

Status: ✅ Implemented MVP

- Read shared menu periods/items
- Cache only the active period
- Delete old local period data
- Build the menu screen
- Build recommendation screen
- Show calories, protein, carbs, and fat
- Handle closed Tower Dining dates

### Phase 3: Fast meal logging

Status: ✅ Implemented MVP

- Add item and serving controls
- Implement log plate
- Implement undo
- Update remaining macros immediately
- Store logs locally before network sync
- Queue failed writes
- Retry using WorkManager

### Phase 4: Profile and personalization

Status: ✅ Implemented MVP

- Onboarding
- Measurements
- Goal
- Meals per day
- Activity level
- Calorie adjustment
- Calculated versus manual targets
- Editable macro targets
- Profile screen

### Phase 5: Resilience and testing

Status: 🟡 Partial (local outbox and retry markers; authenticated remote sync pending)

- App restart tests
- Offline logging tests
- Duplicate upload tests
- Supabase failure tests
- Day rollover tests
- Timezone/DST tests
- Power-saving tests
- Widget interaction tests
- Closed menu tests
- Malformed API response tests

### Phase 6: Store readiness

Status: ⬜ Not started

- App icon
- Adaptive icon
- Splash screen
- Privacy policy
- Store listing
- Screenshots
- Store content rating
- Data safety form
- App signing
- Internal testing
- Closed testing
- Production rollout

### Phase 7: Widget

Status: ⬜ Not started

- Show next meal
- Show recommended plate
- Show remaining macros
- Log plate in one tap
- Open app for serving adjustments
- Reuse Room and repository logic

## Testing strategy

### Unit tests

- Macro target calculation
- Remaining macro calculation
- One/two/three meal splitting
- Serving totals
- Goal-aware recommendation
- Closed-date behavior
- Timezone boundaries
- Data conversion

### Integration tests

- Supabase Auth
- Profile creation and update
- Shared menu read
- Local meal insert
- Local-to-Supabase sync
- Duplicate retry prevention
- Summary creation
- Day rollover

### Instrumented Android tests

- App restart
- Offline logging
- WorkManager retry
- Navigation
- Widget interaction
- Large menu rendering
- Screen rotation
- Battery-saver behavior

### Manual device tests

Test on:

- Small phone
- Large phone
- Android 13+
- Weak campus Wi-Fi
- Airplane mode
- App process death
- Device restart
- Low battery mode
- Low storage
- Purdue DST/standard time boundaries

## Play Store publishing

### Before submission

- Production package name
- App signing and Play App Signing
- Privacy policy URL
- Store listing
- App icon and screenshots
- Data safety declaration
- Account deletion flow
- Crash reporting
- Release build configuration
- Secret-free client configuration

### Release stages

1. Internal testing
2. Closed testing
3. Open testing, if useful
4. Staged production rollout
5. Monitor crashes and sync failures
6. Expand rollout

### Required store disclosures

Document:

- Supabase account use
- Meal/nutrition data collected
- Profile information collected
- Analytics/crash reporting
- Account deletion
- Local device storage
- Whether data is shared with any third party

## Local-first sync rules

The app must:

- Write locally before network sync
- Generate UUIDs on the device
- Attempt Supabase immediately
- Queue failures
- Retry after restart/power-saving
- Mark rows synced only after server confirmation
- Never duplicate an already-synced meal
- Preserve item-level logs until the daily summary is confirmed

## Initial acceptance criteria

The Android MVP is ready for internal testing when:

- A user can sign in
- The profile is stored
- The active shared menu loads
- The menu works offline after caching
- The recommendation is visible
- A meal can be logged in two taps
- Remaining macros update immediately
- Restart preserves the meal log
- Offline logs sync exactly once
- Closed Tower Dining dates show a clear state
- The app has no secret keys or production admin controls

## Next planning decision

Choose the first user-screen prototype:

1. Home/recommendation
2. Full menu
3. Profile/onboarding
4. Sign-in

My recommendation is Home/recommendation first because it proves the main
product value and forces the architecture to support local logging, remaining
macros, and Supabase data from the beginning.

- Copilot