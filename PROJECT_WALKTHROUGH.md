# DeathInPoverty Project Walkthrough

This document explains how the Android project works from the point of view of a Kotlin/Java developer who is new to Android.

The project is a native Android alarm clock app. It lets the user create alarms, persist them in a Room database, schedule them with Android `AlarmManager`, and show a custom full-screen ringing UI when the alarm fires.

## 1. Big Picture

There is one Gradle module:

- `:app`: the Android application itself.

Inside `:app`, the code is organized into logical packages:

- `ru.peabdulkin.deathinpoverty`: Android application and main activity entry points.
- `data`: manual dependency container.
- `data.local`: Room database, DAO, entity, and mapping code.
- `data.repository`: repository API over the DAO.
- `domain.model`: pure Kotlin alarm models and weekday bitmask helpers.
- `alarm`: Android alarm scheduling, alarm firing, sound/vibration, and coordination.
- `ui`: Jetpack Compose app root.
- `ui.navigation`: Compose navigation graph and route constants.
- `ui.alarm_list`: alarm list screen and ViewModel.
- `ui.alarm_edit`: alarm create/edit screen and ViewModel.
- `ui.ringing`: full-screen ringing activity and its Compose UI.
- `ui.theme`: Material 3 theme, colors, and typography.

The most important runtime chain is:

```text
MainActivity
  -> DeathInPovertyTheme
  -> AlarmApp
  -> AlarmNavGraph
  -> AlarmListScreenRoute / AlarmEditScreenRoute
  -> ViewModel
  -> AlarmCoordinator
  -> AlarmRepository + AlarmScheduler
  -> Room database + Android AlarmManager
```

When an alarm fires:

```text
Android AlarmManager
  -> AlarmReceiver
  -> AlarmPlayer.start()
  -> AlarmRingingActivity
  -> user taps a green stop button
  -> AlarmPlayer.stop()
```

## 2. Android Concepts Used Here

### Application

`Application` is a process-level Android object. Android creates it before activities, receivers, and services. This project uses it to hold shared dependencies in `AppContainer`.

### Activity

An `Activity` is a screen-level Android component. This app has:

- `MainActivity`: the normal app UI.
- `AlarmRingingActivity`: the full-screen alarm screen that can appear over the lock screen.

### BroadcastReceiver

A `BroadcastReceiver` reacts to system/app events. This app has:

- `AlarmReceiver`: receives scheduled alarm events.
- `BootReceiver`: receives device boot and reschedules alarms.

### Intent

An `Intent` is an Android message used to start components or pass data. This app uses intents to:

- Start `MainActivity`.
- Start `AlarmRingingActivity`.
- Send alarm id/time extras from scheduler to receiver/activity.

### PendingIntent

A `PendingIntent` is an `Intent` wrapped so Android can execute it later on behalf of the app. This is essential for alarms because `AlarmManager` needs something to run at the scheduled time.

### Room

Room is Android's SQLite abstraction. You define:

- an `@Entity` for table shape,
- a `@Dao` for SQL operations,
- a `RoomDatabase` for database creation.

### Compose

Jetpack Compose builds UI with Kotlin functions annotated with `@Composable`. UI is described as state -> screen. ViewModels hold state and business-triggering methods.

## 3. Build Files And Module Setup

### `settings.gradle.kts`

Purpose:

- Defines plugin repositories: Google, Maven Central, Gradle Plugin Portal.
- Defines dependency repositories: Google and Maven Central.
- Names the root project `DeathInPoverty`.
- Includes one module: `:app`.

Connection:

- Gradle reads this first to know which modules exist.

### Root `build.gradle.kts`

Purpose:

- Declares plugin aliases but does not apply them globally.
- The actual app module applies them in `app/build.gradle.kts`.

Connection:

- Keeps plugin versions centralized through `gradle/libs.versions.toml`.

### `gradle/libs.versions.toml`

Purpose:

- Central version catalog for Gradle plugins and dependencies.
- Defines Android Gradle Plugin, Kotlin, KSP, Compose, Room, Lifecycle, Navigation, and test library versions.

Connection:

- `app/build.gradle.kts` refers to these aliases through `libs.*`.

### `app/build.gradle.kts`

Purpose:

- Declares `:app` as an Android application module.
- Applies Android, Kotlin, Compose, and KSP plugins.
- Sets package namespace: `ru.peabdulkin.deathinpoverty`.
- Sets SDK versions:
  - `minSdk = 28`
  - `targetSdk = 36`
  - `compileSdk = 36`
