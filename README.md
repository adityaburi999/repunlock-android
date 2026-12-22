# RepUnlock Android — 3D Exercise & AI Pose Coach

A flagship, high-performance workout application built in **Kotlin + Jetpack Compose + Kotlin Multiplatform (KMP)**, powered by the complete 158-exercise 3D studio library from [`adityaburi999/repunlock-3d-exercises`](https://github.com/adityaburi999/repunlock-3d-exercises).

---

## Architecture & Performance

- **Kotlin Multiplatform Shared Core (`:shared`)**: Zero-overhead compiled domain engine (`ExerciseCatalog`, adaptive `OneEuroFilter`, 3-mode `RepCounterEngine`, `StreakEngine`, and `WorkoutGenerator`) targeting Android ART, JVM unit tests, and iOS (`iosArm64` / `iosSimulatorArm64` `RepUnlockShared.xcframework` ready).
- **100% Offline 3D Studio Vault**: All **158 exercises** (`exercises.json`), **158 `.mp4` 3D studio loops**, **158 `.webp` animated previews**, and the **MediaPipe `pose_landmarker_lite.task` model** are bundled directly in the APK for zero-buffering instant playback.
- **Hardware-Accelerated Rendering**:
  - **Media3 ExoPlayer** for zero-drop looping 3D MP4 playback (`0.5x / 1.0x / 1.5x` speed).
  - **Coil 3 (`AnimatedImageDecoder`)** for silky smooth 60–120fps scrolling across animated WebP grid cards.
  - **CameraX + MediaPipe `PoseLandmarker` (`LIVE_STREAM`)** with GPU/CPU delegate fallback and 60fps Jetpack Compose `Canvas` skeleton + joint ROM arc overlay.

---

## Core Features

1. **Today (Command Center)**:
   - Athlete Level & XP rank progression.
   - Streak counter with **3 Automatic Freeze Shields** and radial progress ring toward **Gear Milestone Unlocks** (Day 14 Resistance Bands, Day 30 Doorway Pull-Up Bar, Day 90 Adjustable Dumbbells).
   - **Daily Smart Protocol** tailored to your available equipment with one-tap shuffle.
2. **3D Studio Vault (158 Exercises)**:
   - Instant search across names, muscles, categories, and gear.
   - Multi-filter chips (Category, Equipment, AI Tracking Mode, Favorites).
   - **Studio Exercise Sheet**: 3D looping video, speed controls, muscle chips, tempo cadence breakdown (`ECC • HOLD • CON • REST`), AI joint angle thresholds, and biomechanics form cues.
3. **AI Pose Coach (On-Device Rep Counter)**:
   - Data-driven 3-mode state machine (`angle_threshold`, `isometric_hold`, `landmark_displacement`) with One-Euro filtering and a `0.60` visibility gate (`"Step back into frame"`).
   - Picture-in-Picture 3D form reference video right over your camera feed.
   - **Anti-Cheat Spot-Check Cues** with 3-frame compressed 480p JPEG capture.
   - Voice Coach (`TextToSpeech` + `ToneGenerator`) and haptic rep feedback.
4. **Guided Workout Player & Custom Builder**:
   - 7 curated RepUnlock programs + unlimited custom workouts with sets/reps/hold/rest steppers and reordering.
   - Countdown, active set (3D Studio or Live AI Camera auto-advance), circular recovery timer with *Up Next* 3D preview, and confetti completion summary.
5. **Progress & Telemetry**:
   - 70-day GitHub-style consistency heatmap (active days vs. freeze-protected days).
   - Muscle volume breakdown, session history with ROM quality scores, and gear inventory settings.

---

## Building & Installing via Shizuku

```bash
# Run KMP shared & Android unit tests
./gradlew :shared:jvmTest :app:testDebugUnitTest

# Build minified release APK
./gradlew :app:assembleRelease
```

Install on your Android device via **Shizuku (`rish`)**:

```bash
rish -c 'pm install -r /sdcard/Download/RepUnlock-v1.0.0.apk'
```
