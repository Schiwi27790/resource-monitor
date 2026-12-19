# Resource Monitor

A lightweight Android app (Jetpack Compose) that shows live, system-wide device resource usage.

## Features

- **Network**: live download/upload speed, 60s sparkline, session totals, connection type
- **Memory**: RAM used/available/total with low-memory indicator
- **Battery**: level, charging status, health, temperature, voltage/current/power
- **Compute**: CPU usage, core count, per-core frequencies, thermal status
- **Storage**: internal storage used/free/total
- **Apps (today)**: per-app foreground usage (requires Usage Access permission)

## Tech

- Kotlin + Jetpack Compose (Material 3)
- Min SDK 26, Target SDK 34
- Reads metrics from public Android APIs (`ActivityManager`, `TrafficStats`, `BatteryManager`, `StatFs`, `/proc`/cpufreq where available)

## Build

```bash
./gradlew assembleDebug
```

The debug APK will be at `app/build/outputs/apk/debug/`.