- Enables Jetpack Compose.
- Adds dependencies:
  - Compose UI/Material 3
  - Navigation Compose
  - Lifecycle ViewModel/runtime
  - Room runtime/KTX/compiler
  - JUnit and Android test dependencies
- Configures Room schema export:

```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

Connection:

- This file controls how Android Studio/Gradle compile, package, and test the app.

## 4. Manifest And Android Entry Points

### `app/src/main/AndroidManifest.xml`

Purpose:

- Tells Android which app components exist.
- Declares permissions.
- Declares launch activity, ringing activity, and receivers.

Permissions:

- `RECEIVE_BOOT_COMPLETED`: lets `BootReceiver` run after phone reboot.
- `SCHEDULE_EXACT_ALARM`: supports exact alarm scheduling on newer Android versions.
- `USE_EXACT_ALARM`: allows exact alarms for valid alarm-clock apps.
- `VIBRATE`: allows vibration when the alarm fires.

Application:

```xml
android:name=".DeathInPovertyApplication"
```

This tells Android to create `DeathInPovertyApplication` as the app-level object.

Activities:

- `.MainActivity`
  - `exported="true"` because it has the launcher intent filter.
  - Entry point when user taps app icon.
- `.ui.ringing.AlarmRingingActivity`
  - `exported="false"` because only this app should start it.
  - `excludeFromRecents="true"` so it does not behave like a normal task.
  - `launchMode="singleTask"` to avoid multiple ringing screens stacking.
  - `showWhenLocked="true"` and `turnScreenOn="true"` for lock-screen alarm behavior.

Receivers:

- `.alarm.AlarmReceiver`
  - receives scheduled alarm broadcasts.
- `.alarm.BootReceiver`
  - receives `BOOT_COMPLETED`.

## 5. Application-Level Classes

### `DeathInPovertyApplication`

File:

```text
app/src/main/java/ru/peabdulkin/deathinpoverty/DeathInPovertyApplication.kt
```

Role:

- App process root.
- Owns `AppContainer`.

Important code:

```kotlin
val appContainer: AppContainer by lazy {
    AppContainer(this)
}
```

Meaning:

- Dependencies are created lazily: not at process start, but when first accessed.
- The `Application` instance is passed into `AppContainer` so dependencies that need Android `Context` can be created.

### `Context.appContainer`

Role:

- Extension property on `Context`.
- Lets any Android component with a `Context` reach the shared `AppContainer`.

Used by:

- `MainActivity`
- `AlarmReceiver`
- `BootReceiver`
- `AlarmRingingActivity`

### `MainActivity`

Role:

- Main app screen.
- Creates the Compose UI tree.

Flow:

```text
onCreate()
  -> enableEdgeToEdge()
  -> get appContainer
  -> setContent { DeathInPovertyTheme { AlarmApp(appContainer) } }
```

Important Android concept:

- `setContent { ... }` is how a Compose-based activity defines its UI.

Connection:

- Does not directly know about alarm list/edit screens.
- Passes dependencies into `AlarmApp`, which passes them into navigation.

## 6. Dependency Container

### `AppContainer`

File:

```text
app/src/main/java/ru/peabdulkin/deathinpoverty/data/AppContainer.kt
```

Role:

- Manual dependency injection container.
- Replaces frameworks like Hilt/Koin for this small app.

Creates:

- `AlarmDatabase`
- `AlarmRepository`
- `AlarmTimeCalculator`
- `AlarmScheduler`
- `AlarmCoordinator`

Dependency graph:

```text
AppContainer
  -> AlarmDatabase
      -> AlarmDao
  -> AlarmRepository(AlarmDao)
  -> AlarmTimeCalculator()
  -> AlarmScheduler(Application, AlarmTimeCalculator)
  -> AlarmCoordinator(AlarmRepository, AlarmScheduler)
