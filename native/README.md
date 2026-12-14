# Street Legends — Native Android (Kotlin)

This is a separate native Android implementation of Street Legends. It is not a WebView wrapper and does not load the Three.js browser game.

## Native stack
- Kotlin application and game logic.
- Android Activity lifecycle through libGDX's Android backend.
- libGDX 1.14.2 for 3D scene rendering, camera, input and game loop.
- OpenGL ES rendering on Android.
- Gradle / Android Gradle Plugin build.
- Offline-first; no network or paid service is required.

## Current native prototype
- Landscape full-screen Android activity.
- Procedural low-poly city blocks, roads, trees and a player car.
- Third-person chase camera.
- Native game loop and separate vehicle-physics class.
- Touchscreen steering, throttle, brake and pause controls.
- ARM64 and ARMv7 APK packaging.

The present vehicle model is an arcade prototype. Bullet 3D rigid-body physics, imported vehicle models, traffic AI, damage and tuning are planned upgrades rather than claimed features of this first native build.

## Build
The GitHub Actions workflow builds a debug APK:
- Workflow: `.github/workflows/street-legends-native-apk.yml`
- Artifact: `street-legends-native-kotlin-debug-apk`

Manual build from a machine with JDK 17 and Android SDK:
```sh
gradle -p native :app:assembleDebug
```

The project compiles against Android API 35 (Android 15) and supports Android 6.0+ devices at the manifest level. Performance depends on the phone's GPU and memory.
