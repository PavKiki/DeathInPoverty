# Project Context

## What This Project Is

DeathInPoverty is a native Android alarm clock app. The user-facing app name is `Будильник`.

The app lets users create, edit, enable, disable, and delete alarms. Alarms can be one-time or repeating by selected weekdays. When an alarm fires, the app plays the bundled `deathinpoverty.mp3` audio, vibrates, and opens a full-screen ringing activity that can appear over the lock screen.

## Tech Stack

- Android application module: `:app`
- Package/application id: `ru.peabdulkin.deathinpoverty`
- Language: Kotlin
- UI: Jetpack Compose with Material 3
- Navigation: `androidx.navigation:navigation-compose`
- State/lifecycle: AndroidX Lifecycle ViewModel, lifecycle runtime, lifecycle Compose collection
- Persistence: Room database with Kotlin Flow
- Annotation processing: KSP for Room
- Build system: Gradle Kotlin DSL
- Java/Kotlin target: JVM 11
- SDKs: min SDK 28, target SDK 36, compile SDK 36

Important versions are managed in `gradle/libs.versions.toml`.

## Project Layout

- `settings.gradle.kts`: declares the root project and includes `:app`.
- `gradle/libs.versions.toml`: central version catalog for plugins and dependencies.
- `app/build.gradle.kts`: Android app configuration, Compose enablement, dependencies, and Room schema export path.
- `app/src/main/AndroidManifest.xml`: application, activities, receivers, and permissions.
- `app/schemas/`: exported Room schema files. Keep these updated when Room schema changes.
- `app/src/main/java/ru/peabdulkin/deathinpoverty/`: main Kotlin source.
- `app/src/test/`: JVM unit tests.
- `app/src/androidTest/`: Android instrumentation tests.

## Runtime Entry Points

- `DeathInPovertyApplication.kt`: creates the app-level `AppContainer`.
- `MainActivity.kt`: enables edge-to-edge UI and hosts the Compose app via `AlarmApp`.
- `AlarmReceiver.kt`: receives scheduled alarm broadcasts, starts sound/vibration, opens the ringing activity through a `PendingIntent`, and handles one-time/repeating alarm state.
- `BootReceiver.kt`: listens for `BOOT_COMPLETED` and reschedules enabled alarms.
- `AlarmRingingActivity.kt`: lock-screen capable ringing UI with a stop button. It is opened by the full-screen alarm notification or a best-effort direct receiver fallback.

## Architecture

The project currently uses a small manual dependency container instead of Hilt/Koin.

- `data/AppContainer.kt` wires together:
  - Room `AlarmDatabase`
  - `AlarmRepository`
  - `AlarmTimeCalculator`
  - `AlarmScheduler`
  - `AlarmCoordinator`
- UI routes receive `AppContainer` and build ViewModels using local `ViewModelProvider.Factory` helpers.
- Business coordination around save/delete/enable/trigger behavior belongs in `AlarmCoordinator`.
- Low-level Android alarm scheduling belongs in `AlarmScheduler`.
- Trigger-time calculation belongs in `AlarmTimeCalculator`.
- Database access stays behind `AlarmRepository`.

## Domain Model

- `domain/model/Alarm.kt` is the main alarm model.
- Alarm fields:
  - `id`
  - `hour`
  - `minute`
  - `enabled`
  - `repeatDaysMask`
  - `label`
- `repeatDaysMask == 0` means a one-time alarm.
- Repeating alarms use a bitmask defined by `WeekDay.bitMask`.
- `WeekDay.kt` contains Russian weekday labels and conversion helpers:
  - `Int.toWeekDays()`
  - `Set<WeekDay>.toBitMask()`

## Data Layer

- `AlarmDatabase.kt`: Room database named `alarm_database`, version `1`, `exportSchema = true`.
- `AlarmDao.kt`: exposes alarm observation, lookup, enabled-alarm lookup, insert/update/delete.
- `AlarmEntity.kt`: Room entity for table `alarms` plus domain/entity mapping helpers.
- `AlarmRepository.kt`: maps Room entities to domain models and exposes the persistence API used by ViewModels and alarm coordination.

Current database behavior uses `fallbackToDestructiveMigration()`. If persistent user data matters, replace this with explicit Room migrations before changing the schema.

## Alarm Behavior