```

Why this matters:

- ViewModels and receivers do not manually create databases or schedulers.
- They ask `AppContainer` for ready-to-use objects.

## 7. Domain Model

The domain layer is pure Kotlin. It has no Android framework imports except Java time types.

### `Alarm`

Role:

- Main business object representing an alarm.

Fields:

- `id`: database primary key. `0L` means not saved yet.
- `hour`: 0-23.
- `minute`: 0-59.
- `enabled`: whether the alarm should be scheduled.
- `repeatDaysMask`: bitmask of selected weekdays.
- `label`: text label, currently not used heavily in UI.

Computed properties:

- `repeatDays`: converts `repeatDaysMask` into a `Set<WeekDay>`.
- `isRepeating`: true when `repeatDaysMask != 0`.

Methods:

- `repeatsOn(dayOfWeek)`: checks whether a repeating alarm includes that day.
- `formattedTime()`: returns `HH:mm`.
- `repeatSummary()`: returns Russian summary text:
  - `Один раз` for one-time alarms.
  - weekday short labels for repeating alarms.

Used by:

- UI screens for display.
- Repository as returned domain type.
- Scheduler and time calculator.
- Coordinator.

### `WeekDay`

Role:

- Enum for weekdays and labels.

Each enum value stores:

- `bitMask`: one bit in an integer.
- `shortLabel`: e.g. `Пн`.
- `fullLabel`: e.g. `Понедельник`.
- `javaDayOfWeek`: matching `java.time.DayOfWeek`.

Why bitmasks are used:

- A set of weekdays can be stored as one integer in SQLite.
- Example:
  - Monday = `1 shl 0`
  - Tuesday = `1 shl 1`
  - Wednesday = `1 shl 2`
  - Monday + Wednesday = `1 or 4 = 5`

Helper functions:

- `Int.toWeekDays()`: converts database integer to ordered weekday set.
- `Set<WeekDay>.toBitMask()`: converts selected UI days to integer.

Used by:

- `Alarm`
- `AlarmEditViewModel`
- `AlarmTimeCalculator`
- tests

## 8. Persistence Layer

### `AlarmEntity`

Role:

- Room database row model.
- Annotated with `@Entity(tableName = "alarms")`.

Fields:

- Same persistent fields as `Alarm`.
- `id` is `@PrimaryKey(autoGenerate = true)`.

Mapping functions:

- `AlarmEntity.toDomain()`: database row -> business model.
- `Alarm.toEntity()`: business model -> database row.

Why separate entity and domain classes:

- The database representation can evolve independently from app logic.
- Room annotations stay out of the domain model.

### `AlarmDao`

Role:

- Data Access Object.
- Defines SQL operations for `AlarmEntity`.

Methods:

- `observeAlarms()`: returns `Flow<List<AlarmEntity>>`, sorted by hour, minute, id.
- `getAlarmById(id)`: gets one alarm.
- `getEnabledAlarms()`: used after boot to reschedule active alarms.
- `insertAlarm(alarm)`: inserts and returns generated id.
- `updateAlarm(alarm)`: updates an existing row.
- `deleteAlarmById(id)`: deletes by id.

Important concept:

- `Flow` means the UI can observe database changes reactively.

### `AlarmDatabase`

Role:

- Room database definition.

Important annotations:

```kotlin
@Database(
    entities = [AlarmEntity::class],
    version = 1,
    exportSchema = true,
)
```

Important implementation details:

- Singleton instance stored in a volatile `instance`.
- `Room.databaseBuilder(...)` creates SQLite database named `alarm_database`.
- `fallbackToDestructiveMigration()` means schema changes can wipe/recreate the database instead of migrating.

Warning:

- `fallbackToDestructiveMigration()` is acceptable during early development, but real apps should use explicit migrations before changing schema.

### `AlarmRepository`

Role:

- Clean API over `AlarmDao`.
- Converts `AlarmEntity` to/from `Alarm`.

Methods:

- `observeAlarms()`: exposes `Flow<List<Alarm>>` to UI.
- `getAlarmById(id)`: returns domain model or null.
- `getEnabledAlarms()`: returns enabled domain alarms.
- `saveAlarm(alarm)`: insert if `id == 0L`, otherwise update.
- `deleteAlarm(alarmId)`: delete from database.

Connection:

- ViewModels and `AlarmCoordinator` use repository instead of using `AlarmDao` directly.

## 9. Alarm Coordination And Scheduling

### `AlarmScheduling`

Role:

- Interface with:
  - `schedule(alarm)`
  - `cancel(alarmId)`

Why it exists:

- `AlarmCoordinator` depends on this interface instead of directly depending on Android `AlarmScheduler`.
- Tests can use `FakeAlarmScheduling`.

### `AlarmCoordinator`

Role:

- Central business logic for keeping database and Android scheduled alarms consistent.

Methods:

- `saveAlarm(alarm)`
  - saves to repository
  - schedules if enabled
  - cancels if disabled
- `deleteAlarm(alarmId)`
  - cancels OS alarm
  - deletes database row
- `setAlarmEnabled(alarmId, enabled)`
  - loads alarm
  - saves a copy with changed enabled state
- `handleAlarmTriggered(alarmId)`
  - if one-time alarm: disables it in database
  - if repeating alarm: schedules next occurrence
- `rescheduleEnabledAlarms()`
  - used after reboot
  - schedules all enabled alarms from database

Why this class is important:

- Without it, UI code might update the database but forget to update `AlarmManager`, or vice versa.

### `AlarmTimeCalculator`

Role:

- Pure Kotlin class that calculates next trigger timestamp.

Inputs:

- `Alarm`
- optional `now: ZonedDateTime`

Output:

- epoch milliseconds for Android `AlarmManager`.

Rules:

- One-time alarm:
  - if time is later today, schedule today
  - otherwise schedule tomorrow
- Repeating alarm:
  - check today through next 7 days
  - choose the first selected weekday whose alarm time is still in the future

Why `now` is injectable:

- Tests can pass fixed dates/times.

### `AlarmScheduler`

Role:

- Android-specific implementation of `AlarmScheduling`.
- Talks to `AlarmManager`.

Methods:

- `schedule(alarm)`
  - returns early/cancels if disabled
  - cancels previous pending intents for same id
  - asks `AlarmTimeCalculator` for next timestamp
  - builds a broadcast `PendingIntent` to `AlarmReceiver`
  - calls `alarmManager.setAlarmClock(...)`
- `cancel(alarmId)`
  - cancels matching pending intents
  - also cancels a legacy activity pending intent shape used during earlier app versions

Important Android objects:

- `AlarmManager`: system service for scheduled work at a time.
- `AlarmClockInfo`: tells Android this is a user-visible alarm clock.
- `PendingIntent`: what Android executes at alarm time.

Connection:

```text
AlarmCoordinator.saveAlarm()
  -> AlarmScheduler.schedule()
  -> Android AlarmManager
  -> later AlarmReceiver.onReceive()
