# Create: Radiologistics

A Create addon for Minecraft 1.21.1 (NeoForge) that adds wireless radio networks and a node-based programming computer. Players wire sensors, screens, servos, antennas, jammers, audio modules and cameras to a Main Computer and program their behaviour in a visual node editor.

- Mod ID: `radiologistics`
- Version: `1.1.5`
- Minecraft `1.21.1`, NeoForge `21.1.248`, Java `21`
- Required: Create `6.0.10+`
- Optional integrations: Create Aeronautics / Simulated / Sable, Create Big Cannons, Create Radars, Vista, Simple Voice Chat, Create Aeronautics Toolgun

## Requirements

- JDK 21 (Temurin recommended). `JAVA_HOME` must point to it.
- Internet access on the first build (Gradle downloads NeoForge and all dependencies).

## Build

Windows:

```powershell
.\gradlew.bat build
```

Linux / macOS:

```bash
./gradlew build
```

The mod jar is written to `build/libs/CreateRadiologistics-1.1.5.jar`.

## Test

```powershell
.\gradlew.bat test --rerun-tasks
```

All 87 tests are expected to pass.

## Run a development client

```powershell
.\gradlew.bat runClient
```

or double-click `run_minecraft.bat`. The game directory is `run/` (ignored by git).

## License

All Rights Reserved. See [LICENSE](LICENSE).