- Scheduling uses `AlarmManager.setAlarmClock(...)`.
- The scheduled operation uses a broadcast `PendingIntent`, which is the typical `setAlarmClock` operation path.
- When the broadcast fires, `AlarmReceiver` starts sound/vibration and sends the ringing activity `PendingIntent` directly with background-activity-start options for Android 14/15+.
- PendingIntent request codes are based on `alarm.id.toInt()`.
- Disabled alarms are canceled instead of scheduled.
- One-time alarms are disabled after firing.
- Repeating alarms are rescheduled after firing.
- Enabled alarms are rescheduled after device boot.
- Sound/vibration is handled by singleton `AlarmPlayer`.
- Alarm audio is bundled at `app/src/main/res/raw/deathinpoverty.mp3` and played with `MediaPlayer` using `AudioAttributes.USAGE_ALARM`.

Potential Android behavior to watch:

- Exact alarm policy and permissions may need attention on newer Android versions depending on distribution target.
- `alarm.id.toInt()` assumes IDs will not exceed `Int.MAX_VALUE`.
- `AlarmPlayer` stores process-local ringtone/vibrator state.

## UI Layer

- `ui/AlarmApp.kt`: top-level Compose app wrapper.
- `ui/navigation/AlarmNavGraph.kt`: navigation host.
- `ui/navigation/AppRoutes.kt`: route constants.
- `ui/alarm_list/`: alarm list screen and ViewModel.
- `ui/alarm_edit/`: alarm edit screen and ViewModel.
- `ui/ringing/`: ringing activity and ringing Compose UI.
- `ui/theme/`: Material 3 color scheme, typography, and theme.

The UI text is currently Russian. Keep new user-visible strings consistent with that unless the task explicitly asks otherwise.

## Current Screens

- Alarm list:
  - Shows alarms sorted by hour, minute, and id.
  - Empty state when no alarms exist.
  - Floating action button creates a new alarm.
  - Alarm cards show formatted time, repeat summary, enabled status, and a switch.
- Alarm edit:
  - Supports creating and editing alarms.
  - Uses Android `TimePickerDialog`.
  - Uses weekday chips for repeat selection.
  - Allows enable/disable and delete for existing alarms.
- Ringing screen:
  - Shows the circular lion image from `app/src/main/res/drawable-nodpi/lion.jpg`.
  - Displays "смерть в нищете" and the alarm time.
  - Blocks back button.
  - Shows over lock screen and keeps the screen on.
  - Two green circular buttons stop `AlarmPlayer` and finish the activity.

## Tests

Existing focused tests:

- `WeekDayMaskTest.kt`: verifies weekday set to bitmask and back.
- `AlarmTimeCalculatorTest.kt`: verifies one-time and repeating trigger-time edge cases.
- `AlarmRepositoryTest.kt`: verifies repository insert/update/delete/observe/enabled-alarm mapping through a fake DAO.
- `AlarmCoordinatorTest.kt`: verifies save/delete/enable/trigger/reschedule coordination through a fake scheduler.

Suggested areas for future tests:

- Instrumented Room database tests if schema evolves.
- Compose UI tests for alarm creation/editing flows.
- Device/emulator alarm delivery tests for lock-screen and background behavior.

## Build And Test Commands

Use the Windows Gradle wrapper from this WSL workspace when needed:

```bash
cmd.exe /c gradlew.bat test
cmd.exe /c gradlew.bat assembleDebug
```

If running inside a Linux-compatible Gradle setup also works, these may be valid:

```bash
./gradlew test
./gradlew assembleDebug
```

Prefer `assembleDebug` after Android manifest, resource, Compose, or scheduling changes. Prefer `test` after domain, repository, coordinator, or time-calculation changes.

## Coding Guidance For Future AI Requests

- Read this file first for non-trivial tasks.
- Preserve the current package layout unless a task explicitly asks for restructuring.
- Prefer small, targeted changes that follow existing manual dependency injection patterns.
- Keep alarm scheduling, persistence, and UI responsibilities separated.
- Do not introduce a DI framework, new architecture layer, or major dependency unless the task requires it.
- Keep Room schema files in sync when changing entities or database version.
- Use Kotlin/Compose idioms already present in the codebase.
- Keep user-facing text in Russian by default.
- Do not revert unrelated local changes.