```

### `AlarmReceiver`

Role:

- Receives the alarm broadcast when Android fires the scheduled alarm.

Flow:

```text
onReceive(context, intent)
  -> read EXTRA_ALARM_ID
  -> goAsync()
  -> load alarm from repository on Dispatchers.IO
  -> if alarm missing or disabled, exit
  -> on main thread:
       AlarmPlayer.start()
       create PendingIntent for AlarmRingingActivity
       send PendingIntent with background activity start options
  -> AlarmCoordinator.handleAlarmTriggered(alarmId)
  -> pendingResult.finish()
```

Why `goAsync()` is used:

- `BroadcastReceiver.onReceive()` must return quickly.
- `goAsync()` allows async coroutine work before finalizing the broadcast.

Why background activity options exist:

- Modern Android restricts starting activities from the background.
- This code uses `ActivityOptions` for Android 14/15+ so the ringing UI can open when the alarm fires.

Extras:

- `EXTRA_ALARM_ID`: identifies the database alarm.
- `EXTRA_ALARM_TIME`: formatted display time.
- `EXTRA_FROM_ALARM`: tells ringing activity this was opened by a real alarm.
- `EXTRA_PREVIEW`: tells ringing activity this is UI preview only.

### `AlarmPlayer`

Role:

- Singleton responsible for alarm sound and vibration.

Sound:

- Uses `MediaPlayer`.
- Loads `R.raw.deathinpoverty`.
- Sets `AudioAttributes.USAGE_ALARM`.
- Loops until stopped.

Vibration:

- Uses `VibratorManager` on Android S+.
- Uses legacy `VIBRATOR_SERVICE` below Android S.
- Pattern: `0ms delay, 500ms vibrate, 300ms pause`, repeating.

Methods:

- `start(context)`
  - calls `stop()` first to avoid duplicate players
  - starts sound
  - starts vibration
- `stop()`
  - stops/releases `MediaPlayer`
  - cancels vibration

### `BootReceiver`

Role:

- Runs after device boot.

Flow:

```text
BOOT_COMPLETED broadcast
  -> BootReceiver.onReceive()
  -> appContainer.alarmCoordinator.rescheduleEnabledAlarms()
