# P3RL in Kotlin (Compose Multiplatform)

A native Kotlin rewrite of the P3RL social stats app, shared between Android and iPhone with
Compose Multiplatform. No webview: every screen is Compose, and the animations are drawn with
Compose's Canvas and graphics layers.

## Status

First milestone: the **Stats Up** screen, plus a bare home screen with sample activities to trigger it.

- Backdrop wipe (skewed band), ambient light streaks, title slab with overshoot and per-letter pop-in
- Points fly from the title into each stat gauge, the gauge fills, pips light up, shockwave on each landing
- Rank up: white-to-gold flash, ray burst, gauge grows, rank number flips in 3D, new title fades in, RANK UP chip
- One clock drives the whole screen and drawing happens in the draw phase, so frames do not recompose
- Sound cues are hooks (`Sfx`) with no player yet

The look is original. It keeps P3RL's mechanics (three stats, 1 to 3 points, six ranks, a cutscene after
each activity) but does not copy the Persona 3 Reload screen, and it bundles none of its art, sounds or video.

## Build

```
./gradlew :composeApp:installDebug                       # Android (needs the Android SDK)
./gradlew :composeApp:run                                # desktop preview, phone-sized window
./gradlew :composeApp:renderStatsUp                      # renders frames to composeApp/build/frames
./gradlew -Pp3rl.android=false :composeApp:desktopTest   # without the Android SDK
```

iOS: `MainViewController()` in `iosMain` is the entry point; an Xcode wrapper project is not added yet.

## Fonts

Archivo Black and Montserrat, both SIL Open Font License (see `fonts-license/`).
