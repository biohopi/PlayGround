# Street Legends II — Native Android (Kotlin)

A single native Android game that combines free driving and on-foot shooter combat in the same low-poly city. It uses a Kotlin game loop and libGDX/OpenGL ES; it is not a WebView wrapper.

## Modes and gameplay
- Free-drive mode with a third-person chase camera and touch controls.
- Exit the car, fight on foot, then return to the same parked vehicle.
- Six enemy bots roam, pursue the player and fire when the player is on foot and within range.
- Procedural low-poly soldier characters with helmets, plate carriers, backpacks and rifles.
- Five native weapon profiles: M416, AKM, Kar98k, UMP45 and AWM, each with separate damage, rate of fire, magazine size, range and reload time.
- Player health, bot respawns, kill counter, ammunition and reload.
- Offline play; no account, server or paid service is required.

## Controls
### Driving
- Left / Right: steering.
- Brake: slows the car; holding after stopping reverses.
- Throttle: moves the car forward.
- E or the top-right vehicle button: exit the car.

### On foot
- Left touch stick: move and turn.
- Swipe the middle-right area: aim direction.
- Fire: lower-right button (Space on keyboard).
- Reload: lower-middle-right button or R.
- Q or the top weapon button: cycle weapon.
- E or the top-right vehicle button: enter the car.
- P or the top-right pause button: pause.

## Build
The GitHub Actions workflow builds a debug APK for ARM64 and ARMv7:
- Workflow: .github/workflows/street-legends-native-apk.yml
- Artifact: street-legends-v2-native-apk

Manual build: gradle -p native :app:assembleDebug

The project uses compileSdk 36, targetSdk 35, and minSdk 23.