```

Why it exists:

- Android scheduled alarms do not survive device reboot.
- The app must read enabled alarms from the database and schedule them again.

## 10. Compose App And Navigation

### `AlarmApp`

Role:

- Tiny top-level composable.
- Calls `AlarmNavGraph(appContainer)`.

Why it exists:

- Keeps `MainActivity` simple.
- Gives one place for future app-level UI wrappers.

### `AppRoutes`

Role:

- Route constants for Compose Navigation.

Routes:

- `ALARM_LIST = "alarm_list"`
- `ALARM_EDIT = "alarm_edit"`
- `ALARM_ID_ARG = "alarmId"`
- `NEW_ALARM_ID = -1L`

Method:

- `editAlarmRoute(alarmId: Long? = null)`
  - returns `alarm_edit/-1` for new alarm
  - returns `alarm_edit/{id}` for existing alarm

### `AlarmNavGraph`

Role:

- Defines in-app navigation with `NavHost`.

Start destination:

- `alarm_list`

Destinations:

- Alarm list:
  - creates `AlarmListScreenRoute`
  - passes callbacks for create, edit, and preview
- Alarm edit:
  - route includes an alarm id argument
  - converts `-1` to `null` for new alarm
  - creates `AlarmEditScreenRoute`

Preview behavior:

- The list screen's `Превью` action starts `AlarmRingingActivity` directly with:
  - `EXTRA_PREVIEW = true`
  - `EXTRA_ALARM_TIME = "07:00"`

This avoids touching database, scheduler, audio, or alarm state.

## 11. Alarm List UI

### `AlarmListViewModel`

Role:

- Holds observable alarm list state.
- Handles enable/disable toggle.

Properties:

- `alarms: StateFlow<List<Alarm>>`

How it is built:

```kotlin
alarmRepository.observeAlarms()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
```

Meaning:

- Converts database `Flow` into Compose-friendly `StateFlow`.
- Keeps collection active while UI is subscribed.

Methods:

- `onAlarmEnabledChanged(alarmId, enabled)`
  - launches coroutine in `viewModelScope`
  - calls `alarmCoordinator.setAlarmEnabled(...)`

Factory:

- `factory(appContainer)` creates the ViewModel with repository and coordinator from `AppContainer`.

### `AlarmListScreenRoute`

Role:

- Route-level composable.
- Owns ViewModel lookup.
- Collects ViewModel state with lifecycle awareness.
- Passes plain values/callbacks to `AlarmListScreen`.

Why route/screen split is useful:

- Route composable knows about ViewModel/dependencies.
- Screen composable is easier to read and preview/test because it only receives data and callbacks.

### `AlarmListScreen`

Role:

- Renders the alarm list UI.

Main UI structure:

- `Scaffold`
  - `TopAppBar`
    - title: `Будильники`
    - action: `Превью`
  - `FloatingActionButton`
    - creates new alarm
  - content area:
    - empty state if no alarms
    - `LazyColumn` of cards if alarms exist

### `EmptyAlarmState`

Role:

- Displays Russian empty-list message.

### `AlarmCard`

Role:

- Displays one alarm.

Shows:

- formatted time
- repeat summary
- enabled switch
- active/inactive label

Interactions:

- card click -> edit alarm
- switch change -> enable/disable through ViewModel/coordinator

## 12. Alarm Edit UI

### `AlarmEditUiState`

Role:

- Immutable state for create/edit screen.

Fields:

- `alarmId`
- `hour`
- `minute`
- `enabled`
- `selectedDays`
- `isLoading`
- `isExistingAlarm`

### `AlarmEditEvent`

Role:

- One-time events from ViewModel to screen route.

Values:

- `Saved`
- `Deleted`

Why events are separate from state:

- Navigation back should happen once after save/delete.
- It should not be stored as persistent screen state.

### `AlarmEditViewModel`

Role:

- Owns edit form state.
- Loads existing alarm if editing.
- Saves/deletes through `AlarmCoordinator`.

Initialization:

- If `alarmId == null`, this is a new alarm and loading finishes immediately.
- If `alarmId != null`, repository loads the alarm and fills state.

Methods:

- `onTimeChanged(hour, minute)`: updates time.
- `onDayClicked(day)`: toggles weekday in selected set.
- `onEnabledChanged(enabled)`: updates enabled field.
- `saveAlarm()`: builds `Alarm` from UI state and asks coordinator to save/schedule.
- `deleteAlarm()`: asks coordinator to cancel/delete.

Factory:

- Receives `AppContainer` and optional alarm id.

### `AlarmEditScreenRoute`

Role:

- Route-level composable.
- Gets ViewModel.
- Collects `uiState`.
- Collects `events`; on `Saved` or `Deleted`, calls `onBack()`.

### `AlarmEditScreen`

Role:

- Renders edit form.

UI sections:

- Top app bar:
  - back button
  - save action
- Time card:
  - displays selected time
  - opens Android `TimePickerDialog`
- Weekday card:
  - explanatory text
  - `FilterChip` for every `WeekDay`
- Enabled card:
  - switch and helper text
- Delete button:
  - only for existing alarms

Important Android/Compose mix:

- `TimePickerDialog` is old View-system Android UI.
- It is launched from Compose using `LocalContext.current`.

## 13. Ringing UI

### `AlarmRingingActivity`

Role:

- Full-screen alarm screen.
- Can appear over lock screen.
- Blocks back button.
- Stops alarm when user taps either green button.

Why it is an activity:

- It needs Android window flags:
  - show over lock screen
  - turn screen on
  - keep screen on
- These are activity/window concerns, not normal Compose navigation concerns.

Intent handling:

- Reads `EXTRA_PREVIEW`.
- Reads `EXTRA_ALARM_ID`.
- Reads `EXTRA_ALARM_TIME`.
- Reads `EXTRA_FROM_ALARM`.

Preview path:

- If `EXTRA_PREVIEW == true`, it renders the UI and returns.
- It does not query database.
- It does not start audio.
- It does not update alarm state.

Real alarm path:

- Requires valid alarm id.
- Loads alarm from repository.
- Starts `AlarmPlayer`.
- If opened not directly from `AlarmReceiver`, handles trigger state through `AlarmCoordinator`.

UI:

- black background
- circular lion image from `R.drawable.lion`
- title: `смерть в нищете`
- subtitle: `Будильник {time}`
- two green circular buttons
- each button contains `R.drawable.accept_call_icon`
- both buttons call `onDismiss`

### `LionAvatar`

Role:

- Displays `lion.jpg`.
- Crops image into a circle.
- Adds border.

### `StopAlarmButton`

Role:

- Green circular Material button.
- Displays custom call icon.
- Stops the alarm through callback.

## 14. Theme

### `Color.kt`

Role:

- Defines named Compose colors:
  - `DeepNight`
  - `OceanBlue`
  - `DawnGold`
  - `Mist`
  - `Slate`
  - `Foam`

### `Type.kt`

Role:

- Defines Compose `Typography`.
- Currently only customizes `bodyLarge`; most typography remains Material defaults.

### `Theme.kt`

Role:

- Defines light and dark Material 3 color schemes.
- Exposes `DeathInPovertyTheme`.

Important behavior:

- `dynamicColor` is supported but disabled in `MainActivity`.
- `DeathInPovertyTheme(dynamicColor = false)` uses app-defined colors, not wallpaper-derived colors.

Connection:

- `MainActivity` wraps all normal app UI in this theme.
- `AlarmRingingActivity` also wraps ringing UI in this theme, although ringing screen mostly uses explicit colors.

## 15. Resources

### `res/drawable-nodpi`

Files:

- `lion.jpg`: ringing screen avatar.
- `accept_call_icon.png`: icon inside green stop buttons.

Why `drawable-nodpi`:

- Android does not scale these assets for screen density.
- Useful for source photos/icons where you want explicit rendering behavior.

### `res/raw`

Files:

- `deathinpoverty.mp3`: alarm sound.

Why `raw`:

- Raw resources are packaged unchanged and accessed with `R.raw.deathinpoverty`.
- `AlarmPlayer` opens it through `resources.openRawResourceFd(...)`.

### `res/values`

Files:

- `strings.xml`: app name (`Будильник`).
- `colors.xml`: XML theme colors generated by Android template.
- `themes.xml`: XML activity theme used before Compose draws.

### `res/mipmap-*`

Role:

- Launcher icons.

### `res/xml`

Files:

- `backup_rules.xml`
- `data_extraction_rules.xml`

Role:

- Android backup/data extraction configuration.

## 16. Tests

### `WeekDayMaskTest`

Tests:

- `Set<WeekDay>.toBitMask()`
- `Int.toWeekDays()`

Why it matters:

- Repeat-day persistence relies on bitmask correctness.

### `AlarmTimeCalculatorTest`

Tests:

- one-time alarm later today
- one-time alarm tomorrow if time passed
- one-time alarm tomorrow if time equals now
- repeating alarm later today
- repeating alarm next week if today's selected time passed
- repeating alarm nearest future selected day

Why it matters:

- A wrong time calculation means an alarm can fire tomorrow, next week, or at an unexpected time.

### `AlarmCoordinatorTest`

Tests:

- saving enabled alarm schedules it
- saving disabled alarm cancels it
- deleting alarm cancels and deletes
- enabling alarm schedules it
- one-time triggered alarm becomes disabled
- repeating triggered alarm is rescheduled
- boot reschedule schedules only enabled alarms

Uses:

- `FakeAlarmScheduling`
- `FakeAlarmDao`
- real `AlarmRepository`

### `AlarmRepositoryTest`

Tests:

- insert returns generated id
- update existing alarm
- observe maps entities to domain models
- enabled filtering
- delete

Includes:

- `FakeAlarmDao`, an in-memory implementation of `AlarmDao`.

### `ExampleInstrumentedTest`

Role:

- Android instrumentation template test.
- Checks app package name on a device/emulator.

Current importance:

- Low. It verifies test infrastructure more than app behavior.

## 17. Main Runtime Flows

### App Launch

```text
User taps launcher icon
  -> Android starts MainActivity
  -> MainActivity gets appContainer from Application
  -> setContent starts Compose
  -> DeathInPovertyTheme
  -> AlarmApp
  -> AlarmNavGraph
  -> AlarmListScreenRoute
  -> AlarmListViewModel observes Room database
  -> AlarmListScreen renders alarms
