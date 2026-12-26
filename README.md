# Create: Radiologistics

A Create addon for Minecraft 1.21.1 (NeoForge) with a programmable computer, radio networks and plug-in modules. Connect sensors, screens, servos, antennas and speakers to the Main Computer and build the logic from nodes.

[Modrinth](https://modrinth.com/mod/create-radiologistics) | [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-radiologistics) | [Discord](https://discord.gg/BzpwjcdspV)

## Features

- Node editor with 77 node types: math, logic, text, variables, lists, PID, sensors and outputs, plus custom nodes with your own formulas
- Signal Cables that sag, can be dyed and run through Cable Mounts, or radio links with Vacuum Tubes and the Tuning Fork
- Antennas and radio transmitters on channels 0-255, and jammers
- Transparent Screens that join into one big display
- Pilot Helmet HUD, gyroscope, optical sensor, memory, audio with text-to-speech
- Servo Motors and Servo Bearings for exact speeds and angles
- 16 example schemes in the Import menu, each shown in Ponder

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.206 or newer
- Create 6.0.10 or newer

Optional: Create Aeronautics / Simulated / Sable, Create Big Cannons, Create Radars, Vista, Simple Voice Chat, Create Aeronautics Toolgun, JEI.

## Building

You need JDK 21. Everything else is downloaded by Gradle on the first run.

```
./gradlew build
```

The jar is written to `build/libs`. On Windows use `gradlew.bat`.

| Command | What it does |
| --- | --- |
| `./gradlew test` | Unit tests |
| `./gradlew runClient` | Starts the game with the mod |
| `./gradlew runGametest -PflightScenario=features` | Checks nodes, links, screens and radio in a real world |
| `./gradlew runGametest -PflightScenario=layout` | Flies the example plane with both example schemes |
| `./gradlew runPonderCheck` | Plays every Ponder scene and rebuilds it in a world |

## Source layout

| Folder | Contents |
| --- | --- |
| `src/main` | The mod |
| `src/test` | Unit tests |
| `src/devtest` | Test planes, game tests and Ponder checks, not packed into the jar |
| `examples/schemes` | Two autopilots for the test planes |

`/rltest plane`, `/rltest deckplane` and `/rltest skybase` build the test planes and the flying deck in a dev world.

## Example schemes

| Example | What it does |
| --- | --- |
| Instruments | Speedometer, altimeter, compass and artificial horizon |
| Mouse flight | The plane flies where the pilot looks |
| Waypoint autopilot | Flies the plane to a point in the world |
| Self-levelling deck | Two servo bearings keep a deck level |
| Stock exchange | Three goods with changing prices, a price list and a chart |
| Production statistics | Items per minute, history and best minute |
| Radio gate | One computer sends a password, another opens the gate |
| Radio jammer | A lever silences channels 0 to 24 |
| Greeter | Reads who is at the door and lets guests in |
| Pilot HUD | Altitude, speed, heading and a pull-up warning |
| Station announcer | Reads a train station and announces every new text |
| Searchlight | Turns a lamp wherever the pilot looks |

## License

All Rights Reserved. See [LICENSE](LICENSE).
