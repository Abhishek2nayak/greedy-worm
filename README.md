# Greedy Worm

Open `godot-snake/project.godot` in Godot 4.7.2 to edit the game. Drag one finger to steer and hold a second finger to sprint. The lobby, rounds, cosmetics and progression run in GDScript.

## Android

Use the root Gradle project to build the Android app with Google Play Billing, AdMob, consent and access to existing Android profiles. Gradle imports the Godot resources and packs them into the app. Install Android SDK 36 and JDK 17, then set `GODOT_BIN` to your Godot 4.7.2 executable if it is outside your PATH.

```sh
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The release build uses the original application ID and the existing signing configuration. A Godot editor Android export uses a separate application ID for standalone gameplay testing. Its local saves are separate from the Gradle app.

## Project layout

- `godot-snake/scenes` contains the lobby, arena, bot steering, snake rendering and results.
- `godot-snake/scripts/autoload` contains gameplay tuning and persistent player state.
- `godot-snake/assets` contains the artwork and audio used by Godot.
- `app/src/main` contains the Android host, original resources, profile and platform services, alongside the earlier Kotlin implementation.

The game rules run in a C++ GDExtension (`godot-snake/native`, a port of the Kotlin `sim` package). After cloning, run `git submodule update --init`, then build it with scons (see HANDOFF.md). Prebuilt libraries are in `godot-snake/bin`.