```

### Create Alarm

```text
User taps +
  -> AlarmNavGraph navigates to alarm_edit/-1
  -> -1 becomes null alarmId
  -> AlarmEditViewModel starts with default 07:00 state
  -> user edits time/days/enabled
  -> user taps Save
  -> AlarmEditViewModel.saveAlarm()
  -> AlarmCoordinator.saveAlarm()
  -> AlarmRepository.saveAlarm()
  -> Room inserts row and returns generated id
  -> AlarmScheduler.schedule(savedAlarm)
  -> Android AlarmManager stores exact alarm
  -> AlarmEditEvent.Saved
  -> route pops back to list
```

### Edit Alarm

```text
User taps alarm card
  -> navigate to alarm_edit/{alarmId}
  -> AlarmEditViewModel loads alarm from repository
  -> UI state fills from database
  -> user changes fields
  -> save
  -> repository updates row
  -> scheduler cancels old pending intent and schedules new one
```

### Toggle Alarm

```text
User toggles switch on list
  -> AlarmListViewModel.onAlarmEnabledChanged()
  -> AlarmCoordinator.setAlarmEnabled()
  -> repository loads alarm
  -> coordinator saves copy with enabled changed
  -> if enabled: schedule
  -> if disabled: cancel
```

### Alarm Fires

```text
Scheduled time arrives
  -> Android sends AlarmReceiver broadcast
  -> AlarmReceiver reads alarm id
  -> repository loads alarm
  -> if missing/disabled: stop
  -> AlarmPlayer starts sound/vibration
  -> receiver sends PendingIntent to AlarmRingingActivity
  -> AlarmCoordinator.handleAlarmTriggered()
       one-time: disable in DB
       repeating: schedule next occurrence
  -> AlarmRingingActivity appears
  -> user taps green button
  -> AlarmPlayer.stop()
  -> activity finishes
