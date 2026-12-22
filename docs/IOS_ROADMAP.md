# iOS Integration Guide (`RepUnlockShared.xcframework`)

The `:shared` Kotlin Multiplatform module already declares `iosArm64()` and `iosSimulatorArm64()` targets in [`shared/build.gradle.kts`](../shared/build.gradle.kts) and contains zero Android-specific imports.

## Shared Modules Ready for iOS
- `com.repunlock.shared.model.*` — `ExerciseManifest`, `Exercise`, `WorkoutPlan`, `StreakState`, `GearSku`
- `com.repunlock.shared.catalog.ExerciseCatalog` — Instant parser & multi-criteria filter across all 158 exercises
- `com.repunlock.shared.tracking.RepCounterEngine` & `OneEuroFilter` — Data-driven 3-mode rep state machine
- `com.repunlock.shared.streak.StreakEngine` — 3 Freeze Shields & Day 14 / 30 / 90 Gear Unlocks
- `com.repunlock.shared.planner.WorkoutGenerator` — Built-in programs & adaptive equipment-aware generator

## Building the iOS XCFramework (on macOS + Xcode)
```bash
./gradlew :shared:assembleRepUnlockSharedXCFramework
```
Then link `RepUnlockShared.xcframework` in your SwiftUI app and feed `AVCaptureVideoDataOutput` + Apple Vision / `MediaPipeTasksVision` 33-point landmarks directly into `RepCounterEngine.processFrame(rawLandmarks:timestampMs:)`.
