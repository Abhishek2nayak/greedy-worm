# Greedy Worm: Snake Battle

An offline snake arena game for Android, written in Kotlin.

Steer with one finger anywhere on the screen, hold a second finger to sprint,
eat to grow, and make other snakes run into you.

## Layout

- `app/src/main/java/com/greedyworm/snakebattle/sim` – the game rules: arena,
  snakes, food, perks and bot pilots. Pure Kotlin, covered by JVM unit tests.
- `.../stage` – the game surface, camera and touch controls.
- `.../paint` – drawing: floor, snakes, food and the HUD.
- `.../audio`, `.../ui` – sound, music, profile storage and skin previews.
- `tools/import_assets.py` – brings new art and audio into `res/`.

## Build

    ./gradlew testDebugUnitTest assembleDebug
# greedy-worm