```

### Device Reboot

```text
Phone boots
  -> Android sends BOOT_COMPLETED
  -> BootReceiver receives it
  -> AlarmCoordinator.rescheduleEnabledAlarms()
  -> repository loads enabled alarms
  -> scheduler schedules each one again
```

### Preview Ringing Screen

```text
User taps Превью
  -> AlarmNavGraph starts AlarmRingingActivity
  -> intent contains EXTRA_PREVIEW = true
  -> activity renders ringing screen with 07:00
  -> no database access
  -> no sound
  -> no scheduler changes
```

## 18. Where To Change Things

Change alarm list UI:

- `ui/alarm_list/AlarmListScreen.kt`

Change alarm list behavior:

- `ui/alarm_list/AlarmListViewModel.kt`
- possibly `AlarmCoordinator`

Change create/edit UI:

- `ui/alarm_edit/AlarmEditScreen.kt`

Change create/edit behavior:

- `ui/alarm_edit/AlarmEditViewModel.kt`
- `AlarmCoordinator`

Change alarm scheduling:

- `alarm/AlarmScheduler.kt`
- `alarm/AlarmTimeCalculator.kt`

Change what happens when an alarm fires:

- `alarm/AlarmReceiver.kt`
- `alarm/AlarmPlayer.kt`
- `ui/ringing/AlarmRingingActivity.kt`

Change alarm sound:

- replace `app/src/main/res/raw/deathinpoverty.mp3`
- update `AlarmPlayer` only if playback behavior changes

Change ringing image/icon:

- `app/src/main/res/drawable-nodpi/lion.jpg`
- `app/src/main/res/drawable-nodpi/accept_call_icon.png`
- `AlarmRingingActivity.kt`

Change database schema:

- `data/local/AlarmEntity.kt`
- `data/local/AlarmDatabase.kt`
- `app/schemas/...`
- add Room migrations before removing `fallbackToDestructiveMigration()`

Change app colors:

- `ui/theme/Color.kt`
- `ui/theme/Theme.kt`

## 19. Important Design Decisions

### Manual dependency injection

The app uses `AppContainer` instead of a DI framework. This is simpler and fine for a small app.

### Repository pattern

UI and alarm logic talk to `AlarmRepository`, not directly to Room.

### Coordinator pattern

All operations that must update both database and OS scheduling go through `AlarmCoordinator`.

### Separate ringing activity

The ringing screen is an activity because alarm behavior needs Android window/lock-screen control.

### Bitmask repeat days

Repeat weekdays are compactly stored as one integer in SQLite.

### Tests avoid Android runtime

Core logic is mostly tested as JVM tests by introducing interfaces/fakes:

- `AlarmScheduling` for scheduler fakes.
- `FakeAlarmDao` for repository tests.

## 20. Current Limitations And Risks

- `fallbackToDestructiveMigration()` can erase alarm data after schema changes.
- `alarm.id.toInt()` assumes ids stay within `Int` range.
- Background activity launch behavior is sensitive to Android version and OEM restrictions.
- Instrumented/device tests do not yet verify actual alarm delivery.
- UI strings are mostly hardcoded in Compose instead of `strings.xml`.

## 21. Build And Test Commands

From this workspace, the reliable commands are:

```bash
cmd.exe /c gradlew.bat assembleDebug
cmd.exe /c gradlew.bat test
```

If Gradle fails with a JVM native memory or paging-file error, stop daemons and retry:

```bash
cmd.exe /c gradlew.bat --stop
cmd.exe /c gradlew.bat assembleDebug
```

## 22. Compact Class Connection Map

```text
DeathInPovertyApplication
  owns AppContainer

