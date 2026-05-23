# RiseUp Android

Remote control for the [RiseUp sunrise alarm server](https://github.com/flaerni/riseup-server) on a Raspberry Pi.

## Setup

1. Install the app on your phone (Android Studio → Run).
2. Set the Pi IP in `AlarmCenter.ServerIP` (or add a settings screen later).
3. Run the server on the Pi (native JAR or Docker).
4. Phone and Pi must be on the same LAN.

## Build & test

```bash
./gradlew test
./gradlew assembleDebug
```

## Protocol

TCP port **3334**, Java serialization. Action codes 0–6 (list, delete, update, test lights, create, stop, snooze). See the server repo for details.

**Note:** Weekday indices in `AlarmCreatorFragment` (Mon = 0) differ from the server (Sun = 0). See `WeekdayEncodingTest`.

## Pairing

| Repo | Role |
|------|------|
| [riseup-server](https://github.com/flaerni/riseup-server) | Pi backend |
| riseup-android (this repo) | Android client |
