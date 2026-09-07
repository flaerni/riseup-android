# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Android client ("RiseUp") that remote-controls a [RiseUp sunrise alarm server](https://github.com/flaerni/riseup-server) running on a Raspberry Pi. All actual alarm logic (light ramps, GPIO via `pigs`/`pigpiod`) executes on the Pi; this app is a thin TCP client plus alarm list/editor UI. Package: `com.loris.riseup`. Single module: `app`.

## Cross-repo development

The paired server lives in a sibling repo, `../RiseUpServer` (assumes both repos are checked
out as siblings on disk). The wire protocol (action codes, `Alarm` field layout, weekday
encoding) is documented canonically in `../RiseUpServer/docs/PROTOCOL.md` — read it before
changing any action code, `Alarm.java`'s fields/`serialVersionUID`, or weekday handling, since
those changes require matching edits on the server too. When a task touches the protocol, add
`../RiseUpServer` as an additional working directory (`/add-dir ../RiseUpServer`) so both sides
can be edited in one session, and update `PROTOCOL.md` first.

## Commands

```bash
./gradlew test              # unit tests (app/src/test) — run on every push/PR via .github/workflows/ci.yml
./gradlew assembleDebug      # build debug APK
./gradlew connectedAndroidTest  # instrumented tests (app/src/androidTest), needs a device/emulator
```

Run a single unit test class/method:
```bash
./gradlew test --tests "com.loris.riseup.AlarmTest"
./gradlew test --tests "com.loris.riseup.AlarmTest.equals_matchesById"
```

Gradle 6.1.1 wrapper, AGP 4.0.0, compileSdk/targetSdk 29, minSdk 23, Java 8 source/target compatibility.

## Architecture

**Network protocol is the load-bearing concept here.** `AlarmCenter` talks to the Pi server over a raw `Socket` on port 3334 (`AlarmCenter.Port`) at `AlarmCenter.ServerIP` (currently hardcoded — no settings screen), using **Java object serialization** (`ObjectOutputStream`/`ObjectInputStream`), not HTTP/JSON. Each request is a fire-and-forget short-lived thread that:
1. opens a socket,
2. writes an `Integer` action code, then (for some actions) an `Alarm` object,
3. closes the socket after a fixed `Thread.sleep(500)`,
4. triggers `getCurrentAlarmsAndUpdateView()` to refetch the full alarm list and re-render.

Action codes, the `Alarm` wire format, and the weekday index mismatch between this app and
the server are documented in `../RiseUpServer/docs/PROTOCOL.md` (see "Cross-repo development"
above) — that's the canonical source, not this file. Quick pointers into this app's code for
each: action codes are used in `AlarmCenter`'s server-call methods; `Alarm.java` is the wire
object (also implements Quartz's `Job` purely so it compiles against the same shape as the
server's copy — the client never schedules it; the Quartz/log4j/c3p0/slf4j JARs in `app/libs/`
exist only for this); weekday encoding is handled in `AlarmCreatorFragment`'s checkboxes and
documented by `WeekdayEncodingTest`.

### UI flow
- `MainActivity` — splash screen, delays 1s then launches `AlarmCenter`.
- `AlarmCenter` — main activity; owns the static `alarms` list and `AlarmAdapter`; all server calls originate here (`getCurrentAlarmsAndUpdateView`, `newAlarm`, `deleteAlarm`, toggle-active, `showOff`, `toggleNightLight`, `setNightLightSettings`).
- `AlarmAdapter` (`ArrayAdapter<Alarm>`) — renders `alarm_object.xml` rows; wires the toggle button through `ListAdapterBtnClickListener` and a tap-to-edit text area through `ListAdapterTxtClickListener`.
- `AlarmCreatorFragment` (`DialogFragment`) — create/edit dialog (`alarm_creator_alert.xml`); reports back to the hosting activity via the `TimePickerListener` (save) and `TimePickerChangeListener` (delete/replace-on-edit) interfaces, which `AlarmCenter` implements.
- `NightLightSettingsFragment` (`DialogFragment`) — configure hue, saturation, and brightness for the server night light mode (`dialog_night_light_settings.xml`).
- `RiseUpCall` (`Application` subclass) — creates the two notification channels (`CHANNEL_1_ID` high-importance "sunrise in progress", `CHANNEL_2_ID` low-importance) on API 26+.
- `NotificationReceiver` (`BroadcastReceiver`) — wired as the action target on the "sunrise in progress" notification (`AlarmCenter.showOff`); currently a stub, intended to stop the alarm from the notification action.

### Editing an existing alarm
There's no dedicated "update" server action for full edits: `AlarmCreatorFragment.onClick` (save) and the edit-entry path in `AlarmCenter` both end up calling `deleteAlarm(oldAlarm)` followed by `newAlarm(...)` (action 1 then action 4) rather than a single update call. Action code 2 is reserved for the active/inactive toggle only. Night Light uses action code 7 (toggle) and action code 8 (set `NightLightSettings`).

## Tests

`app/src/test` covers `Alarm` equality/compareTo (id-based), `NightLightSettings`, the weekday-index contract, and round-trip Java serialization (guarding against accidental changes to `serialVersionUID` or field shape that would break the wire protocol with the server). There is no test double for the socket/`AlarmCenter` networking code.