MainActivity
  reads Context.appContainer
  renders DeathInPovertyTheme -> AlarmApp

AlarmApp
  renders AlarmNavGraph

AlarmNavGraph
  routes to AlarmListScreenRoute
  routes to AlarmEditScreenRoute
  starts AlarmRingingActivity for preview

AlarmListScreenRoute
  owns AlarmListViewModel
  renders AlarmListScreen

AlarmListViewModel
  observes AlarmRepository
  calls AlarmCoordinator.setAlarmEnabled()

AlarmEditScreenRoute
  owns AlarmEditViewModel
  renders AlarmEditScreen

AlarmEditViewModel
  loads from AlarmRepository
  saves/deletes through AlarmCoordinator

AlarmCoordinator
  calls AlarmRepository
  calls AlarmScheduling

AlarmRepository
  calls AlarmDao
  maps AlarmEntity <-> Alarm

AlarmDatabase
  creates AlarmDao

AlarmScheduler : AlarmScheduling
  uses AlarmTimeCalculator
  uses Android AlarmManager
  schedules AlarmReceiver PendingIntent

AlarmReceiver
  loads Alarm through AppContainer.repository
  starts AlarmPlayer
  starts AlarmRingingActivity
  calls AlarmCoordinator.handleAlarmTriggered()

AlarmRingingActivity
  displays ringing UI
  starts/stops AlarmPlayer depending on preview/real mode

BootReceiver
  calls AlarmCoordinator.rescheduleEnabledAlarms()
```

